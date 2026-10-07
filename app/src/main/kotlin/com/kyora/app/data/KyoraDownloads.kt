package com.kyora.app.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Satu permintaan unduh dari antarmuka: satu episode beserta seluruh kualitas stream yang
 * tersedia untuknya.
 *
 * Kualitas yang benar-benar dipakai **belum ditentukan di sini** — [KyoraDownloads] yang memilihnya
 * saat episode itu benar-benar diunduh, karena hanya di titik itu permintaan ke endpoint episode
 * bisa dilakukan (dan URL stream memang harus diambil segar, tokennya bisa kedaluwarsa).
 */
data class UnduhanPermintaan(
    val animeSlug: String,
    val animeTitle: String,
    val poster: String?,
    val episode: Episode,
    /** Stream yang sudah diketahui dari halaman detail (dipakai kalau permintaan ulang gagal). */
    val streams: List<Stream> = emptyList(),
    /** Header episode ini, mis. dari halaman detail; dipakai sebagai cadangan. */
    val headers: Map<String, String> = emptyMap(),
    /** Kualitas yang diminta pengguna: `1080p`, `720p`, atau `480p`. */
    val preferensi: String = "1080p",
)

/**
 * Manajer unduhan Kyora.
 *
 * **Sumber berkasnya adalah URL stream yang sama dengan yang diputar** — bukan tautan pihak ketiga
 * dari API. Jadi yang tersimpan di perangkat persis berkas yang ditonton, dan header yang diminta
 * server video (`Referer`/`User-Agent` dari `stream_headers`) diteruskan apa adanya, sama seperti
 * yang dilakukan ExoPlayer.
 *
 * Yang ditangani manajer ini:
 *  - **pemilihan resolusi pintar** — kalau kualitas yang diminta tidak ada, dipakai yang terdekat
 *    (1080p → 720p → 480p), dan kalau label kualitasnya tidak standar (mis. `HD`/`SD`) tetap
 *    diurutkan berdasarkan angka yang muncul di label;
 *  - **antrean paralel terbatas** supaya beberapa episode bisa jalan sekaligus tanpa membebani
 *    jaringan;
 *  - **lanjut-unduh (resume)** lewat header `Range`, jadi unduhan yang terputus tidak mengulang
 *    dari nol;
 *  - **tidak mengunduh ulang** episode yang berkasnya sudah lengkap, kecuali diminta eksplisit;
 *  - **status yang jujur** — kalau gagal, alasannya disimpan supaya bisa ditampilkan dan dicoba lagi.
 *
 * Berkas disimpan di penyimpanan internal aplikasi (`filesDir/kyora_downloads/<anime>/<episode>.mp4`)
 * sehingga tidak butuh izin penyimpanan di versi Android mana pun.
 */
object KyoraDownloads {

    lateinit var store: DownloadStore
        private set

    /** Benar bila catatan unduhan sudah dimuat (dipakai layanan latar sebelum membaca status). */
    val siap: Boolean get() = ::store.isInitialized

    /** Konteks aplikasi — dipakai untuk menyalakan layanan unduhan tanpa menahan Activity. */
    private var appContext: Context? = null

    /** Sinyal agar unduhan yang sedang berjalan berhenti pada potongan data berikutnya. */
    @Volatile
    private var dibatalkan = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Episode yang sedang benar-benar berjalan (dipakai membatasi jumlah unduhan bersamaan). */
    private val aktif: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /**
     * Episode yang **dijeda** pengguna.
     *
     * Berbeda dari [dibatalkan] yang menghentikan semuanya: penanda ini per episode, dan berkas
     * `.part`-nya sengaja dibiarkan supaya [lanjutkan] bisa meneruskan dari posisi terakhir —
     * bukan mengulang dari nol.
     */
    private val dijeda: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Batas unduhan bersamaan. Tiga sudah cukup kencang tanpa membuat jaringan tersendat. */
    @Volatile
    var maxParalel: Int = 3

    @Volatile
    private var berjalan = false

    private val kunci = Any()

    /**
     * Dipanggil setiap status unduhan berubah.
     *
     * Layanan latar memakai ini untuk memperbarui notifikasi — jadi notifikasi selalu mengikuti
     * keadaan sebenarnya, tanpa polling.
     */
    @Volatile
    var onPerubahan: (() -> Unit)? = null

    /** Klien HTTP bersama: satu connection pool untuk seluruh unduhan. */
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            // Berkas video bisa besar dan jaringan bisa lambat; jeda baca dibuat longgar supaya
            // unduhan tidak putus hanya karena server sesaat belum mengirim data.
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /** Siapkan catatan unduhan milik akun yang sedang masuk. */
    fun muat(context: Context) {
        appContext = context.applicationContext
        if (!::store.isInitialized) {
            val appContext = context.applicationContext
            store = DownloadStore(appContext) { com.kyora.app.KyoraApplication.repo.currentUser?.id ?: "guest" }
        }
        store.muat()
    }

    /** Muat ulang catatan — dipanggil setelah ganti akun supaya ruang unduhannya ikut berganti. */
    fun muatUlang() {
        if (::store.isInitialized) store.muat()
    }

    /* ------------------------------------------------------------------ resolusi ---- */

    /**
     * Mengubah label kualitas menjadi angka yang bisa dibandingkan.
     *
     * Label dari API tidak selalu rapi: `1080p`, `720p`, `480p`, `360p` — tapi kadang `HD`, `SD`,
     * `FHD`, `4K`. Angka apa pun yang muncul di label dipakai lebih dulu; kalau tidak ada angka,
     * labelnya dipetakan ke perkiraan yang wajar. Hasilnya kualitas tetap bisa diurutkan dan
     * dibandingkan, jadi pemilihan "terdekat" tidak pernah gagal hanya karena format labelnya beda.
     */
    fun peringkat(kualitas: String?): Int {
        val s = kualitas?.trim()?.uppercase() ?: return 0
        Regex("(\\d{3,4})").find(s)?.groupValues?.get(1)?.toIntOrNull()?.let { return it }
        return when {
            s.contains("4K") || s.contains("2160") -> 2160
            s.contains("FHD") -> 1080
            s.contains("HD") && !s.contains("SD") -> 720
            s.contains("SD") -> 480
            else -> 0
        }
    }

    /** Label kualitas yang baku, dipakai di antarmuka supaya tampilannya seragam. */
    fun labelKualitas(kualitas: String?): String {
        val s = kualitas?.trim().orEmpty()
        val angka = Regex("(\\d{3,4})").find(s)?.groupValues?.get(1)
        if (angka != null) return "${angka}p"
        return when {
            s.contains("4k", true) -> "2160p"
            s.contains("fhd", true) -> "1080p"
            s.contains("hd", true) -> "720p"
            s.contains("sd", true) -> "480p"
            s.isBlank() -> "Video"
            else -> s
        }
    }

    /** Tiga pilihan yang ditawarkan ke pengguna, dari yang tertinggi. */
    val PILIHAN_KUALITAS = listOf("1080p", "720p", "480p")

    /**
     * Kualitas yang akan benar-benar dipakai untuk sebuah preferensi.
     *
     * Aturannya: kualitas yang diminta lebih dulu; kalau tidak ada, yang **terdekat di bawahnya**;
     * kalau tetap tidak ada, yang terdekat di atasnya; dan kalau labelnya sama sekali tidak
     * dikenali, tetap ada satu yang dipakai. Jadi unduhan **tidak pernah gagal** hanya karena
     * kualitas pilihannya kebetulan tidak tersedia.
     */
    fun pilihKualitas(tersedia: List<String>, preferensi: String): String? {
        if (tersedia.isEmpty()) return null
        val target = peringkat(preferensi)
        val diurut = tersedia.sortedByDescending { peringkat(it) }
        return diurut.firstOrNull { peringkat(it) == target }
            ?: diurut.firstOrNull { peringkat(it) in 1..target }
            ?: diurut.firstOrNull { peringkat(it) >= target }
            ?: diurut.first()
    }

    /** Stream yang dipilih dari daftar kualitas yang tersedia (dengan seluruh aturan di atas). */
    fun pilihStream(streams: List<Stream>, preferensi: String): Stream? {
        val kandidat = streams.filter { it.url.isNotBlank() }
        if (kandidat.isEmpty()) return null
        val nama = pilihKualitas(kandidat.map { it.quality }, preferensi) ?: return kandidat.first()
        return kandidat.firstOrNull { it.quality == nama } ?: kandidat.first()
    }

    /** Penjelasan singkat "diminta 1080p → dipakai 720p" untuk transparansi di antarmuka. */
    fun catatanKualitas(diminta: String, dipakai: String): String? {
        val a = peringkat(diminta)
        val b = peringkat(dipakai)
        if (a == b || b <= 0) return null
        return "diminta $diminta, dipakai $dipakai"
    }

    /**
     * Simpan daftar stream yang sudah diketahui untuk sebuah episode.
     *
     * Dipanggil dari halaman detail. Dengan begitu, saat pengguna menekan "Unduh" dari sana,
     * unduhan tidak perlu menunggu permintaan API lagi — dan kalau permintaan itu gagal, stream
     * yang sudah terlihat tetap bisa dipakai. Hanya di memori, tidak pernah ditulis ke disk, karena
     * URL stream memuat token yang bisa kedaluwarsa.
     */
    fun simpanStream(episodeSlug: String, streams: List<Stream>) {
        CacheStream.simpan(episodeSlug, streams)
    }

    /* -------------------------------------------------------------------- antrean ---- */

    /**
     * Masukkan episode-episode terpilih ke antrean unduhan.
     *
     * Episode yang **sudah selesai** dan berkasnya masih ada dilewati — sesuai aturan "jangan
     * mengunduh ulang kecuali diminta". Untuk mengunduh ulang, hapus dulu unduhannya (tombol hapus
     * di halaman Unduhan) lalu pilih lagi.
     *
     * @return jumlah episode yang benar-benar masuk antrean.
     */
    fun antrekan(permintaan: List<UnduhanPermintaan>): Int {
        if (!::store.isInitialized) return 0
        dibatalkan = false
        var masuk = 0
        permintaan.forEach { p ->
            val slug = p.episode.slug
            if (slug.isBlank()) return@forEach
            val ada = store.perEpisode(slug)
            if (ada?.tersedia() == true) return@forEach
            val nominal = p.episode.number?.ifBlank { null }
                ?: slug.filter { it.isDigit() }.ifBlank { "?" }
            store.upsert(
                DownloadTask(
                    episodeSlug = slug,
                    animeSlug = p.animeSlug,
                    animeTitle = p.animeTitle,
                    episodeNumber = nominal,
                    episodeTitle = p.episode.title,
                    poster = p.poster,
                    quality = p.preferensi,
                    url = "",
                    headers = p.headers,
                    // Simpan kualitas yang diminta dulu; diganti saat episode benar-benar diunduh.
                    status = DownloadStatus.MENUNGGU,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                )
            )
            masuk++
        }
        if (masuk > 0) {
            onPerubahan?.invoke()
            pastikanBerjalan()
            // Unduhan diikat ke layanan latar depan supaya tetap jalan meski aplikasi ditutup.
            appContext?.let { ctx -> runCatching { DownloadService.mulai(ctx) } }
        }
        return masuk
    }

    /** Episode yang sedang menunggu di antrean (belum mulai jalan). */
    fun dalamAntrean(): List<DownloadTask> =
        if (::store.isInitialized) store.tasks.filter { it.status == DownloadStatus.MENUNGGU } else emptyList()

    /** Benar bila ada pekerjaan yang sedang jalan atau menunggu. */
    fun sedangSibuk(): Boolean = aktif.isNotEmpty() || dalamAntrean().isNotEmpty()

    /**
     * Ulangi satu unduhan yang gagal (atau yang berkasnya sudah hilang).
     *
     * Berkas sisa (`.part`) sengaja dibiarkan supaya unduhan bisa **dilanjutkan** dari bagian yang
     * sudah ada, bukan mengulang dari awal.
     */
    fun cobaLagi(episodeSlug: String) {
        if (!::store.isInitialized) return
        val t = store.perEpisode(episodeSlug) ?: return
        store.upsert(
            t.copy(status = DownloadStatus.MENUNGGU, error = null, updatedAt = System.currentTimeMillis())
        )
        onPerubahan?.invoke()
        pastikanBerjalan()
    }

    /** Ulangi semua unduhan yang gagal. */
    fun cobaLagiSemua() {
        if (!::store.isInitialized) return
        val gagal = store.tasks.filter { it.status == DownloadStatus.GAGAL }
        if (gagal.isEmpty()) return
        gagal.forEach { t ->
            store.upsert(
                t.copy(status = DownloadStatus.MENUNGGU, error = null, updatedAt = System.currentTimeMillis())
            )
        }
        onPerubahan?.invoke()
        pastikanBerjalan()
    }

    /**
     * Jeda satu unduhan.
     *
     * Kalau episode itu sedang berjalan, unduhannya berhenti pada potongan data berikutnya dan
     * berkas `.part`-nya **tetap ada** — jadi [lanjutkan] meneruskan dari posisi terakhir, bukan
     * mengulang dari awal. Kalau masih menunggu, statusnya langsung menjadi [DownloadStatus.DIJEDA].
     */
    fun jeda(episodeSlug: String) {
        if (!::store.isInitialized) return
        val t = store.perEpisode(episodeSlug) ?: return
        if (t.status == DownloadStatus.SELESAI) return
        dijeda.add(episodeSlug)
        if (t.status == DownloadStatus.MENUNGGU) {
            store.upsert(
                t.copy(status = DownloadStatus.DIJEDA, updatedAt = System.currentTimeMillis())
            )
        }
        onPerubahan?.invoke()
    }

    /** Lanjutkan unduhan yang dijeda, meneruskan dari posisi terakhir. */
    fun lanjutkan(episodeSlug: String) {
        if (!::store.isInitialized) return
        val t = store.perEpisode(episodeSlug) ?: return
        if (t.status == DownloadStatus.SELESAI) return
        dijeda.remove(episodeSlug)
        store.upsert(
            t.copy(
                status = DownloadStatus.MENUNGGU,
                error = null,
                updatedAt = System.currentTimeMillis(),
            )
        )
        onPerubahan?.invoke()
        pastikanBerjalan()
        appContext?.let { ctx -> runCatching { DownloadService.mulai(ctx) } }
    }

    /** Benar bila episode ini sedang dijeda. */
    fun sedangDijeda(episodeSlug: String): Boolean = episodeSlug in dijeda

    /**
     * Episode yang sudah terunduh untuk sebuah anime, urut menaik.
     *
     * Dipakai pemutar saat katalog tidak bisa dihubungi: daftar episode dan tombol episode
     * berikutnya/sebelumnya tetap berfungsi dari berkas yang ada di perangkat.
     */
    fun episodeTerunduh(animeSlug: String): List<Episode> =
        if (!::store.isInitialized) emptyList()
        else store.tasks
            .filter { it.animeSlug == animeSlug && it.tersedia() }
            .sortedBy { it.nomorUrut() }
            .map {
                Episode(
                    title = it.episodeTitle.ifBlank { it.label },
                    number = it.episodeNumber,
                    slug = it.episodeSlug,
                )
            }

    /** Batalkan unduhan yang sedang jalan atau masih menunggu, lalu tandai gagal. */
    fun batalkan(episodeSlug: String) {
        if (!::store.isInitialized) return
        val t = store.perEpisode(episodeSlug) ?: return
        if (t.status == DownloadStatus.SELESAI) return
        store.upsert(
            t.copy(
                status = DownloadStatus.GAGAL,
                error = "Dibatalkan",
                updatedAt = System.currentTimeMillis(),
            )
        )
        onPerubahan?.invoke()
    }

    /**
     * Hentikan seluruh unduhan.
     *
     * Yang masih menunggu langsung dibatalkan, dan yang sedang berjalan berhenti setelah potongan
     * data saat ini — berkas `.part`-nya tetap ada sehingga bisa dilanjutkan lagi nanti.
     */
    fun batalkanSemua() {
        dibatalkan = true
        kosongkanAntrean()
    }

    /** Luarkan seluruh antrean yang belum jalan (mis. saat mode hemat data diaktifkan). */
    fun kosongkanAntrean() {
        if (!::store.isInitialized) return
        store.tasks.filter { it.status == DownloadStatus.MENUNGGU }.forEach { t ->
            store.upsert(
                t.copy(
                    status = DownloadStatus.GAGAL,
                    error = "Dibatalkan",
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
        onPerubahan?.invoke()
    }

    /* --------------------------------------------------------------------- mesin ---- */

    private fun pastikanBerjalan() {
        synchronized(kunci) {
            if (berjalan) return
            berjalan = true
        }
        scope.launch {
            try {
                while (true) {
                    val menunggu = store.tasks
                        .filter { it.status == DownloadStatus.MENUNGGU && it.episodeSlug !in aktif }
                    if (menunggu.isEmpty() && aktif.isEmpty()) break

                    val sisaSlot = maxParalel - aktif.size
                    if (sisaSlot > 0 && menunggu.isNotEmpty()) {
                        menunggu.take(sisaSlot).forEach { tugas ->
                            if (aktif.add(tugas.episodeSlug)) {
                                scope.launch {
                                    try {
                                        jalankan(tugas)
                                    } finally {
                                        aktif.remove(tugas.episodeSlug)
                                    }
                                }
                            }
                        }
                    }
                    delay(500)
                }
            } finally {
                synchronized(kunci) { berjalan = false }
                onPerubahan?.invoke()
            }
        }
    }

    /**
     * Menjalankan satu unduhan sampai selesai, lalu menuliskan hasilnya.
     *
     * Setiap perubahan status memanggil [onPerubahan] supaya notifikasi dan antarmuka selalu sama
     * dengan keadaan sebenarnya.
     */
    private suspend fun jalankan(tugas: DownloadTask) {
        val mulai = tugas.copy(
            status = DownloadStatus.MENGUNDUH,
            error = null,
            updatedAt = System.currentTimeMillis(),
        )
        store.upsert(mulai)
        onPerubahan?.invoke()

        val hasil = runCatching { unduhSatu(mulai) }

        hasil
            .onSuccess { (file, dipakai, total) ->
                store.upsert(
                    mulai.copy(
                        status = DownloadStatus.SELESAI,
                        filePath = file.absolutePath,
                        quality = dipakai,
                        bytes = file.length(),
                        totalBytes = if (total > 0L) total else file.length(),
                        error = null,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }
            .onFailure { err ->
                // Dijeda bukan gagal: berkas `.part`-nya tetap ada dan bisa dilanjutkan.
                if (err is DijedaException) {
                    store.upsert(
                        mulai.copy(
                            status = DownloadStatus.DIJEDA,
                            error = null,
                            updatedAt = System.currentTimeMillis(),
                        )
                    )
                } else {
                    store.upsert(
                        mulai.copy(
                            status = DownloadStatus.GAGAL,
                            error = pesanRamah(err),
                            updatedAt = System.currentTimeMillis(),
                        )
                    )
                }
            }
        onPerubahan?.invoke()
    }

    /**
     * Menyiapkan URL stream yang benar-benar akan diunduh.
     *
     * URL diambil **segar** dari endpoint episode (token di dalamnya bisa kedaluwarsa), lalu
     * kualitas dipilih dengan aturan fallback. Kalau permintaan segar gagal, stream yang sudah
     * diketahui dari halaman detail dipakai sebagai cadangan supaya unduhan tidak langsung batal.
     */
    private suspend fun siapkanSumber(tugas: DownloadTask): Triple<String, Map<String, String>, String> {
        val segar = runCatching { com.kyora.app.KyoraApplication.repo.api.episode(tugas.episodeSlug) }
            .getOrNull()
        val headerEpisode = segar?.streamHeaders.orEmpty()
        val kandidat = segar?.streams?.takeIf { it.isNotEmpty() } ?: fallbackStreams(tugas)

        val terpilih = pilihStream(kandidat, tugas.quality)
            ?: throw ApiException("Episode ini tidak menyediakan berkas yang bisa diunduh")

        // Header dari stream yang dipilih menang; kalau kosong, pakai header episode / yang tersimpan.
        val header = terpilih.headers.ifEmpty { headerEpisode }.ifEmpty { tugas.headers }
        return Triple(terpilih.url, header, labelKualitas(terpilih.quality))
    }

    /**
     * Cadangan ketika endpoint episode tidak bisa dihubungi: stream dari halaman detail, atau URL
     * yang sudah tersimpan di catatan unduhan.
     *
     * Catatan: URL dari halaman detail tidak disimpan ke disk (hanya dipakai di memori) karena
     * tokennya bisa kedaluwarsa; yang tersimpan hanyalah URL yang benar-benar dipakai mengunduh.
     */
    private fun fallbackStreams(tugas: DownloadTask): List<Stream> {
        val dariCache = CacheStream.ambil(tugas.episodeSlug)
        if (dariCache.isNotEmpty()) return dariCache
        // Cadangan terakhir: URL yang benar-benar dipakai unduhan sebelumnya. Inilah yang membuat
        // unduhan yang terputus bisa **dilanjutkan** walau katalog sedang tidak bisa dihubungi.
        if (tugas.url.isNotBlank()) return listOf(Stream(url = tugas.url, quality = tugas.quality))
        return emptyList()
    }

    /** Hasil satu unduhan: berkas, kualitas yang benar-benar dipakai, dan ukuran totalnya. */
    private data class HasilUnduh(val file: File, val kualitas: String, val total: Long)

    private suspend fun unduhSatu(tugas: DownloadTask): HasilUnduh = withContext(Dispatchers.IO) {
        val (url, headers, kualitas) = siapkanSumber(tugas)
        val target = store.berkasEpisode(tugas.animeSlug, tugas.episodeSlug)
        target.parentFile?.mkdirs()
        val sementara = File(target.parentFile, target.name + ".part")

        // Simpan sumber terpilih supaya bisa dipakai ulang kalau unduhan putus di tengah jalan.
        store.upsert(
            tugas.copy(
                url = url,
                headers = headers,
                quality = kualitas,
                updatedAt = System.currentTimeMillis(),
            )
        )

        val header = LinkedHashMap<String, String>()
        header["Accept"] = "*/*"
        headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) header[k] = v }
        if (header.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            header["User-Agent"] = ApiConfig.STREAM_FALLBACK_USER_AGENT
        }

        var mulai = if (sementara.exists()) sementara.length() else 0L
        var total = 0L
        var terakhirLapor = 0L
        // Tipe konten balasan server — dipakai memastikan yang tersimpan benar-benar video,
        // bukan halaman HTML/JSON galat yang dikirim dengan status 200.
        var contentType: String? = null

        fun minta(resume: Boolean): Response {
            val h = LinkedHashMap(header)
            if (resume && mulai > 0L) h["Range"] = "bytes=$mulai-"
            val pembangun = Request.Builder().url(url)
            h.forEach { (k, v) -> pembangun.header(k, v) }
            return client.newCall(pembangun.get().build()).execute()
        }

        var respons = minta(resume = mulai > 0L)
        // Server menolak rentang yang diminta (berkasnya berubah) → mulai dari awal.
        if (respons.code == 416 && mulai > 0L) {
            runCatching { respons.close() }
            runCatching { sementara.delete() }
            mulai = 0L
            respons = minta(resume = false)
        }

        respons.use { res ->
            if (!res.isSuccessful && res.code != 206) {
                throw ApiException("Server video menolak unduhan (HTTP ${res.code})")
            }
            contentType = res.header("Content-Type")
            val badan = res.body ?: throw ApiException("Badan unduhan kosong")
            val panjang = badan.contentLength()
            val totalSemua = res.header("Content-Range")
                ?.substringAfterLast('/')
                ?.trim()
                ?.toLongOrNull()
            total = when {
                totalSemua != null && totalSemua > 0L -> totalSemua
                res.code == 206 && panjang > 0L -> mulai + panjang
                panjang > 0L -> panjang
                else -> 0L
            }
            val menyambung = res.code == 206 && mulai > 0L
            val keluar = FileOutputStream(sementara, menyambung)
            keluar.use { out ->
                badan.byteStream().use { masuk ->
                    val buffer = ByteArray(128 * 1024)
                    var sudah = if (menyambung) mulai else 0L
                    while (true) {
                        if (dibatalkan) throw ApiException("Dibatalkan")
                        // Jeda per episode: berhenti di potongan berikutnya, berkas `.part` tetap ada.
                        if (tugas.episodeSlug in dijeda) throw DijedaException()
                        val n = masuk.read(buffer)
                        if (n <= 0) break
                        out.write(buffer, 0, n)
                        sudah += n
                        // Catatan ditulis paling banyak dua kali per detik — cukup untuk progress
                        // yang halus, tanpa membanjiri penyimpanan.
                        val sekarang = System.currentTimeMillis()
                        if (sekarang - terakhirLapor > 500L) {
                            terakhirLapor = sekarang
                            store.upsert(
                                tugas.copy(
                                    status = DownloadStatus.MENGUNDUH,
                                    quality = kualitas,
                                    bytes = sudah,
                                    totalBytes = total,
                                    updatedAt = sekarang,
                                )
                            )
                            onPerubahan?.invoke()
                        }
                    }
                }
                out.flush()
            }
        }

        if (total > 0L && sementara.length() < total) {
            throw ApiException("Unduhan terputus di tengah jalan")
        }
        // Gerbang terakhir sebelum berkas dianggap selesai: pastikan isinya benar-benar video.
        // Tanpa ini, halaman galat dari server (HTML/JSON) bisa tersimpan sebagai `.mp4` dan
        // pemutar hanya menampilkan "Video tidak bisa diputar" tanpa sebab yang jelas.
        validasiBerkas(sementara, contentType)

        if (target.exists()) runCatching { target.delete() }
        if (!sementara.renameTo(target)) {
            sementara.copyTo(target, overwrite = true)
            runCatching { sementara.delete() }
        }
        HasilUnduh(target, kualitas, total)
    }

    /**
     * Memastikan berkas hasil unduhan benar-benar berkas video.
     *
     * Dua lapis pemeriksaan, keduanya murah:
     *  1. **Tipe konten** balasan — `text/html`, `application/json`, dan `text/plain` jelas bukan
     *     video; server yang membalas halaman galat dengan status 200 paling sering tertangkap di
     *     sini.
     *  2. **Magic bytes** beberapa byte pertama — MP4 (`ftyp`), WebM/Matroska (`1A 45 DF A3`), dan
     *     MPEG-TS (`0x47`) dikenali; selain itu ditolak.
     *
     * Kalau gagal, unduhan ditandai gagal dengan alasan yang bisa dibaca pengguna — bukan
     * menyimpan berkas rusak yang baru ketahuan saat diputar.
     */
    private fun validasiBerkas(f: File, contentType: String?) {
        if (f.length() <= 0L) throw ApiException("Berkas yang diunduh kosong")
        val ct = contentType?.lowercase().orEmpty()
        if (ct.contains("text/html") || ct.contains("application/json") || ct.contains("text/plain")) {
            throw ApiException("Server mengirim halaman web, bukan berkas video")
        }
        val head = ByteArray(16)
        val n = runCatching { java.io.FileInputStream(f).use { it.read(head) } }.getOrDefault(0)
        if (n < 12) throw ApiException("Berkas video tidak lengkap")
        val hex = head.joinToString("") { "%02x".format(it) }
        val mp4 = hex.substring(8, 16) == "66747970" // 'ftyp' pada offset 4
        val webm = hex.startsWith("1a45dfa3")
        val ts = (head[0].toInt() and 0xFF) == 0x47
        if (!mp4 && !webm && !ts) {
            throw ApiException("Berkas yang diunduh bukan video yang bisa diputar")
        }
    }

    /** Ubah galat teknis menjadi kalimat yang bisa dipahami pengguna. */
    private fun pesanRamah(err: Throwable): String {
        val pesan = err.message.orEmpty()
        return when {
            pesan.isBlank() -> "Unduhan gagal"
            pesan.contains("HTTP 403") || pesan.contains("HTTP 401") ->
                "Server video menolak permintaan (HTTP 403)"
            pesan.contains("HTTP 404") -> "Berkas tidak ditemukan di server (HTTP 404)"
            pesan.contains("HTTP 5") -> "Server video sedang bermasalah (${pesan})"
            pesan.contains("Unable to resolve host", true) ||
                pesan.contains("Failed to connect", true) ||
                pesan.contains("timeout", true) -> "Koneksi terputus saat mengunduh"
            pesan.contains("terputus", true) -> pesan
            pesan.contains("kosong", true) -> pesan
            else -> pesan
        }
    }
}

/**
 * Simpanan sementara stream per episode (hanya di memori).
 *
 * Dipakai sebagai cadangan saat endpoint episode tidak bisa dihubungi: stream yang sudah terlihat
 * di halaman detail tetap bisa dipakai untuk mengunduh. **Tidak ditulis ke disk** karena URL stream
 * memuat token yang bisa kedaluwarsa — menyimpannya justru membuat unduhan memutar URL mati.
 */
/** Ditandai saat sebuah unduhan dijeda pengguna — bukan kegagalan, jadi tidak dihitung gagal. */
private class DijedaException : Exception("Dijeda")

private object CacheStream {
    private val peta = ConcurrentHashMap<String, List<Stream>>()

    fun simpan(episodeSlug: String, streams: List<Stream>) {
        if (episodeSlug.isNotBlank() && streams.isNotEmpty()) peta[episodeSlug] = streams
    }

    fun ambil(episodeSlug: String): List<Stream> = peta[episodeSlug].orEmpty()
}
