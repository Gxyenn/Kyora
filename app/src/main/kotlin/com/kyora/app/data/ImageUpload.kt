package com.kyora.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Mengunggah gambar ke **Supabase Storage milik Kyora sendiri** (bucket `media`), lalu hanya
 * URL publiknya yang dipakai.
 *
 * Kenapa bukan layanan pihak ketiga lagi:
 *
 *  • **Permanen.** Sebelumnya gambar dititipkan ke catbox.moe, dan berkasnya sesekali hilang
 *    setelah beberapa hari — foto profil dan lampiran obrolan jadi rusak sendiri. Storage
 *    Supabase tidak menghapus objek, jadi tautannya aman dipakai selamanya.
 *  • **Satu tempat.** Kredensial database dan berkas media ada di project yang sama, tidak ada
 *    layanan tambahan yang harus dijaga.
 *  • **Database tetap ringan.** Yang disimpan tetap hanya URL pendek; gambar dilayani CDN
 *    Supabase, bukan aplikasi.
 *
 * Ukuran berkas **tidak dibaca utuh ke memori** sebelum dikompres: gambar didekode bertahap lalu
 * dikompres, dan hasilnya (≤ ~300 KB) dikirim sebagai base64 ke `POST /upload` di backend.
 *
 * Pengunggahan **butuh login** — sama seperti komentar dan sinkronisasi akun. Tanpa backend
 * terkonfigurasi, fungsi ini mengembalikan pesan yang jelas, bukan gagal diam-diam.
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

    /** Mutu JPEG hasil kompresi. 80 masih terlihat tajam, tetapi ukurannya jauh turun. */
    private const val KUALITAS_JPEG = 80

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

    /** Nama berkas yang wajar untuk diunggah. */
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
     * 1024 px / ~150–300 KB. Dekode dilakukan bertahap (`inSampleSize`) supaya memori tidak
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
     * Unggah gambar (setelah diperkecil) ke backend dan kembalikan URL publiknya.
     *
     * Yang dikirim adalah hasil kompresi dari [compress], dikodekan base64 lalu dikirim sebagai
     * JSON `{ data, name }` ke `POST /upload`. Header identitas (token Google) dititipkan oleh
     * [cloud] agar backend mengenali pengirimnya.
     */
    suspend fun upload(
        context: Context,
        uri: Uri,
        cloud: KyoraCloud,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.02f)
            val bytes = compress(context, uri).getOrThrow()
            onProgress(0.4f)

            val nama = displayName(context, uri).substringBeforeLast('.') + ".jpg"
            val muatan = JSONObject()
                .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
                .put("name", nama)

            onProgress(0.6f)
            val hasil = cloud.uploadGambar(muatan)
            onProgress(1f)
            hasil
        }
    }
}
