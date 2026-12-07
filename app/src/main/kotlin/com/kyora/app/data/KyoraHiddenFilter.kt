package com.kyora.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Penyaring judul dewasa.
 *
 * ## Kenapa daftar dari genre saja tidak cukup
 *
 * Endpoint genre penyedia hanya mengembalikan **satu halaman** untuk genre dewasa
 * (`/genre/hentai` → 17 judul, `/genre/erotica` → 18 judul, `total_pages: 1`), sementara
 * `/az/a` saja punya 214 halaman. Daftar item pada semua daftar (`/latest`, `/popular`, `/az/…`)
 * **tidak memuat genre maupun peringkat usia**, jadi judul dewasa terbaru lolos begitu saja
 * kalau hanya mengandalkan daftar dari genre.
 *
 * ## Sinyal yang benar-benar andal
 *
 * Diperiksa langsung ke API: `explicit` **selalu** bernilai `"?"`, baik pada judul dewasa maupun
 * judul yang sepenuhnya aman — jadi penanda itu tidak dipakai sebagai penentu. Yang benar-benar
 * membedakan hanya ada di halaman detail:
 *
 * | Judul | `age_rating` | `genres` | `title` |
 * |---|---|---|---|
 * | dewasa | `"Rx: Hentai"` | memuat `hentai` | berawalan `[18+]` |
 * | aman | `"G: Segala Usia"` | tanpa `hentai` | tanpa awalan |
 *
 * ## Cara kerjanya
 *
 * 1. **[siapkan]/[segarkan]** — kumpulkan slug dari genre dewasa. Cepat, tapi cakupannya kecil
 *    (lihat di atas); ini hanya mempercepat penilaian judul yang sudah lama ada.
 * 2. **[saringLengkap]** — saring yang sudah diketahui dewasa, lalu **nilai judul yang belum
 *    dikenal** lewat halaman detailnya. Putusannya diingat selamanya (`slug_dewasa` /
 *    `slug_aman`), jadi tiap judul hanya diperiksa **sekali seumur pemasangan**.
 * 3. **[tertutup]** — dipakai [com.kyora.app.ui.components.AnimeCard] saat menggambar kartu.
 *    Membaca [versi], sehingga kartu **langsung hilang** begitu judulnya dinilai dewasa — bahkan
 *    kalau penilaian itu baru selesai beberapa detik setelah daftar tampil.
 *
 * ## Soal kecepatan
 *
 * Halaman detail memakan waktu ~2 detik, jadi menunggu seluruh halaman selesai dinilai akan
 * membuat aplikasi terasa berat. Karena itu [saringLengkap] hanya menunggu [BATAS_TUNGGU_MS];
 * sisanya **tetap dinilai di latar** oleh [lingkup] dan hasilnya menghilangkan kartu lewat
 * [versi]. Jadi judul dewasa tidak pernah lolos permanen: paling lama ia tampil selama
 * penilaiannya berjalan.
 */
class KyoraHiddenFilter(
    context: Context,
    private val api: VelyApi,
) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("kyora_filter", Context.MODE_PRIVATE)

    /**
     * Lingkup kerja khusus penyaring.
     *
     * Sengaja **terpisah** dari lingkup layar: kalau penilaian dijalankan di lingkup pemanggil,
     * batas waktu [saringLengkap] akan membatalkannya dan judul yang belum dinilai tidak pernah
     * selesai diperiksa. Dengan lingkup sendiri, sisa penilaian tetap jalan sampai tuntas.
     */
    private val lingkup = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Slug yang sudah dipastikan dewasa. */
    @Volatile
    private var slugs: Set<String> = prefs.getStringSet(KEY_DEWASA, emptySet()).orEmpty().toHashSet()

    /**
     * Slug yang sudah diperiksa dan ternyata **aman**.
     *
     * Tanpa daftar ini, setiap halaman baru akan memicu permintaan detail untuk judul yang sama
     * berulang kali. Daftar inilah yang membuat biayanya sekali saja per judul.
     */
    private val aman: MutableSet<String> =
        prefs.getStringSet(KEY_AMAN, emptySet()).orEmpty().toMutableSet().also { kumpulan ->
            // Putusan "aman" yang dibuat sebelum parser genre diperbaiki bisa keliru (genre
            // berbentuk teks terbaca kosong). Dibuang satu kali supaya semua judul dinilai ulang.
            if (prefs.getInt(KEY_VERSI, 0) < VERSI_PENILAIAN) {
                kumpulan.clear()
                prefs.edit().remove(KEY_AMAN).putInt(KEY_VERSI, VERSI_PENILAIAN).apply()
            }
        }

    /** Judul yang halaman detailnya belum memuat informasi: dianggap aman hanya selama sesi ini. */
    private val amanSesi: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Judul yang sedang dinilai — supaya judul yang sama tidak diminta dua kali bersamaan. */
    private val sedangDinilai: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /**
     * Nomor versi daftar dewasa.
     *
     * Dinaikkan setiap kali ada judul dewasa baru yang ditemukan. Karena ini state Compose,
     * kartu yang membacanya (lewat [tertutup]) otomatis digambar ulang lalu menghilang.
     */
    val versi: MutableState<Int> = mutableIntStateOf(0)

    /**
     * Dinaikkan saat judul yang tadi **ditahan** (belum selesai dinilai) ternyata aman.
     * Layar daftar membacanya untuk memuat ulang, supaya judul aman yang sempat ditahan muncul.
     */
    val versiLepas: MutableState<Int> = mutableIntStateOf(0)

    /** Judul yang ditahan dari layar karena belum ada putusan. */
    private val ditahan: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Kunci tunggal penyegaran daftar genre; banyak layar bisa memanggil [siapkan] bersamaan. */
    private val kunci = Mutex()

    /** Membatasi jumlah permintaan detail yang berjalan bersamaan saat menilai judul baru. */
    private val batas = Semaphore(KONKURENSI)

    /** Pelindung penulisan [slugs] dan [aman] dari beberapa coroutine sekaligus. */
    private val gembok = Any()

    /** Bila true, daftar genre sudah terisi pada sesi ini. */
    @Volatile
    var siap: Boolean = false
        private set

    /** Jumlah judul yang disembunyikan pada sesi ini. */
    @Volatile
    var jumlahDisembunyikan: Int = 0
        private set

    /* ------------------------------------------------------------------ pemeriksaan ---- */

    /** Apakah judul dengan slug ini sudah dipastikan dewasa. */
    fun tersembunyi(slug: String): Boolean = slug.isNotBlank() && slugs.contains(slug)

    /**
     * Dipakai komponen saat menggambar kartu.
     *
     * Membaca [versi] di dalamnya membuat Compose ikut menyegarkan kartu begitu daftar dewasa
     * bertambah — jadi kartu hentai **langsung hilang** tanpa perlu memuat ulang halaman.
     */
    fun tertutup(slug: String): Boolean {
        versi.value // dibaca sengaja: agar perubahan daftar memicu penggambaran ulang
        return tersembunyi(slug)
    }

    /**
     * Apakah halaman detail ini harus ditolak.
     *
     * Urutan pemeriksaan dari yang paling murah dan paling pasti:
     *  1. slug sudah dikenal dewasa;
     *  2. genre memuat `hentai` (slug **atau** nama — sebagian judul tidak punya slug konsisten);
     *  3. `age_rating` dimulai `Rx` atau memuat kata `hentai` (bentuk aslinya `"Rx: Hentai"`,
     *     sementara judul aman memakai `"G: Segala Usia"`);
     *  4. judul detail berawalan `[18+]`;
     *  5. field `explicit` — hanya dipercaya bila bernilai tegas.
     */
    fun tersembunyiDetail(detail: AnimeDetail): Boolean {
        if (tersembunyi(detail.slug)) return true
        if (detail.genres.any { ituDewasa(it) }) return true

        val usia = detail.ageRating?.trim()?.lowercase().orEmpty()
        if (usia.startsWith("rx")) return true
        if (usia.contains("hentai")) return true

        if (judulDewasa(detail.title)) return true

        // Sinyal tambahan: sebagian judul hanya menyebut "hentai" di kolom tema/demografi/tipe
        // atau pada judul dan slug-nya sendiri, padahal daftar genrenya kosong.
        if (listOf(detail.theme, detail.demographic, detail.type).any { mengandungHentai(it) }) return true
        if (mengandungHentai(detail.title) || mengandungHentai(detail.slug)) return true

        return ditandaiEksplisit(detail.explicit)
    }

    /** Apakah teks memuat kata `hentai` (huruf besar/kecil tidak berpengaruh). */
    private fun mengandungHentai(teks: String?): Boolean =
        teks != null && KATEGORI_DEWASA.any { teks.contains(it, ignoreCase = true) }

    /**
     * Apakah halaman detail memuat informasi yang cukup untuk dinilai: ada genre atau peringkat
     * usia. Putusan "aman" dari halaman yang kosong informasi tidak boleh disimpan permanen.
     */
    private fun adaInformasi(detail: AnimeDetail): Boolean =
        detail.genres.isNotEmpty() || !detail.ageRating.isNullOrBlank()

    /** Judul berpenanda `[18+]` (daftar maupun detail) langsung dianggap dewasa. */
    private fun judulDewasa(judul: String): Boolean =
        judul.trimStart().startsWith(PENANDA_18) || judul.contains(PENANDA_18)

    /**
     * Putusan instan dari data **daftar** itu sendiri (tanpa jaringan): judul berpenanda, genre
     * `hentai` (API daftar kini membawa genre), atau `age_rating` berawalan `Rx`.
     */
    private fun dewasaDariDaftar(a: Anime): Boolean {
        if (judulDewasa(a.title)) return true
        if (mengandungHentai(a.slug)) return true
        if (a.genres.any { g -> KATEGORI_DEWASA.any { g.trim().lowercase().contains(it) } }) return true
        val usia = a.ageRating?.trim()?.lowercase().orEmpty()
        return usia.startsWith("rx") || usia.contains("hentai")
    }

    /**
     * Tinjau satu judul yang sedang digambar. Dipanggil kartu (lewat `LaunchedEffect`), sehingga
     * daftar yang tidak melewati [saringLengkap] — favorit, riwayat, apa pun — tetap dinilai dan
     * kartunya hilang begitu putusannya masuk.
     */
    fun tinjau(anime: Anime) {
        val slug = anime.slug
        if (slug.isBlank() || slug in slugs) return
        if (dewasaDariDaftar(anime)) { catat(slug, true); return }
        if (slug in aman || slug in amanSesi) return
        lingkup.launch { nilai(slug) }
    }

    /** Versi [tinjau] untuk data yang hanya punya slug (riwayat, favorit). */
    fun tinjauSlug(slug: String) = tinjau(Anime(title = "", slug = slug))

    /** Satu genre dianggap dewasa bila slug-nya terdaftar, atau namanya memuat kata itu. */
    private fun ituDewasa(genre: Genre): Boolean {
        if (genre.slug.trim().lowercase() in KATEGORI_DEWASA) return true
        val nama = genre.name.trim().lowercase()
        return KATEGORI_DEWASA.any { nama == it || nama.contains(it) }
    }

    /**
     * Penanda `explicit` dari API.
     *
     * **Jangan diperlonggar.** Untuk katalog ini nilainya selalu `"?"` — baik pada judul dewasa
     * maupun judul yang sepenuhnya aman. Versi sebelumnya menganggap "apa pun selain
     * `false`/`0`/`no`" sebagai eksplisit, dan karena `"?"` bukan salah satunya, **seluruh
     * katalog** akan ditandai dewasa: aplikasi menolak membuka semua anime. Karena itu hanya
     * nilai yang benar-benar tegas yang diterima di sini.
     */
    private fun ditandaiEksplisit(nilai: String?): Boolean {
        val v = nilai?.trim()?.lowercase().orEmpty()
        return v in NILAI_EKSPLISIT
    }

    /* ------------------------------------------------------------------ penyaringan ---- */

    /**
     * Saring satu daftar anime berdasarkan yang **sudah diketahui** — tanpa jaringan.
     *
     * Dipakai oleh jalur yang tidak boleh menunggu. Untuk daftar yang baru dimuat, pakai
     * [saringLengkap] supaya judul baru ikut dinilai.
     */
    fun saring(list: List<Anime>): List<Anime> {
        if (list.isEmpty()) return list
        list.filter { dewasaDariDaftar(it) }.forEach { catat(it.slug, true) }
        if (slugs.isEmpty()) return list
        val hasil = list.filterNot { slugs.contains(it.slug) }
        val dibuang = list.size - hasil.size
        if (dibuang > 0) jumlahDisembunyikan += dibuang
        return hasil
    }

    /**
     * Saring daftar **sekaligus menilai judul yang belum dikenal** lewat halaman detailnya.
     *
     * Menunggu paling lama [BATAS_TUNGGU_MS]. Sisa judul yang belum selesai dinilai **tidak
     * dibuang** dan **tidak dicatat aman** — penilaiannya lanjut di latar, lalu kartunya hilang
     * sendiri lewat [versi] begitu hasilnya masuk.
     */
    suspend fun saringLengkap(list: List<Anime>): List<Anime> {
        if (list.isEmpty()) return list

        // Penanda `[18+]` di judul daftar: putusan instan tanpa jaringan.
        list.filter { dewasaDariDaftar(it) }.forEach { catat(it.slug, true) }

        val tersisa = list.filterNot { slugs.contains(it.slug) }
        val dibuang = list.size - tersisa.size
        if (dibuang > 0) jumlahDisembunyikan += dibuang
        if (tersisa.isEmpty()) return tersisa

        val belumDinilai = tersisa.filter {
            it.slug.isNotBlank() && !aman.contains(it.slug) && it.slug !in amanSesi
        }
        if (belumDinilai.isEmpty()) return tersisa

        // Dijalankan di [lingkup], bukan di lingkup pemanggil: kalau batas waktu di bawah lewat,
        // penilaian yang belum selesai tetap berjalan sampai tuntas.
        val kerja = belumDinilai.map { anime -> lingkup.async { nilai(anime.slug) } }
        withTimeoutOrNull(BATAS_NILAI_MS) { kerja.awaitAll() }

        // GAGAL TERTUTUP: judul yang masih belum ada putusannya **ditahan**, bukan ditampilkan.
        // Dulu mereka lolos dan baru hilang beberapa detik kemudian — itulah "filter jebol".
        // Begitu dinilai aman, [versiLepas] naik dan layar memuat ulang sehingga judulnya muncul.
        val hasil = tersisa.filter { it.slug.isBlank() || aman.contains(it.slug) || it.slug in amanSesi }
        tersisa.filterNot { it in hasil }.forEach { ditahan.add(it.slug) }
        return hasil.filterNot { slugs.contains(it.slug) }
    }

    /**
     * Saring **daftar terkait & rekomendasi** di halaman detail.
     *
     * Kedua daftar itu datang di dalam respons `detail` dan tidak melewati [saring], jadi tanpa
     * langkah ini judul dewasa masih bisa muncul di bagian "Terkait" atau "Rekomendasi" pada
     * halaman anime yang sepenuhnya aman.
     */
    suspend fun saringDetail(detail: AnimeDetail): AnimeDetail {
        if (detail.related.isEmpty() && detail.recommendations.isEmpty()) return detail
        // Dinilai sekaligus lewat [saringLengkap], bukan [saring]: judul dewasa yang BELUM
        // dikenal tidak boleh lolos hanya karena belum ada di daftar. Dua daftar digabung agar
        // menunggunya satu kali (maks [BATAS_TUNGGU_MS]), bukan dua kali berturutan.
        val layak = saringLengkap(detail.related + detail.recommendations)
            .mapTo(HashSet()) { it.slug }
        return detail.copy(
            related = detail.related.filter { it.slug in layak },
            recommendations = detail.recommendations.filter { it.slug in layak },
        )
    }

    /**
     * Putusan **satu** judul, menunggu penilaiannya selesai.
     *
     * Hasilnya `true` = dewasa, `false` = aman, `null` = belum bisa dipastikan (jaringan/API
     * gagal). Dipakai jalur yang tidak punya kartu untuk "menghilang belakangan" — terutama
     * notifikasi push: begitu ditampilkan, ia tidak bisa ditarik kembali, jadi judul yang belum
     * dikenal harus dinilai **sebelum** notifikasinya dibuat.
     */
    suspend fun periksa(slug: String): Boolean? {
        val s = slug.trim()
        if (s.isBlank()) return null
        if (s in slugs) return true
        if (s in aman) return false
        val detail = runCatching { api.detail(s) }.getOrNull() ?: return null
        val dewasa = tersembunyiDetail(detail)
        if (!dewasa && !adaInformasi(detail)) return null // belum bisa dipastikan
        catat(s, dewasa)
        return dewasa
    }

    /** Apakah anime pemilik episode ini tersembunyi. Slug episode: `judul-anime-episode-12`. */
    fun tertutupEpisode(episodeSlug: String): Boolean = tertutup(slugAnimeDariEpisode(episodeSlug))

    /* ------------------------------------------------------------------ penilaian ---- */

    /**
     * Nilai satu judul dari halaman detailnya, lalu simpan putusannya.
     *
     * Gagal jaringan bukan hal fatal: tidak ada yang dicatat, sehingga judul itu akan dicoba lagi
     * pada pemuatan berikutnya (bukan dianggap aman).
     */
    private suspend fun nilai(slug: String) {
        if (slug.isBlank() || slug in slugs || slug in aman || slug in amanSesi) return
        if (!sedangDinilai.add(slug)) return // sudah ada yang menilai judul ini
        try {
            batas.withPermit {
                val detail = runCatching { api.detail(slug) }.getOrNull() ?: return@withPermit
                val dewasa = tersembunyiDetail(detail)
                if (!dewasa && !adaInformasi(detail)) {
                    // Halaman tanpa genre/usia: tidak bisa dipastikan. Tampilkan untuk sesi ini
                    // saja, tanpa disimpan, supaya dinilai ulang saat informasinya sudah ada.
                    amanSesi.add(slug)
                    if (ditahan.remove(slug)) versiLepas.value += 1
                } else {
                    catat(slug, dewasa)
                }
            }
        } finally {
            sedangDinilai.remove(slug)
        }
    }

    /** Simpan putusan satu judul. Dewasa masuk [slugs], aman masuk [aman]. */
    private fun catat(slug: String, dewasa: Boolean) {
        if (dewasa) {
            val baru = synchronized(gembok) {
                if (slug in slugs) {
                    false
                } else {
                    slugs = slugs + slug
                    true
                }
            }
            ditahan.remove(slug)
            if (baru) {
                jumlahDisembunyikan += 1
                simpan(KEY_DEWASA, slugs)
                versi.value += 1 // kartu judul ini langsung hilang
            }
        } else {
            synchronized(gembok) {
                aman.add(slug)
                if (aman.size > MAKS_AMAN) aman.clear()
            }
            simpan(KEY_AMAN, aman)
            if (ditahan.remove(slug)) versiLepas.value += 1
        }
    }

    /* ------------------------------------------------------------------ penyegaran ---- */

    /**
     * Pastikan daftar genre sudah terisi sebelum daftar anime ditampilkan.
     *
     * Menunggu paling lama [BATAS_TUNGGU_MS] supaya layar pertama tidak menggantung kalau
     * jaringan lambat. Bila cache sudah terisi (kasus normal setelah pemakaian pertama),
     * fungsi ini langsung kembali.
     */
    suspend fun siapkan() {
        if (siap || slugs.isNotEmpty()) return
        withTimeoutOrNull(BATAS_TUNGGU_MS) { segarkan() }
    }

    /**
     * Ambil daftar slug dewasa dari endpoint genre dan simpan ke cache.
     *
     * Ini hanya **lapis pertama** — cakupannya terbatas (lihat catatan kelas). Kelengkapan datang
     * dari [saringLengkap]. Sengaja **tidak melempar**: kegagalan jaringan atau kuota tidak boleh
     * mengganggu aplikasi, dan daftar lama dari cache tetap dipakai.
     */
    suspend fun segarkan(force: Boolean = false) {
        kunci.withLock {
            if (siap && !force) return
            val kumpulan = mutableSetOf<String>()
            withContext(Dispatchers.IO) {
                KATEGORI_DEWASA.forEach { genre ->
                    runCatching { api.allSlugsOfGenre(genre) }.getOrNull()?.let { kumpulan += it }
                }
            }
            if (kumpulan.isEmpty()) return
            val adaBaru = synchronized(gembok) {
                val sebelum = slugs.size
                slugs = slugs + kumpulan
                slugs.size > sebelum
            }
            simpan(KEY_DEWASA, slugs)
            siap = true
            if (adaBaru) versi.value += 1
        }
    }

    /* ------------------------------------------------------------------ penyimpanan ---- */

    private fun simpan(kunciNama: String, nilai: Set<String>) {
        runCatching { prefs.edit().putStringSet(kunciNama, nilai.toHashSet()).apply() }
    }

    companion object {
        private const val KEY_DEWASA = "slug_dewasa"
        private const val KEY_AMAN = "slug_aman"
        private const val KEY_VERSI = "versi_penilaian"

        /** Dinaikkan setiap kali aturan penilaian berubah, agar putusan lama dinilai ulang. */
        private const val VERSI_PENILAIAN = 2

        /** Batas menunggu penilaian/penyegaran sebelum layar digambar. */
        private const val BATAS_TUNGGU_MS = 2_500L

        /** Berapa permintaan detail yang boleh berjalan bersamaan saat menilai. */
        private const val KONKURENSI = 10

        /** Batas menunggu penilaian judul baru sebelum daftar digambar (judul sisanya ditahan). */
        private const val BATAS_NILAI_MS = 8_000L

        /** Batas jumlah slug yang disimpan sebagai "sudah dinilai aman". */
        private const val MAKS_AMAN = 20_000

        /** Awalan judul halaman detail untuk judul dewasa. */
        private const val PENANDA_18 = "[18+]"

        /** Nilai `explicit` yang benar-benar berarti eksplisit. Lihat [ditandaiEksplisit]. */
        private val NILAI_EKSPLISIT = setOf("true", "1", "yes", "ya", "eksplisit", "explicit")

        /** Genre yang seluruh judulnya disembunyikan. */
        val KATEGORI_DEWASA = setOf("hentai")

        /** Slug anime dari slug episode: `judul-anime-episode-12` → `judul-anime`. */
        fun slugAnimeDariEpisode(episodeSlug: String): String =
            episodeSlug.trim().substringBefore("-episode-")
    }
}
