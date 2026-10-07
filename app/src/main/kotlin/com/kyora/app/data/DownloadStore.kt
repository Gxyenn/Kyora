package com.kyora.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Status satu unduhan episode.
 *
 * Empat keadaan yang benar-benar dibedakan di antarmuka: belum jalan ([MENUNGGU]), sedang jalan
 * ([MENGUNDUH]), berhasil ([SELESAI]), dan gagal ([GAGAL]). Gagal sengaja bukan keadaan akhir:
 * barisnya tetap tampil dengan tombol **Coba lagi**, jadi pengguna tidak perlu mencari ulang
 * episode yang gagal diunduh.
 */
enum class DownloadStatus(val wire: String) {
    MENUNGGU("waiting"),
    MENGUNDUH("downloading"),
    DIJEDA("paused"),
    SELESAI("completed"),
    GAGAL("failed"),
    ;

    companion object {
        fun dari(v: String?): DownloadStatus =
            entries.firstOrNull { it.wire.equals(v?.trim(), ignoreCase = true) } ?: MENUNGGU
    }
}

/**
 * Satu episode yang diunduh (atau sedang diunduh).
 *
 * Berkasnya disimpan di penyimpanan **internal aplikasi** (`filesDir`), bukan folder publik:
 * tidak butuh izin penyimpanan di versi Android mana pun, tidak bisa diintip aplikasi lain, dan
 * ikut terhapus saat aplikasi di-uninstall. Yang perlu diputar ulang pemutar hanyalah jalur
 * berkasnya ([filePath]) — itulah yang membuat episode bisa ditonton tanpa internet.
 *
 * [url] dan [headers] menyimpan sumber teks stream terakhir yang dipakai. Nilainya berguna untuk
 * melanjutkan unduhan yang belum selesai, dan sengaja **tidak** ditampilkan di antarmuka.
 */
data class DownloadTask(
    val episodeSlug: String,
    val animeSlug: String,
    val animeTitle: String,
    val episodeNumber: String,
    val episodeTitle: String,
    val poster: String?,
    val quality: String,
    val url: String = "",
    val headers: Map<String, String> = emptyMap(),
    val filePath: String? = null,
    val bytes: Long = 0L,
    val totalBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.MENUNGGU,
    val error: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {

    /** Bagian yang sudah terunduh (0f..1f). Berkas selesai selalu 1f walau ukurannya tak dilaporkan. */
    val progress: Float
        get() = when {
            totalBytes > 0L -> (bytes.toFloat() / totalBytes).coerceIn(0f, 1f)
            status == DownloadStatus.SELESAI -> 1f
            else -> 0f
        }

    /** Label pendek yang dipakai notifikasi dan daftar: "Episode 5". */
    val label: String
        get() = "Episode ${episodeNumber.ifBlank { "?" }}"

    val file: File?
        get() = filePath?.takeIf { it.isNotBlank() }?.let { File(it) }

    /** Ukuran berkas di disk (lebih dipercaya daripada catatan, mis. setelah unduhan terputus). */
    val ukuran: Long
        get() = file?.takeIf { it.exists() }?.length() ?: totalBytes

    /** Benar bila berkasnya benar-benar ada di perangkat dan siap diputar tanpa internet. */
    fun tersedia(): Boolean =
        status == DownloadStatus.SELESAI && file?.exists() == true && (file?.length() ?: 0L) > 0L

    /** Nomor episode sebagai angka, untuk pengurutan. */
    fun nomorUrut(): Int =
        episodeNumber.filter { it.isDigit() }.toIntOrNull()
            ?: Regex("(\\d+)(?!.*\\d)").find(episodeSlug)?.groupValues?.get(1)?.toIntOrNull()
            ?: Int.MAX_VALUE
}

/**
 * Satu judul anime yang punya unduhan di perangkat, lengkap dengan episode-episodenya.
 * Bentuk inilah yang ditampilkan sebagai kartu di halaman Unduhan.
 */
data class AnimeUnduhan(
    val animeSlug: String,
    val animeTitle: String,
    val poster: String?,
    val episodes: List<DownloadTask>,
) {
    val selesai: Int get() = episodes.count { it.status == DownloadStatus.SELESAI }
    val total: Int get() = episodes.size
    val sedangJalan: Boolean get() = episodes.any { it.status == DownloadStatus.MENGUNDUH || it.status == DownloadStatus.MENUNGGU }
    val adaGagal: Boolean get() = episodes.any { it.status == DownloadStatus.GAGAL }

    /** Rata-rata progres seluruh episode — dipakai cincin progres di kartu. */
    val progres: Float
        get() = if (episodes.isEmpty()) 0f else episodes.sumOf { it.progress.toDouble() }.toFloat() / episodes.size

    val ukuran: Long get() = episodes.sumOf { it.ukuran }

    /** Ukuran ringkas yang dibaca manusia: "1,4 GB" / "320 MB". */
    val ukuranTeks: String
        get() {
            val b = ukuran
            if (b <= 0L) return "—"
            val kb = b / 1024.0
            val mb = kb / 1024.0
            val gb = mb / 1024.0
            return when {
                gb >= 1.0 -> "%.1f GB".format(gb)
                mb >= 1.0 -> "%.0f MB".format(mb)
                else -> "%.0f KB".format(kb)
            }
        }
}

/**
 * Catatan unduhan di perangkat.
 *
 * Disimpan di `SharedPreferences` (JSON) dengan **kunci per akun** — pola yang sama dengan bookmark
 * dan riwayat di [KyoraRepo]. Alasannya sama: di perangkat yang dipakai bergantian, unduhan akun
 * lain tidak boleh muncul di bawah akun yang sedang masuk.
 *
 * [tasks] berupa state Compose supaya seluruh layar (tombol di detail, kartu di Profil, halaman
 * Unduhan) ikut terbarui begitu ada perubahan status — tanpa polling.
 */
class DownloadStore(
    private val context: Context,
    /** Ruang penyimpanan per akun; mengembalikan id pengguna yang sedang masuk. */
    private val scopeId: () -> String,
) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("kyora_downloads", Context.MODE_PRIVATE)

    /** Seluruh catatan unduhan akun aktif, yang paling baru diperbarui di depan. */
    var tasks: List<DownloadTask> by mutableStateOf(emptyList())
        private set

    private fun kunci(): String = "tasks__${scopeId().ifBlank { "guest" }}"

    /** Muat catatan akun yang sedang aktif. Dipanggil saat aplikasi dibuka dan setelah ganti akun. */
    fun muat() {
        bersihkanHilang()
        tasks = runCatching {
            val arr = JSONArray(prefs.getString(kunci(), "[]"))
            (0 until arr.length())
                .mapNotNull { i -> arr.optJSONObject(i)?.let(::parseUnduhan) }
                .filter { it.episodeSlug.isNotBlank() }
                .sortedByDescending { it.updatedAt }
        }.getOrElse { emptyList() }
    }

    private fun simpan() {
        val arr = JSONArray()
        tasks.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(kunci(), arr.toString()).apply()
    }

    fun perEpisode(episodeSlug: String): DownloadTask? =
        tasks.firstOrNull { it.episodeSlug == episodeSlug }

    /** Episode yang siap diputar tanpa internet (status selesai **dan** berkasnya ada). */
    fun berkasLokal(episodeSlug: String): DownloadTask? =
        perEpisode(episodeSlug)?.takeIf { it.tersedia() }

    fun perAnime(animeSlug: String): List<DownloadTask> =
        tasks.filter { it.animeSlug == animeSlug }.sortedBy { it.nomorUrut() }

    /** Semua anime yang punya unduhan, yang terbaru diperbarui lebih dulu. */
    fun grup(): List<AnimeUnduhan> = tasks
        .groupBy { it.animeSlug }
        .mapNotNull { (slug, daftar) ->
            val utama = daftar.maxByOrNull { it.updatedAt } ?: return@mapNotNull null
            AnimeUnduhan(
                animeSlug = slug,
                animeTitle = utama.animeTitle.ifBlank { "Anime" },
                poster = utama.poster,
                episodes = daftar.sortedBy { it.nomorUrut() },
            )
        }
        .sortedByDescending { g -> g.episodes.maxOf { it.updatedAt } }

    /** Ada unduhan yang siap diputar? Dipakai mode offline untuk memutuskan arah halaman. */
    fun adaYangBisaDiputar(): Boolean = tasks.any { it.tersedia() }

    /** Jumlah episode yang benar-benar siap diputar tanpa internet (dipakai penanda di banner offline). */
    fun jumlahSiap(): Int = tasks.count { it.tersedia() }

    /** (selesai, total) seluruh episode yang pernah masuk antrean. */
    fun ringkasan(): Pair<Int, Int> =
        tasks.count { it.status == DownloadStatus.SELESAI } to tasks.size

    fun upsert(task: DownloadTask) {
        val list = tasks.toMutableList()
        val i = list.indexOfFirst { it.episodeSlug == task.episodeSlug }
        if (i >= 0) list[i] = task else list.add(task)
        tasks = list.sortedByDescending { it.updatedAt }
        simpan()
    }

    fun hapus(episodeSlug: String) {
        val t = perEpisode(episodeSlug)
        t?.file?.let { f -> runCatching { f.delete() } }
        // Kalau episode ini satu-satunya di judulnya, folder judulnya ikut dibersihkan.
        t?.let { folderKosong(it.animeSlug) }
        tasks = tasks.filterNot { it.episodeSlug == episodeSlug }
        simpan()
    }

    /** Hapus seluruh unduhan satu judul (berkas + catatan). */
    fun hapusAnime(animeSlug: String) {
        perAnime(animeSlug).forEach { t -> t.file?.let { f -> runCatching { f.delete() } } }
        runCatching { dirAnime(animeSlug).deleteRecursively() }
        tasks = tasks.filterNot { it.animeSlug == animeSlug }
        simpan()
    }

    /**
     * Buang catatan yang berkasnya sudah hilang — mis. penyimpanan dibersihkan sistem.
     *
     * Tanpa ini, kartu unduhan bisa menampilkan episode yang sebenarnya sudah tidak ada di
     * perangkat, dan pemutar akan menampilkan galat yang membingungkan.
     */
    fun bersihkanHilang() {
        val sisa = tasks.filter { it.status != DownloadStatus.SELESAI || it.file?.exists() == true }
        if (sisa.size != tasks.size) {
            tasks = sisa
            simpan()
        }
    }

    /* ------------------------------------------------------------------ lokasi berkas ---- */

    fun dirAnime(animeSlug: String): File =
        File(context.filesDir, "kyora_downloads/${namaAman(animeSlug)}")

    fun berkasEpisode(animeSlug: String, episodeSlug: String): File =
        File(dirAnime(animeSlug), "${namaAman(episodeSlug)}.mp4")

    private fun folderKosong(animeSlug: String) {
        val d = dirAnime(animeSlug)
        if (d.isDirectory && d.listFiles()?.isEmpty() == true) runCatching { d.delete() }
    }

    /** Buang karakter yang tidak aman dipakai sebagai nama berkas. */
    private fun namaAman(s: String): String =
        s.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_').ifBlank { "episode" }
}

/* ------------------------------------------------------------------------- JSON ---- */

internal fun DownloadTask.toJson(): JSONObject = JSONObject()
    .put("episode_slug", episodeSlug)
    .put("anime_slug", animeSlug)
    .put("anime_title", animeTitle)
    .put("episode_number", episodeNumber)
    .put("episode_title", episodeTitle)
    .put("poster", poster ?: "")
    .put("quality", quality)
    .put("url", url)
    .put("headers", JSONObject().apply { headers.forEach { (k, v) -> put(k, v) } })
    .put("file_path", filePath ?: "")
    .put("bytes", bytes)
    .put("total_bytes", totalBytes)
    .put("status", status.wire)
    .put("error", error ?: "")
    .put("created_at", createdAt)
    .put("updated_at", updatedAt)

internal fun parseUnduhan(o: JSONObject): DownloadTask = DownloadTask(
    episodeSlug = o.optString("episode_slug"),
    animeSlug = o.optString("anime_slug"),
    animeTitle = o.optString("anime_title"),
    episodeNumber = o.optString("episode_number"),
    episodeTitle = o.optString("episode_title"),
    poster = o.optString("poster").takeIf { it.isNotBlank() },
    quality = o.optString("quality"),
    url = o.optString("url"),
    headers = parseHeaders(o.optJSONObject("headers")),
    filePath = o.optString("file_path").takeIf { it.isNotBlank() },
    bytes = o.optLong("bytes"),
    totalBytes = o.optLong("total_bytes"),
    status = DownloadStatus.dari(o.optString("status")),
    error = o.optString("error").takeIf { it.isNotBlank() },
    createdAt = o.optLong("created_at").takeIf { it != 0L } ?: System.currentTimeMillis(),
    updatedAt = o.optLong("updated_at").takeIf { it != 0L } ?: System.currentTimeMillis(),
)
