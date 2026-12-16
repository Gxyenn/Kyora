package com.kyora.app.push

import android.app.ActivityManager
import android.content.Context
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.kyora.app.KyoraApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray

/**
 * Penerima notifikasi Firebase Cloud Messaging.
 *
 * Tiga hal yang ditangani:
 *  - **Pesan masuk** → dicatat sebagai notifikasi beranda **di perangkat**, lalu ditampilkan
 *    sebagai notifikasi biasa. Judul/isi diambil dari bagian `notification` (dikirim server),
 *    dengan cadangan dari `data` supaya tetap tampil walau server hanya mengirim data.
 *  - **Token baru** → langsung didaftarkan ke server supaya notifikasi tidak berhenti sampai.
 *
 * **Perbaikan #3 — notifikasi beranda tidak lagi lewat database.**
 * Kabar "komentarmu dibalas" hanya memberi tahu, jadi server tidak lagi menulis barisnya ke tabel
 * `inbox`; kabar itu datang sebagai push dan dicatat di perangkat oleh [NotifikasiLokal]. Pencatatan
 * ini terjadi di sini — bukan di layar beranda — supaya kabarnya tetap tersimpan walaupun aplikasi
 * sedang tertutup saat push tiba. Server mengirim push ini sebagai **data-only**, jadi callback ini
 * selalu dipanggil (aplikasi depan maupun belakang).
 */
class KyoraMessagingService : FirebaseMessagingService() {

    /**
     * FCM bisa mengirim ulang pesan yang sama (at-least-once). Catat messageId yang sudah
     * diproses supaya satu push tidak menampilkan notifikasi / mencatat lonceng dua kali.
     */
    private fun pesanSudahDiproses(id: String): Boolean {
        if (id.isBlank()) return false
        val prefs = getSharedPreferences("kyora_push_dedup", Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString("ids", "[]")) }.getOrDefault(JSONArray())
        val daftar = (0 until arr.length())
            .mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
            .toMutableList()
        if (id in daftar) return true
        daftar.add(id)
        while (daftar.size > 100) daftar.removeAt(0)
        val baru = JSONArray()
        daftar.forEach { baru.put(it) }
        prefs.edit().putString("ids", baru.toString()).apply()
        return false
    }

    /** Apakah aplikasi sedang di depan (foreground) saat pesan diterima. */
    private fun aplikasiDiDepan(): Boolean {
        if (KyoraApplication.aplikasiDiDepan) return true
        return runCatching {
            val am = getSystemService(ActivityManager::class.java) ?: return false
            am.runningAppProcesses?.any {
                it.pid == android.os.Process.myPid() &&
                    it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            } == true
        }.getOrDefault(false)
    }

    override fun onMessageReceived(pesan: RemoteMessage) {
        if (pesanSudahDiproses(pesan.messageId.orEmpty())) return
        val data = pesan.data

        val judul = pesan.notification?.title
            ?: data["title"]
            ?: "Kyora"
        val isi = pesan.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: "Ada kabar baru di Kyora."

        // Perbaikan #3: kabar balasan komentar disimpan di perangkat lebih dulu.
        // Judul/isi dari push dipakai apa adanya supaya isi lonceng beranda sama persis dengan
        // yang tertulis di notifikasi sistem. Nama, foto, bingkai, dan lencana pengirim dikirim
        // server lewat `data` (`dataPengirim`), jadi barisnya tampil selengkap di dalam aplikasi.
        //
        // Dikerjakan di main thread karena hasilnya adalah state Compose yang dipakai beranda;
        // penulisan berkasnya sendiri memakai `apply()` sehingga tidak menahan proses.
        if (data["jenis"] == PushRouter.JENIS_KOMENTAR) {
            CoroutineScope(Dispatchers.Main).launch {
                KyoraApplication.repo.catatNotifikasiLokal(
                    judul = judul,
                    isi = isi,
                    slugEpisode = data["episode"].orEmpty(),
                    komentarId = data["komentar"].orEmpty(),
                    dariId = data["dari"].orEmpty(),
                    dariNama = data["nama"].orEmpty(),
                    dariAvatar = data["avatar"].orEmpty(),
                    dariPeran = data["peran"].orEmpty(),
                    dariFrame = data["bingkai"].orEmpty(),
                )
            }
        } else if (data["jenis"] == PushRouter.JENIS_AFINITAS && data["aksi"] == "request") {
            // Permintaan afinitas dicatat dengan id relasi (stabil) — sama dengan yang dicatat
            // saat daftar permintaan dibaca ulang — supaya lonceng & notifikasi tidak dobel.
            CoroutineScope(Dispatchers.Main).launch {
                KyoraApplication.repo.catatPermintaanAfinitasLokal(
                    requestId = data["relasi"].orEmpty(),
                    judul = judul,
                    isi = isi,
                    dariId = data["dari"].orEmpty(),
                    dariNama = data["nama"].orEmpty(),
                    dariAvatar = data["avatar"].orEmpty(),
                    dariPeran = data["peran"].orEmpty(),
                    dariFrame = data["bingkai"].orEmpty(),
                )
            }
        } else if (data["jenis"] == PushRouter.JENIS_AFINITAS) {
            CoroutineScope(Dispatchers.Main).launch {
                KyoraApplication.repo.catatAfinitasLokal(
                    eventId = data["event_id"].orEmpty(),
                    judul = judul,
                    isi = isi,
                    relationId = data["relasi"].orEmpty(),
                    aksi = data["aksi"].orEmpty(),
                    dariId = data["dari"].orEmpty(),
                    dariNama = data["nama"].orEmpty(),
                    dariAvatar = data["avatar"].orEmpty(),
                    dariPeran = data["peran"].orEmpty(),
                    dariFrame = data["bingkai"].orEmpty(),
                )
            }
        } else if (data["jenis"] == PushRouter.JENIS_TEMAN) {
            CoroutineScope(Dispatchers.Main).launch {
                KyoraApplication.repo.catatPermintaanTemanLokal(
                    // Pakai id relasi stabil (bukan event_id bertimestamp) supaya tidak dobel
                    // dengan notifikasi yang dicatat saat layar di-refresh.
                    eventId = data["relasi"].orEmpty().ifBlank { data["event_id"].orEmpty() },
                    judul = judul,
                    isi = isi,
                    requestId = data["relasi"].orEmpty(),
                    dariId = data["dari"].orEmpty(),
                    dariNama = data["nama"].orEmpty(),
                    dariAvatar = data["avatar"].orEmpty(),
                    dariPeran = data["peran"].orEmpty(),
                    dariFrame = data["bingkai"].orEmpty(),
                )
            }
        }

        // Pesan ber-notifikasi (mis. episode baru) saat aplikasi di latar sudah digambar
        // sendiri oleh sistem dari bagian `notification`. Jangan tampilkan lagi di sini —
        // cukup satu penampil untuk satu event. Saat foreground, sistem tidak menggambar,
        // jadi PushNotifier yang menampilkannya.
        if (pesan.notification != null && !aplikasiDiDepan()) return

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
