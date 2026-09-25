package com.kyora.app.data

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Klien VelyDocs API (velydocs.ai.studio) — author: Gxyenn.
 *
 * Semua request memakai satu OkHttpClient bersama supaya connection pool & HTTP/2 reuse
 * dipakai ulang. Response JSON di-cache dua lapis: memori (LruCache) dan disk
 * (cacheDir/kyora_api) sehingga membuka ulang halaman terasa instan dan tetap jalan saat offline.
 */
class VelyApi(private val context: Context) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .build()

    private val mem = LruCache<String, String>(120)
    private val diskDir: File = File(context.cacheDir, "kyora_api").apply { mkdirs() }

    /* ------------------------------------------------------------------ low level ---- */

    /**
     * Alamat katalog = backend Kyora sendiri, bukan penyedia katalognya langsung.
     *
     * Backend yang meneruskan permintaan ke penyedia, sekaligus menambahkan nama sumber dan
     * kunci API. Dengan begitu **tidak ada** satu pun alamat penyedia, nama sumber, atau kunci
     * yang ikut tertanam di APK — semuanya hidup di server (lihat `backend/server.mjs`).
     */
    private fun catalogBase(): String {
        val base = AccountConfig.CLOUD_BASE_URL.trimEnd('/')
        if (base.isBlank()) {
            throw ApiException("Katalog belum aktif. Coba lagi nanti.")
        }
        return "$base/anime"
    }

    private fun buildUrl(path: String, params: Map<String, String?>): String {
        val sb = StringBuilder(catalogBase()).append(path)
        val q = mutableListOf<String>()
        params.forEach { (k, v) -> if (!v.isNullOrBlank()) q += "$k=${urlEncode(v)}" }
        if (q.isEmpty()) return sb.toString()
        return sb.append('?').append(q.joinToString("&")).toString()
    }

    private suspend fun raw(url: String, forceRefresh: Boolean = false): JSONObject =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                mem.get(url)?.let { return@withContext JSONObject(it) }
                readDisk(url)?.let {
                    mem.put(url, it)
                    return@withContext JSONObject(it)
                }
            }
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", ApiConfig.API_USER_AGENT)
                .build()

            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful || body.isBlank()) {
                    // Sebagian endpoint membalas 4xx dengan JSON {"error": ...} yang tetap informatif.
                    val msg = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw ApiException(
                        msg?.takeIf { it.isNotBlank() } ?: "HTTP ${res.code} — gagal memuat data"
                    )
                }
                val obj = JSONObject(body)
                if (!obj.optBoolean("success", true)) {
                    throw ApiException(obj.optString("error").ifBlank { "Permintaan gagal" })
                }
                writeDisk(url, body)
                mem.put(url, body)
                obj
            }
        }

    private fun cacheFile(url: String) = File(diskDir, url.hashCode().toString() + ".json")

    private fun readDisk(url: String): String? = runCatching {
        val f = cacheFile(url)
        if (f.exists() && f.length() > 0) f.readText() else null
    }.getOrNull()

    private fun writeDisk(url: String, body: String) {
        runCatching { cacheFile(url).writeText(body) }
    }

    /** Endpoint list apa pun yang mengembalikan { data: [...] } + pagination. */
    private suspend fun paged(path: String, page: Int, extra: Map<String, String?> = emptyMap()): Page<Anime> =
        withContext(Dispatchers.IO) {
            val obj = raw(buildUrl(path, extra + mapOf("page" to page.toString())))
            val items = parseAnimeList(obj.optJSONArray("data"))
            val pag = obj.optJSONObject("pagination")
            val next = pag?.let { if (it.isNull("next_page")) null else it.optInt("next_page") }
            Page(
                items = items,
                page = obj.optInt("page", page),
                totalPages = pag?.optInt("total_pages", 0) ?: 0,
                hasNext = next != null && items.isNotEmpty(),
            )
        }

    /* ------------------------------------------------------------------ endpoints ---- */

    /** `recent-updates` | `ongoing` | `completed` | `popular` | `recommended` | `hype` | `anime-list` */
    suspend fun list(action: String, page: Int = 1, refresh: Boolean = false): Page<Anime> =
        if (refresh) {
            raw(buildUrl("/$action", mapOf("page" to page.toString())), forceRefresh = true)
            paged("/$action", page)
        } else paged("/$action", page)

    suspend fun search(q: String, page: Int = 1): Page<Anime> =
        paged("/search", page, mapOf("q" to q))

    suspend fun byGenre(slug: String, page: Int = 1): Page<Anime> =
        paged("/genre/$slug", page)

    suspend fun byType(slug: String, page: Int = 1): Page<Anime> =
        paged("/type/$slug", page)

    suspend fun byLetter(letter: String, page: Int = 1): Page<Anime> =
        paged("/az/$letter", page)

    suspend fun genres(): List<Genre> = withContext(Dispatchers.IO) {
        parseGenres(raw(buildUrl("/genres", emptyMap())).optJSONArray("data"))
    }

    suspend fun detail(slug: String): AnimeDetail = withContext(Dispatchers.IO) {
        parseDetail(raw(buildUrl("/detail/$slug", emptyMap())).getJSONObject("data"))
    }

    /**
     * URL stream di dalam respons ini membawa token (`lud`, `pid`, `sid`, …). Token bisa
     * kedaluwarsa, jadi responsnya **tidak pernah di-cache** — selalu diambil segar dari API.
     * Kalau di-cache, episode bisa terus memutar URL mati sampai cache dibersihkan.
     */
    suspend fun episode(slug: String): EpisodeDetail = withContext(Dispatchers.IO) {
        parseEpisodeDetail(
            raw(buildUrl("/episode/$slug", emptyMap()), forceRefresh = true)
                .getJSONObject("data")
        )
    }

    suspend fun schedule(): List<ScheduleDay> = withContext(Dispatchers.IO) {
        parseSchedule(raw(buildUrl("/schedule", emptyMap())).optJSONArray("data"))
    }

    /**
     * Endpoint `random` tidak menyediakan data untuk sumber yang dipakai (API membalas
     * "No anime found to pick from"), jadi pengacakan diambil dari katalog popular.
     */
    suspend fun randomAnime(): Anime {
        val pool = list("popular").items
        return pool.randomOrNull() ?: throw ApiException("Katalog kosong")
    }

    fun clearCache() {
        mem.evictAll()
        runCatching { diskDir.listFiles()?.forEach { it.delete() } }
    }

    private fun urlEncode(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
}

class ApiException(message: String) : Exception(message)

/**
 * Konfigurasi klien katalog.
 *
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  KENAPA OBJEK INI SEKARANG HAMPIR KOSONG
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  Sebelumnya di sini ada alamat API penyedia katalog, nama sumber, kunci API, dan header
 *  Referer/User-Agent server video. Semuanya adalah detail internal, dan semuanya ikut
 *  tertanam di dalam APK — siapa pun yang membongkar APK bisa membacanya.
 *
 *  Sekarang semuanya pindah ke sisi server:
 *    • alamat & nama sumber katalog, plus kunci API → `backend/server.mjs` (variabel
 *      KYORA_CATALOG_*). Aplikasi hanya mengenal alamat backend sendiri.
 *    • header Referer/User-Agent untuk berkas video → dikirim **oleh API** pada setiap episode
 *      (`stream_headers`), lalu diteruskan ke pemutar. Jadi nilainya tidak lagi ditulis di kode.
 *
 *  Yang tersisa di sini hanya identitas aplikasi.
 */
object ApiConfig {
    /**
     * User-Agent aplikasi sendiri saat memanggil backend. Netral dan tidak menyebut layanan
     * apa pun yang dipakai di belakangnya.
     */
    const val API_USER_AGENT = "Kyora/1.0 (Android)"

    /**
     * User-Agent cadangan untuk permintaan berkas video: dipakai HANYA kalau API tidak
     * menyertakan `stream_headers`. Tidak memuat nama server video mana pun.
     */
    const val STREAM_FALLBACK_USER_AGENT = "Kyora/1.0 (Android)"
}
