package com.kyora.app.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.kyora.app.KyoraApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Penerima notifikasi Firebase Cloud Messaging.
 *
 * Dua hal yang ditangani:
 *  - **Pesan masuk** → ditampilkan sebagai notifikasi biasa. Judul/isi diambil dari bagian
 *    `notification` (dikirim server), dengan cadangan dari `data` supaya tetap tampil walau
 *    server hanya mengirim data.
 *  - **Token baru** → langsung didaftarkan ke server supaya notifikasi tidak berhenti sampai.
 */
class KyoraMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(pesan: RemoteMessage) {
        val data = pesan.data

        val judul = pesan.notification?.title
            ?: data["title"]
            ?: "Kyora"
        val isi = pesan.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: "Ada kabar baru di Kyora."

        // `data` membawa tujuan notifikasi (jenis, episode/komentar, atau id pengirim chat).
        // Diteruskan apa adanya supaya mengetuk notifikasi membuka layar yang benar.
        PushNotifier.tampilkan(this, judul, isi, data)
    }

    override fun onNewToken(token: String) {
        // Dipanggil juga saat aplikasi dipasang ulang atau token dirotasi Firebase.
        runCatching {
            CoroutineScope(Dispatchers.IO).launch {
                KyoraApplication.repo.daftarkanTokenPerangkat(token)
            }
        }
    }
}
