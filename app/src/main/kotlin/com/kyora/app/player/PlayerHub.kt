package com.kyora.app.player

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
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

    /**
     * Satu pabrik sumber data untuk seluruh masa hidup aplikasi.
     *
     * Sengaja dibuat sekali dan dipakai ulang: `OkHttpDataSource.Factory` menyimpan properti
     * permintaan yang bisa **diubah kapan saja**, dan setiap sumber data baru akan membaca nilai
     * terbaru. Jadi header bisa diganti per episode tanpa perlu mengganti pabrik sumber media
     * milik pemutar — `ExoPlayer` tidak menyediakan `setMediaSourceFactory` untuk itu.
     */
    private val dataSourceFactory: OkHttpDataSource.Factory by lazy {
        OkHttpDataSource.Factory(httpClient)
            // Mulai dengan properti netral, supaya permintaan tetap sah walau API belum
            // mengirim `stream_headers`.
            .setDefaultRequestProperties(requestProperties(emptyMap()))
    }

    /** Susun properti permintaan dari header yang diberikan API. */
    private fun requestProperties(headers: Map<String, String>): Map<String, String> {
        val props = LinkedHashMap<String, String>()
        props["Accept"] = "*/*"
        headers.forEach { (key, value) ->
            if (key.isNotBlank() && value.isNotBlank()) props[key] = value
        }
        // Cadangan netral: hanya dipakai kalau API tidak menyertakan User-Agent.
        if (props.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            props["User-Agent"] = ApiConfig.STREAM_FALLBACK_USER_AGENT
        }
        return props
    }

    fun player(context: Context): ExoPlayer {
        instance?.let { return it }
        synchronized(this) {
            instance?.let { return it }
            val created = ExoPlayer.Builder(context.applicationContext)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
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
     * Aman dipanggil dari thread utama (`LaunchedEffect`); hanya mengubah properti pada pabrik
     * sumber data, bukan komponen pemutar yang sedang berjalan.
     */
    fun applyStreamHeaders(headers: Map<String, String>): Boolean {
        val normalized = headers
            .filterKeys { it.isNotBlank() }
            .filterValues { it.isNotBlank() }
        if (normalized == streamHeaders) return false
        streamHeaders = normalized
        // Sumber data yang akan dibuat untuk pemuatan berikutnya membaca properti ini.
        dataSourceFactory.setDefaultRequestProperties(requestProperties(normalized))
        return true
    }

    /** Tandai untuk memuat ulang media berikutnya (dipakai tombol "Coba Lagi"). */
    fun invalidateLoadedMedia() {
        loadedUrl = null
        loadedMediaId = null
    }

    /** Pemutar yang sudah ada, tanpa membuat baru. `null` bila belum pernah dibuat. */
    fun playerOrNull(): ExoPlayer? = instance

    /** Benar bila ada media yang sedang diputar. */
    fun isPlaying(): Boolean = instance?.isPlaying == true

    /**
     * Hentikan pemutaran.
     *
     * Dipakai saat aplikasi benar-benar ditinggalkan dan setelan *Popup player* mati — jadi
     * keluar dari Kyora tidak meninggalkan video yang jalan sendiri di latar belakang.
     */
    fun pause() {
        runCatching { instance?.pause() }
    }

    /**
     * Jalankan layanan pemutaran latar depan.
     *
     * Tanpa layanan ini Android bebas menghentikan proses Kyora begitu aplikasi tidak terlihat,
     * sehingga video berhenti sendiri. Layanan ini juga yang memunculkan notifikasi pemutaran
     * (putar/jeda/tutup) selama setelan *Popup player* menyala.
     *
     * Sengaja dipanggil dari `onPause` — saat itu aplikasi masih di depan, jadi Android mengizinkan
     * layanan latar depan dimulai.
     */
    fun startBackgroundService(context: Context) {
        if (nowPlaying == null) return
        runCatching {
            ContextCompat.startForegroundService(
                context,
                Intent(context, PlaybackService::class.java),
            )
        }
    }

    /** Hentikan layanan latar depan (dipakai saat kembali ke aplikasi, atau keluar akun). */
    fun stopBackgroundService(context: Context) {
        runCatching { context.stopService(Intent(context, PlaybackService::class.java)) }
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
