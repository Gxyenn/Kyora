package com.kyora.app.player

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Pengambil **bingkai video** untuk pratinjau geser pada progress bar.
 *
 * Cara kerjanya: waktu target dibulatkan ke blok [BUCKET_MS] (mis. tiap 4 detik), lalu bingkai
 * pada blok itu diambil sekali dari berkas video dan **disimpan di cache**. Jadi menggeser maju
 * mundur pada rentang yang sama tidak memuat ulang bingkai berulang kali, dan geseran terasa
 * mulus.
 *
 * Yang diambil adalah frame sinkron terdekat ([MediaMetadataRetriever.OPTION_CLOSEST_SYNC]) —
 * jauh lebih cepat daripada frame persis, dan sudah cukup untuk pratinjau berukuran kecil.
 *
 * Semua pekerjaan berat dilakukan di thread IO, dan `MediaMetadataRetriever` diakses satu per
 * satu (tidak thread-safe), jadi tidak ada tabrakan saat pengguna menggeser cepat.
 */
object SeekThumbnailer {

    /** Satu bingkai mewakili rentang waktu ini; makin kecil makin presisi tetapi makin sering ambil. */
    private const val BUCKET_MS = 4_000L

    /** Lebar bingkai pratinjau. Kecil saja supaya hemat memori dan cepat. */
    private const val LEBAR = 208

    private val kunci = Mutex()
    private val cache = object : LruCache<String, Bitmap>(56) {}

    private var retriever: MediaMetadataRetriever? = null
    private var sumberAktif: String? = null
    private var headerAktif: Map<String, String> = emptyMap()

    /**
     * Bingkai untuk [timeMs], atau `null` bila tidak bisa diambil (mis. server menolak atau
     * berkas belum siap). Pemanggil cukup menampilkan penanda waktu tanpa gambar.
     */
    suspend fun frame(
        url: String,
        headers: Map<String, String>,
        timeMs: Long,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank() || timeMs < 0) return@withContext null
        val bucket = (timeMs / BUCKET_MS) * BUCKET_MS
        val kunciCache = "$url|$bucket|${headers.hashCode()}"
        cache.get(kunciCache)?.let { return@withContext it.asImageBitmap() }

        kunci.withLock {
            // Cek ulang di dalam kunci: permintaan lain mungkin sudah mengisinya.
            cache.get(kunciCache)?.let { return@withContext it.asImageBitmap() }
            val r = siapkan(url, headers) ?: return@withContext null
            val bingkai = runCatching {
                r.getFrameAtTime(bucket * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull() ?: return@withContext null
            val kecil = runCatching { perkecil(bingkai) }.getOrDefault(bingkai)
            cache.put(kunciCache, kecil)
            kecil.asImageBitmap()
        }
    }

    /** Siapkan (atau pakai ulang) retriever untuk sumber ini. */
    private fun siapkan(url: String, headers: Map<String, String>): MediaMetadataRetriever? {
        if (retriever != null && sumberAktif == url && headerAktif == headers) return retriever
        lepas()
        return runCatching {
            val r = MediaMetadataRetriever()
            if (headers.isEmpty()) r.setDataSource(url) else r.setDataSource(url, headers)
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

    /** Lepaskan retriever (dipanggil saat pemutar ditutup) supaya tidak menahan berkas/jaringan. */
    fun lepas() {
        runCatching { retriever?.release() }
        retriever = null
        sumberAktif = null
        headerAktif = emptyMap()
    }
}
