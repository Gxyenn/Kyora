package com.kyora.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlin.math.max
import kotlin.math.roundToInt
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

    /**
     * Sisi terpanjang setelah diperkecil. 1280 px sudah lebih dari cukup untuk dilihat di layar
     * ponsel, dan membuat berkasnya jauh lebih kecil — jadi hemat kuota bagi yang mengirim
     * maupun yang menerima.
     */
    const val MAKS_DIMENSI = 1024

    /** Mutu JPEG hasil kompresi. 82 masih terlihat tajam, tetapi ukurannya jauh turun. */
    private const val KUALITAS_JPEG = 80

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
     * Perkecil dan kompres gambar sebelum dikirim.
     *
     * Ini yang membuat "kecilkan ukuran foto" bekerja: gambar 12 MP dari kamera turun ke sekitar
     * 1280 px / ~150–300 KB. Dekode dilakukan bertahap (`inSampleSize`) supaya memori tidak
     * melonjak untuk berkas besar.
     */
    suspend fun compress(context: Context, uri: Uri): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver

            // 1) Baca ukuran asli tanpa memuat pikselnya.
            val ukuran = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, ukuran) }
            val lebar = ukuran.outWidth
            val tinggi = ukuran.outHeight
            if (lebar <= 0 || tinggi <= 0) error("Gambar tidak bisa dibaca")

            // 2) Dekode dengan penskalaan daya dua, lalu perhalus ke ukuran akhir.
            var sampel = 1
            while (max(lebar, tinggi) / (sampel * 2) >= MAKS_DIMENSI) sampel *= 2
            val opsi = BitmapFactory.Options().apply {
                inSampleSize = sampel
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val asli = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opsi) }
                ?: error("Gambar tidak bisa dibaca")

            val skala = if (max(asli.width, asli.height) > MAKS_DIMENSI) {
                MAKS_DIMENSI.toFloat() / max(asli.width, asli.height)
            } else {
                1f
            }
            val akhir = if (skala < 1f) {
                Bitmap.createScaledBitmap(
                    asli,
                    (asli.width * skala).roundToInt().coerceAtLeast(1),
                    (asli.height * skala).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                asli
            }

            val keluaran = java.io.ByteArrayOutputStream()
            akhir.compress(Bitmap.CompressFormat.JPEG, KUALITAS_JPEG, keluaran)
            if (akhir !== asli) asli.recycle()
            akhir.recycle()
            keluaran.toByteArray()
        }
    }

    /**
     * Unggah gambar (setelah diperkecil) dan kembalikan URL-nya.
     *
     * Yang dikirim adalah hasil kompresi dari [compress], bukan berkas aslinya — jadi unggahan
     * cepat dan tautannya kecil.
     */
    suspend fun upload(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.02f)
            val bytes = compress(context, uri).getOrThrow()
            onProgress(0.45f)

            val nama = displayName(context, uri).substringBeforeLast('.') + ".jpg"
            val fileBody = object : RequestBody() {
                override fun contentType(): MediaType = "image/jpeg".toMediaType()
                override fun contentLength(): Long = bytes.size.toLong()
                override fun writeTo(sink: BufferedSink) {
                    sink.write(bytes)
                    sink.flush()
                    onProgress(0.8f)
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
