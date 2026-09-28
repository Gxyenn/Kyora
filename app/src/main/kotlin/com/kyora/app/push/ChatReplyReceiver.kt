package com.kyora.app.push

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.kyora.app.KyoraApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Penerima teks balasan yang diketik langsung dari panel notifikasi chat.
 *
 * Dipakai oleh tombol **Balas** pada notifikasi pesan pribadi (lihat [PushNotifier]). Balasan
 * dikirim lewat repositori yang sama dengan layar chat, jadi tidak ada jalur kedua yang perlu
 * dirawat — dan pengirim tidak perlu membuka aplikasi dulu.
 */
class ChatReplyReceiver : BroadcastReceiver() {

    companion object {
        /** Kunci teks balasan di dalam RemoteInput. */
        const val KEY_BALASAN = "kyora_balasan_teks"

        /** Id lawan bicara (sub pengguna) tujuan balasan. */
        const val EXTRA_PEER = "kyora_balasan_peer"

        /** Id notifikasi yang tombolnya ditekan, untuk dibersihkan setelah terkirim. */
        const val EXTRA_NOTIF_ID = "kyora_balasan_notif_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val hasil = RemoteInput.getResultsFromIntent(intent) ?: return
        val teks = hasil.getCharSequence(KEY_BALASAN)?.toString()?.trim().orEmpty()
        val peer = intent.getStringExtra(EXTRA_PEER).orEmpty()
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        if (teks.isBlank() || peer.isBlank()) return

        // goAsync: pengiriman benar-benar diproses meski aplikasi sedang tidak terbuka.
        val selesai = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching {
                    KyoraApplication.repo.sendChat(teks, to = peer)
                }
            } finally {
                runCatching { NotificationManagerCompat.from(context).cancel(notifId) }
                selesai.finish()
            }
        }
    }
}
