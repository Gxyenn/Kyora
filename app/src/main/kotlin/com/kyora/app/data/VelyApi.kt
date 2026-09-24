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

    /**
     * Kunci API VelyDocs.
     *
     * Nilainya datang dari [ApiConfig.API_KEY] — diisi manual di kode, bukan dari UI, karena
     * aplikasi ini dipakai sebagai klien pribadi. Kalau diisi, kunci dikirim sebagai query `key`
     * sekaligus header `X-API-Key`.
     */
    @Volatile var apiKey: String = ApiConfig.API_KEY

    /** Sumber data dikunci — Kyora dibangun khusus untuk satu sumber, tidak bisa diganti pengguna. */
    val source: String = ApiConfig.DEFAULT_SOURCE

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

    private fun buildUrl(path: String, params: Map<String, String?>): String {
        val sb = StringBuilder(ApiConfig.BASE).append(ApiConfig.PATH).append(path)
        val q = mutableListOf<String>()
        params.forEach { (k, v) -> if (!v.isNullOrBlank()) q += "$k=${urlEncode(v)}" }
        q += "source=${urlEncode(source)}"
        if (apiKey.isNotBlank()) q += "key=${urlEncode(apiKey)}"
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
                .apply { if (apiKey.isNotBlank()) header("X-API-Key", apiKey) }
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

object ApiConfig {
    const val BASE = "https://velydocs.ai.studio"
    const val PATH = "/gxyenn/api/anime"

    /**
     * Sumber data. Dikunci ke satu nilai dan sengaja tidak ditampilkan di UI.
     *
     * Ini detail internal: nama sumber tidak pernah muncul di antarmuka, dan pengguna tidak
     * bisa menggantinya. Semua branding di aplikasi memakai nama Gxyenn / VelyDocs.
     */
    const val DEFAULT_SOURCE = "kuramanime"

    /**
     * ─────────────────────────────────────────────────────────────────────────────────────
     *  KUNCI API VELYDOCS — DIISI MANUAL OLEH GXYENN
     * ─────────────────────────────────────────────────────────────────────────────────────
     *
     *  Tempel kunci di antara tanda kutip di bawah, lalu rebuild. Contoh bentuknya:
     *
     *      const val API_KEY: String = "kunci-kamu-di-sini"
     *
     *  Sengaja TIDAK dijadikan isian di layar Setelan: kunci ini milik pemilik aplikasi, bukan
     *  sesuatu yang diisi pengguna. Kalau dibiarkan kosong, aplikasi tetap jalan memakai kuota
     *  publik VelyDocs (60 permintaan/menit). Dengan kunci whitelist, kuota jauh lebih besar.
     *
     *  Kunci dikirim sebagai query `key` sekaligus header `X-API-Key`.
     */
    const val API_KEY: String = ""

    const val API_USER_AGENT =
        "Kyora/1.0 (Android; +https://velydocs.ai.studio)"

    /**
     * Header yang wajib dikirim ExoPlayer saat mengambil berkas video dari server sumber.
     * Tanpa Referer dan User-Agent ini, permintaan segmen video ditolak.
     */
    const val STREAM_REFERER = "https://v20.kuramanime.ing/"
    const val STREAM_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/120.0.0.0 Mobile Safari/537.36"
}
