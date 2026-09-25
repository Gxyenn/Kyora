package com.kyora.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Klien backend Kyora (REST di depan **Supabase**).
 *
 * Aplikasi Android tidak pernah bicara langsung ke Supabase: kredensial SQL tidak boleh
 * ikut ter-distribusi di APK, dan Supabase memakai protokol Postgres (bukan HTTP). Karena itu
 * semua baca/tulis lewat satu backend kecil (Cloudflare Worker — lihat `backend/`) yang memegang
 * connection string dan menerjemahkannya jadi REST.
 *
 * **Selalu aman dipanggil walau backend belum dipasang.** Kalau [AccountConfig.CLOUD_BASE_URL]
 * kosong atau jaringan gagal, method mengembalikan `Result.failure` dan pemanggil tetap memakai
 * penyimpanan lokal. Jadi fitur tidak pernah "mati" hanya karena backend belum diisi.
 */
class KyoraCloud {

    /**
     * Penyedia ID token Google.
     *
     * Diisi oleh [KyoraRepo]. Sebelum setiap permintaan, token diambil dari sini — kalau sudah
     * kedaluwarsa, penyedianya yang menyegarkan lewat Credential Manager (tanpa membuka picker
     * bila memungkinkan).
     *
     * Backend memakai token ini untuk **membuktikan identitas** pemanggil, sehingga `sub`/`email`
     * yang ditulis di badan permintaan tidak lagi bisa dipalsukan.
     */
    var idTokenProvider: (suspend () -> String?)? = null

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /** true bila backend sudah dikonfigurasi. */
    val configured: Boolean get() = AccountConfig.CLOUD_BASE_URL.isNotBlank()

    /** Bentuk URL absolut dari path relatif, mis. `/comments` → `https://api.kyora/comments`. */
    private fun url(path: String): String =
        AccountConfig.CLOUD_BASE_URL.trimEnd('/') + path

    /**
     * Encode nilai untuk dipakai di query string.
     *
     * Namanya sengaja `enc`, bukan `url` — kalau ikut bernama `url`, JVM melihat dua metode
     * `url(String): String` sekaligus dan pemanggilan seperti `url(sub)` menjadi ambigu.
     */
    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")

    private suspend fun call(
        method: String,
        path: String,
        body: JSONObject? = null,
    ): JSONObject = withContext(Dispatchers.IO) {
        check(configured) { "Backend belum dikonfigurasi" }
        val idToken = runCatching { idTokenProvider?.invoke() }.getOrNull()
        val builder = Request.Builder()
            .url(url(path))
            .header("Accept", "application/json")
            .apply {
                if (AccountConfig.CLOUD_API_TOKEN.isNotBlank()) {
                    header("x-kyora-token", AccountConfig.CLOUD_API_TOKEN)
                }
                if (!idToken.isNullOrBlank()) {
                    header(AccountConfig.CLOUD_ID_TOKEN_HEADER, idToken)
                }
            }
        val jsonType = "application/json; charset=utf-8".toMediaType()
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((body ?: JSONObject()).toString().toRequestBody(jsonType))
            "PUT" -> builder.put((body ?: JSONObject()).toString().toRequestBody(jsonType))
            "DELETE" -> builder.delete((body ?: JSONObject()).toString().toRequestBody(jsonType))
        }
        client.newCall(builder.build()).execute().use { res ->
            val text = res.body?.string().orEmpty()
            val obj = runCatching { JSONObject(text) }.getOrNull()
            if (!res.isSuccessful) {
                val msg = obj?.optString("error").orEmpty()
                throw ApiException(msg.ifBlank { "HTTP ${res.code} — backend menolak permintaan" })
            }
            obj ?: throw ApiException("Balasan backend tidak dikenali")
        }
    }

    /* -------------------------------------------------------------------- profil ---- */

    suspend fun profile(sub: String): Result<KyoraUser?> = runCatching {
        val obj = call("GET", "/profile?sub=${enc(sub)}")
        obj.optJSONObject("data")?.let { parseUser(it) }
    }

    suspend fun upsertProfile(user: KyoraUser): Result<KyoraUser> = runCatching {
        val obj = call("PUT", "/profile", user.toJson())
        obj.optJSONObject("data")?.let { parseUser(it) } ?: user
    }

    /* ------------------------------------------------------------------ bookmark ---- */

    suspend fun bookmarks(sub: String): Result<List<Anime>> = runCatching {
        val obj = call("GET", "/bookmarks?sub=${enc(sub)}")
        parseAnimeList(obj.optJSONArray("data"))
    }

    suspend fun addBookmark(sub: String, anime: Anime): Result<Unit> = runCatching {
        call(
            "POST",
            "/bookmarks",
            JSONObject().put("sub", sub).put("anime", anime.toJson()),
        )
        Unit
    }

    suspend fun removeBookmark(sub: String, slug: String): Result<Unit> = runCatching {
        call(
            "DELETE",
            "/bookmarks",
            JSONObject().put("sub", sub).put("slug", slug),
        )
        Unit
    }

    /* ------------------------------------------------------------------- riwayat ---- */

    suspend fun history(sub: String, limit: Int = 200): Result<List<HistoryEntry>> = runCatching {
        val obj = call("GET", "/history?sub=${enc(sub)}&limit=$limit")
        parseHistoryList(obj.optJSONArray("data"))
    }

    suspend fun putHistory(sub: String, entry: HistoryEntry): Result<Unit> = runCatching {
        call(
            "POST",
            "/history",
            JSONObject().put("sub", sub).put("entry", entry.toJson()),
        )
        Unit
    }

    suspend fun clearHistory(sub: String): Result<Unit> = runCatching {
        call("DELETE", "/history", JSONObject().put("sub", sub))
        Unit
    }

    /* ------------------------------------------------------------------ komentar ---- */

    /** Semua komentar sebuah episode, sudah berbentuk pohon satu tingkat. */
    suspend fun comments(
        episodeSlug: String,
        viewerSub: String? = null,
    ): Result<List<Comment>> = runCatching {
        val subQuery = viewerSub?.let { "&sub=${enc(it)}" }.orEmpty()
        val obj = call("GET", "/comments?episode=${enc(episodeSlug)}$subQuery")
        parseCommentList(obj.optJSONArray("data"))
    }

    suspend fun postComment(
        episodeSlug: String,
        animeSlug: String?,
        body: String,
        author: KyoraUser,
        parentId: String? = null,
    ): Result<Comment> = runCatching {
        val payload = JSONObject()
            .put("episode_slug", episodeSlug)
            .put("anime_slug", animeSlug ?: "")
            .put("parent_id", parentId ?: "")
            .put("body", body)
            .put("author", author.toJson().put("role", author.role.wire))
        val obj = call("POST", "/comments", payload)
        obj.optJSONObject("data")?.let(::parseComment)
            ?: throw ApiException("Komentar terkirim tapi balasan tidak dikenali")
    }

    suspend fun deleteComment(id: String, sub: String): Result<Unit> = runCatching {
        call("DELETE", "/comments", JSONObject().put("id", id).put("sub", sub))
        Unit
    }

}

/* --------------------------------------------------------------------------------------------
 * JSON helper bersama — dipakai klien REST dan cache lokal.
 * ------------------------------------------------------------------------------------------ */

internal fun Anime.toJson(): JSONObject = JSONObject()
    .put("title", title)
    .put("slug", slug)
    .put("poster", poster ?: "")
    .put("type", type ?: "")
    .put("quality", quality ?: "")
    .put("status", status ?: "")
    .put("score", score ?: "")
    .put("episode", episode ?: "")
    .put("total_episodes", totalEpisodes ?: "")
    .put("episode_slug", episodeSlug ?: "")
    .put("source", source ?: "")

internal fun HistoryEntry.toJson(): JSONObject = JSONObject()
    .put("episode_slug", episodeSlug)
    .put("anime_slug", animeSlug)
    .put("anime_title", animeTitle)
    .put("episode_title", episodeTitle)
    .put("poster", poster ?: "")
    .put("position_ms", positionMs)
    .put("duration_ms", durationMs)
    .put("updated_at", updatedAt)

internal fun parseHistoryEntry(o: JSONObject): HistoryEntry = HistoryEntry(
    episodeSlug = o.optString("episode_slug").ifBlank { o.optString("episodeSlug") },
    animeSlug = o.optString("anime_slug").ifBlank { o.optString("animeSlug") },
    animeTitle = o.optString("anime_title").ifBlank { o.optString("animeTitle") },
    episodeTitle = o.optString("episode_title").ifBlank { o.optString("episodeTitle") },
    poster = o.optString("poster").takeIf { it.isNotBlank() },
    positionMs = o.optLong("position_ms").takeIf { it != 0L } ?: o.optLong("positionMs"),
    durationMs = o.optLong("duration_ms").takeIf { it != 0L } ?: o.optLong("durationMs"),
    updatedAt = o.optLong("updated_at").takeIf { it != 0L } ?: o.optLong("updatedAt"),
)

internal fun parseHistoryList(a: JSONArray?): List<HistoryEntry> =
    a?.let { arr -> (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseHistoryEntry) } }
        .orEmpty()
        .sortedByDescending { it.updatedAt }
