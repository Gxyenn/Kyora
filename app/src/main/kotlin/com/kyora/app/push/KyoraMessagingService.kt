package com.kyora.app.push

import android.content.Context
import android.content.SharedPreferences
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
 *
 * Penyaringan konten dewasa: notifikasi episode baru yang slug-nya ada di daftar hentai
 * (tersimpan di SharedPreferences oleh [KyoraHiddenFilter]) dibuang — tidak ditampilkan.
 */
class KyoraMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(pesan: RemoteMessage) {
        val data = pesan.data
        val jenis = data["jenis"] ?: ""

        // Penyaringan episode hentai: hanya untuk notifikasi episode/rilis (jenis kosong atau "episode").
        // Balasan komentar (jenis="komentar") dan chat (jenis="chat") tidak disaring.
        if (jenis.isBlank() || jenis == "episode") {
            val episodeSlug = data["episode"] ?: ""
            if (episodeSlug.isNotBlank() && isHentaiSlug(this, episodeSlug)) {
                // Hentai: jangan tampilkan notifikasi.
                return
            }
        }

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

    /**
     * Cek apakah slug episode termasuk konten dewasa.
     * Membaca daftar slug hentai yang disimpan [KyoraHiddenFilter] di SharedPreferences.
     */
    private fun isHentaiSlug(context: Context, episodeSlug: String): Boolean {
        val prefs: SharedPreferences =
            context.getSharedPreferences("kyora_filter", Context.MODE_PRIVATE)
        val slugs = prefs.getStringSet("slug_dewasa", emptySet()).orEmpty()
        if (slugs.isEmpty()) return false

        // Episode slug biasanya berformat "anime-slug-episode-N" atau "anime-slug-episode-N-sub"
        // Kita ekstrak anime slug-nya (bagian sebelum "-episode-").
        val animeSlug = episodeSlug.substringBefore("-episode-")
        return slugs.contains(animeSlug)
    }
}
