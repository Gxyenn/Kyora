package com.kyora.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Mengunggah gambar ke **catbox.moe**, lalu hanya URL-nya yang ikut ke chat.
 *
 * Alasan memakai layanan unggah, bukan mengirim berkasnya ke database:
 *
 *  • **Database tetap ringan.** Satu foto bisa ratusan KB–beberapa MB; menyimpannya di tabel chat
 *    membuat setiap pemuatan percakapan (yang diambil berkala) ikut mengangkut gambar.
 *  • **Kuota backend tetap kecil.** Backend hanya menyimpan teks pendek (URL), bukan berkas.
 *  • **Gambar bisa tampil langsung** dari CDN catbox lewat pemuat gambar aplikasi.
 *
 * catbox.moe dipilih karena bisa dipakai **tanpa akun dan tanpa kunci API**: unggahan anonim
 * langsung menghasilkan URL tetap. Kalau suatu saat layanan ini ingin diganti, cukup ubah satu
 * tempat ini — sisa aplikasi hanya tahu "ada fungsi yang mengembalikan URL".
 */
object ImageUpload {

    /** Batas ukuran berkas yang diunggah — menjaga pemakaian data pengguna tetap wajar. */
    private const val MAKS_BYTE = 8L * 1024 * 1024

    private const val ENDPOINT = "https://catbox.moe/user/api.php"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    /** Apakah sebuah pesan berisi URL gambar (dipakai untuk memutuskan tampil sebagai gambar). */
    fun isImageUrl(text: String): Boolean {
        val t = text.trim().lowercase()
        if (!t.startsWith("http")) return false
        return listOf(".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp", ".heic")
            .any { t.substringBefore('?').endsWith(it) }
    }

    /**
     * Unggah gambar dari [uri] hasil pemilih berkas.
     *
     * Mengembalikan URL gambar, atau kegagalan dengan pesan yang bisa langsung ditampilkan.
     */
    suspend fun upload(context: Context, uri: Uri, name: String = "kyora.jpg"): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri) ?: "image/jpeg"
                val bytes = resolver.openInputStream(uri)?.use { input ->
                    // Baca bertahap supaya berkas besar ditolak lebih awal, bukan setelah habis memori.
                    val buffer = ByteArray(64 * 1024)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n <= 0) break
                        total += n
                        if (total > MAKS_BYTE) error("Gambar terlalu besar (maksimal 8 MB)")
                        out.write(buffer, 0, n)
                    }
                    out.toByteArray()
                } ?: error("Gambar tidak bisa dibaca")

                val body = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("reqtype", "fileupload")
                    .addFormDataPart(
                        "fileToUpload",
                        name,
                        bytes.toRequestBody(mime.toMediaType()),
                    )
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
                    text
                }
            }
        }
}
