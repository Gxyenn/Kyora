package com.kyora.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Pengunggah dan pengelola siklus media **100% di server Kyora sendiri** (`POST /media`).
 *
 * Tidak ada lagi unggahan ke Imgur atau catbox.moe: foto profil, GIF profil, background
 * (gambar/GIF/MP4), lampiran chat (Global, PB/pribadi, Clan), stiker (PNG/GIF/MP4), logo/banner
 * clan, foto masukan, ikon profil, dan bukti bayar semuanya disimpan langsung di server kita
 * sendiri.
 *
 * Pembersihan pintar dilakukan dua arah:
 *  • **Di server**: foto/background lama otomatis terhapus saat diganti berhasil; foto Chat Global
 *    otomatis terhapus saat pesannya keluar dari jendela tampil (50 pesan terbaru) atau dihapus;
 *    foto Chat PB tetap awet selama pesannya ada dan ikut terhapus saat pesan/percakapan dihapus.
 *  • **Di aplikasi**: saat pengguna membuang lampiran, membatalkan edit, mengganti draf, atau
 *    keluar dari layar sebelum menekan Kirim/Simpan, [hapusDiLatar] / [hapusSemuaDiLatar] langsung
 *    meminta server menghapus berkas yang batal dipakai tersebut.
 */
object ImageUpload {

    /** Semua media disimpan langsung di server Kyora sendiri. */
    enum class Tujuan { DATABASE }

    /** Selalu [Tujuan.DATABASE] (server Kyora sendiri). */
    fun tujuanMedia(@Suppress("UNUSED_PARAMETER") jenis: String): Tujuan = Tujuan.DATABASE

    /** Batas ukuran satu berkas di pemilih berkas. */
    const val MAKS_BYTE: Long = 10L * 1024 * 1024

    /** Background & GIF (termasuk MP4) wajib **di bawah 10 MB**. */
    const val MAKS_BACKGROUND_BYTE: Long = 10L * 1024 * 1024

    /** Jumlah gambar yang boleh dilampirkan sekaligus dalam satu pesan. */
    const val MAKS_GAMBAR = 3

    /** Sisi terpanjang setelah diperkecil untuk foto statis agar hemat kuota & penyimpanan. */
    const val MAKS_DIMENSI = 1024

    /** Mutu JPEG hasil kompresi. */
    private const val KUALITAS_JPEG = 80

    /**
     * Scope berumur proses aplikasi untuk permintaan pembersihan (`DELETE /media/<id>`).
     *
     * Sengaja tidak memakai `rememberCoroutineScope()` layar: saat pengguna keluar dari layar
     * dengan lampiran batal kirim, scope layar langsung dibatalkan oleh Compose — memakai scope
     * ini menjamin permintaan penghapusan tetap terkirim tuntas ke server.
     */
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val REGEX_UUID = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
    private val REGEX_MEDIA_URL = Regex(
        "/media/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})(?:\\.[a-z0-9]{2,5})?$",
        RegexOption.IGNORE_CASE,
    )

    /** Ekstrak UUID media dari URL `/media/<uuid>[.<ext>]` atau UUID polos; `null` bila bukan media server. */
    fun ekstrakMediaId(urlAtauId: String?): String? {
        val s = urlAtauId?.trim().orEmpty()
        if (s.isEmpty()) return null
        if (REGEX_UUID.matches(s)) return s.lowercase()
        val bersih = s.substringBefore('?').substringBefore('#')
        return REGEX_MEDIA_URL.find(bersih)?.groupValues?.getOrNull(1)?.lowercase()
    }

    /** Benar bila [url] adalah tautan media milik server Kyora sendiri (`/media/<uuid>`). */
    fun isMediaServer(url: String?): Boolean = ekstrakMediaId(url) != null

    /** Hapus satu media draf/batal di latar belakang tanpa memblokir UI (aman walau layar ditutup). */
    fun hapusDiLatar(cloud: KyoraCloud, url: String?) {
        val id = ekstrakMediaId(url) ?: return
        cleanupScope.launch { runCatching { cloud.hapusMedia(id) } }
    }

    /** Hapus banyak media draf/batal sekaligus di latar belakang (satu panggilan `POST /media/hapus`). */
    fun hapusSemuaDiLatar(cloud: KyoraCloud, urls: Collection<String>) {
        val ids = urls.mapNotNull { ekstrakMediaId(it) }.distinct()
        if (ids.isEmpty()) return
        cleanupScope.launch { runCatching { cloud.hapusMediaBatch(ids) } }
    }

    /** Benar bila sebuah teks berbentuk URL gambar (dipakai untuk pesan lama sebelum ada penanda). */
    fun isImageUrl(text: String): Boolean {
        val t = text.trim().lowercase()
        if (!t.startsWith("http")) return false
        val bersih = t.substringBefore('?')
        if (listOf(".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp", ".heic").any { bersih.endsWith(it) }) {
            return true
        }
        return isMediaServer(t) && !bersih.endsWith(".mp4")
    }

    /** Ukuran berkas dari pemilih berkas, atau `-1` bila tidak diketahui. */
    fun sizeOf(context: Context, uri: Uri): Long {
        val resolver = context.contentResolver
        runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { fd ->
                if (fd.length >= 0) return fd.length
            }
        }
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
            mime.contains("mp4") -> "mp4"
            else -> "jpg"
        }
        return "kyora.$ext"
    }

    /**
     * Putar [bmp] sesuai tag orientasi EXIF sumbernya. Tanpa ini foto kamera yang disimpan
     * "miring" (rotasi hanya ada di metadata) tampil terputar di pratinjau dan hasil potongan.
     */
    fun sesuaikanOrientasi(context: Context, uri: Uri, bmp: Bitmap?): Bitmap? {
        if (bmp == null) return null
        val derajat = runCatching {
            context.contentResolver.openInputStream(uri)?.use { masuk ->
                when (
                    android.media.ExifInterface(masuk).getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL,
                    )
                ) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
        if (derajat == 0f) return bmp
        val matriks = android.graphics.Matrix().apply { postRotate(derajat) }
        return runCatching {
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matriks, true)
        }.getOrDefault(bmp).also { if (it !== bmp) bmp.recycle() }
    }

    /** Ratakan gambar transparan (mis. PNG) di atas latar putih agar tidak jadi hitam saat jadi JPEG. */
    private fun ratakanKeLatarPutih(bmp: Bitmap): Bitmap {
        if (!bmp.hasAlpha()) return bmp
        val hasil = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(hasil).apply {
            drawColor(android.graphics.Color.WHITE)
            drawBitmap(bmp, 0f, 0f, null)
        }
        return hasil
    }

    /**
     * Perkecil dan kompres gambar statis sebelum dikirim (≤ 1024 px, JPEG mutu 80).
     */
    suspend fun compress(context: Context, uri: Uri): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver

            val ukuran = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, ukuran) }
            val lebar = ukuran.outWidth
            val tinggi = ukuran.outHeight
            if (lebar <= 0 || tinggi <= 0) error("Gambar tidak bisa dibaca")

            var sampel = 1
            while (max(lebar, tinggi) / (sampel * 2) >= MAKS_DIMENSI) sampel *= 2
            val opsi = BitmapFactory.Options().apply {
                inSampleSize = sampel
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val mentah = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opsi) }
                ?: error("Gambar tidak bisa dibaca")
            val asli = sesuaikanOrientasi(context, uri, mentah) ?: error("Gambar tidak bisa dibaca")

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

            val rata = ratakanKeLatarPutih(akhir)
            val keluaran = java.io.ByteArrayOutputStream()
            rata.compress(Bitmap.CompressFormat.JPEG, KUALITAS_JPEG, keluaran)
            listOf(asli, akhir, rata).distinct().forEach { b -> if (!b.isRecycled) b.recycle() }
            keluaran.toByteArray()
        }
    }

    /** Batas ukuran media server — selaras dengan `MEDIA_BATAS_BYTE` di backend. */
    fun batasMedia(jenis: String): Long = when (jenis.trim().lowercase()) {
        "bukti", "qris", "ikon" -> 4L * 1024 * 1024
        "stiker" -> 8L * 1024 * 1024
        else -> 10L * 1024 * 1024
    }

    /** Jenis media menurut magic bytes (JPEG, PNG, WebP, GIF, MP4). */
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
        if (b.size >= 6 && b[0] == 0x47.toByte() && b[1] == 0x49.toByte() && b[2] == 0x46.toByte() &&
            b[3] == 0x38.toByte() && (b[4] == 0x37.toByte() || b[4] == 0x39.toByte()) && b[5] == 0x61.toByte()
        ) {
            return "image/gif"
        }
        if (b.size >= 12 && b[4] == 0x66.toByte() && b[5] == 0x74.toByte() &&
            b[6] == 0x79.toByte() && b[7] == 0x70.toByte()
        ) {
            return "video/mp4"
        }
        return null
    }

    /** Baca isi berkas dari `Uri` dengan batas maksimum aman agar memori tidak meluap. */
    private fun bacaBytes(context: Context, uri: Uri, maksByte: Long, pesanBatas: String): ByteArray {
        return context.contentResolver.openInputStream(uri)?.use { masuk ->
            val keluar = java.io.ByteArrayOutputStream()
            val penampung = ByteArray(64 * 1024)
            while (true) {
                val n = masuk.read(penampung)
                if (n < 0) break
                keluar.write(penampung, 0, n)
                if (keluar.size().toLong() > maksByte) error(pesanBatas)
            }
            keluar.toByteArray()
        } ?: error("Berkas tidak bisa dibaca")
    }

    /**
     * Salin berkas pilihan pengguna ke cache aplikasi (streaming, dengan batas ukuran).
     *
     * Dipakai untuk GIF/MP4 yang baru diunggah ke server saat pengguna menekan Simpan: izin baca
     * `Uri` galeri bisa hilang sebelum itu, sedangkan salinan di cache selalu bisa dibaca dan
     * sekaligus menjadi pratinjau lokal. Pemanggil bertanggung jawab menghapus berkasnya.
     */
    suspend fun salinKeCache(
        context: Context,
        uri: Uri,
        ekstensi: String,
        maksByte: Long,
        pesanBatas: String,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val tujuan = File(context.cacheDir, "media_tertunda_${System.nanoTime()}.$ekstensi")
            try {
                val masuk = context.contentResolver.openInputStream(uri) ?: error("Berkas tidak bisa dibaca")
                masuk.use { sumber ->
                    tujuan.outputStream().use { keluar ->
                        val penampung = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            val n = sumber.read(penampung)
                            if (n < 0) break
                            total += n
                            if (total > maksByte) error(pesanBatas)
                            keluar.write(penampung, 0, n)
                        }
                    }
                }
            } catch (e: Throwable) {
                tujuan.delete()
                throw e
            }
            tujuan
        }
    }

    /** Kecilkan gambar statis sampai muat di [batas] byte, hasilnya JPEG. */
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

    /** Pastikan biner memakai MIME yang didukung dan muat di batas jenisnya. */
    private fun siapkanMedia(bytes: ByteArray, jenis: String): Pair<ByteArray, String> {
        val mime = mimeDariMagic(bytes) ?: error("Berkas bukan gambar JPEG/PNG/WebP/GIF atau video MP4 yang sah")
        val batas = batasMedia(jenis)
        if (bytes.size.toLong() <= batas) return bytes to mime
        if (mime == "image/gif" || mime == "video/mp4") {
            val mb = (batas / (1024 * 1024)).coerceAtLeast(1)
            error("Ukuran berkas melebihi batas $mb MB")
        }
        return jpegMuat(bytes, batas) to "image/jpeg"
    }

    /**
     * Unggah media **apa adanya** (GIF, MP4, atau gambar) ke server Kyora sendiri (`POST /media`).
     *
     * `jenis`: `"gif"`, `"video"`, atau `"image"`.
     * `kategori`: `X-Jenis` untuk kebijakan siklus hidup server (mis. `"background"`, `"avatar"`, `"clan"`).
     */
    suspend fun uploadMedia(
        context: Context,
        uri: Uri,
        jenis: String,
        cloud: KyoraCloud,
        kategori: String = "background",
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.05f)
            val batas = batasMedia(kategori)
            val mb = (batas / (1024 * 1024)).coerceAtLeast(1)
            if (jenis == "image") {
                // Gambar statis (mis. logo/banner clan): kompres agar ringan & tajam, kecuali GIF.
                val tipe = context.contentResolver.getType(uri).orEmpty().lowercase()
                val nama = displayName(context, uri).lowercase()
                if (tipe == "image/gif" || nama.endsWith(".gif")) {
                    val mentah = bacaBytes(context, uri, batas, "Ukuran berkas harus di bawah $mb MB")
                    val (siap, mime) = siapkanMedia(mentah, kategori)
                    onProgress(0.55f)
                    val tautan = cloud.uploadMedia(siap, mime, kategori)
                    onProgress(1f)
                    return@runCatching tautan
                }
                val bytes = compress(context, uri).getOrThrow()
                val (siap, mime) = siapkanMedia(bytes, kategori)
                onProgress(0.55f)
                val tautan = cloud.uploadMedia(siap, mime, kategori)
                onProgress(1f)
                return@runCatching tautan
            }
            val mentah = bacaBytes(context, uri, batas, "Ukuran berkas harus di bawah $mb MB")
            val (siap, mime) = siapkanMedia(mentah, kategori)
            onProgress(0.55f)
            val tautan = cloud.uploadMedia(siap, mime, kategori)
            onProgress(1f)
            tautan
        }
    }

    /**
     * Unggah **berkas media jadi** (hasil potong layar atur foto/background) langsung ke server Kyora.
     */
    suspend fun uploadMediaBerkas(
        file: File,
        jenis: String,
        cloud: KyoraCloud,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.1f)
            val (bytes, mime) = siapkanMedia(file.readBytes(), jenis)
            onProgress(0.55f)
            val tautan = cloud.uploadMedia(bytes, mime, jenis)
            onProgress(1f)
            tautan
        }
    }

    /** Unggah stiker jadi (PNG transparan) langsung ke server Kyora (`X-Jenis: stiker`). */
    suspend fun uploadStiker(png: ByteArray, cloud: KyoraCloud): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val (siap, mime) = siapkanMedia(png, "stiker")
            cloud.uploadMedia(siap, mime, "stiker")
        }
    }

    /** Unggah stiker bergerak (GIF atau MP4, maks 8 MB) langsung ke server Kyora (`X-Jenis: stiker`). */
    suspend fun uploadStikerBergerak(
        context: Context,
        uri: Uri,
        video: Boolean,
        cloud: KyoraCloud,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val batas = batasMedia("stiker")
            val bytes = bacaBytes(context, uri, batas, "Ukuran stiker maksimal 8 MB")
            val mime = mimeDariMagic(bytes) ?: error(
                if (video) "Berkas bukan video MP4 yang sah" else "Berkas bukan GIF yang sah",
            )
            if (video && mime != "video/mp4") error("Format video stiker harus MP4")
            if (!video && mime != "image/gif") error("Format stiker bergerak harus GIF")
            cloud.uploadMedia(bytes, mime, "stiker")
        }
    }

    /** Unggah **foto profil** ke server Kyora (`POST /media`, jenis `avatar`). */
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
     * Unggah **bukti bayar Premium** ke server Kyora (`POST /media`, jenis `bukti`, batas 4 MiB).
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
            val mentah = bacaBytes(context, uri, 20L * 1024 * 1024, "Berkas terlalu besar")
            val (bytes, mime) = siapkanMedia(mentah, "bukti")
            onProgress(0.5f)
            val tautan = cloud.uploadMedia(bytes, mime, "bukti")
            onProgress(1f)
            tautan
        }
    }

    /**
     * Unggah gambar (atau GIF animasi) ke server Kyora untuk chat, masukan, atau ikon profil.
     *
     *  • GIF diunggah apa adanya (maks batas jenis) supaya animasinya tidak berubah jadi gambar diam.
     *  • Foto statis diperkecil dulu (≤ 1024 px, JPEG) supaya cepat dan hemat ruang server.
     */
    suspend fun upload(
        context: Context,
        uri: Uri,
        cloud: KyoraCloud,
        jenis: String = "lain",
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.05f)
            val tipe = context.contentResolver.getType(uri).orEmpty().lowercase()
            val nama = displayName(context, uri).lowercase()
            if (tipe == "image/gif" || nama.endsWith(".gif")) {
                val batas = batasMedia(jenis)
                val mb = (batas / (1024 * 1024)).coerceAtLeast(1)
                val mentah = bacaBytes(context, uri, batas, "Ukuran GIF maksimal $mb MB")
                val (siap, mime) = siapkanMedia(mentah, jenis)
                onProgress(0.55f)
                val tautan = cloud.uploadMedia(siap, mime, jenis)
                onProgress(1f)
                return@runCatching tautan
            }
            val bytes = compress(context, uri).getOrThrow()
            val (siap, mime) = siapkanMedia(bytes, jenis)
            onProgress(0.55f)
            val tautan = cloud.uploadMedia(siap, mime, jenis)
            onProgress(1f)
            tautan
        }
    }
}
