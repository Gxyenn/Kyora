package com.kyora.app.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.kyora.app.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Layanan latar unduhan Kyora.
 *
 * Tanpa layanan ini, unduhan berhenti begitu pengguna menutup aplikasi — padahal itu justru yang
 * paling sering terjadi: pilih beberapa episode, lalu keluar dari Kyora. Pekerjaannya karena itu
 * diikat ke **layanan latar depan** yang tampil di panel notifikasi, lengkap dengan progres dan
 * satu tombol batal.
 *
 * **Satu notifikasi untuk semuanya, bukan satu per episode.** Mengunduh delapan episode dengan
 * delapan notifikasi membuat panel notifikasi penuh dan terasa seperti spam. Yang ditampilkan
 * adalah ringkasan ("Mengunduh 3 episode · 42%"), dan begitu semuanya beres notifikasinya
 * diganti satu pemberitahuan singkat yang hilang sendiri saat diketuk.
 *
 * Layanan ini hanya lapisan tampilan: seluruh pekerjaan unduhannya tetap dikerjakan
 * [KyoraDownloads], sehingga angka yang tampil di sini sama persis dengan halaman Unduhan.
 */
class DownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pemantau: Job? = null

    /** Jumlah episode yang sudah selesai saat layanan mulai — untuk menghitung progres keseluruhan. */
    private var selesaiAwal = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        buatChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Tombol "Batal" pada notifikasi: hentikan antrean lalu tutup layanannya.
        if (intent?.action == AKSI_BATAL) {
            KyoraDownloads.batalkanSemua()
            hentikan()
            return START_NOT_STICKY
        }
        // Tombol "Jeda" pada notifikasi: jeda semua episode yang sedang berjalan. Berkas `.part`
        // tetap ada, jadi bisa dilanjutkan dari halaman Unduhan.
        if (intent?.action == AKSI_JEDA) {
            KyoraDownloads.muat(this)
            if (KyoraDownloads.siap) {
                KyoraDownloads.store.tasks
                    .filter { it.status == DownloadStatus.MENGUNDUH || it.status == DownloadStatus.MENUNGGU }
                    .forEach { KyoraDownloads.jeda(it.episodeSlug) }
            }
            hentikan()
            return START_NOT_STICKY
        }

        KyoraDownloads.muat(this)
        if (!KyoraDownloads.siap) {
            hentikan()
            return START_NOT_STICKY
        }
        selesaiAwal = KyoraDownloads.store.tasks.count { it.status == DownloadStatus.SELESAI }

        // Android mewajibkan status "foreground" diambil dalam hitungan detik setelah layanan
        // dimulai. Karena itu notifikasi awal dipasang di sini, bukan menunggu progres pertama.
        naikkanKeForeground(bangunNotifikasi(0, 0, "Menyiapkan unduhan…", "Menyiapkan unduhan…"))

        // Notifikasi mengikuti keadaan unduhan yang sebenarnya, tanpa polling dari luar.
        KyoraDownloads.onPerubahan = { scope.launch { segarkan() } }
        mulaiPantau()
        return START_STICKY
    }

    /**
     * Periode akhir: pantau sampai benar-benar tidak ada pekerjaan tersisa.
     *
     * Diperlukan sebagai pengaman karena [KyoraDownloads.onPerubahan] hanya dipanggil saat status
     * berubah — kalau proses sempat dibekukan sistem, satu perubahan bisa terlewat dan notifikasi
     * akan tertinggal tanpa pengaman ini.
     */
    private fun mulaiPantau() {
        pemantau?.cancel()
        pemantau = scope.launch {
            while (true) {
                delay(1_000)
                segarkan()
                if (!KyoraDownloads.sedangSibuk()) {
                    selesai()
                    return@launch
                }
            }
        }
    }

    private fun segarkan() {
        if (!KyoraDownloads.siap) return
        val tugas = KyoraDownloads.store.tasks
        val aktif = tugas.count { it.status == DownloadStatus.MENGUNDUH }
        val menunggu = tugas.count { it.status == DownloadStatus.MENUNGGU }
        val selesaiSekarang = tugas.count { it.status == DownloadStatus.SELESAI }
        val gagal = tugas.count { it.status == DownloadStatus.GAGAL }
        val total = aktif + menunggu

        if (total == 0) {
            if (gagal > 0) selesai() else selesai()
            return
        }

        val progresJalan = tugas
            .filter { it.status == DownloadStatus.MENGUNDUH || it.status == DownloadStatus.MENUNGGU }
            .sumOf { it.progress.toDouble() }
            .toFloat()
        val keseluruhan = ((selesaiSekarang + progresJalan) / (selesaiSekarang + total)).coerceIn(0f, 1f)

        val judul = when {
            aktif > 0 -> "Mengunduh ${aktif + menunggu} episode…"
            else -> "Menunggu ${menunggu} episode…"
        }
        val rinci = tugas.firstOrNull { it.status == DownloadStatus.MENGUNDUH }
            ?.let { "${it.label} · ${(it.progress * 100).toInt()}%" }
            ?: "Menyiapkan berkas…"

        notify(bangunNotifikasi((keseluruhan * 100).toInt(), 100, rinci, judul))
    }

    private fun selesai() {
        val tugas = runCatching { KyoraDownloads.store.tasks }.getOrNull().orEmpty()
        val selesaiJumlah = tugas.count { it.status == DownloadStatus.SELESAI }
        val gagal = tugas.count { it.status == DownloadStatus.GAGAL }
        val baru = (selesaiJumlah - selesaiAwal).coerceAtLeast(0)

        when {
            baru > 0 && gagal == 0 -> notify(
                NotificationCompat.Builder(this, CHANNEL)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setColor(ACCENT)
                    .setContentTitle(
                        if (baru == 1) "Episode selesai diunduh" else "$baru episode selesai diunduh"
                    )
                    .setContentText("Siap ditonton tanpa internet · buka halaman Unduhan")
                    .setContentIntent(bukaAplikasi())
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .build()
            )

            gagal > 0 -> notify(
                NotificationCompat.Builder(this, CHANNEL)
                    .setSmallIcon(android.R.drawable.stat_notify_error)
                    .setColor(ACCENT)
                    .setContentTitle("Unduhan gagal")
                    .setContentText("$gagal episode gagal — buka Unduhan untuk mencoba lagi")
                    .setContentIntent(bukaAplikasi())
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .build()
            )

            // Tidak ada episode baru yang selesai (mis. dibatalkan) → tutup tanpa pesan.
            else -> {}
        }
        hentikan()
    }

    private fun hentikan() {
        pemantau?.cancel()
        KyoraDownloads.onPerubahan = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    override fun onDestroy() {
        pemantau?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    /* ------------------------------------------------------------------ notifikasi ---- */

    private fun bangunNotifikasi(
        selesai: Int,
        total: Int,
        teks: String,
        judul: String,
    ): Notification {
        // Progres hanya ditampilkan kalau memang ada tahapannya; kalau belum ada ukuran yang
        // diketahui, notifikasinya dibuat indeterminate supaya tidak "diam di 0%" selamanya.
        val adaProgres = total > 0 && selesai > 0
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setColor(ACCENT)
            .setContentTitle(judul)
            .setContentText(teks)
            .setContentIntent(bukaAplikasi())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(if (adaProgres) total else 0, selesai, !adaProgres)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Jeda",
                PendingIntent.getService(
                    this,
                    REQ_JEDA,
                    Intent(this, DownloadService::class.java).setAction(AKSI_JEDA),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Batal",
                PendingIntent.getService(
                    this,
                    REQ_BATAL,
                    Intent(this, DownloadService::class.java).setAction(AKSI_BATAL),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .build()
    }

    private fun notify(n: Notification) {
        runCatching { NotificationManagerCompat.from(this).notify(ID_UNDUHAN, n) }
    }

    /** Mengetuk notifikasi membuka Kyora di halaman Unduhan. */
    private fun bukaAplikasi(): PendingIntent = PendingIntent.getActivity(
        this,
        REQ_APP,
        Intent(this, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_BUKA_UNDUHAN, true),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun naikkanKeForeground(n: Notification) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(ID_UNDUHAN, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                startForeground(ID_UNDUHAN, n)
            }
        }
    }

    private fun buatChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "Unduhan", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Progres unduhan episode untuk ditonton tanpa internet"
            setShowBadge(false)
        }
        nm.createNotificationChannel(ch)
    }

    companion object {
        const val CHANNEL = "kyora_unduhan"
        const val ID_UNDUHAN = 4401
        const val EXTRA_BUKA_UNDUHAN = "kyora_buka_unduhan"

        private const val AKSI_BATAL = "com.kyora.app.BATAL_UNDUHAN"
        private const val AKSI_JEDA = "com.kyora.app.JEDA_UNDUHAN"
        private const val REQ_BATAL = 4402
        private const val REQ_JEDA = 4404
        private const val REQ_APP = 4403
        private val ACCENT = Color.parseColor("#3B82F6")

        /**
         * Nyalakan layanan unduhan.
         *
         * Aman dipanggil kapan saja: kalau ternyata tidak ada pekerjaan, layanannya langsung
         * menutup diri sendiri.
         */
        fun mulai(context: Context) {
            val intent = Intent(context, DownloadService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }
}
