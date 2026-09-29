package com.kyora.app.player

import android.graphics.Bitmap
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
 * Kenapa tidak memakai `MediaMetadataRetriever` langsung dengan URL: retriever bawaan Android
 * membaca berkas dengan **stack HTTP-nya sendiri**, yang mengirim User-Agent bawaan platform
 * (sering ditolak proteksi Cloudflare di CDN video) dan tidak memakai header yang diminta API.
 * Akibatnya bingkai selalu gagal diambil dan pratinjau tampil kosong.
 *
 * Di sini retriever diberi [SumberOkHttp] — sumber data sendiri di atas **OkHttp**, memakai
 * `Range` request dan **header yang sama persis dengan pemutar** (termasuk User-Agent browser).
 * Jadi apa pun yang bisa diputar, bingkainya juga bisa diambil.
 *
 * Bingkai diambil per blok waktu [BUCKET_MS] dan di-cache, supaya menggeser maju-mundur terasa
 * mulus tanpa mengambil ulang bingkai yang sudah ada.
 */
object SeekThumbnailer {

    /** Satu bingkai mewakili rentang waktu ini; makin kecil makin presisi tetapi makin sering ambil. */
    private const val BUCKET_MS = 4_000L

    /** Lebar bingkai pratinjau. Kecil saja supaya hemat memori dan cepat. */
    private const val LEBAR = 208

    /**
     * User-Agent cadangan bergaya browser. Hanya dipakai kalau API tidak menyertakan User-Agent —
     * sebagian CDN menolak User-Agent bawaan pemutar/aplikasi.
     */
    private const val UA_BROWSER =
        "Mozilla/5.0 (Linux; Android 13; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Mobile Safari/537.36"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val kunci = Mutex()
    private val cache = object : LruCache<String, Bitmap>(56) {}

    private var retriever: MediaMetadataRetriever? = null
    private var sumberAktif: String? = null
    private var headerAktif: Map<String, String> = emptyMap()

    /**
     * Bingkai untuk [timeMs], atau `null` bila tidak bisa diambil. Pemanggil cukup menampilkan
     * penanda waktu tanpa gambar; tidak boleh melempar.
     */
    suspend fun frame(
        url: String,
        headers: Map<String, String>,
        timeMs: Long,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank() || timeMs < 0) return@withContext null
        val bucket = (timeMs / BUCKET_MS) * BUCKET_MS
        val h = headerSiap(headers)
        val kunciCache = "$url|$bucket|${h.hashCode()}"
        cache.get(kunciCache)?.let { return@withContext it.asImageBitmap() }

        kunci.withLock {
            cache.get(kunciCache)?.let { return@withContext it.asImageBitmap() }
            val r = siapkan(url, h) ?: return@withContext null
            val bingkai = runCatching {
                r.getFrameAtTime(bucket * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull() ?: return@withContext null
            val kecil = runCatching { perkecil(bingkai) }.getOrDefault(bingkai)
            cache.put(kunciCache, kecil)
            kecil.asImageBitmap()
        }
    }

    /** Selalu sertakan User-Agent browser, walau API tidak mengirimnya. */
    private fun headerSiap(headers: Map<String, String>): Map<String, String> {
        val h = LinkedHashMap<String, String>()
        headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) h[k] = v }
        if (h.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            h["User-Agent"] = UA_BROWSER
        }
        return h
    }

    /** Siapkan (atau pakai ulang) retriever untuk sumber ini. */
    private fun siapkan(url: String, headers: Map<String, String>): MediaMetadataRetriever? {
        if (retriever != null && sumberAktif == url && headerAktif == headers) return retriever
        lepas()
        return runCatching {
            val r = MediaMetadataRetriever()
            r.setDataSource(SumberOkHttp(url, headers, client))
            retriever = r
            sumberAktif = url
            headerAktif = headers
            r
        }.getOrNull()
    }

    private fun perkecil(src: Bitmap): Bitmap {
        if (src.width <= LEBAR) return src
        val tinggi = (src.height.toFloat() * LEBAR / src.width).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, LEBAR, tinggi, true)
    }

    /** Lepaskan retriever (dipanggil saat pemutar ditutup). */
    fun lepas() {
        runCatching { retriever?.release() }
        retriever = null
        sumberAktif = null
        headerAktif = emptyMap()
    }

    /**
     * Sumber data HTTP untuk [MediaMetadataRetriever], di atas OkHttp.
     *
     * Retriever memanggil [readAt] pada posisi byte yang diinginkan; kita membuka `Range` request
     * dan membaca dari respons itu. Respons yang sama dipakai ulang selama pembacaan berurutan,
     * dan dibuka baru begitu posisi melompat (seek) — persis cara pemutar streaming membaca berkas.
     */
    private class SumberOkHttp(
        private val url: String,
        private val headers: Map<String, String>,
        private val client: OkHttpClient,
    ) : MediaDataSource() {

        private var respon: Response? = null
        private var sumber: BufferedSource? = null
        private var posisiBerikut = -1L
        private var ukuran = -1L

        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (size == 0) return 0
            if (respon == null || sumber == null || position != posisiBerikut) {
                if (!buka(position)) return -1
            }
            val src = sumber ?: return -1
            var terbaca = 0
            while (terbaca < size) {
                val n = try {
                    src.read(buffer, offset + terbaca, size - terbaca)
                } catch (_: Exception) {
                    -1
                }
                if (n <= 0) break
                terbaca += n
            }
            posisiBerikut += terbaca
            return if (terbaca <= 0) -1 else terbaca
        }

        private fun buka(position: Long): Boolean {
            tutup()
            val permintaan = Request.Builder()
                .url(url)
                .header("Range", "bytes=$position-")
                .apply { headers.forEach { (k, v) -> header(k, v) } }
                .build()
            val res = try {
                client.newCall(permintaan).execute()
            } catch (_: Exception) {
                return false
            }
            if (!res.isSuccessful) {
                res.close()
                return false
            }
            val body = res.body
            if (body == null) {
                res.close()
                return false
            }
            respon = res
            sumber = body.source()
            posisiBerikut = position
            // Total ukuran ada di “Content-Range: bytes start-end/total”.
            res.header("Content-Range")?.substringAfterLast('/')?.trim()?.toLongOrNull()?.let {
                ukuran = it
            }
            if (ukuran < 0 && position == 0L) {
                body.contentLength().takeIf { it > 0 }?.let { ukuran = it }
            }
            return true
        }

        override fun getSize(): Long {
            if (ukuran >= 0) return ukuran
            // HEAD sering ditolak CDN, jadi ukuran dibaca lewat permintaan berjangkauan kecil.
            runCatching { buka(0) }
            return ukuran
        }

        override fun close() {
            tutup()
        }

        private fun tutup() {
            runCatching { sumber?.close() }
            runCatching { respon?.close() }
            sumber = null
            respon = null
            posisiBerikut = -1L
        }
    }
}
