package com.kyora.app.player

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.kyora.app.data.ApiConfig
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Info yang ditampilkan Mini Player. */
data class NowPlaying(
    val episodeSlug: String,
    val animeSlug: String?,
    val title: String,
    val episodeLabel: String,
)

/**
 * Pemegang **satu** ExoPlayer untuk seluruh aplikasi.
 *
 * Layar Tonton (pemutar penuh) dan Mini Player berbagi pemutar yang sama. Karena instance-nya
 * tidak ikut hancur saat pengguna meninggalkan layar Tonton, video **tetap berjalan** di Mini
 * Player tanpa jeda dan tanpa memuat ulang dari awal.
 */
object PlayerHub {

    @Volatile
    private var instance: ExoPlayer? = null

    /** Metadata yang sedang diputar; `null` berarti tidak ada Mini Player. */
    var nowPlaying by mutableStateOf<NowPlaying?>(null)

    /** URL & id media yang terakhir dimuat, supaya layar Tonton tidak memuat ulang saat kembali. */
    @Volatile
    var loadedUrl: String? = null

    @Volatile
    var loadedMediaId: String? = null

    fun player(context: Context): ExoPlayer {
        instance?.let { return it }
        synchronized(this) {
            instance?.let { return it }
            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
            val dataSource = OkHttpDataSource.Factory(client)
                .setDefaultRequestProperties(
                    mapOf(
                        "Referer" to ApiConfig.STREAM_REFERER,
                        "User-Agent" to ApiConfig.STREAM_USER_AGENT,
                        "Accept" to "*/*",
                    )
                )
            val created = ExoPlayer.Builder(context.applicationContext)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
                .build()
                .apply { playWhenReady = true }
            instance = created
            return created
        }
    }

    /** Tandai untuk memuat ulang media berikutnya (dipakai tombol "Coba Lagi"). */
    fun invalidateLoadedMedia() {
        loadedUrl = null
        loadedMediaId = null
    }

    /** Tutup Mini Player: hentikan dan buang medianya. Pemutar tetap hidup untuk dipakai lagi. */
    fun close() {
        val p = instance
        runCatching {
            p?.stop()
            p?.clearMediaItems()
        }
        loadedUrl = null
        loadedMediaId = null
        nowPlaying = null
    }

    /** Lepaskan pemutar sepenuhnya (dipakai saat aplikasi berhenti). */
    fun release() {
        synchronized(this) {
            runCatching { instance?.release() }
            instance = null
        }
        loadedUrl = null
        loadedMediaId = null
        nowPlaying = null
    }
}
