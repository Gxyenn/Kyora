package com.kyora.app.player

import android.graphics.Bitmap
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.kyora.app.data.ApiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.BufferedSource
import java.util.concurrent.TimeUnit

/**
 * Pengambil **bingkai video** untuk pratinjau geser pada progress bar.
 *
 * --------------------------------------------------------------------------------------------
 *  MENGAPA TIDAK LAGI MEMAKAI PEMUTAR KEDUA + `TextureView`
 * --------------------------------------------------------------------------------------------
 *  Versi lama menyalakan **ExoPlayer kedua** yang menggambar ke sebuah `TextureView` tersembunyi,
 *  lalu bingkainya dibaca lewat `getBitmap`. Cara itu rapuh:
 *
 *   - `TextureView` harus benar-benar tergambar (ukuran, alpha, dan siklus permukaan perangkat
 *     sangat menentukan), dan `getBitmap` bisa mengembalikan bingkai kosong;
 *   - perangkat kelas bawah sering hanya mengizinkan **satu** dekoder video perangkat keras, jadi
 *     pemutar pratinjau gagal membuka dekoder selagi pemutar utama berjalan - bingkai tidak
 *     pernah muncul;
 *   - seluruh pengerjaan terjadi di main thread.
 *
 *  Karena itu pratinjau kini memakai **`MediaMetadataRetriever`** dengan **`MediaDataSource`**
 *  sendiri di atas OkHttp. Tidak ada view, tidak ada dekoder tambahan yang berebut, dan
 *  seluruhnya berjalan di thread IO.
 *
 * --------------------------------------------------------------------------------------------
 *  HEADER STREAM - WAJIB
 * --------------------------------------------------------------------------------------------
 *  Server video mensyaratkan header dari API (`stream_headers` / `streams[].headers`). Header itu
 *  diteruskan **apa adanya** ke setiap permintaan, ditambah `Accept` dan User-Agent cadangan bila
 *  API tidak mengirimkannya. Jadi apa pun yang bisa diputar, bingkainya pasti bisa disiap.
 */
object SeekThumbnailer {

    /** Bingkai dikelompokkan per 4 detik; geseran dalam satu kelompok memakai bingkai yang sama. */
    private const val BUCKET_MS = 4_000L

    /** Lebar bingkai pratinjau. Tingginya mengikuti rasio video, dibatasi supaya hemat memori. */
    private const val LEBAR = 208
    private const val TINGGI_MAKS = 400
    private const val TINGGI_MIN = 72

    private val klien: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val cache = object : LruCache<String, Bitmap>(64) {}

    /** Satu pengambilan pada satu waktu - cukup untuk pratinjau dan menghindari lonjakan dekoder. */
    private val kunci = Mutex()

    private var retriever: MediaMetadataRetriever? = null
    private var urlAktif: String? = null
    private var headerAktif: Map<String, String> = emptyMap()

    /**
     * Bingkai terdekat dengan [timeMs]. Hasil di-cache per kelompok waktu.
     *
     * `suspend` dan berjalan di [Dispatchers.IO]; aman dipanggil dari `LaunchedEffect`.
     */
    suspend fun frame(
        url: String,
        headers: Map<String, String>,
        timeMs: Long,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank() || timeMs < 0L) return@withContext null
        val bucket = (timeMs / BUCKET_MS) * BUCKET_MS
        val h = headerSiap(headers)
        val kunciCache = "$url|$bucket|${h.hashCode()}"

        cache.get(kunciCache)?.let { return@withContext it.asImageBitmap() }

        kunci.withLock {
            cache.get(kunciCache)?.let { return@withLock it.asImageBitmap() }
            val r = siapkan(url, h) ?: return@withLock null
            val bingkai = ambil(r, bucket) ?: return@withLock null
            cache.put(kunciCache, bingkai)
            bingkai.asImageBitmap()
        }
    }

    /** Lepaskan sumber daya. Dipanggil saat layar Tonton ditinggalkan. */
    fun lepas() {
        runCatching { retriever?.release() }
        retriever = null
        urlAktif = null
        headerAktif = emptyMap()
        cache.evictAll()
    }

    /* ------------------------------- internal ------------------------------- */

    private fun headerSiap(headers: Map<String, String>): Map<String, String> {
        val h = LinkedHashMap<String, String>()
        h["Accept"] = "*/*"
        headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) h[k] = v }
        if (h.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            h["User-Agent"] = ApiConfig.STREAM_FALLBACK_USER_AGENT
        }
        return h
    }

    private fun siapkan(url: String, headers: Map<String, String>): MediaMetadataRetriever? {
        if (retriever != null && urlAktif == url && headerAktif == headers) return retriever
        lepas()
        val r = MediaMetadataRetriever()
        val ok = runCatching { r.setDataSource(SumberOkHttp(url, headers, klien)) }.isSuccess
        if (!ok) {
            runCatching { r.release() }
            return null
        }
        retriever = r
        urlAktif = url
        headerAktif = headers
        return r
    }

    private fun ambil(r: MediaMetadataRetriever, bucket: Long): Bitmap? {
        val durasi = runCatching {
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        }.getOrNull() ?: return null
        if (durasi <= 0L) return null

        val target = bucket.coerceIn(0L, (durasi - 250L).coerceAtLeast(0L))
        val us = target * 1000L

        var b = runCatching {
            r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }.getOrNull()
        if (b == null || kosong(b)) {
            b?.recycle()
            b = runCatching {
                r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)
            }.getOrNull()
        }
        if (b == null || kosong(b)) {
            b?.recycle()
            return null
        }
        return perkecil(b)
    }

    private fun perkecil(src: Bitmap): Bitmap {
        val tinggi = (LEBAR.toFloat() * src.height.toFloat() / src.width.toFloat())
            .toInt().coerceIn(TINGGI_MIN, TINGGI_MAKS)
        if (src.width == LEBAR && src.height == tinggi) return src
        val out = Bitmap.createScaledBitmap(src, LEBAR, tinggi, true)
        if (out !== src) src.recycle()
        return out
    }

    /**
     * Bingkai seragam satu warna (biasanya hitam) dianggap gagal. Dipakai untuk menolak hasil
     * yang "kosong" tanpa harus menganggapnya sebagai pratinjau yang sah.
     */
    private fun kosong(b: Bitmap): Boolean {
        if (b.width <= 0 || b.height <= 0) return true
        val w = b.width
        val h = b.height
        val pertama = b.getPixel(w / 2, h / 2)
        val titik = arrayOf(
            w / 5 to h / 5, w / 2 to h / 5, w * 4 / 5 to h / 5,
            w / 5 to h / 2, w * 4 / 5 to h / 2,
            w / 5 to h * 4 / 5, w / 2 to h * 4 / 5, w * 4 / 5 to h * 4 / 5,
        )
        return titik.all { (x, y) -> b.getPixel(x, y) == pertama }
    }
}

/**
 * `MediaDataSource` yang membaca berkas video dari jarak jauh lewat OkHttp.
 *
 * `MediaMetadataRetriever` meminta byte secara acak (untuk mencari atom `moov` dan keyframe),
 * jadi sumber ini memakai **HTTP Range**: setiap lompatan posisi membuka permintaan baru di
 * offset itu, sedangkan pembacaan berurutan diteruskan tanpa membuka koneksi baru. Header dari
 * API dikirim di setiap permintaan, sehingga server yang mensyaratkan `Referer` tetap melayani.
 */
private class SumberOkHttp(
    private val url: String,
    private val headers: Map<String, String>,
    private val klien: OkHttpClient,
) : MediaDataSource() {

    private var ukuran: Long = -1L
    private var response: Response? = null
    private var source: BufferedSource? = null
    private var posisiBerikut: Long = -1L

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (size <= 0) return 0
        if (ukuran >= 0 && position >= ukuran) return -1
        try {
            if (response == null || position != posisiBerikut) buka(position)
            val src = source ?: return -1
            val terbaca = src.read(buffer, offset, size)
            if (terbaca <= 0) {
                tutupKoneksi()
                return -1
            }
            posisiBerikut = position + terbaca
            return terbaca
        } catch (_: Exception) {
            tutupKoneksi()
            return -1
        }
    }

    override fun getSize(): Long {
        if (ukuran >= 0) return ukuran
        val res = try {
            klien.newCall(permintaan("bytes=0-0", head = false)).execute()
        } catch (_: Exception) {
            return -1L
        }
        ukuran = try {
            val total = res.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
            when {
                total != null && total > 0 -> total
                res.code != 206 -> (res.body?.contentLength() ?: -1L)
                else -> -1L
            }
        } finally {
            runCatching { res.close() }
        }
        if (ukuran < 0) ukuran = panjangLewatHead()
        return ukuran
    }

    private fun panjangLewatHead(): Long {
        val res = try {
            klien.newCall(permintaan(null, head = true)).execute()
        } catch (_: Exception) {
            return -1L
        }
        return try {
            res.body?.contentLength()?.takeIf { it > 0 } ?: -1L
        } finally {
            runCatching { res.close() }
        }
    }

    private fun permintaan(range: String?, head: Boolean): Request {
        val b = Request.Builder().url(url)
        if (head) b.head() else b.get()
        if (range != null) b.header("Range", range)
        headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) b.header(k, v) }
        return b.build()
    }

    private fun buka(position: Long) {
        tutupKoneksi()
        val res = klien.newCall(permintaan("bytes=$position-", head = false)).execute()
        if (!res.isSuccessful) {
            runCatching { res.close() }
            return
        }
        response = res
        source = res.body?.source()
        posisiBerikut = position
    }

    private fun tutupKoneksi() {
        runCatching { source?.close() }
        runCatching { response?.close() }
        source = null
        response = null
    }

    override fun close() {
        tutupKoneksi()
    }
}
