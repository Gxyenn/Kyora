package com.kyora.app.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.core.content.getSystemService

/**
 * Mengunduh berkas video **langsung dari URL stream** yang sedang diputar.
 *
 * Kenapa bukan tautan unduhan dari API: tautan itu menunjuk ke host pihak ketiga (Pixeldrain,
 * PikPak, kDrive, …) sehingga pengguna keluar dari aplikasi dan berpindah-pindah halaman web.
 * URL stream di sisi lain adalah berkas MP4 yang benar-benar diputar pemutar — jadi yang
 * diunduh persis sama dengan yang ditonton, dan **header yang diminta server video**
 * (`Referer`/`User-Agent` dari `stream_headers`) bisa diteruskan apa adanya, sama seperti yang
 * dilakukan ExoPlayer saat memutar.
 *
 * Unduhan ditangani oleh `DownloadManager` Android, bukan dengan membuka peramban: muncul di
 * panel notifikasi, tahan gangguan jaringan, dan tidak membuka URL apa pun di depan pengguna.
 */
/**
 * **Sudah tidak dipakai lagi (v2.43).**
 *
 * Digantikan oleh [KyoraDownloads], yang mengunduh dari URL stream yang sama tetapi menyimpan
 * berkasnya di penyimpanan internal aplikasi sehingga bisa dikelola Kyora sendiri — ada status,
 * bisa dijeda/dilanjutkan, bisa dicoba ulang, dan bisa diputar kembali tanpa internet.
 *
 * Versi `DownloadManager` ini tidak bisa melakukan hal-hal itu: berkasnya mendarat di folder
 * Download publik yang tidak bisa dilacak aplikasi, dan satu episode bisa terunduh berkali-kali.
 * Kelas ini ditinggalkan apa adanya (bukan dihapus) hanya sebagai rujukan cara meneruskan header
 * server video ke `DownloadManager` Android.
 */
@Deprecated("Digantikan oleh KyoraDownloads yang mendukung status, lanjut-unduh, dan putar offline.")
object StreamDownloader {

    /**
     * Mulai satu unduhan.
     *
     * @return id unduhan dari `DownloadManager`, atau `-1` bila gagal.
     */
    fun unduh(
        context: Context,
        url: String,
        fileName: String,
        headers: Map<String, String> = emptyMap(),
    ): Long {
        if (url.isBlank()) return -1L
        val nama = namaAman(fileName, url)
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(nama)
            .setDescription("Mengunduh dari Kyora")
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, nama)

        // Header diteruskan apa adanya dari API. Beberapa perangkat menolak header tertentu
        // (mis. yang dikelola sistem), jadi setiap header dipasang terpisah agar satu yang
        // ditolak tidak menggagalkan seluruh unduhan.
        headers.forEach { (kunci, nilai) ->
            if (kunci.isNotBlank() && nilai.isNotBlank()) {
                runCatching { request.addRequestHeader(kunci, nilai) }
            }
        }

        val manager = context.getSystemService<DownloadManager>() ?: return -1L
        return runCatching { manager.enqueue(request) }.getOrDefault(-1L)
    }

    /** Ambil nama berkas dari segmen terakhir URL; jatuh ke label bila URL tidak menyebutkannya. */
    fun namaAman(label: String, url: String): String {
        val dariUrl = runCatching {
            Uri.parse(url).lastPathSegment?.substringAfterLast('/')?.trim()
        }.getOrNull()
        val kandidat = dariUrl?.takeIf { it.isNotBlank() } ?: label
        val bersih = kandidat
            .substringBefore('?')
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .trim()
            .ifBlank { "kyora_video.mp4" }
        // Pastikan ada ekstensi video supaya berkasnya bisa dikenali pemutar galeri.
        return if (bersih.contains('.')) bersih else "$bersih.mp4"
    }
}
