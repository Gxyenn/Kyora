package com.kyora.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import java.io.File
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Mengunggah gambar ke **layanan gambar publik** (Imgur, dengan catbox.moe sebagai cadangan),
 * lalu hanya URL publiknya yang dipakai.
 *
 * Pola ini yang paling hemat untuk Kyora:
 *
 *  • **Kuota server Kyora tidak tersentuh.** Foto 3–5 MB dari kamera dikompres di ponsel
 *    (≤ 1024 px, ~150–300 KB) lalu langsung ke CDN — storage backend tidak ikut terisi,
 *    jadi tetap lega meski penggunanya banyak dan rajin kirim foto.
 *  • **Database hanya menyimpan URL.** Tidak ada berkas gambar, tidak pun base64, yang
 *    masuk ke tabel mana pun. Semua yang tersimpan di database hanyalah alamat gambar —
 *    misalnya `https://i.imgur.com/abc123.jpg` — sehingga tabel tetap ramping dan murah.
 *  • **Permanen.** Gambar Imgur tidak kedaluwarsa dan tidak terhapus setelah diunduh.
 *  • **Tanpa akun.** Cukup Client-ID publik (penanda aplikasi, bukan kredensial), sama seperti
 *    ribuan aplikasi lain yang mengunggah anonim.
 *
 * ## Dua layanan, bukan satu
 *
 * Kalau hanya satu layanan, semua unggahan mati bersama saat layanan itu sedang ada
 * masalah (kuota, masalah jaringan, atau gangguan layanan). Karena itu ada **dua**:
 *
 *  1. **Imgur** — dicoba lebih dulu. Permanen dan sudah terbukti bekerja.
 *  2. **catbox.moe** — dicoba kalau Imgur gagal. Tidak perlu kunci API, tapi berkas
 *     di sana bisa hilang setelah lama tidak diakses, jadi hanya dipakai sebagai cadangan.
 *
 * Urutannya tidak pernah berubah: Imgur dulu, catbox sebagai jaring pengaman. Dengan
 * begitu foto profil dan lampiran chat tetap punya tempat yang awet, dan tetap ada
 * cadangan kalau satu layanan sedang tidak bisa dipakai.
 */
object ImageUpload {

    /**
     * Tujuan penyimpanan menurut **kebijakan media hibrida** Kyora:
     *
     *  • [Tujuan.DATABASE] — avatar, bukti transfer/TRX, dan gambar QRIS (lewat `POST /media`).
     *  • [Tujuan.LUAR] — chat global, gift, background profil, stiker, serta apa pun yang tidak
     *    terdaftar. Media ini diunggah ke Imgur dengan catbox.moe sebagai cadangan.
     *
     * Satu fungsi [tujuanMedia] menjadi sumber kebenaran di sisi aplikasi; backend punya
     * `tujuanMedia` sendiri di `backend/server/index.ts` dengan aturan yang sama.
     */
    enum class Tujuan { DATABASE, LUAR }

    /**
     * Kebijakan media terpusat untuk APK.
     *
     * `avatar-gif` sengaja **tidak** termasuk DB: `POST /media` hanya menerima JPEG/PNG/WebP
     * statis, sedangkan avatar GIF harus tetap bergerak. GIF avatar karena itu tetap ke Imgur
     * (pengecualian yang didokumentasikan di README).
     */
    fun tujuanMedia(jenis: String): Tujuan = when (jenis.trim().lowercase()) {
        "avatar", "bukti", "qris" -> Tujuan.DATABASE
        else -> Tujuan.LUAR
    }

    /**
     * Client-ID publik (anonim) milik aplikasi ini. Ini **bukan** rahasia — Imgur anonim hanya
     * memakainya sebagai penanda aplikasi, nilainya memang ikut terbaca di dalam APK.
     */
    private const val IMGUR_CLIENT_ID = "546c25a59c58ad7"
    private const val IMGUR_UPLOAD = "https://api.imgur.com/3/image"
    private const val IMGUR_UPLOAD_VIDEO = "https://api.imgur.com/3/upload"

    /**
     * Layanan cadangan. Catbox tidak memakai kunci API — cukup kirim berkas sebagai
     * `multipart/form-data` dengan `reqtype=fileupload`, dan balasannya adalah URL polos.
     */
    private const val CATBOX_UPLOAD = "https://catbox.moe/user/api.php"

    /** Batas ukuran satu berkas. Diumumkan juga di antarmuka supaya pengguna tahu sebelum memilih. */
    const val MAKS_BYTE: Long = 100L * 1024 * 1024

    /** Background (termasuk GIF/MP4) wajib **di bawah 10 MB**. */
    const val MAKS_BACKGROUND_BYTE: Long = 10L * 1024 * 1024

    /** Jumlah gambar yang boleh dilampirkan sekaligus dalam satu pesan. */
    const val MAKS_GAMBAR = 3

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
     * Unggah gambar (setelah diperkecil) ke Imgur dan kembalikan URL publiknya.
     *
     * Jalur ini dipakai lampiran **chat global**, **stiker**, **gift**, **background**, dan foto
     * masukan — semuanya bertujuan layanan luar. Foto profil dan bukti bayar Premium memakai
     * database lewat [uploadFotoProfil], [uploadMediaBerkas], dan [uploadBukti].
     */
    /**
     * Unggah background **apa adanya** — dipakai untuk GIF dan MP4 supaya animasinya tidak
     * berubah menjadi gambar diam. Batasnya di bawah 10 MB; gambar statis tetap lewat
     * pemotongan & kompresi terpisah.
     *
     * `jenis`: `"gif"`, `"video"`, atau `"image"`.
     */
    suspend fun uploadMedia(
        context: Context,
        uri: Uri,
        jenis: String,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.05f)
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Berkas tidak bisa dibaca")
            if (bytes.size.toLong() >= MAKS_BACKGROUND_BYTE) {
                error("Ukuran background harus di bawah 10 MB")
            }

            val mime = when (jenis) {
                "gif" -> "image/gif"
                "video" -> context.contentResolver.getType(uri)?.takeIf { it.startsWith("video/") }
                    ?: "video/mp4"
                else -> context.contentResolver.getType(uri) ?: "image/jpeg"
            }
            val ext = when (jenis) {
                "gif" -> "gif"
                "video" -> "mp4"
                else -> "jpg"
            }
            val body = bytes.toRequestBody(mime.toMediaType())
            onProgress(0.5f)
            unggahDenganCadangan(body, "kyora_bg_${System.currentTimeMillis()}.$ext", onProgress)
        }
    }

    /**
     * Unggah **berkas jadi** (mis. hasil potongan layar atur foto). Isinya sudah JPEG
     * siap kirim, jadi tidak lewat [compress] lagi.
     */
    suspend fun uploadFile(
        file: File,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.15f)
            val body = file.asRequestBody("image/jpeg".toMediaType())
            onProgress(0.45f)
            val link = unggahDenganCadangan(body, file.name, onProgress)
            onProgress(1f)
            link
        }
    }

    /** Unggah stiker jadi (PNG, supaya bagian transparannya tetap transparan). */
    suspend fun uploadStiker(png: ByteArray): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            unggahDenganCadangan(
                png.toRequestBody("image/png".toMediaType()),
                "kyora_stiker_${System.currentTimeMillis()}.png",
                onProgress = {},
            )
        }
    }

    /**
     * Unggah stiker bergerak (GIF atau MP4 bersuara): Imgur dulu, catbox bila gagal.
     */
    suspend fun uploadStikerBergerak(context: Context, uri: Uri, video: Boolean): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { masuk ->
                    val keluar = java.io.ByteArrayOutputStream()
                    val penampung = ByteArray(64 * 1024)
                    while (true) {
                        val n = masuk.read(penampung)
                        if (n < 0) break
                        keluar.write(penampung, 0, n)
                        if (keluar.size() > 8 * 1024 * 1024) error("Ukuran stiker maksimal 8 MB")
                    }
                    keluar.toByteArray()
                } ?: error("Berkas tidak bisa dibaca")
                val nama = "kyora_stiker_${System.currentTimeMillis()}"
                if (video) {
                    unggahDenganCadangan(bytes.toRequestBody("video/mp4".toMediaType()), "$nama.mp4", onProgress = {}, video = true)
                } else {
                    unggahDenganCadangan(bytes.toRequestBody("image/gif".toMediaType()), "$nama.gif", onProgress = {})
                }
            }
        }

    /* ------------------------------------------------- media di database Kyora ---- */

    /**
     * Batas ukuran media DB — harus sama dengan `MEDIA_BATAS_BYTE` di backend.
     * Background tidak lagi lewat sini: batas 10 MB lamanya tetap berlaku di jalur luar.
     */
    fun batasMedia(jenis: String): Long = when (jenis.trim().lowercase()) {
        "avatar" -> 2L * 1024 * 1024
        "bukti", "qris" -> 4L * 1024 * 1024
        else -> 10L * 1024 * 1024
    }

    /** Jenis gambar menurut magic bytes (bukan ekstensi/nama berkas). */
    private fun mimeDariMagic(b: ByteArray): String? {
        if (b.size >= 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte()) {
            return "image/jpeg"
        }
        if (b.size >= 8 && b[0] == 0x89.toByte() && b[1] == 0x50.toByte() && b[2] == 0x4E.toByte() &&
            b[3] == 0x47.toByte() && b[4] == 0x0D.toByte() && b[5] == 0x0A.toByte() &&
            b[6] == 0x1A.toByte() && b[7] == 0x0A.toByte()
        ) {
            return "image/png"
        }
        if (b.size >= 12 && b[0] == 0x52.toByte() && b[1] == 0x49.toByte() && b[2] == 0x46.toByte() &&
            b[3] == 0x46.toByte() && b[8] == 0x57.toByte() && b[9] == 0x45.toByte() &&
            b[10] == 0x42.toByte() && b[11] == 0x50.toByte()
        ) {
            return "image/webp"
        }
        return null
    }

    /** Kecilkan gambar sampai muat di [batas] byte, hasilnya JPEG. */
    private fun jpegMuat(b: ByteArray, batas: Long): ByteArray {
        val asli = BitmapFactory.decodeByteArray(b, 0, b.size) ?: error("Gambar tidak bisa dibaca")
        var kerja = asli
        var mutu = 85
        try {
            while (true) {
                val keluar = java.io.ByteArrayOutputStream()
                kerja.compress(Bitmap.CompressFormat.JPEG, mutu, keluar)
                val hasil = keluar.toByteArray()
                if (hasil.size.toLong() <= batas) return hasil
                if (mutu > 60) {
                    mutu -= 15
                    continue
                }
                if (max(kerja.width, kerja.height) <= 480) {
                    error("Gambar tetap terlalu besar setelah diperkecil. Pilih gambar lain.")
                }
                val baru = Bitmap.createScaledBitmap(
                    kerja,
                    (kerja.width * 0.7f).roundToInt().coerceAtLeast(1),
                    (kerja.height * 0.7f).roundToInt().coerceAtLeast(1),
                    true,
                )
                if (kerja !== asli) kerja.recycle()
                kerja = baru
                mutu = 80
            }
        } finally {
            if (kerja !== asli) kerja.recycle()
            asli.recycle()
        }
    }

    /** Pastikan biner memakai MIME yang didukung dan muat di kuota jenisnya. */
    private fun siapkanMedia(bytes: ByteArray, jenis: String): Pair<ByteArray, String> {
        val mime = mimeDariMagic(bytes) ?: error("Berkas bukan gambar JPEG/PNG/WebP")
        val batas = batasMedia(jenis)
        return if (bytes.size.toLong() <= batas) bytes to mime else jpegMuat(bytes, batas) to "image/jpeg"
    }

    /**
     * Unggah **foto profil** ke database Kyora (`POST /media`, jenis `avatar`).
     *
     * Foto diperkecil & dikompres dulu (≤ 1024 px, JPEG) sehingga jauh di bawah batas 2 MiB.
     * Yang dikembalikan adalah URL internal `/media/<id>` — bukan lagi tautan Imgur/catbox.
     */
    suspend fun uploadFotoProfil(
        context: Context,
        uri: Uri,
        cloud: KyoraCloud,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.05f)
            val bytes = compress(context, uri).getOrThrow()
            onProgress(0.5f)
            val tautan = cloud.uploadMedia(bytes, "image/jpeg", "avatar")
            onProgress(1f)
            tautan
        }
    }

    /**
     * Unggah **bukti bayar Premium** ke database (`POST /media`, jenis `bukti`, batas 4 MiB).
     * Tangkapan layar PNG dibiarkan apa adanya bila sudah muat supaya teksnya tetap tajam.
     */
    suspend fun uploadBukti(
        context: Context,
        uri: Uri,
        cloud: KyoraCloud,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.05f)
            val mentah = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Berkas tidak bisa dibaca")
            val (bytes, mime) = siapkanMedia(mentah, "bukti")
            onProgress(0.5f)
            val tautan = cloud.uploadMedia(bytes, mime, "bukti")
            onProgress(1f)
            tautan
        }
    }

    /**
     * Unggah **berkas media jadi** (hasil potong layar atur foto/background).
     *
     * Tujuan dipilih otomatis lewat [tujuanMedia]:
     *  • `avatar` → database (`POST /media`, batas 2 MiB, diperkecil bila perlu).
     *  • `background` dan jenis lain → layanan luar (Imgur → catbox), memakai batas lama 10 MB.
     *
     * Pemanggil tidak perlu tahu bedanya; hasilnya tetap URL yang bisa langsung disimpan.
     */
    suspend fun uploadMediaBerkas(
        file: File,
        jenis: String,
        cloud: KyoraCloud,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (tujuanMedia(jenis) == Tujuan.LUAR) {
                // Hasil potong selalu JPEG siap kirim — tidak perlu kompresi ulang.
                onProgress(0.1f)
                return@runCatching uploadFile(file, onProgress).getOrThrow()
            }
            onProgress(0.1f)
            val (bytes, mime) = siapkanMedia(file.readBytes(), jenis)
            onProgress(0.5f)
            val tautan = cloud.uploadMedia(bytes, mime, jenis)
            onProgress(1f)
            tautan
        }
    }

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
            val body = bytes.toRequestBody("image/jpeg".toMediaType())

            onProgress(0.6f)
            val tautan = unggahDenganCadangan(body, nama, onProgress)
            onProgress(1f)
            tautan
        }
    }

    /**
     * Unggah ke layanan gambar, dengan cadangan otomatis.
     *
     * Urutan: **Imgur dulu** (permanen), lalu **catbox.moe** kalau Imgur gagal.
     *
     * Kenapa bukan sebaliknya? Karena berkas catbox tanpa `userhash` bisa dihapus setelah
     * lama tidak diakses — dan foto profil yang hilang setelah berbulan-bulan jauh lebih
     * mengganggu daripada foto yang gagal diunggah sekali. Catbox tetap berguna sebagai
     * jaring pengaman saat Imgur sedang bermasalah, tapi bukan tempat utama.
     *
     * Kalau **semua** layanan gagal, galat yang dilempar menyebut alasan kegagalan
     *Imgur (lebih informatif) beserta catatan bahwa cadangan juga gagal.
     */
    private suspend fun unggahDenganCadangan(
        body: RequestBody,
        namaBerkas: String,
        onProgress: (Float) -> Unit,
        video: Boolean = false,
    ): String {
        val hasilImgur = runCatching { unggahKeImgur(body, namaBerkas, video) }
        if (hasilImgur.isSuccess) return hasilImgur.getOrThrow()

        val galatImgur = hasilImgur.exceptionOrNull()

        // Sedang berpindah ke layanan cadangan — beri tahu agar progres tidak terasa macet.
        onProgress(0.55f)

        val hasilCatbox = runCatching { unggahKeCatbox(body, namaBerkas) }
        if (hasilCatbox.isSuccess) return hasilCatbox.getOrThrow()

        val galatCatbox = hasilCatbox.exceptionOrNull()
        error(
            "Gagal mengunggah gambar. " +
                "Imgur: ${galatImgur?.message ?: "tidak diketahui"}. " +
                "Cadangan catbox: ${galatCatbox?.message ?: "tidak diketahui"}."
        )
    }

    /** Unggah ke Imgur (anonim). Balasannya JSON; tautannya ada di `data.link`. */
    private suspend fun unggahKeImgur(body: RequestBody, namaBerkas: String, video: Boolean = false): String {
        val badan = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(if (video) "video" else "image", namaBerkas, body)
            .apply { if (video) addFormDataPart("disable_audio", "0") }
            .build()
        val permintaan = Request.Builder()
            .url(if (video) IMGUR_UPLOAD_VIDEO else IMGUR_UPLOAD)
            .header("Authorization", "Client-ID $IMGUR_CLIENT_ID")
            .post(badan)
            .build()
        val respons = client.newCall(permintaan).execute()
        return respons.use {
            val teks = it.body?.string().orEmpty()
            if (!it.isSuccessful) {
                // Imgur menjelaskan penolakannya di `data.error` — teruskan supaya pengguna
                // tahu sebabnya, bukan sekadar "gagal".
                val pesan = runCatching {
                    JSONObject(teks).optJSONObject("data")?.optString("error")
                }.getOrNull()
                error(pesan?.takeIf { p -> p.isNotBlank() } ?: "Imgur menolak unggahan (${it.code})")
            }
            val data = JSONObject(teks).optJSONObject("data")
            // Video yang masih diproses bisa belum punya tautan lengkap; susun dari id-nya.
            val id = data?.optString("id").orEmpty()
            val tautan = if (video && id.isNotBlank()) {
                "https://i.imgur.com/$id.mp4"
            } else {
                data?.optString("link").orEmpty()
            }
            if (tautan.isBlank()) error("Imgur tidak mengembalikan tautan gambar")
            tautan
        }
    }

    /**
     * Unggah ke catbox.moe (tanpa kunci API).
     *
     * Yang berbeda dari Imgur: catbox tidak pakai header Client-ID, dan balasannya
     * **URL polos** — bukan JSON. Jadi responsnya dibaca apa adanya, lalu dicek apakah
     * memang berbentuk alamat gambar.
     */
    private suspend fun unggahKeCatbox(body: RequestBody, namaBerkas: String): String {
        val badan = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("reqtype", "fileupload")
            .addFormDataPart("fileToUpload", namaBerkas, body)
            .build()
        val permintaan = Request.Builder()
            .url(CATBOX_UPLOAD)
            .post(badan)
            .build()
        val respons = client.newCall(permintaan).execute()
        return respons.use {
            val teks = it.body?.string().orEmpty().trim()
            if (!it.isSuccessful) {
                error("Catbox menolak unggahan (${it.code})")
            }
            // Catbox mengembalikan URL polos; kalau isinya pesan galat, itu tetap galat.
            val tautan = teks.takeIf { t -> t.startsWith("http") } ?: ""
            if (tautan.isBlank()) {
                error("Catbox tidak mengembalikan tautan gambar${if (teks.isNotBlank()) ": $teks" else ""}")
            }
            tautan
        }
    }
}
