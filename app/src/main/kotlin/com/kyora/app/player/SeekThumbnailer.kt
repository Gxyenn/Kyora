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
 *  HEADER STREAM — WAJIB, BUKAN OPSIONAL
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  Server video menolak permintaan tanpa header yang benar (`Referer`/`User-Agent` dari
 *  `stream_headers` API) — tanpa header, bingkai pratinjau **pasti tidak akan bisa** diambil.
 *  Karena itu kedua jalur di bawah **selalu** mengirim header:
 *
 *   • Jalur utama memainkan video lewat `OkHttpDataSource.Factory` yang disusun dengan
 *     [propsHeader] — header API diteruskan apa adanya, ditambah `Accept` dan User-Agent
 *     cadangan bila API tidak mengirimkannya. Persis aturan yang dipakai pemutar utama
 *     ([PlayerHub]) — apa pun yang bisa diputar, bingkainya pasti bisa disiap.
 *   • Jalur cadangan `MediaMetadataRetriever` meneruskan peta header yang sama lewat
 *     `setDataSource(url, headers)`.
 *
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  MESIN DUA JALUR
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *   • **Jalur utama — pemain ExoPlayer kedua yang kecil dan selalu dijeda.** Kesiapan dinilai
 *     dari status pemain, lalu posisinya dinormalisasi ke target dan **dinunggu sampai seek
 *     benar-benar mendarat** (READY + posisi stabil dua polling berturut-turut) — versi
 *     sebelumnya langsung membaca bitmap begitu pemain siap, sehingga bingkai posisi lama
 *     ikut ter-cache di kunci posisi baru dan pratinjau terlihat mati/salah terus.
 *   • **Jalur cadangan — `MediaMetadataRetriever`** ber-header lengkap. Dipakai otomatis
 *     setelah jalur utama gagal beberapa kali berturut-turut. Jalur ini **dilewati untuk
 *     HLS/DASH** (kerangka Android tidak mendukungnya — dulu setiap permintaan membakar
 *     waktu di jalur yang mustahil berhasil, membuat fitur terasa mati total di sumber HLS).
 *
 *  Tidak ada kunci gagal permanen: kedua jalur diuji bergantian, reset saat URL berganti.
 */
object SeekThumbnailer {

    /** Satu bingkai mewakili rentang waktu ini; makin kecil makin presisi tetapi makin sering seek. */
    private const val BUCKET_MS = 4_000L

    /** Lebar bingkai pratinjau. Tingginya mengikuti rasio video aslinya. */
    private const val LEBAR_BINGKAI = 208

    /** Selisih posisi yang masih dianggap "sudah di target" — keyframe boleh meleset sedikit. */
    private const val TOLERANSI_POSISI_MS = 800L

    /** Batas waktu menunggu pemain siap — longgar untuk CDN dingin, ketat untuk yang hangat. */
    private const val SIAP_DINGIN_MS = 10_000L
    private const val SIAP_HANGAT_MS = 4_000L

    /** Batas waktu menunggu seek mendarat di posisi target. */
    private const val MENDARAT_DINGIN_MS = 8_000L
    private const val MENDARAT_HANGAT_MS = 3_500L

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

    /**
     * Klien pratinjau — batas waktunya **disamakan dengan klien pemain utama** ([PlayerHub]).
     * Dulu 15/25 dtk: CDN dingin terpotong di tengah persiapan, padahal lingkaran tunggu masih
     * menyisakan waktu — pemain tampak gagal padahal jaringannya sedang bekerja.
     */
    private val klien: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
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
     *
     * Urutannya kaku dan setiap langkah wajib selesai sebelum lanjut:
     *   1. pemain siap (media terbuka dengan header yang benar);
     *   2. posisi dinormalisasi ke target (seek eksplisit bila belum di sana);
     *   3. seek **dinunggu mendarat** — READY + posisi stabil dua polling berturut-turut;
     *   4. bitmap dibaca bertingkat, bingkai kosong/seragam ditolak.
     */
    private suspend fun bingkaiUtama(
        url: String,
        headers: Map<String, String>,
        headersHash: Int,
        bucket: Long,
    ): Bitmap? {
        val p = siapkan(url, headers, headersHash) ?: return null

        val dingin = !pernahSiap
        if (!tungguSiap(p, if (dingin) SIAP_DINGIN_MS else SIAP_HANGAT_MS)) return null
        pernahSiap = true

        // Normalisasi posisi — pemain siap TIDAK berarti sudah di posisi target. Pemain yang
        // dipakai ulang masih berdiri di bucket sebelumnya; tanpa seek eksplisit, bitmap yang
        // dibaca adalah bingkai lama (dan lama ter-cache di kunci baru).
        val target = klemDurasi(p, bucket)
        if (abs(p.currentPosition - target) > TOLERANSI_POSISI_MS) {
            p.seekTo(target)
        }

        // Tunggu seek benar-benar selesai — dulu langkah ini tidak ada, bitmap dibaca 120 ms
        // setelah pemain "siap" padahal seek masih meluncur ke keyframe lain.
        if (!tungguMendarat(p, if (dingin) MENDARAT_DINGIN_MS else MENDARAT_HANGAT_MS)) return null

        // Beri kesempatan bingkai terender ke permukaan: cek singkat bertingkat, dan bitmap
        // yang masih kosong (belum tergambar) ditolak, bukan di-cache.
        ulang@ for (i in 0 until 4) {
            delay(100L * (i + 1))
            val v = view ?: return null
            val bingkai = ambilBingkai(v, p) ?: continue@ulang
            if (!bingkaiKosong(bingkai)) return bingkai
            bingkai.recycle()
        }
        return null
    }

    /**
     * Siapkan (atau pakai ulang) pemain pratinjau untuk sumber ini. Pemosisian ke bucket
     * **bukan tanggung jawab fungsi ini** — dilakukan [bingkaiUtama] agar setiap permintaan,
     * pemain baru maupun bekas, selalu dinormalisasi posisinya lewat satu pintu yang sama.
     * Pemain yang terbukti error dibangun ulang — dulu pemain rusak dipakai terus sehingga
     * seluruh permintaan berikutnya gagal tanpa percobaan.
     */
    private fun siapkan(
        url: String,
        headers: Map<String, String>,
        headersHash: Int,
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
            // Pabrik sumber data sendiri — header stream diatur di sini sehingga pemain
            // pratinjau tidak mengganggu properti pabrik milik pemutar utama.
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
            p.prepare()
            player = p
            activeUrl = url
            activeHeadersHash = headersHash
            p
        }.getOrNull()
    }

    /** Posisi target yang diklem ke dalam rentang durasi video yang diketahui. */
    private fun klemDurasi(p: ExoPlayer, target: Long): Long {
        return if (p.duration > 0) {
            target.coerceIn(0L, (p.duration - 750L).coerceAtLeast(0L))
        } else {
            target.coerceAtLeast(0L)
        }
    }

    /**
     * Tunggu sampai pemain siap (STATE_READY) — tanpa gerbang posisi; pemosisian ditangani
     * langkah berikutnya. `false` bila error atau kehabisan waktu.
     */
    private suspend fun tungguSiap(p: ExoPlayer, batasMs: Long): Boolean {
        val siap = withTimeoutOrNull(batasMs) {
            while (isActive) {
                if (p.playerError != null) return@withTimeoutOrNull false
                if (p.playbackState == Player.STATE_READY) return@withTimeoutOrNull true
                if (p.playbackState == Player.STATE_IDLE && p.mediaItemCount == 0) {
                    return@withTimeoutOrNull false
                }
                delay(30)
            }
            false
        }
        // `withTimeoutOrNull` mengembalikan null saat kehabisan waktu — perlakukan seperti gagal.
        return siap == true
    }

    /**
     * Tunggu seek mendarat: pemain kembali READY dan posisinya **stabil dua polling
     * berturut-turut** (70 ms). Posisi `ExoPlayer` melompat ke target sejak seek diterbitkan,
     * lalu BUFFERING → READY; "stabil sambil READY" hanya tercapai setelah bingkai di posisi
     * baru benar-benar siap dirender — inilah sinyal yang dulu tidak pernah ditunggu.
     */
    private suspend fun tungguMendarat(p: ExoPlayer, batasMs: Long): Boolean {
        var posisiTerakhir = Long.MIN_VALUE
        var stabil = 0
        val mendarat = withTimeoutOrNull(batasMs) {
            while (isActive) {
                if (p.playerError != null) return@withTimeoutOrNull false
                if (p.playbackState == Player.STATE_READY) {
                    val pos = p.currentPosition
                    stabil = if (pos == posisiTerakhir) stabil + 1 else 0
                    posisiTerakhir = pos
                    if (stabil >= 1) return@withTimeoutOrNull true
                }
                delay(70)
            }
            false
        }
        return mendarat == true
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
     * tidak butuh thread utama. **Dilewati untuk HLS/DASH/ISM** — kerangka Android tidak bisa
     * membuka format tersebut; dulu jalur ini selalu dicoba sehingga di sumber HLS setiap
     * permintaan kehilangan waktu untuk percobaan yang mustahil berhasil.
     */
    private suspend fun bingkaiCadangan(
        url: String,
        headers: Map<String, String>,
        bucket: Long,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (formatStreamingAdaptif(url)) return@withContext null

        val mmr = MediaMetadataRetriever()
        try {
            // setDataSource melempar bila sumber ditolak; ditangkap blok catch di bawah.
            // Header stream diteruskan utuh — tanpa ini server menolak berkasnya.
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
     * `true` bila URL menuju manifest streaming adaptif (HLS/DASH/Smooth) — dikenali dari
     * penanda format di URL, termasuk yang lewat parameter kueri.
     */
    private fun formatStreamingAdaptif(url: String): Boolean {
        val u = url.lowercase()
        return u.contains(".m3u8") || u.contains(".mpd") || u.contains(".ism") ||
            u.contains("/manifest")
    }

    /**
     * Tolak bitmap yang isinya masih kosong. Permukaan yang belum terender menghasilkan warna
     * **seragam sempurna** — jadi penolakannya berdasar keseragaman (variasi luminansi ≈ 0),
     * bukan sekadar gelap: dulu ambang "hitam" ikut menolak adegan malam yang memang gelap
     * sehingga pratinjau gagal berulang di adegan tersebut.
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
            var min = 255
            var n = 0
            var i = 0
            while (i < piksel.size) {
                val c = piksel[i]
                val lum = ((c shr 16 and 0xFF) + (c shr 8 and 0xFF) + (c and 0xFF)) / 3
                total += lum
                if (lum > maks) maks = lum
                if (lum < min) min = lum
                n++
                i += langkah
            }
            val seragam = (maks - min) <= 2
            val hitamTotal = total / n <= 2 && maks <= 8
            seragam || hitamTotal
        }.getOrDefault(false)
    }

    /**
     * Susun properti permintaan dari header yang diberikan API — **wajib**, server video
     * menolak permintaan tanpa header yang benar. Sama aturannya dengan [PlayerHub]: sertakan
     * `Accept`, teruskan header API apa adanya (Referer dan kawan-kawan), dan pakai User-Agent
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
