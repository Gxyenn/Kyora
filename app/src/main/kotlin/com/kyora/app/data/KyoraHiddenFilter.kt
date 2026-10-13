package com.kyora.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Penyaring judul dewasa.
 *
 * Katalog sumber (kuramanime) memuat judul bergenre dewasa (hentai). Aplikasi ini tidak
 * menampilkan konten itu sama sekali: judulnya **disembunyikan** dari beranda, jelajah,
 * pencarian, genre, jadwal, daftar terkait/rekomendasi, dan tidak bisa dibuka lewat halaman detail.
 *
 * Cara kerjanya:
 *
 *  1. [segarkan] mengambil **daftar slug** dari genre dewasa (endpoint `genre/<slug>`), seluruh
 *     halamannya, lalu menyimpannya di cache memori **dan** di `SharedPreferences`. Jadi
 *     penyaringan tetap bekerja walau pemanggilan itu gagal (luring / kuota habis) — daftar dari
 *     sesi sebelumnya masih dipakai.
 *  2. Setiap daftar anime dari API dilewatkan [saring] (lihat `VelyApi.penyaring`), satu titik
 *     saja, sehingga semua layar ikut bersih tanpa perlu diubah satu per satu.
 *  3. Halaman detail diperiksa [tersembunyiDetail] — slug, **genre (slug maupun namanya)**,
 *     peringkat usia, dan penanda `explicit` dari API. Judul yang belum masuk cache pun tertahan.
 *  4. **Daftar terkait & rekomendasi** di halaman detail juga disaring lewat [saringDetail],
 *     karena daftar itu dikirim API di dalam respons detail dan tidak lewat [saring].
 *
 * **Kenapa ada [siapkan].** Dulu [segarkan] hanya dijalankan di latar saat aplikasi dibuka, tanpa
 * ada yang menunggu. Akibatnya pada pemasangan baru (cache masih kosong) layar pertama tampil
 * sebelum daftar selesai diambil — dan judul dewasa sempat terlihat. Sekarang setiap daftar yang
 * hendak ditampilkan memanggil [siapkan] lebih dulu, yang **menunggu** penyegaran yang sedang
 * berjalan (dengan batas waktu) sehingga tidak ada jendela kosong itu lagi.
 */
class KyoraHiddenFilter(
    context: Context,
    private val api: VelyApi,
) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("kyora_filter", Context.MODE_PRIVATE)

    /** Slug judul dewasa. Volatile karena ditulis dari coroutine latar, dibaca dari UI. */
    @Volatile
    private var slugs: Set<String> = prefs.getStringSet(KEY_SLUGS, emptySet()).orEmpty().toHashSet()

    /**
     * Kunci tunggal untuk penyegaran.
     *
     * Dipakai supaya banyak layar yang memanggil [siapkan] bersamaan hanya memicu **satu**
     * pengambilan, dan yang lain menunggu hasilnya — bukan menembak API berulang kali.
     */
    private val kunci = Mutex()

    /** Bila true, [saring] sudah pakai daftar terkini (dipakai untuk memutuskan segarkan ulang). */
    @Volatile
    var siap: Boolean = false
        private set

    /** Jumlah judul yang disembunyikan pada sesi ini — dipakai keterangan kecil di pengaturan. */
    @Volatile
    var jumlahDisembunyikan: Int = 0
        private set

    /** Apakah judul dengan slug ini termasuk konten dewasa. */
    fun tersembunyi(slug: String): Boolean = slug.isNotBlank() && slugs.contains(slug)

    /** Saring satu daftar anime; urutannya dipertahankan. */
    fun saring(list: List<Anime>): List<Anime> {
        if (slugs.isEmpty() || list.isEmpty()) return list
        val hasil = list.filterNot { slugs.contains(it.slug) }
        val dibuang = list.size - hasil.size
        if (dibuang > 0) jumlahDisembunyikan += dibuang
        return hasil
    }

    /**
     * Saring **daftar terkait & rekomendasi** di halaman detail.
     *
     * Kedua daftar itu datang di dalam respons `detail` dan tidak melewati [saring], jadi tanpa
     * langkah ini judul dewasa masih bisa muncul di bagian "Terkait" atau "Rekomendasi" pada
     * halaman anime yang sepenuhnya aman.
     */
    fun saringDetail(detail: AnimeDetail): AnimeDetail {
        if (slugs.isEmpty()) return detail
        return detail.copy(
            related = saring(detail.related),
            recommendations = saring(detail.recommendations),
        )
    }

    /**
     * Apakah halaman detail ini harus ditolak.
     *
     * Memeriksa slug, genre (slug **dan** nama, karena sebagian judul tidak punya slug genre yang
     * konsisten), peringkat usia, serta penanda `explicit` dari API.
     */
    fun tersembunyiDetail(detail: AnimeDetail): Boolean {
        if (tersembunyi(detail.slug)) return true
        if (detail.genres.any { ituDewasa(it) }) return true
        val usia = detail.ageRating?.trim()?.lowercase().orEmpty()
        if (usia.contains("hentai")) return true
        if (usia.startsWith("rx")) return true
        return ditandaiEksplisit(detail.explicit)
    }

    /** Satu genre dianggap dewasa bila slug-nya terdaftar, atau namanya memuat kata itu. */
    private fun ituDewasa(genre: Genre): Boolean {
        val slug = genre.slug.trim().lowercase()
        if (slug in KATEGORI_DEWASA) return true
        val nama = genre.name.trim().lowercase()
        return KATEGORI_DEWASA.any { nama == it || nama.contains(it) }
    }

    /**
     * Penanda `explicit` dari API.
     *
     * Nilainya bisa berupa boolean, `"true"`, `"1"`, atau teks lain. Apa pun yang bukan penanda
     * "tidak" dianggap eksplisit — untuk penyaringan, salah menahan satu judul jauh lebih ringan
     * daripada meloloskan konten dewasa.
     */
    private fun ditandaiEksplisit(nilai: String?): Boolean {
        val v = nilai?.trim()?.lowercase().orEmpty()
        if (v.isEmpty()) return false
        return v !in NILAI_TIDAK
    }

    /**
     * Pastikan daftar sudah terisi sebelum daftar anime ditampilkan.
     *
     * Menunggu paling lama [batasMs] supaya layar pertama tidak menggantung kalau jaringan lambat.
     * Bila cache sudah terisi (kasus normal setelah pemakaian pertama), fungsi ini langsung kembali.
     */
    suspend fun siapkan(batasMs: Long = BATAS_TUNGGU_MS) {
        if (siap || slugs.isNotEmpty()) return
        withTimeoutOrNull(batasMs) { segarkan() }
    }

    /**
     * Ambil ulang daftar slug dewasa dari API dan simpan ke cache.
     *
     * Sengaja **tidak melempar**: kegagalan jaringan atau kuota tidak boleh mengganggu aplikasi.
     * Bila gagal, daftar lama (dari prefs) tetap dipakai.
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
            if (kumpulan.isNotEmpty()) {
                slugs = kumpulan
                runCatching { prefs.edit().putStringSet(KEY_SLUGS, kumpulan).apply() }
                siap = true
            }
        }
    }

    companion object {
        private const val KEY_SLUGS = "slug_dewasa"

        /** Batas menunggu penyegaran pertama saat daftar anime hendak ditampilkan. */
        private const val BATAS_TUNGGU_MS = 4_000L

        /** Nilai `explicit` yang berarti "tidak eksplisit". */
        private val NILAI_TIDAK = setOf("false", "0", "no", "tidak", "none", "null", "-", "n")

        /** Genre yang seluruh judulnya disembunyikan. */
        val KATEGORI_DEWASA = setOf("hentai")
    }
}
