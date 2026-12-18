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
import com.kyora.app.data.SubtitleTrack
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Info yang ditampilkan Mini Player. */
data class NowPlaying(
    val episodeSlug: String,
    val animeSlug: String?,
    val title: String,
    val episodeLabel: String,
    /** Slug episode sebelumnya/berikutnya (bila ada) — dipakai tombol prev/next di Mini Player. */
    val prevSlug: String? = null,
    val nextSlug: String? = null,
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

    /** Header HTTP per URL subtitle (`.vtt`/`.srt`) dari `subtitle.headers`. */
    @Volatile
    private var subtitleHeadersByUrl: Map<String, Map<String, String>> = emptyMap()

    /**
     * Penyedia server video yang sedang dipakai ("Kuramanime", "Tsukuyomi", "Anikoto", …).
     * Referer/Origin cadangan milik Kuramanime hanya dipakai untuk Kuramanime; Tsukuyomi dan
     * sub-provider-nya memakai `stream.headers` / `subtitle.headers` secara dinamis dengan
     * pelengkap Referer + Origin + User-Agent per provider untuk `.m3u8`, segmen HLS, dan `.vtt`.
     */
    @Volatile
    var penyedia: String = ""

    /** Nama sub-provider / nama server / URL stream aktif (untuk resolusi header Tsukuyomi). */
    @Volatile
    var subPenyedia: String = ""

    @Volatile
    var activeStreamUrl: String = ""

    fun penyediaTsukuyomi(): Boolean {
        val gabungan = "$penyedia $subPenyedia $activeStreamUrl".lowercase()
        return listOf(
            "tsukuyomi", "tsukoyomi", "anikoto", "vidstream", "vidplay", "hd-2",
            "kickass", "icarus", "crystaldrift", "megaplay", "vidtube", "krussdomi", "ultracloud",
        ).any { gabungan.contains(it) }
    }

    fun penyediaKurama(): Boolean =
        !penyediaTsukuyomi() && (penyedia.isBlank() || penyedia.contains("kurama", ignoreCase = true))

    /**
     * Pasangan `(Referer, Origin)` khusus provider Tsukuyomi & subtitle Crystaldrift:
     *  - Anikoto (Vidstream / HD-2): Referer `https://megaplay.buzz/` + Origin `https://megaplay.buzz`
     *  - Anikoto (VidPlay) & Subtitle Crystaldrift: Referer `https://vidtube.site/` + Origin `https://vidtube.site`
     *  - KickAssAnime: Referer `https://krussdomi.com/` + Origin `https://krussdomi.com`
     *  - Icarus: Referer `https://ultracloud.cc/` + Origin `https://ultracloud.cc`
     */
    private fun pasanganHeaderTsukuyomi(
        providerHint: String,
        urlHint: String,
        isSubtitle: Boolean,
    ): Pair<String, String>? {
        val h = "$providerHint $urlHint".lowercase()
        return when {
            h.contains("crystaldrift") || h.contains("vidtube") || h.contains("vidplay") ->
                "https://vidtube.site/" to "https://vidtube.site"
            h.contains("krussdomi") || h.contains("kickass") ->
                "https://krussdomi.com/" to "https://krussdomi.com"
            h.contains("ultracloud") || h.contains("icarus") ->
                "https://ultracloud.cc/" to "https://ultracloud.cc"
            h.contains("megaplay") || h.contains("vidstream") || h.contains("hd-2") || h.contains("hd2") ->
                "https://megaplay.buzz/" to "https://megaplay.buzz"
            isSubtitle && penyediaTsukuyomi() ->
                "https://vidtube.site/" to "https://vidtube.site"
            h.contains("anikoto") ->
                "https://megaplay.buzz/" to "https://megaplay.buzz"
            else -> null
        }
    }

    private fun originDariUrl(urlAtauReferer: String): String? {
        val parsed = urlAtauReferer.trim().toHttpUrlOrNull() ?: return null
        val defaultPort = (parsed.scheme == "https" && parsed.port == 443) ||
            (parsed.scheme == "http" && parsed.port == 80)
        return if (defaultPort) "${parsed.scheme}://${parsed.host}"
        else "${parsed.scheme}://${parsed.host}:${parsed.port}"
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val asli = chain.request()
                val urlStr = asli.url.toString()
                val pathLower = asli.url.encodedPath.lowercase()
                val subMatch = subtitleHeadersByUrl[urlStr]
                    ?: subtitleHeadersByUrl.entries.firstOrNull { (k, _) ->
                        val base = k.substringBefore('?')
                        base.isNotBlank() && urlStr.startsWith(base)
                    }?.value
                val isSub = subMatch != null ||
                    pathLower.endsWith(".vtt") ||
                    pathLower.endsWith(".srt") ||
                    pathLower.endsWith(".ass")
                val targetProps = if (isSub) {
                    requestProperties(
                        headers = subMatch ?: emptyMap(),
                        urlHint = urlStr,
                        providerHint = "$penyedia $subPenyedia",
                        isSubtitle = true,
                    )
                } else {
                    requestProperties(
                        headers = streamHeaders,
                        urlHint = "$activeStreamUrl $urlStr",
                        providerHint = "$penyedia $subPenyedia",
                        isSubtitle = false,
                    )
                }
                val builder = asli.newBuilder()
                // Bersihkan duplikat huruf besar/kecil agar Referer, Origin, dan User-Agent konsisten
                // pada manifest .m3u8, seluruh segmen (.ts/.m4s), maupun file subtitle .vtt.
                targetProps.forEach { (k, v) ->
                    if (k.equals("Referer", true)) builder.removeHeader("referer")
                    if (k.equals("Origin", true)) builder.removeHeader("origin")
                    if (k.equals("User-Agent", true)) builder.removeHeader("user-agent")
                    builder.header(k, v)
                }
                chain.proceed(builder.build())
            }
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
    fun headerAktif(): Map<String, String> = requestProperties(
        headers = streamHeaders,
        urlHint = activeStreamUrl,
        providerHint = "$penyedia $subPenyedia",
        isSubtitle = false,
    )

    /** Paksa Referer/Origin/User-Agent cadangan; dipakai sekali saat server video menjawab 403. */
    fun paksaHeaderCadangan() {
        headerPaksa = true
        okHttpFactory.setDefaultRequestProperties(headerAktif())
    }

    /** Susun properti permintaan dari header dinamis (`stream.headers` / `subtitle.headers`). */
    private fun requestProperties(
        headers: Map<String, String>,
        urlHint: String = activeStreamUrl,
        providerHint: String = "$penyedia $subPenyedia",
        isSubtitle: Boolean = false,
    ): Map<String, String> {
        val props = LinkedHashMap<String, String>()
        props["Accept"] = "*/*"
        headers.forEach { (key, value) ->
            if (key.isNotBlank() && value.isNotBlank()) props[key] = value
        }
        // Cadangan netral: hanya dipakai kalau API tidak menyertakan User-Agent.
        if (props.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            props["User-Agent"] = ApiConfig.STREAM_FALLBACK_USER_AGENT
        }
        fun set(nama: String, nilai: String, timpa: Boolean) {
            val ada = props.keys.firstOrNull { it.equals(nama, ignoreCase = true) }
            if (ada == null) props[nama] = nilai else if (timpa) props[ada] = nilai
        }
        fun get(nama: String): String? =
            props.entries.firstOrNull { it.key.equals(nama, ignoreCase = true) }?.value

        if (penyediaKurama() && !isSubtitle) {
            set("Referer", ApiConfig.STREAM_FALLBACK_REFERER, headerPaksa)
            set("Origin", ApiConfig.STREAM_FALLBACK_REFERER.trimEnd('/'), headerPaksa)
            if (headerPaksa) set("User-Agent", ApiConfig.STREAM_FALLBACK_USER_AGENT, true)
        } else {
            // Tsukuyomi & sub-provider: utamakan stream.headers / subtitle.headers dinamis,
            // lalu lengkapi pasangan Referer + Origin per provider (segmen KickAssAnime dsb wajib Origin).
            val pasangan = pasanganHeaderTsukuyomi(providerHint, urlHint, isSubtitle)
            if (pasangan != null) {
                set("Referer", pasangan.first, headerPaksa)
                set("Origin", pasangan.second, headerPaksa)
                if (headerPaksa) set("User-Agent", ApiConfig.STREAM_FALLBACK_USER_AGENT, true)
            }
            val refAktif = get("Referer")
            val orgAktif = get("Origin")
            if (refAktif != null && orgAktif == null) {
                originDariUrl(refAktif)?.let { set("Origin", it, false) }
            } else if (orgAktif != null && refAktif == null) {
                set("Referer", "${orgAktif.trimEnd('/')}/", false)
            }
        }
        return props
    }

    fun player(context: Context): ExoPlayer {
        instance?.let { return it }
        synchronized(this) {
            instance?.let { return it }
            // Konteks disimpan lebih dulu: pabrik sumber data membutuhkannya untuk membuka
            // berkas lokal (`file://`) episode yang sudah diunduh.
            appContext = context.applicationContext
            val created = ExoPlayer.Builder(context.applicationContext)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
                .build()
                .apply { playWhenReady = true }
            instance = created
            return created
        }
    }

    /** Daftarkan header dinamis per file `.vtt` dari `subtitle.headers`. */
    fun applySubtitleHeaders(subtitles: List<SubtitleTrack>) {
        subtitleHeadersByUrl = subtitles.associate { sub ->
            sub.url to sub.headers
                .filterKeys { it.isNotBlank() }
                .filterValues { it.isNotBlank() }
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
        val resolved = requestProperties(normalized)
        val prevResolved = requestProperties(streamHeaders)
        val berubah = normalized != streamHeaders || resolved != prevResolved
        streamHeaders = normalized
        headerPaksa = false
        okHttpFactory.setDefaultRequestProperties(resolved)
        return berubah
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
