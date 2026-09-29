package com.kyora.app.player

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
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
 *  MESIN DUA JALUR — karena satu jalur pernah gagal di sumber tertentu
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  Tiga percobaan sebelumnya (dua kali `MediaMetadataRetriever`, satu kali pemain ExoPlayer
 *  kedua) gagal tampil konsisten. Investigasi terhadap mesin terakhir menemukan sebab yang
 *  nyata — bukan sekadar "sumber tidak mendukung":
 *
 *   1. **Gerbang posisi yang mustahil** — mesin lama menuntut `posisi pemain ≈ target (±1,2 dtk)`
 *      padahal seek `CLOSEST_SYNC` mendarat di *keyframe* terdekat yang bisa berjarak beberapa
 *      detik untuk video anime (interval keyframe panjang). Syarat itu tidak pernah terpenuhi,
 *      semua permintaan habis batas waktu, dan gelembung pratinjau berputar selamanya.
 *   2. **Jeda tetap 90 ms** menggantikan sinyal "bingkai benar-benar terender" — bitmap yang
 *      dibaca sering masih kosong.
 *   3. **Kunci permanen (`rusak`)** — sekali pemain pratinjau mendapat error, seluruh fitur
 *      mati untuk URL itu sampai pindah episode.
 *   4. **Pemain error dipakai terus** — pemain yang sudah rusak tidak pernah dibangun ulang.
 *
 *  Mesin baru bekerja dengan dua jalur yang saling menggantikan otomatis:
 *
 *   • **Jalur utama — pemain ExoPlayer kedua yang kecil dan selalu dijeda.** Lewat jalur data
 *     yang sama dengan pemutar utama (OkHttp + header `stream_headers` dari API), jadi apa pun
 *     yang bisa diputar, bingkainya pasti bisa disiap. Kesiapan dinilai dari status pemain
 *     (tanpa gerbang posisi), pembacaan bitmap dicoba bertingkat dengan jeda naik, dan hasil
 *     yang hitam seluruhnya ditolak supaya bitmap kosong tidak ikut ter-cache.
 *
 *   • **Jalur cadangan — `MediaMetadataRetriever`** ber-header lengkap (Referer/User-Agent dari
 *     API). Dipakai mulai otomatis setelah jalur utama gagal beberapa kali berturut-turut, dan
 *     hasilnya juga masuk cache yang sama. Jalur ini tidak butuh permukaan (TextureView), jadi
 *     tetap hidup meski permukaan gambar sedang tidak tersedia.
 *
 *  Tidak ada lagi kunci gagal permanen: kedua jalur diuji bergantian, sehingga kegagalan sement
 *  (jaringan lambat, CDN sibuk) tidak pernah mematikan fitur sampai episode berganti.
 */
object SeekThumbnailer {

    /** Satu bingkai mewakili rentang waktu ini; makin kecil makin presisi tetapi makin sering seek. */
    private const val BUCKET_MS = 4_000L

    /** Lebar bingkai pratinjau. Tingginya mengikuti rasio video aslinya. */
    private const val LEBAR_BINGKAI = 208

    /** Batas waktu menunggu bingkai — longgar untuk CDN dingin, ketat untuk pemain yang sudah hangat. */
    private const val TUNGGU_DINGIN_MS = 8_000L
    private const val TUNGGU_HANGAT_MS = 4_500L

    /** Setelah jalur utama gagal sebanyak ini berturut-turut, jalur cadangan dipakai lebih dulu. */
    private const val AMBANG_CADANGAN = 2

    private var view: TextureView? = null
    private var player: ExoPlayer? = null

    /** URL & header yang sedang dipakai pemain pratinjau — sumber berganti saat episode baru. */
    private var activeUrl: String? = null
    private var activeHeadersHash: Int = 0

    /** Pemain aktif sudah pernah siap (hangat); permintaan berikutnya boleh berbatas waktu lebih pendek. */
    private var pernahSiap: Boolean = false

    /** Jumlah kegagalan berturut-turut jalur utama (pemain pratinjau). */
    private var gagalUtama: Int = 0

    /** `true` bila permintaan berikutnya harus mencoba jalur cadangan lebih dulu. */
    private var pakaiCadangan: Boolean = false

    private val cache = object : LruCache<String, Bitmap>(60) {}
    private val lock = Mutex()

    private val klien: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Pasang permukaan tersembunyi (dipanggil saat kotak pemutar tersusun).
     *
     * Bila pemain pratinjau masih hidup dari sesi sebelumnya (mis. permukaan dibuat ulang oleh
     * recomposition), sambungkan ulang pemain ke permukaan baru — tanpa ini pemain menggambar ke
     * permukaan lama yang sudah mati dan semua pembacaan bitmap kembali kosong.
     */
    fun pasang(v: TextureView) {
        view = v
        val p = player
        if (p != null) runCatching { p.setVideoTextureView(v) }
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
        pernahSiap = false
        gagalUtama = 0
        pakaiCadangan = false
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

        val bucket = (timeMs / BUCKET_MS) * BUCKET_MS
        val hashHeader = headers.hashCode()
        val kunciCache = "$url|$bucket|$hashHeader"
        cache.get(kunciCache)?.let { return@withContext it.asImageBitmap() }

        try {
            lock.withLock {
                cache.get(kunciCache)?.let { return@withLock it.asImageBitmap() }

                // Ganti sumber = reset riwayat kegagalan; kegagalan sumber lama tidak mewarisi
                // ke sumber baru (dulu kunci `rusak` lama ikut mematikan episode berikutnya).
                if (activeUrl != url) {
                    gagalUtama = 0
                    pakaiCadangan = false
                    pernahSiap = false
                }

                var hasil: Bitmap? = null
                if (pakaiCadangan) {
                    // Jalur utama sedang bermasalah: cadangan lebih dulu, utama sebagai jaring
                    // pengaman bila cadangan juga gagal. Utama yang berhasil memulihkan jalur
                    // utama — kegagalan sementara tidak menggantikan strategi selamanya.
                    hasil = bingkaiCadangan(url, headers, bucket)
                    if (hasil == null) {
                        hasil = bingkaiUtama(url, headers, hashHeader, bucket)
                        if (hasil != null) {
                            pakaiCadangan = false
                            gagalUtama = 0
                        }
                    }
                } else {
                    hasil = bingkaiUtama(url, headers, hashHeader, bucket)
                    if (hasil == null) {
                        gagalUtama++
                        if (gagalUtama >= AMBANG_CADANGAN) pakaiCadangan = true
                        hasil = bingkaiCadangan(url, headers, bucket)
                    } else if (gagalUtama > 0) {
                        gagalUtama = 0
                    }
                }

                hasil?.let {
                    cache.put(kunciCache, it)
                    it.asImageBitmap()
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /* ───────────────────────────────────────────────────────────── jalur utama ---- */

    /**
     * Ambil bingkai lewat pemain pratinjau. Seluruh pemanggilan di thread utama — ExoPlayer
     * mewajibkannya. `null` bila gagal; pemanggil yang menghitung kegagalan beruntun.
     */
    private suspend fun bingkaiUtama(
        url: String,
        headers: Map<String, String>,
        headersHash: Int,
        bucket: Long,
    ): Bitmap? {
        val p = siapkan(url, headers, headersHash, bucket) ?: return null

        // Tunggu pemain siap — TANPA gerbang posisi. Seek presisi tidak realistis di atas
        // keyframe, dan syarat posisi lama membuat seluruh permintaan kehabisan waktu.
        val batas = if (pernahSiap) TUNGGU_HANGAT_MS else TUNGGU_DINGIN_MS
        if (!tungguSiap(p, bucket, batas)) return null
        pernahSiap = true

        // Beri kesempatan bingkai terender ke permukaan: cek singkat bertingkat, dan bitmap
        // yang masih kosong (belum tergambar) ditolak, bukan di-cache.
        ulang@ for (i in 0 until 3) {
            delay(120L * (i + 1))
            val v = view ?: return null
            val bingkai = ambilBingkai(v, p) ?: continue@ulang
            if (!bingkaiKosong(bingkai)) return bingkai
            bingkai.recycle()
        }
        return null
    }

    /**
     * Siapkan (atau pakai ulang) pemain pratinjau untuk sumber ini, lalu posisikan di [bucket].
     * Pemain yang terbukti error dibangun ulang — dulu pemain rusak dipakai terus sehingga
     * seluruh permintaan berikutnya gagal tanpa percobaan.
     */
    private fun siapkan(
        url: String,
        headers: Map<String, String>,
        headersHash: Int,
        bucket: Long,
    ): ExoPlayer? {
        val existing = player
        if (existing != null && activeUrl == url && activeHeadersHash == headersHash) {
            if (existing.playerError == null) return existing
            runCatching { existing.release() }
            player = null
            activeUrl = null
        }

        runCatching { player?.release() }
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
            p
        }.getOrNull()
    }

    /**
     * Tunggu sampai pemain siap (STATE_READY) pada posisi target. `false` bila error atau
     * kehabisan waktu. Bila posisi pemain masih jauh dari target (keyframe lain), seek eksplisit
     * diulang sekali — tanpa menuntut kedekatan tertentu, karena jarak itu bergantung video.
     */
    private suspend fun tungguSiap(p: ExoPlayer, target: Long, batasMs: Long): Boolean {
        var sudahSeekUlang = false
        val siap = withTimeoutOrNull(batasMs) {
            while (isActive) {
                if (p.playerError != null) return@withTimeoutOrNull false
                when (p.playbackState) {
                    Player.STATE_READY -> {
                        val targetEfektif = if (p.duration > 0) {
                            target.coerceAtMost((p.duration - 750L).coerceAtLeast(0L))
                        } else target
                        if (!sudahSeekUlang && abs(p.currentPosition - targetEfektif) > 2_500L) {
                            sudahSeekUlang = true
                            p.seekTo(targetEfektif)
                        }
                        return@withTimeoutOrNull true
                    }
                    Player.STATE_IDLE -> if (sudahSeekUlang || p.mediaItemCount == 0) {
                        return@withTimeoutOrNull false
                    }
                }
                delay(30)
            }
            false
        }
        // `withTimeoutOrNull` mengembalikan null saat kehabisan waktu — perlakukan seperti gagal.
        return siap == true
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

    /* ─────────────────────────────────────────────────────────── jalur cadangan ---- */

    /**
     * Ambil bingkai lewat `MediaMetadataRetriever` ber-header lengkap. Tidak butuh permukaan dan
     * tidak butuh thread utama. Dulu jalur jenis ini dianggap "tidak konsisten" — setelah
     * ditelusuri, sebabnya implementasi lama tidak meneruskan header/menunggu metadata; di sini
     * keduanya dijamin dulu sebelum bingkai diminta.
     */
    private suspend fun bingkaiCadangan(
        url: String,
        headers: Map<String, String>,
        bucket: Long,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val mmr = MediaMetadataRetriever()
        try {
            // setDataSource melempar bila sumber ditolak; ditangkap blok catch di bawah.
            mmr.setDataSource(url, propsHeader(headers))
            // Metadata durasi = tanda metadata memang terbaca; tanpa ini getFrameAtTime
            // pada sumber yang belum siap kerap mengembalikan null tanpa penjelasan.
            val durasiMs = runCatching {
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            }.getOrNull() ?: return@withContext null

            val targetMs = bucket.coerceIn(0L, (durasiMs - 250L).coerceAtLeast(0L))
            val us = targetMs * 1_000L
            // Bingkai keyframe terdekat pada resolusi asli — cepat dan pasti terwakili.
            val mentah = runCatching {
                mmr.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull() ?: return@withContext null

            if (bingkaiKosong(mentah)) {
                mentah.recycle()
                return@withContext null
            }
            val tinggi = (LEBAR_BINGKAI * mentah.height.toFloat() / mentah.width.toFloat())
                .toInt().coerceIn(72, 400)
            val hasil = Bitmap.createScaledBitmap(mentah, LEBAR_BINGKAI, tinggi, true)
            if (hasil !== mentah) mentah.recycle()
            hasil
        } catch (_: Exception) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }

    /* ───────────────────────────────────────────────────────────────────── util ---- */

    /**
     * Tolak bitmap yang isinya masih kosong. Bingkai codec yang belum terender seragam gelap
     * sempurna — dulu bitmap semacam ini ikut ter-cache sehingga gelembung memperlihatkan
     * gambar hitam dan terlihat seperti "pratinjau rusak".
     */
    private fun bingkaiKosong(b: Bitmap): Boolean {
        if (b.width < 8 || b.height < 8) return true
        return runCatching {
            val w = b.width
            val h = b.height
            val piksel = IntArray(w * h)
            b.getPixels(piksel, 0, w, 0, 0, w, h)
            val langkah = maxOf(1, piksel.size / 400)
            var total = 0L
            var maks = 0
            var n = 0
            var i = 0
            while (i < piksel.size) {
                val c = piksel[i]
                val lum = ((c shr 16 and 0xFF) + (c shr 8 and 0xFF) + (c and 0xFF)) / 3
                total += lum
                if (lum > maks) maks = lum
                n++
                i += langkah
            }
            total / n <= 2 && maks <= 8
        }.getOrDefault(false)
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
