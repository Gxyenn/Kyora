package com.kyora.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.util.concurrent.TimeUnit

/**
 * Mengunggah gambar ke layanan gambar publik (catbox.moe), lalu **hanya URL-nya** yang dipakai.
 *
 * Alasan memakai layanan unggah, bukan menyimpan berkasnya:
 *
 *  • **Database tetap ringan.** Percakapan diambil berkala; kalau gambarnya ikut disimpan di
 *    database, setiap pemuatan percakapan mengangkut berkas besar.
 *  • **Kuota backend tetap kecil.** Backend hanya menyimpan teks pendek (URL).
 *  • Gambar tampil dari CDN layanan itu, jadi aplikasi tidak perlu menjadi tempat penyimpanan.
 *
 * Ukuran berkas **tidak dibaca ke memori**: unggahan mengalir langsung dari pemilih berkas ke
 * jaringan ([writeTo]), sehingga berkas besar tidak membuat aplikasi kehabisan memori.
 *
 * catbox.moe dipakai karena bisa dipakai tanpa akun dan tanpa kunci API. Kalau layanan ini ingin
 * diganti, cukup ubah berkas ini — bagian aplikasi lain hanya tahu "ada fungsi yang mengembalikan
 * URL gambar".
 */
object ImageUpload {

    /** Batas ukuran satu berkas. Diumumkan juga di antarmuka supaya pengguna tahu sebelum memilih. */
    const val MAKS_BYTE: Long = 100L * 1024 * 1024

    /** Jumlah gambar yang boleh dilampirkan sekaligus dalam satu pesan. */
    const val MAKS_GAMBAR = 2

    private const val ENDPOINT = "https://catbox.moe/user/api.php"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            // Berkas besar butuh waktu; sisi tulis dan baca dilonggarkan.
            .writeTimeout(300, TimeUnit.SECONDS)
            .readTimeout(300, TimeUnit.SECONDS)
            .build()
    }

    /** Benar bila sebuah teks berbentuk URL gambar (dipakai untuk pesan lama sebelum ada penanda). */
    fun isImageUrl(text: String): Boolean {
        val t = text.trim().lowercase()
        if (!t.startsWith("http")) return false
        return listOf(".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp", ".heic")
            .any { t.substringBefore('?').endsWith(it) }
    }

    /** Ukuran berkas dari pemilih berkas, atau `-1` bila tidak diketahui. */
    fun sizeOf(context: Context, uri: Uri): Long {
        val resolver = context.contentResolver
        runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { fd ->
                if (fd.length >= 0) return fd.length
            }
        }
        // Jalur cadangan untuk penyedia berkas yang tidak memberi panjang lewat descriptor.
        runCatching {
            resolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(android.provider.OpenableColumns.SIZE)
                        if (idx >= 0 && !c.isNull(idx)) return c.getLong(idx)
                    }
                }
        }
        return -1L
    }

    /** Nama berkas yang wajar untuk diunggah (server butuh nama berakhiran gambar). */
    fun displayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val nama = c.getString(idx)
                            if (!nama.isNullOrBlank()) return nama
                        }
                    }
                }
        }
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val ext = when {
            mime.contains("png") -> "png"
            mime.contains("gif") -> "gif"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }
        return "kyora.$ext"
    }

    /**
     * Unggah gambar dan kembalikan URL-nya.
     *
     * Berkas dialirkan, bukan dibaca penuh ke memori, jadi berkas besar tetap aman.
     */
    suspend fun upload(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "image/jpeg"
            val nama = displayName(context, uri)
            val panjang = sizeOf(context, uri)

            if (panjang > MAKS_BYTE) {
                error("Gambar terlalu besar (${panjang / (1024 * 1024)} MB). Maksimal ${MAKS_BYTE / (1024 * 1024)} MB.")
            }

            val fileBody = object : RequestBody() {
                override fun contentType(): MediaType = mime.toMediaType()
                override fun contentLength(): Long = if (panjang > 0) panjang else -1L

                override fun writeTo(sink: BufferedSink) {
                    val input = resolver.openInputStream(uri) ?: error("Gambar tidak bisa dibaca")
                    input.use { stream ->
                        val source = stream.source()
                        val buffer = okio.Buffer()
                        var terkirim = 0L
                        while (true) {
                            val dibaca = source.read(buffer, 64 * 1024)
                            if (dibaca == -1L) break
                            sink.write(buffer, dibaca)
                            terkirim += dibaca
                            if (panjang > 0) onProgress((terkirim.toFloat() / panjang).coerceIn(0f, 1f))
                        }
                        sink.flush()
                    }
                }
            }

            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("reqtype", "fileupload")
                .addFormDataPart("fileToUpload", nama, fileBody)
                .build()

            val request = Request.Builder()
                .url(ENDPOINT)
                .header("User-Agent", "Kyora/1.0 (Android)")
                .post(body)
                .build()

            client.newCall(request).execute().use { res ->
                val text = res.body?.string().orEmpty().trim()
                if (!res.isSuccessful) error("Unggahan ditolak (HTTP ${res.code})")
                // Balasan yang sah hanyalah URL gambar; selain itu berarti layanan menolak.
                if (!text.startsWith("http")) {
                    error(text.ifBlank { "Layanan unggah tidak mengembalikan tautan" }.take(160))
                }
                onProgress(1f)
                text
            }
        }
    }
}
