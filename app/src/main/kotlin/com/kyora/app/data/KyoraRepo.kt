package com.kyora.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Riwayat tonton + posisi resume. */
data class HistoryEntry(
    val episodeSlug: String,
    val animeSlug: String,
    val animeTitle: String,
    val episodeTitle: String,
    val poster: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
) {
    val progress: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
}

/**
 * Repositori tunggal aplikasi: pembungkus tipis di atas [VelyApi] plus penyimpanan lokal
 * (favorit, riwayat tonton, posisi resume, dan setelan).
 */
class KyoraRepo(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("kyora_store", Context.MODE_PRIVATE)

    val api = VelyApi(context)

    init {
        api.source = prefs.getString(KEY_SOURCE, ApiConfig.DEFAULT_SOURCE)
            ?: ApiConfig.DEFAULT_SOURCE
        api.apiKey = prefs.getString(KEY_API_KEY, "").orEmpty()
    }

    /* -------------------------------------------------------------------- settings ---- */

    var source: String
        get() = api.source
        set(v) {
            api.source = v
            prefs.edit().putString(KEY_SOURCE, v).apply()
        }

    var apiKey: String
        get() = api.apiKey
        set(v) {
            api.apiKey = v
            prefs.edit().putString(KEY_API_KEY, v).apply()
        }

    var preferQuality: String
        get() = prefs.getString(KEY_QUALITY, "720p") ?: "720p"
        set(v) = prefs.edit().putString(KEY_QUALITY, v).apply()

    var autoplayNext: Boolean
        get() = prefs.getBoolean(KEY_AUTOPLAY, true)
        set(v) = prefs.edit().putBoolean(KEY_AUTOPLAY, v).apply()

    var gestures: Boolean
        get() = prefs.getBoolean(KEY_GESTURES, true)
        set(v) = prefs.edit().putBoolean(KEY_GESTURES, v).apply()

    var playbackSpeed: Float
        get() = prefs.getFloat(KEY_SPEED, 1f)
        set(v) = prefs.edit().putFloat(KEY_SPEED, v).apply()

    /* ------------------------------------------------------------------- favourites ---- */

    fun favourites(): List<Anime> = readAnimeArray(KEY_FAVOURITES)

    fun isFavourite(slug: String): Boolean = favourites().any { it.slug == slug }

    fun toggleFavourite(a: Anime): Boolean {
        val list = favourites().toMutableList()
        val removed = list.removeAll { it.slug == a.slug }
        if (!removed) list.add(0, a)
        writeAnimeArray(KEY_FAVOURITES, list)
        return !removed
    }

    /* ---------------------------------------------------------------------- history ---- */

    fun history(limit: Int = 60): List<HistoryEntry> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_HISTORY, "[]"))
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { o ->
                HistoryEntry(
                    episodeSlug = o.optString("episodeSlug"),
                    animeSlug = o.optString("animeSlug"),
                    animeTitle = o.optString("animeTitle"),
                    episodeTitle = o.optString("episodeTitle"),
                    poster = o.optString("poster").takeIf { it.isNotBlank() },
                    positionMs = o.optLong("positionMs"),
                    durationMs = o.optLong("durationMs"),
                    updatedAt = o.optLong("updatedAt"),
                )
            }
        }.sortedByDescending { it.updatedAt }.take(limit)
    }.getOrElse { emptyList() }

    fun historyFor(animeSlug: String): HistoryEntry? =
        history(200).firstOrNull { it.animeSlug == animeSlug }

    fun saveProgress(entry: HistoryEntry) {
        val list = history(200).filterNot { it.episodeSlug == entry.episodeSlug }.toMutableList()
        list.add(0, entry)
        val arr = JSONArray()
        list.take(200).forEach { e ->
            arr.put(
                JSONObject()
                    .put("episodeSlug", e.episodeSlug)
                    .put("animeSlug", e.animeSlug)
                    .put("animeTitle", e.animeTitle)
                    .put("episodeTitle", e.episodeTitle)
                    .put("poster", e.poster ?: "")
                    .put("positionMs", e.positionMs)
                    .put("durationMs", e.durationMs)
                    .put("updatedAt", e.updatedAt)
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun resumePosition(episodeSlug: String): Long =
        history(200).firstOrNull { it.episodeSlug == episodeSlug }?.positionMs ?: 0L

    fun clearHistory() = prefs.edit().remove(KEY_HISTORY).apply()

    /* ------------------------------------------------------------------------ misc ---- */

    private fun readAnimeArray(key: String): List<Anime> = runCatching {
        val arr = JSONArray(prefs.getString(key, "[]"))
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { parseAnime(it) }
        }
    }.getOrElse { emptyList() }

    private fun writeAnimeArray(key: String, list: List<Anime>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject()
                    .put("title", a.title)
                    .put("slug", a.slug)
                    .put("poster", a.poster ?: "")
                    .put("type", a.type ?: "")
                    .put("quality", a.quality ?: "")
                    .put("status", a.status ?: "")
                    .put("score", a.score ?: "")
                    .put("episode", a.episode ?: "")
                    .put("total_episodes", a.totalEpisodes ?: "")
                    .put("episode_slug", a.episodeSlug ?: "")
                    .put("source", a.source ?: "")
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private companion object {
        const val KEY_SOURCE = "source"
        const val KEY_API_KEY = "api_key"
        const val KEY_QUALITY = "prefer_quality"
        const val KEY_AUTOPLAY = "autoplay_next"
        const val KEY_GESTURES = "gestures"
        const val KEY_SPEED = "playback_speed"
        const val KEY_FAVOURITES = "favourites"
        const val KEY_HISTORY = "history"
    }
}
