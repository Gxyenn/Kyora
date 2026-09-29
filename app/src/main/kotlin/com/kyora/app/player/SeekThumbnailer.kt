package com.kyora.app.player

import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import android.view.TextureView
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.kyora.app.data.ApiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Pengambil **bingkai video** untuk pratinjau geser pada progress bar.
 *
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  KENAPA PEMAIN KEDUA, BUKAN MediaMetadataRetriever
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  Dua percobaan sebelumnya memakai `MediaMetadataRetriever` (dengan sumber data OkHttp
 *  ber-Range request). Hasilnya tidak pernah konsisten: retriever memakai stack demuxer-nya
 *  sendiri yang sering gagal membaca CDN tertentu, tidak bisa membaca HLS, dan mengunduh
 *  metadata dari nol setiap kali sumber berganti — pratinjau sering tampil kosong.
 *
 *  Solusinya: gunakan **pemain ExoPlayer kedua yang kecil dan selalu dijeda** sebagai pengambil
 *  bingkai. Pemain ini lewat jalur data yang sama dengan pemutar utama (OkHttp + header
 *  `stream_headers` dari API, termasuk User-Agent), jadi **apa pun yang bisa diputar,
 *  bingkainya pasti bisa diambil** — MP4 maupun HLS. Bingkainya dibaca dari [TextureView]
 *  tersembunyi berukuran 1 dp yang dipasang di kotak pemutar.
 *
 *  Pemain pratinjau:
 *   • volume nol dan tidak pernah play — hanya menyiapkan bingkai di posisi yang diminta;
 *   • `SeekParameters.CLOSEST_SYNC` — melompat ke keyframe terdekat, cepat dan hemat;
 *   • bingkai di-cache per blok [BUCKET_MS], jadi menggeser maju-mundur terasa mulus.
 */
object SeekThumbnailer {

    /** Satu bingkai mewakili rentang waktu ini; makin kecil makin presisi tetapi makin sering seek. */
    private const val BUCKET_MS = 4_000L

    /** Lebar bingkai pratinjau. Tingginya mengikuti rasio video aslinya. */
    private const val LEBAR_BINGKAI = 208

    /** Batas waktu menunggu bingkai siap. Cukup longgar untuk koneksi lambat saat permintaan pertama. */
    private const val TUNGGU_MS = 4_500L

    private var view: TextureView? = null
    private var player: ExoPlayer? = null

    /** URL & header yang sedang dipakai pemain pratinjau — sumber berganti saat episode baru. */
    private var activeUrl: String? = null
    private var activeHeadersHash: Int = 0

    /** `true` bila sumber aktif terbukti tidak bisa diambil bingkainya — jangan diulang terus. */
    @Volatile
    private var rusak: Boolean = false

    private val cache = object : LruCache<String, Bitmap>(48) {}
    private val lock = Mutex()

    private val klien: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /** Pasang permukaan tersembunyi (dipanggil saat kotak pemutar tersusun). */
    fun pasang(v: TextureView) {
        view = v
    }

    /** Lepaskan permukaan saja — pemain masih dipakai bila layar Tonton dibuka lagi. */
    fun lepasView() {
        view = null
    }

    /** Lepaskan seluruh sumber daya (dipanggil saat pemutar ditutup). Tidak melempar. */
    fun lepas() {
        runCatching { player?.release() }
        player = null
        view = null
        activeUrl = null
        activeHeadersHash = 0
        rusak = false
        cache.evictAll()
    }

    /**
     * Bingkai untuk [timeMs], atau `null` bila tidak bisa diambil. Pemanggil cukup menampilkan
     * penanda waktu tanpa gambar; fungsi ini tidak pernah melempar (kecuali dibatalkan).
     */
    suspend fun frame(
        url: String,
        headers: Map<String, String>,
        timeMs: Long,
    ): ImageBitmap? = withContext(Dispatchers.Main) {
        if (url.isBlank() || timeMs < 0) return@withContext null
        if (rusak && activeUrl == url) return@withContext null

        val bucket = (timeMs / BUCKET_MS) * BUCKET_MS
        val hashHeader = headers.hashCode()
        val kunciCache = "$url|$bucket|$hashHeader"
        cache.get(kunciCache)?.let { return@withContext it.asImageBitmap() }

        try {
            lock.withLock {
                cache.get(kunciCache)?.let { return@withLock it.asImageBitmap() }

                val p = siapkan(url, headers, hashHeader, bucket) ?: return@withLock null

                // Permintaan berulang pada blok waktu yang sama tidak perlu seek ulang.
                if (abs(p.currentPosition - bucket) > 1_000L) {
                    p.seekTo(bucket)
                }
                if (!tungguBingkai(p, bucket)) return@withLock null

                // Beri jeda singkat agar bingkai benar-benar tergambar ke permukaan sebelum dibaca.
                delay(90)

                val v = view ?: return@withLock null
                val bingkai = ambilBingkai(v, p) ?: return@withLock null
                cache.put(kunciCache, bingkai)
                bingkai.asImageBitmap()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Siapkan (atau pakai ulang) pemain pratinjau untuk sumber ini, lalu posisikan di [bucket].
     * Seluruh pemanggilan dilakukan di thread utama — ExoPlayer mewajibkannya.
     */
    private fun siapkan(
        url: String,
        headers: Map<String, String>,
        headersHash: Int,
        bucket: Long,
    ): ExoPlayer? {
        if (rusak && activeUrl == url) return null
        val existing = player
        if (existing != null && activeUrl == url && activeHeadersHash == headersHash) return existing

        runCatching { existing?.release() }
        player = null
        val ctx = view?.context ?: return null

        return runCatching {
            // Pabrik sumber data sendiri — header diatur di sini sehingga pemain pratinjau tidak
            // mengganggu properti pabrik milik pemutar utama.
            val factory = OkHttpDataSource.Factory(klien)
                .setDefaultRequestProperties(propsHeader(headers))
            val p = ExoPlayer.Builder(ctx)
                .setMediaSourceFactory(DefaultMediaSourceFactory(factory))
                .setSeekParameters(SeekParameters.CLOSEST_SYNC)
                .build()
            p.volume = 0f
            p.playWhenReady = false
            view?.let { p.setVideoTextureView(it) }
            p.setMediaItem(MediaItem.fromUri(Uri.parse(url)))
            // Seek sebelum prepare: ExoPlayer menerapkan posisi ini begitu media siap.
            p.seekTo(bucket)
            p.prepare()
            player = p
            activeUrl = url
            activeHeadersHash = headersHash
            rusak = false
            p
        }.onFailure {
            rusak = true
        }.getOrNull()
    }

    /**
     * Tunggu sampai pemain siap pada posisi target. `true` bila bingkai siap dibaca,
     * `false` bila gagal, salah sumber, atau kehabisan waktu.
     */
    private suspend fun tungguBingkai(p: ExoPlayer, target: Long): Boolean {
        var siap = false
        withTimeoutOrNull(TUNGGU_MS) {
            while (isActive) {
                if (p.playerError != null) {
                    // Sumber ini tidak bisa dipakai (URL mati, CDN menolak, dsb).
                    // Tandai supaya geseran berikutnya tidak mengulang percobaan yang sia-sia.
                    rusak = true
                    break
                }
                val targetEfektif = if (p.duration > 0) {
                    target.coerceAtMost((p.duration - 750L).coerceAtLeast(0L))
                } else target
                val padaPosisi =
                    p.playbackState == Player.STATE_READY &&
                        abs(p.currentPosition - targetEfektif) <= 1_200L
                if (padaPosisi) {
                    siap = true
                    break
                }
                delay(24)
            }
        }
        return siap
    }

    /** Baca bingkai terakhir dari permukaan tersembunyi, diskalakan sesuai rasio video. */
    private fun ambilBingkai(v: TextureView, p: ExoPlayer): Bitmap? {
        if (!v.isAvailable) return null
        return runCatching {
            val ukuran = p.videoSize
            val rasio = if (ukuran.width > 0 && ukuran.height > 0) {
                (ukuran.width * ukuran.pixelWidthHeightRatio) / ukuran.height
            } else {
                16f / 9f
            }
            val tinggi = (LEBAR_BINGKAI / rasio).toInt().coerceIn(72, 400)
            v.getBitmap(LEBAR_BINGKAI, tinggi)
        }.getOrNull()
    }

    /**
     * Susun properti permintaan dari header yang diberikan API — sama aturannya dengan
     * [PlayerHub]: sertakan `Accept`, teruskan header API apa adanya, dan pakai User-Agent
     * cadangan bergaya browser bila API tidak mengirimkannya.
     */
    private fun propsHeader(headers: Map<String, String>): Map<String, String> {
        val props = LinkedHashMap<String, String>()
        props["Accept"] = "*/*"
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) props[k] = v
        }
        if (props.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            props["User-Agent"] = ApiConfig.STREAM_FALLBACK_USER_AGENT
        }
        return props
    }
}
