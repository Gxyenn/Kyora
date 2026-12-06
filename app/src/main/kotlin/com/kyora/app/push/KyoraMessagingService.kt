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
 * Penyaringan konten dewasa: notifikasi episode baru yang judulnya ada di daftar hentai
 * (tersimpan di SharedPreferences oleh [KyoraHiddenFilter]) dibuang — tidak ditampilkan.
 */
class KyoraMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(pesan: RemoteMessage) {
        val data = pesan.data
        val jenis = data["jenis"] ?: ""

        // Penyaringan episode dewasa.
        //
        // Server mengirim `jenis = "anime"` untuk kabar episode baru (lihat `pushScan` di Edge
        // Function), sedangkan penanda lama memakai `"episode"`. Keduanya harus dikenali —
        // dulu hanya `"episode"` yang diperiksa, sehingga notifikasi judul dewasa lolos begitu
        // saja. Balasan komentar (`komentar`) dan chat (`chat`) memang tidak disaring.
        val jenisEpisode = jenis.isBlank() || jenis == "anime" || jenis == "episode"
        val teksNotif = listOfNotNull(pesan.notification?.title, pesan.notification?.body, data["title"], data["body"])
        if (jenisEpisode && (teksNotif.any { it.contains("[18+]") } || isDewasa(this, data))) {
            // Judul dewasa: jangan tampilkan notifikasi sama sekali.
            return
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
     * Benar bila notifikasi ini milik judul dewasa.
     *
     * Daftar slug-nya dibaca dari SharedPreferences yang diisi [KyoraHiddenFilter].
     *
     * Kunci `slug` pada payload adalah slug **anime** — dipakai langsung karena paling andal.
     * `episode` hanya dipakai sebagai cadangan: bentuknya `judul-anime-episode-12`, jadi bagian
     * sebelum `-episode-` adalah slug anime-nya. Versi sebelumnya hanya memeriksa `episode`, dan
     * karena slug episode tidak pernah sama dengan slug anime, penyaringan praktis tidak pernah
     * kena.
     */
    private fun isDewasa(context: Context, data: Map<String, String>): Boolean {
        val prefs: SharedPreferences =
            context.getSharedPreferences("kyora_filter", Context.MODE_PRIVATE)
        val slugs = prefs.getStringSet("slug_dewasa", emptySet()).orEmpty()
        if (slugs.isEmpty()) return false

        val animeSlug = (data["slug"] ?: "").trim()
        if (animeSlug.isNotBlank() && slugs.contains(animeSlug)) return true

        // Slug episode berbentuk `5039__judul-anime__episode-2` (atau `judul-anime-episode-12`).
        // Semua kandidat slug anime diperiksa, bukan hanya satu bentuk.
        val episodeSlug = (data["episode"] ?: "").trim()
        if (episodeSlug.isBlank()) return false
        val kandidat = buildSet {
            add(episodeSlug.substringBefore("__episode-"))
            add(episodeSlug.substringBefore("-episode-"))
            episodeSlug.split("__").filter { it.isNotBlank() && !it.startsWith("episode-") }
                .let { bagian -> bagian.forEach { add(it) }; if (bagian.size > 1) add(bagian.joinToString("__")) }
        }
        return kandidat.any { it.isNotBlank() && slugs.contains(it) }
    }
}
