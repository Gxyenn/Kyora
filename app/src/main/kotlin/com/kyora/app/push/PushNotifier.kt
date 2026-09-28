package com.kyora.app.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kyora.app.MainActivity
import com.kyora.app.R

/**
 * Penampil notifikasi Kyora.
 *
 * Satu saluran (channel) saja — "Kabar Kyora" — supaya pengaturan notifikasi di Android tetap
 * ringkas: satu sakelar untuk episode baru sekaligus kabar rilis aplikasi.
 */
object PushNotifier {

    const val CHANNEL_ID = "kyora_updates"
    private const val CHANNEL_NAME = "Kabar Kyora"

    /** Buat saluran notifikasi sekali saat aplikasi dibuka. */
    fun pastikanChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Kabar episode baru dan pembaruan aplikasi Kyora."
            enableLights(true)
            enableVibration(true)
            lightColor = ContextCompat.getColor(context, R.color.kyora_primary)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Tampilkan satu notifikasi.
     *
     * Menekannya membuka aplikasi pada tujuan yang tepat: [data] (dikirim server) dibawa sebagai
     * extra Intent, lalu dibaca [PushRouter] oleh lapisan navigasi. Tanpa data, notifikasi hanya
     * membuka aplikasi seperti biasa.
     */
    fun tampilkan(
        context: Context,
        judul: String,
        isi: String,
        data: Map<String, String> = emptyMap(),
    ) {
        pastikanChannel(context)

        val bukaApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            data.forEach { (kunci, nilai) ->
                if (nilai.isNotBlank()) putExtra(PushRouter.extraKey(kunci), nilai)
            }
        }
        val pending = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            bukaApp,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notifikasi = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_kyora)
            .setContentTitle(judul)
            .setContentText(isi)
            .setStyle(NotificationCompat.BigTextStyle().bigText(isi))
            .setColor(ContextCompat.getColor(context, R.color.kyora_primary))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pending)
            .build()

        // Izin notifikasi bisa saja belum diberikan; jangan sampai melempar.
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(System.currentTimeMillis().toInt(), notifikasi)
        }
    }
}
