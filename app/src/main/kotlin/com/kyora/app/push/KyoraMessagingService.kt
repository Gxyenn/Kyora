package com.kyora.app.push

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.KyoraHiddenFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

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
        val judul = pesan.notification?.title
            ?: data["title"]
            ?: "Kyora"
        val isi = pesan.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: "Ada kabar baru di Kyora."

        val jenisEpisode = jenis.isBlank() || jenis == "anime" || jenis == "episode"
        if (jenisEpisode && perluDisembunyikan(this, data, judul, isi)) {
            // Judul dewasa: jangan tampilkan notifikasi sama sekali.
            return
        }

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
     * Keputusan akhir: notifikasi episode ini dibuang atau tidak.
     *
     * Notifikasi yang sudah tampil tidak bisa ditarik kembali, jadi — berbeda dengan kartu di
     * layar yang bisa menghilang belakangan — penilaiannya harus selesai **sebelum** ditampilkan.
     * Dulu hanya daftar slug di cache yang dicek, padahal daftar itu cuma berisi judul yang
     * sudah pernah dinilai: episode baru dari judul dewasa yang belum dikenal lolos begitu saja.
     *
     *  1. Slug sudah ada di daftar dewasa → buang (tanpa jaringan).
     *  2. Teks notifikasi memuat penanda dewasa (`[18+]`, `hentai`) → buang.
     *  3. Judul belum dikenal → dinilai lewat halaman detailnya. Gagal/timeout dianggap **tidak
     *     aman**: lebih baik satu notifikasi tertunda daripada konten dewasa bocor.
     */
    private fun perluDisembunyikan(
        context: Context,
        data: Map<String, String>,
        judul: String,
        isi: String,
    ): Boolean {
        if (isDewasa(context, data)) return true

        val teks = "$judul $isi".lowercase()
        if (teks.contains("[18+]") || teks.contains("hentai")) return true

        val slug = (data["slug"] ?: "").trim()
            .ifBlank { KyoraHiddenFilter.slugAnimeDariEpisode(data["episode"] ?: "") }
        if (slug.isBlank()) return false // tidak ada yang bisa dinilai (bukan kabar judul tertentu)

        // FCM memberi layanan ini sekitar 10 detik; sisakan ruang untuk menampilkan notifikasi.
        val putusan = runCatching {
            runBlocking {
                withTimeoutOrNull(BATAS_NILAI_MS) { KyoraApplication.repo.filterDewasa.periksa(slug) }
            }
        }.getOrNull()
        return putusan != false
    }

    /**
     * Benar bila notifikasi ini milik judul dewasa **yang sudah dikenal**.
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

    private companion object {
        /** Batas menunggu penilaian satu judul sebelum notifikasi dianggap tidak aman. */
        const val BATAS_NILAI_MS = 7_000L
    }
}
