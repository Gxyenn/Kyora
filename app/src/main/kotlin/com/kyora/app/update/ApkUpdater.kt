package com.kyora.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Mengunduh dan memasang APK pembaruan dari GitHub Release.
 *
 * Yang perlu diketahui soal batas platform Android — supaya tidak ada janji yang tidak bisa
 * ditepati:
 *
 *  • **Unduhan bisa dikendalikan sepenuhnya oleh aplikasi** (progres, lanjut di latar, ulang).
 *  • **Dialog izin pemasangan milik sistem** tidak bisa dilewati. Android mewajibkan pengguna
 *    menekan "Pasang" di dialog itu — ini pengaman OS, bukan sesuatu yang bisa dihilangkan
 *    aplikasi mana pun. Yang bisa dilakukan Kyora: membuka dialog itu otomatis begitu unduhan
 *    selesai, dan menahan aplikasi di layar pembaruan sampai selesai.
 *
 * Karena itu layar pembaruan di Kyora bersifat **wajib** (tanpa tombol tutup) bila rilis
 * ditandai wajib, dan menyediakan tombol "Buka izin pemasangan" kalau Android belum
 * mengizinkan (versi baru Android mematikan izin itu secara bawaan).
 */
object ApkUpdater {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            // Rilis APK bisa puluhan MB; sisi baca perlu waktu lebih longgar dari permintaan biasa.
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /** Berkas tujuan di penyimpanan **internal** aplikasi: tidak butuh izin apa pun. */
    private fun targetFile(context: Context, version: String): File {
        val dir = File(context.filesDir, "update").apply { mkdirs() }
        val safe = version.ifBlank { "latest" }.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(dir, "Kyora-$safe.apk")
    }

    /**
     * Unduh APK rilis. [onProgress] menerima 0f..1f (tidak dipanggil bila ukuran tak diketahui).
     *
     * Unduhan memakai [OkHttpClient] yang sama seperti pemutar, jadi koneksi lambat tidak
     * menyebabkan timeout seperti pada unduhan biasa.
     */
    suspend fun download(
        context: Context,
        url: String,
        version: String,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val file = targetFile(context, version)
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.android.package-archive")
                .header("User-Agent", "Kyora/Android")
                .build()

            client.newCall(request).execute().use { res ->
                if (!res.isSuccessful) error("Unduhan gagal (HTTP ${res.code})")
                val body = res.body ?: error("Badan unduhan kosong")
                val total = body.contentLength()
                body.byteStream().use { input ->
                    file.outputStream().use { out ->
                        val buffer = ByteArray(64 * 1024)
                        var read = 0L
                        while (true) {
                            val n = input.read(buffer)
                            if (n <= 0) break
                            out.write(buffer, 0, n)
                            read += n
                            if (total > 0) onProgress((read.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
                if (total > 0) onProgress(1f)
            }

            // APK Kyora jauh lebih besar dari ini; ukuran sekecil ini berarti unduhan terputus.
            if (file.length() < 32 * 1024) error("Berkas APK tidak lengkap — coba unduh lagi")
            file
        }
    }

    /** Apakah Android mengizinkan Kyora memasang APK (izin "sumber tidak dikenal"). */
    fun canInstall(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    /** Buka layar Setelan → izin pemasangan untuk Kyora. */
    fun openInstallPermission(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /**
     * Serahkan berkas APK ke pemasang bawaan Android.
     *
     * Dipakai [FileProvider] karena Android 7+ melarang `file://` lintas aplikasi.
     */
    fun install(context: Context, file: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        Unit
    }
}
