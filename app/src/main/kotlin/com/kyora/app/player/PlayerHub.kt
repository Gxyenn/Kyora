package com.kyora.app.player

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.kyora.app.data.AnimeDetail
import com.kyora.app.data.ApiConfig
import com.kyora.app.data.EpisodeDetail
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

    /**
     * Detail episode & anime yang terakhir dimuat.
     *
     * Dipakai supaya kembali ke layar Tonton dari Mini Player **tidak memuat ulang** episode:
     * data yang sama dipakai lagi dan pemutar yang masih berjalan cukup ditampilkan kembali —
     * tidak ada lagi "Menyiapkan stream…" untuk episode yang sudah diputar.
     */
    @Volatile
    var lastEpisode: EpisodeDetail? = null

    @Volatile
    var lastAnime: AnimeDetail? = null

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

    /** Konteks aplikasi, dipakai [DefaultDataSource] untuk membuka berkas lokal (`file://`). */
    @Volatile
    private var appContext: Context? = null

    /**
     * Pabrik sumber data untuk **jaringan** (http/https).
     *
     * Sengaja dibuat sekali dan dipakai ulang: `OkHttpDataSource.Factory` menyimpan properti
     * permintaan yang bisa **diubah kapan saja**, dan setiap sumber data baru akan membaca nilai
     * terbaru. Jadi header bisa diganti per episode tanpa perlu mengganti pabrik sumber media
     * milik pemutar — `ExoPlayer` tidak menyediakan `setMediaSourceFactory` untuk itu.
     */
    private val okHttpFactory: OkHttpDataSource.Factory by lazy {
        OkHttpDataSource.Factory(httpClient)
            // Mulai dengan properti netral, supaya permintaan tetap sah walau API belum
            // mengirim `stream_headers`.
            .setDefaultRequestProperties(requestProperties(emptyMap()))
    }

    /**
     * Pabrik sumber data **serbaguna** untuk pemutar.
     *
     * `DefaultDataSource` memilih sumber yang tepat menurut skema URI: `file://` dibaca langsung
     * dari penyimpanan, `content://` lewat ContentResolver, dan `http(s)://` diteruskan ke
     * [okHttpFactory] (sehingga header `Referer`/`User-Agent` tetap terpasang).
     *
     * **Inilah yang membuat episode unduhan bisa diputar.** Sebelumnya pemutar memakai
     * `OkHttpDataSource` mentah untuk semua URI; saat diberi `file://` sumber itu gagal dengan
     * `ERROR_CODE_FAILED_RUNTIME_CHECK` — layar hitam "Video tidak bisa diputar" walau berkasnya
     * sehat. Dengan `DefaultDataSource`, berkas lokal dibuka apa adanya tanpa menyentuh jaringan.
     */
    private val dataSourceFactory: DataSource.Factory by lazy {
        DefaultDataSource.Factory(
            appContext ?: throw IllegalStateException("PlayerHub belum disiapkan"),
            okHttpFactory,
        )
    }

    /** True setelah satu percobaan ulang otomatis memaksa header cadangan (lihat onPlayerError). */
    @Volatile
    var headerPaksa: Boolean = false
        private set

    /** Header yang benar-benar dikirim ke server video (untuk diagnosis di layar error). */
    fun headerAktif(): Map<String, String> = requestProperties(streamHeaders)

    /** Lepas header paksa (episode baru memakai header dari API lagi). */
    fun lepasHeaderPaksa() {
        if (!headerPaksa) return
        headerPaksa = false
        okHttpFactory.setDefaultRequestProperties(requestProperties(streamHeaders))
    }

    /** Paksa Referer/Origin/User-Agent cadangan; dipakai sekali saat server video menjawab 403. */
    fun paksaHeaderCadangan() {
        headerPaksa = true
        okHttpFactory.setDefaultRequestProperties(requestProperties(streamHeaders))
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
        // Tanpa Referer situs aslinya, server video menjawab 403. Lengkapi bila API lupa
        // mengirimnya; bila headerPaksa aktif (percobaan ulang setelah 403), timpa semuanya.
        fun set(nama: String, nilai: String, timpa: Boolean) {
            val ada = props.keys.firstOrNull { it.equals(nama, ignoreCase = true) }
            if (ada == null) props[nama] = nilai else if (timpa) props[ada] = nilai
        }
        set("Referer", ApiConfig.STREAM_FALLBACK_REFERER, headerPaksa)
        set("Origin", ApiConfig.STREAM_FALLBACK_REFERER.trimEnd('/'), headerPaksa)
        if (headerPaksa) set("User-Agent", ApiConfig.STREAM_FALLBACK_USER_AGENT, true)
        return props
    }

    fun player(context: Context): ExoPlayer {
        instance?.let { return it }
        synchronized(this) {
            instance?.let { return it }
            // Konteks disimpan lebih dulu: pabrik sumber data membutuhkannya untuk membuka
            // berkas lokal (`file://`) episode yang sudah diunduh.
            appContext = context.applicationContext
            // Buffer lebih lapang dari bawaan (15-50 dtk): MP4 progresif dari CDN datang
            // bergelombang, jadi tanpa cadangan yang cukup video tersendat walau sinyal bagus.
            // Mulai putar setelah 2 dtk terisi; setelah macet tunggu 5 dtk supaya tidak
            // macet-lanjut-macet berulang.
            val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(30_000, 120_000, 2_000, 5_000)
                .setBackBuffer(20_000, false)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
            val renderers = androidx.media3.exoplayer.DefaultRenderersFactory(context.applicationContext)
                .setEnableDecoderFallback(true)
            val created = ExoPlayer.Builder(context.applicationContext, renderers)
                .setLoadControl(loadControl)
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
        headerPaksa = false
        // Sumber data jaringan yang akan dibuat untuk pemuatan berikutnya membaca properti ini.
        // (Berkas lokal tidak terpengaruh — `DefaultDataSource` membacanya langsung dari disk.)
        okHttpFactory.setDefaultRequestProperties(requestProperties(normalized))
        return true
    }

    /** Tandai untuk memuat ulang media berikutnya (dipakai tombol "Coba Lagi"). */
    fun invalidateLoadedMedia() {
        loadedUrl = null
        loadedMediaId = null
    }

    /** Pemutar yang sudah ada, tanpa membuat baru. `null` bila belum pernah dibuat. */
    fun playerOrNull(): ExoPlayer? = instance

    /**
     * Jeda pemutaran.
     *
     * Dipanggil ketika aplikasi ditinggalkan (lihat `MainActivity.onStop`) supaya video tidak
     * berjalan sendiri di latar belakang. Mode popup tidak terpengaruh karena jendelanya masih
     * terlihat — selama popup terbuka, `onStop` memang tidak dijalankan.
     */
    fun pause() {
        runCatching { instance?.pause() }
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
