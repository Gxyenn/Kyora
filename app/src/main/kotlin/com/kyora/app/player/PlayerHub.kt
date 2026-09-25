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
 *
 * **Header stream tidak lagi ditulis di kode.** Server video mensyaratkan `Referer` dan
 * `User-Agent` tertentu agar berkasnya mau dikirim, dan nilai itu berbeda antar sumber. Alih-alih
 * menempelkannya sebagai konstanta (yang ikut terbaca siapa pun yang membongkar APK), header
 * diambil dari API pada setiap episode (`stream_headers`) lalu diterapkan lewat
 * [applyStreamHeaders] sebelum media dimuat.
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

    /** Header HTTP aktif untuk permintaan berkas video (dari API, bukan dari kode). */
    @Volatile
    private var streamHeaders: Map<String, String> = emptyMap()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /** Bangun pabrik sumber media dengan header yang diberikan. */
    private fun buildMediaSourceFactory(headers: Map<String, String>): DefaultMediaSourceFactory {
        val props = LinkedHashMap<String, String>()
        props["Accept"] = "*/*"
        headers.forEach { (key, value) ->
            if (key.isNotBlank() && value.isNotBlank()) props[key] = value
        }
        // Cadangan netral: hanya dipakai kalau API tidak menyertakan User-Agent.
        if (props.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            props["User-Agent"] = ApiConfig.STREAM_FALLBACK_USER_AGENT
        }
        val dataSource = OkHttpDataSource.Factory(httpClient)
            .setDefaultRequestProperties(props)
        return DefaultMediaSourceFactory(dataSource)
    }

    fun player(context: Context): ExoPlayer {
        instance?.let { return it }
        synchronized(this) {
            instance?.let { return it }
            val created = ExoPlayer.Builder(context.applicationContext)
                .setMediaSourceFactory(buildMediaSourceFactory(streamHeaders))
                .build()
                .apply { playWhenReady = true }
            instance = created
            return created
        }
    }

    /**
     * Terapkan header untuk episode yang sedang diputar.
     *
     * Harus dipanggil **sebelum** media dimuat. Mengembalikan `true` kalau headernya benar-benar
     * berubah, supaya pemanggil bisa memaksa muat ulang media (mis. pindah ke sumber lain).
     *
     * `setMediaSourceFactory` wajib dijalankan di thread yang sama dengan pembuatan pemutar —
     * di sini selalu thread utama, karena dipanggil dari `LaunchedEffect`.
     */
    fun applyStreamHeaders(headers: Map<String, String>): Boolean {
        val normalized = headers
            .filterKeys { it.isNotBlank() }
            .filterValues { it.isNotBlank() }
        if (normalized == streamHeaders) return false
        synchronized(this) {
            if (normalized == streamHeaders) return false
            streamHeaders = normalized
            instance?.setMediaSourceFactory(buildMediaSourceFactory(normalized))
        }
        return true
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
