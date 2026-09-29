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
 * Pengambil **bingkai video** untuk pratinjau geser pada bar waktu.
 *
 * Kenapa tidak memakai `MediaMetadataRetriever` langsung dengan URL: retriever bawaan Android
 * membuka berkas dengan stack HTTP-nya sendiri, yang mengirim User-Agent bawaan platform (sering
 * ditolak proteksi Cloudflare di CDN video) dan tidak memakai header yang diminta API. Akibatnya
 * bingkai selalu gagal dan pratinjau tampil kosong.
 *
 * Di sini retriever diberi [SumberOkHttp] — sumber data sendiri di atas **OkHttp**, memakai
 * permintaan `Range` dan **header yang sama persis dengan pemutar**. Jadi apa pun yang bisa
 * diputar, bingkainya juga bisa diambil.
 *
 * Bingkai diambil per blok waktu [BUCKET_MS] lalu di-cache, sehingga menggeser maju-mundur terasa
 * mulus tanpa mengambil ulang bingkai yang sudah ada. Semua pemanggilan diserialkan dengan
 * [kunci] karena `MediaMetadataRetriever` tidak aman dipakai dari beberapa utas sekaligus.
 */
object SeekThumbnailer {

    /** Satu bingkai mewakili rentang waktu ini; makin kecil makin presisi tetapi makin sering ambil. */
    const val BUCKET_MS = 3_000L

    /** Lebar bingkai pratinjau. Kecil saja supaya hemat memori dan cepat. */
    private const val LEBAR = 240

    /** Cadangan lebar kalau `OPTION_CLOSEST_SYNC` mengembalikan bingkai yang lebih kecil. */
    private const val KAPASITAS_CACHE = 64

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val kunci = Mutex()
    private val cache = object : LruCache<String, Bitmap>(KAPASITAS_CACHE) {}

    private var retriever: MediaMetadataRetriever? = null
    private var sumberAktif: String? = null
    private var headerAktif: Map<String, String> = emptyMap()
    private var strategiAktif: Strategi = Strategi.None

    private enum class Strategi { None, MediaDataSource, UrlHeader }

    /** Kunci cache untuk kombinasi berkas + header + blok waktu. */
    private fun kunciCache(url: String, headers: Map<String, String>, bucket: Long): String =
        "$url|$bucket|${headers.hashCode()}"

    /** Bingkai yang **sudah** ada di cache, tanpa menyentuh jaringan. `null` bila belum ada. */
    fun cached(
        url: String,
        headers: Map<String, String>,
        timeMs: Long,
    ): ImageBitmap? {
        if (url.isBlank() || timeMs < 0) return null
        val bucket = bucketOf(timeMs)
        val h = headerSiap(headers)
        return cache.get(kunciCache(url, h, bucket))?.asImageBitmap()
    }

    /**
     * Bingkai untuk [timeMs], atau `null` bila tidak bisa diambil.
     *
     * Fungsi ini tidak pernah melempar: pemanggil cukup menampilkan penanda waktu tanpa gambar
     * kalau hasilnya `null`.
     *
     * @param durationMs durasi berkas, dipakai untuk menjepit waktu agar tidak meminta bingkai di
     *   luar rentang (yang membuat retriever membalas kosong).
     */
    suspend fun frame(
        url: String,
        headers: Map<String, String>,
        timeMs: Long,
        durationMs: Long = 0L,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank() || timeMs < 0) return@withContext null
        val batas = if (durationMs > 0L) (durationMs - 500L).coerceAtLeast(0L) else Long.MAX_VALUE
        val waktu = timeMs.coerceAtMost(batas)
        val h = headerSiap(headers)
        val bucket = bucketOf(waktu)
        val kunciBingkai = kunciCache(url, h, bucket)
        cache.get(kunciBingkai)?.let { return@withContext it.asImageBitmap() }

        kunci.withLock {
            cache.get(kunciBingkai)?.let { return@withContext it.asImageBitmap() }
            val bingkai = ambilBingkai(url, h, bucket) ?: return@withContext null
            val kecil = runCatching { perkecil(bingkai) }.getOrDefault(bingkai)
            cache.put(kunciBingkai, kecil)
            kecil.asImageBitmap()
        }
    }

    private fun bucketOf(timeMs: Long): Long = (timeMs / BUCKET_MS) * BUCKET_MS

    /** Ambil bingkai dengan dua strategi: sumber data OkHttp, lalu cadangan URL + header. */
    private fun ambilBingkai(
        url: String,
        headers: Map<String, String>,
        bucket: Long,
    ): Bitmap? {
        val waktuMikro = (bucket.coerceAtLeast(1L)) * 1000L
        // Percobaan 1 — sumber data OkHttp (memakai header yang sama dengan pemutar).
        siapkan(url, headers, Strategi.MediaDataSource)?.let { r ->
            bacaBingkai(r, waktuMikro)?.let { return it }
        }
        // Percobaan 2 — retriever membuka URL sendiri, tetapi tetap dengan header dari API.
        siapkan(url, headers, Strategi.UrlHeader)?.let { r ->
            bacaBingkai(r, waktuMikro)?.let { return it }
        }
        return null
    }

    private fun bacaBingkai(r: MediaMetadataRetriever, waktuMikro: Long): Bitmap? {
        // Sinkronisasi ke bingkai kunci terdekat dulu (paling cepat & andal), lalu coba bingkai
        // paling dekat apa pun bila yang pertama kosong.
        return runCatching {
            r.getFrameAtTime(waktuMikro, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }.getOrNull() ?: runCatching {
            r.getFrameAtTime(waktuMikro, MediaMetadataRetriever.OPTION_CLOSEST)
        }.getOrNull()
    }

    /** Selalu sertakan User-Agent bergaya browser, walau API tidak mengirimnya. */
    private fun headerSiap(headers: Map<String, String>): Map<String, String> {
        val h = LinkedHashMap<String, String>()
        headers.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) h[k] = v }
        if (h.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            h["User-Agent"] = com.kyora.app.data.ApiConfig.STREAM_FALLBACK_USER_AGENT
        }
        return h
    }

    /** Siapkan (atau pakai ulang) retriever untuk sumber & strategi ini. */
    private fun siapkan(
        url: String,
        headers: Map<String, String>,
        strategi: Strategi,
    ): MediaMetadataRetriever? {
        if (retriever != null && sumberAktif == url && headerAktif == headers &&
            strategiAktif == strategi
        ) {
            return retriever
        }
        lepas()
        return runCatching {
            val r = MediaMetadataRetriever()
            when (strategi) {
                Strategi.MediaDataSource -> r.setDataSource(SumberOkHttp(url, headers, client))
                Strategi.UrlHeader -> r.setDataSource(url, headers)
                Strategi.None -> return null
            }
            retriever = r
            sumberAktif = url
            headerAktif = headers
            strategiAktif = strategi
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
        strategiAktif = Strategi.None
    }

    /** Bersihkan cache bingkai (dipakai saat pindah episode). */
    fun bersihkan() {
        cache.evictAll()
    }

    /**
     * Sumber data HTTP untuk [MediaMetadataRetriever], di atas OkHttp.
     *
     * Retriever memanggil [readAt] pada posisi byte yang diinginkan; kita membuka permintaan
     * `Range` dan membaca dari respons itu. Respons yang sama dipakai ulang selama pembacaan
     * berurutan, dan dibuka baru begitu posisi melompat (seek) — persis cara pemutar streaming
     * membaca berkas.
     *
     * [readAt] tidak pernah melempar: retriever menganggap pengecualian sebagai kerusakan berkas,
     * jadi kegagalan dikembalikan sebagai `-1`.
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
            if (position < 0) return -1
            runCatching {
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
            return -1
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
            // Total ukuran ada di "Content-Range: bytes start-end/total".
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
