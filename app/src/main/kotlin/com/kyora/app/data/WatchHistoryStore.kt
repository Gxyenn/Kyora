package com.kyora.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * Catatan tontonan lokal.
 *
 * Sebelumnya posisi menonton hanya disimpan di sisi server (lewat `/progress`), jadi begitu tidak
 * ada internet — atau episode yang ditonton berasal dari berkas unduhan — tidak ada apa pun yang
 * bisa diandalkan untuk melanjutkan tontonan. Kelas ini menutup celah itu: catatannya **selalu**
 * ada di perangkat, terpisah per akun, dan tidak pernah menunggu jaringan.
 *
 * Yang disimpan cukup untuk memulihkan keadaan sepenuhnya: judul & poster (supaya kartu riwayat
 * bisa digambar tanpa memanggil API), posisi terakhir, durasi, penanda selesai, dan waktu tontonan
 * terakhir. Struktur [HistoryEntry] yang sudah dipakai server tetap dipertahankan bentuknya —
 * jadi kartu riwayat yang ada tidak perlu diubah.
 */
class WatchHistoryStore(
    private val context: Context,
    private val scopeId: () -> String,
) {

    private val prefs = context.applicationContext
        .getSharedPreferences("kyora_history_local", Context.MODE_PRIVATE)

    /** Seluruh catatan akun aktif, yang paling baru ditonton di depan. */
    var entries: List<HistoryEntry> by mutableStateOf(emptyList())
        private set

    private fun kunci(): String = "history__${scopeId().ifBlank { "guest" }}"

    fun muat() {
        entries = runCatching {
            val arr = JSONArray(prefs.getString(kunci(), "[]"))
            (0 until arr.length())
                .mapNotNull { i -> arr.optJSONObject(i)?.let(::parseEntri) }
                .filter { it.episodeSlug.isNotBlank() }
                .sortedByDescending { it.updatedAt }
        }.getOrElse { emptyList() }
    }

    private fun simpan() {
        val arr = JSONArray()
        entries.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(kunci(), arr.toString()).apply()
    }

    /**
     * Simpan (atau perbarui) posisi tontonan sebuah episode.
     *
     * Ketika video sudah mendekati akhir, entri ditandai **selesai** dan posisinya direset ke nol —
     * supaya membuka episode itu lagi memulai dari awal, bukan melanjutkan dari detik terakhir.
     */
    fun simpan(
        episodeSlug: String,
        animeSlug: String,
        animeTitle: String,
        episodeTitle: String,
        poster: String?,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (episodeSlug.isBlank()) return
        val selesai = durationMs > 0L && positionMs >= (durationMs * 0.95).toLong()
        val lama = entries.firstOrNull { it.episodeSlug == episodeSlug }
        // Jangan turunkan penanda "selesai" hanya karena pemutaran baru dimulai dari nol.
        val tetapSelesai = selesai || (lama?.selesai == true && positionMs < 5_000L && durationMs <= 0L)
        val entri = HistoryEntry(
            episodeSlug = episodeSlug,
            animeSlug = animeSlug.ifBlank { lama?.animeSlug.orEmpty() },
            animeTitle = animeTitle.ifBlank { lama?.animeTitle.orEmpty() },
            episodeTitle = episodeTitle.ifBlank { lama?.episodeTitle.orEmpty() },
            poster = poster ?: lama?.poster,
            positionMs = if (tetapSelesai) 0L else positionMs,
            durationMs = if (durationMs > 0L) durationMs else lama?.durationMs ?: 0L,
            updatedAt = System.currentTimeMillis(),
            selesai = tetapSelesai,
        )
        val list = entries.toMutableList()
        val i = list.indexOfFirst { it.episodeSlug == episodeSlug }
        if (i >= 0) list[i] = entri else list.add(entri)
        entries = list.sortedByDescending { it.updatedAt }
        simpan()
    }

    /** Posisi yang harus dipakai saat membuka episode: nol kalau sudah selesai atau belum pernah ditonton. */
    fun posisi(episodeSlug: String): Long {
        val e = entries.firstOrNull { it.episodeSlug == episodeSlug } ?: return 0L
        return if (e.selesai) 0L else e.positionMs
    }

    fun perEpisode(episodeSlug: String): HistoryEntry? = entries.firstOrNull { it.episodeSlug == episodeSlug }

    fun perAnime(animeSlug: String): Map<String, HistoryEntry> =
        entries.filter { it.animeSlug == animeSlug }.associateBy { it.episodeSlug }

    fun hapus(episodeSlug: String) {
        entries = entries.filterNot { it.episodeSlug == episodeSlug }
        simpan()
    }

    fun bersihkan() {
        entries = emptyList()
        simpan()
    }
}

/* ------------------------------------------------------------------------- JSON ---- */

internal fun HistoryEntry.toJson(): JSONObject = JSONObject()
    .put("episode_slug", episodeSlug)
    .put("anime_slug", animeSlug)
    .put("anime_title", animeTitle)
    .put("episode_title", episodeTitle)
    .put("poster", poster ?: "")
    .put("position_ms", positionMs)
    .put("duration_ms", durationMs)
    .put("updated_at", updatedAt)
    .put("selesai", selesai)

internal fun parseEntri(o: JSONObject): HistoryEntry = HistoryEntry(
    episodeSlug = o.optString("episode_slug"),
    animeSlug = o.optString("anime_slug"),
    animeTitle = o.optString("anime_title"),
    episodeTitle = o.optString("episode_title"),
    poster = o.optString("poster").takeIf { it.isNotBlank() },
    positionMs = o.optLong("position_ms"),
    durationMs = o.optLong("duration_ms"),
    updatedAt = o.optLong("updated_at").takeIf { it != 0L } ?: System.currentTimeMillis(),
    selesai = o.optBoolean("selesai", false),
)

/**
 * Riwayat tontonan lokal untuk seluruh aplikasi.
 *
 * Seperti [KyoraDownloads]: satu instance dipakai seluruh aplikasi, ruang penyimpanannya terpisah
 * per akun, dan catatannya selalu ada tanpa menunggu jaringan. Pemutar memakai [posisi] untuk
 * melanjutkan tontonan dan [simpan] untuk mencatat kemajuannya.
 */
object KyoraWatchHistory {

    lateinit var store: WatchHistoryStore
        private set

    val siap: Boolean get() = ::store.isInitialized

    fun muat(context: android.content.Context) {
        if (!::store.isInitialized) {
            store = WatchHistoryStore(context.applicationContext) {
                com.kyora.app.KyoraApplication.repo.currentUser?.id ?: "guest"
            }
        }
        store.muat()
    }

    /** Muat ulang setelah ganti akun supaya riwayatnya berganti mengikuti akun yang masuk. */
    fun muatUlang() {
        if (::store.isInitialized) store.muat()
    }

    /** Posisi melanjutkan sebuah episode; 0 kalau belum pernah ditonton atau sudah selesai. */
    fun posisi(episodeSlug: String): Long =
        if (::store.isInitialized) store.posisi(episodeSlug) else 0L

    /** Catat kemajuan tontonan. Dipanggil pemutar saat maju, dijeda, dan saat ditutup. */
    fun simpan(
        episodeSlug: String,
        animeSlug: String,
        animeTitle: String,
        episodeTitle: String,
        poster: String?,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (::store.isInitialized) {
            store.simpan(
                episodeSlug = episodeSlug,
                animeSlug = animeSlug,
                animeTitle = animeTitle,
                episodeTitle = episodeTitle,
                poster = poster,
                positionMs = positionMs,
                durationMs = durationMs,
            )
        }
    }
}
