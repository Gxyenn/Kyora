package com.kyora.app.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.kyora.app.MainActivity
import com.kyora.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Penampil notifikasi Kyora.
 *
 * Satu saluran (channel) saja — "Kabar Kyora" — supaya pengaturan notifikasi di Android tetap
 * ringkas. Yang membedakan jenis notifikasi adalah **ikon** dan **tindakan**-nya:
 *
 *  • **Balasan komentar** → ikon balas, mengetuknya membuka episode + komentar yang disorot.
 *  • **Pesan chat pribadi** → ikon chat, mengetuknya membuka percakapan, dan notifikasinya punya
 *    tombol **Balas** langsung dari panel notifikasi (tanpa membuka aplikasi lebih dulu).
 *  • **Kabar episode/rilis** → ikon Kyora; kalau ada poster anime, poster itu ditampilkan.
 */
object PushNotifier {

    const val CHANNEL_ID = "kyora_updates"
    private const val CHANNEL_NAME = "Kabar Kyora"

    /** Saluran terpisah untuk teman & afinitas, supaya suara/getarnya bisa diatur sendiri. */
    const val CHANNEL_SOSIAL = "kyora_sosial"
    private const val CHANNEL_SOSIAL_NAME = "Teman & Afinitas"

    /**
     * Semua notifikasi Kyora dimasukkan ke **satu grup**, lalu dipuncaki SATU notifikasi
     * ringkasan ("Kyora") yang isinya daftar kabar terakhir — jadi balasan & episode tidak
     * memenuhi panel status, cukup satu tumpukan dengan judul + deskripsi yang jelas.
     */
    const val GRUP_KABAR = "kabar_kyora"
    private const val ID_RINGKASAN = 5_550_001

    /** Daftar isi ringkasan (judul → deskripsi), terbaru di bawah. Dibersihkan saat dibuka. */
    private val isiRingkasan = LinkedHashMap<String, String>()

    /** Klien ringan khusus mengambil gambar notifikasi. */
    private val klienGambar: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    /** Buat saluran notifikasi sekali saat aplikasi dibuka. */
    fun pastikanChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_SOSIAL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_SOSIAL, CHANNEL_SOSIAL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Permintaan teman dan ajakan Afinitas (pasangan, sahabat, saudara, kepercayaan)."
                    enableLights(true)
                    enableVibration(true)
                    lightColor = 0xFFFF6B9D.toInt()
                },
            )
        }
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Kabar episode baru, pembaruan aplikasi, balasan komentar, dan pesan Kyora."
            enableLights(true)
            enableVibration(true)
            lightColor = ContextCompat.getColor(context, R.color.kyora_primary)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Tampilkan satu notifikasi.
     *
     * [data] berisi tujuan (dari server) sekaligus judul/isi/gambar. Kalau ada gambar (mis. poster
     * anime), gambar itu dimuat di latar belakang lebih dulu supaya bisa ditampilkan sebagai
     * lampiran besar — kegagalan memuat gambar tidak menghalangi notifikasi muncul.
     */
    fun tampilkan(
        context: Context,
        judul: String,
        isi: String,
        data: Map<String, String> = emptyMap(),
    ) {
        val jenis = data["jenis"].orEmpty()
        val dari = data["dari"].orEmpty()
        if (jenis == PushRouter.JENIS_CHAT || jenis == PushRouter.JENIS_PENGUMUMAN ||
            jenis == PushRouter.JENIS_FEEDBACK || jenis == PushRouter.JENIS_BALASAN_GLOBAL ||
            jenis == PushRouter.JENIS_AFINITAS || jenis == PushRouter.JENIS_TEMAN ||
            jenis == PushRouter.JENIS_PREMIUM || jenis == PushRouter.JENIS_GIVEAWAY
        ) {
            if (jenis != PushRouter.JENIS_PREMIUM) ChatAktif.kabari()
            // Percakapannya sedang dilihat: pesannya sudah muncul di layar.
            if (jenis == PushRouter.JENIS_CHAT && dari.isNotBlank() && dari == ChatAktif.peer) return
            // Room-nya sedang dibuka: balasannya sudah terlihat di layar.
            if (jenis == PushRouter.JENIS_BALASAN_GLOBAL && data["room"].orEmpty() == ChatAktif.room) return
            // Room-nya sedang dibuka: kartu giveaway-nya sudah muncul di layar.
            if (jenis == PushRouter.JENIS_GIVEAWAY && data["room"].orEmpty() == ChatAktif.room) return
            // Giveaway buatan sendiri tidak perlu dikabarkan balik.
            if (jenis == PushRouter.JENIS_GIVEAWAY &&
                dari == runCatching { com.kyora.app.KyoraApplication.repo.myId }.getOrNull()
            ) {
                return
            }
            // Pengumuman buatan sendiri tidak perlu dikabarkan balik.
            if (jenis == PushRouter.JENIS_PENGUMUMAN &&
                dari == runCatching { com.kyora.app.KyoraApplication.repo.myId }.getOrNull()
            ) {
                return
            }
            if (data.containsKey("nama")) {
                CoroutineScope(Dispatchers.IO).launch {
                    val avatar = data["avatar"].orEmpty()
                    val foto = if (avatar.startsWith("http")) unduhBitmap(avatar) else null
                    val ikon = FotoNotif.gambar(
                        foto,
                        data["nama"].orEmpty(),
                        data["bingkai"].orEmpty(),
                        data["peran"].orEmpty(),
                    )
                    posting(context, judul, isi, data, null, ikon)
                }
                return
            }
        }
        val gambar = data["image"].orEmpty()
        if (gambar.startsWith("http")) {
            CoroutineScope(Dispatchers.IO).launch {
                val bitmap = unduhBitmap(gambar)
                posting(context, judul, isi, data, bitmap)
            }
        } else {
            posting(context, judul, isi, data, null)
        }
    }

    private fun unduhBitmap(url: String): Bitmap? = runCatching {
        klienGambar.newCall(Request.Builder().url(url).build()).execute().use { res ->
            if (!res.isSuccessful) return@use null
            val bytes = res.body?.bytes() ?: return@use null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    }.getOrNull()

    private fun posting(
        context: Context,
        judul: String,
        isi: String,
        data: Map<String, String>,
        gambar: Bitmap?,
        fotoPengirim: Bitmap? = null,
    ) {
        pastikanChannel(context)

        val jenis = data["jenis"].orEmpty()
        val peer = data["dari"].orEmpty()
        val id = notifId(jenis, data)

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
            id,
            bukaApp,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val sosial = jenis == PushRouter.JENIS_AFINITAS || jenis == PushRouter.JENIS_TEMAN
        val builder = NotificationCompat.Builder(context, if (sosial) CHANNEL_SOSIAL else CHANNEL_ID)
            .setSmallIcon(ikonUntuk(jenis))
            .setContentTitle(judul)
            .setContentText(isi)
            .setStyle(NotificationCompat.BigTextStyle().bigText(isi))
            .setColor(ContextCompat.getColor(context, R.color.kyora_primary))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)
            // Masukkan ke grup gabungan "Kyora" — lihat pembaruan ringkasan di bawah.
            .setGroup(GRUP_KABAR)

        // Poster/gambar besar (mis. episode baru): ditampilkan sebagai gambar notifikasi.
        if (gambar != null) {
            builder.setLargeIcon(gambar)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(gambar)
                    .bigLargeIcon(null as Bitmap?)
                    .setBigContentTitle(judul)
                    .setSummaryText(isi),
            )
        }

        if (fotoPengirim != null) {
            builder.setLargeIcon(fotoPengirim)
            builder.setSubText(
                when {
                    jenis == PushRouter.JENIS_PENGUMUMAN -> "Pengumuman"
                    jenis == PushRouter.JENIS_GIVEAWAY -> "Giveaway Premium"
                    jenis == PushRouter.JENIS_AFINITAS -> "Afinitas"
                    jenis == PushRouter.JENIS_TEMAN -> "Permintaan teman"
                    jenis == PushRouter.JENIS_BALASAN_GLOBAL -> "Balasan di Chat Global"
                    jenis == PushRouter.JENIS_FEEDBACK -> "Masukan pengguna"
                    jenis == PushRouter.JENIS_PERMINTAAN -> "Persetujuan admin"
                    jenis == PushRouter.JENIS_PREMIUM -> "Panel Transaksi"
                    data["peran"] == "developer" -> "Developer"
                    data["peran"] == "admin" -> "Admin"
                    else -> data["label"]?.takeIf { it.isNotBlank() } ?: "Pesan pribadi"
                },
            )
        }

        // Teman & Afinitas: warna sesuai jenis hubungan, dan permintaan baru bisa langsung
        // dijawab (Terima/Tolak) dari panel notifikasi tanpa membuka aplikasi.
        if (sosial) {
            builder.setCategory(NotificationCompat.CATEGORY_SOCIAL)
            builder.setOnlyAlertOnce(true)
            builder.setColor(warnaSosial(jenis, data["kind"].orEmpty()))
            val relasi = data["relasi"].orEmpty()
            if (data["aksi"] == "request" && relasi.isNotBlank()) {
                builder.addAction(aksiPermintaan(context, jenis, relasi, data["kind"].orEmpty(), id, true))
                builder.addAction(aksiPermintaan(context, jenis, relasi, data["kind"].orEmpty(), id, false))
            }
        }

        // Pesan pribadi: sediakan tombol balas langsung dari panel notifikasi.
        if (jenis == PushRouter.JENIS_CHAT && peer.isNotBlank()) {
            builder.setCategory(NotificationCompat.CATEGORY_MESSAGE)
            builder.addAction(aksiBalas(context, peer, id))
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        }
        perbaruiRingkasan(context, judul, isi)
    }

    /**
     * Perbarui notifikasi **ringkasan gabungan**: satu notifikasi "Kyora" yang deskripsinya
     * merangkum semua kabar belum dibaca (balasan, episode, chat, rilis) baris demi baris —
     * "judul · deskripsi" sesuai isinya. Diperbarui setiap ada kabar baru.
     */
    private fun perbaruiRingkasan(context: Context, judul: String, isi: String) {
        synchronized(isiRingkasan) {
            isiRingkasan.remove(judul) // posisi terbaru selalu di bawah
            isiRingkasan[judul] = isi
            while (isiRingkasan.size > 5) {
                val kunciTerlama = isiRingkasan.keys.first()
                isiRingkasan.remove(kunciTerlama)
            }
        }

        val teksRingkasan = synchronized(isiRingkasan) {
            isiRingkasan.entries.joinToString("\n") { (j, i) ->
                val deskripsi = i.substringBefore("\n")
                if (j.startsWith(deskripsi)) j else "$j · $deskripsi"
            }
        }

        val bukaKyora = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingKyora = PendingIntent.getActivity(
            context,
            ID_RINGKASAN,
            bukaKyora,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val gayaRingkasan = NotificationCompat.InboxStyle().also { gaya ->
            synchronized(isiRingkasan) {
                isiRingkasan.entries.forEach { (j, i) ->
                    gaya.addLine("$j — ${i.substringBefore("\n")}")
                }
            }
        }

        val ringkasan = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_kyora)
            .setContentTitle("Kyora")
            .setContentText(teksRingkasan)
            .setStyle(gayaRingkasan)
            .setGroup(GRUP_KABAR)
            .setGroupSummary(true)
            // Ringkasan hanya pembungkus: yang berbunyi cukup notifikasi anaknya.
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setColor(ContextCompat.getColor(context, R.color.kyora_primary))
            .setAutoCancel(true)
            .setContentIntent(pendingKyora)

        runCatching {
            NotificationManagerCompat.from(context).notify(ID_RINGKASAN, ringkasan.build())
        }
    }

    /** Bersihkan ringkasan gabungan (dipanggil saat aplikasi dibuka dari notifikasi). */
    fun bersihkanRingkasan(context: Context) {
        synchronized(isiRingkasan) { isiRingkasan.clear() }
        runCatching {
            NotificationManagerCompat.from(context).cancel(ID_RINGKASAN)
        }
    }

    /** Ikon berbeda per jenis supaya asalnya langsung terbaca. */
    private fun ikonUntuk(jenis: String): Int = when (jenis) {
        PushRouter.JENIS_CHAT, PushRouter.JENIS_BALASAN_GLOBAL -> R.drawable.ic_stat_chat
        PushRouter.JENIS_KOMENTAR -> R.drawable.ic_stat_reply
        PushRouter.JENIS_AFINITAS -> R.drawable.ic_stat_kyora
        PushRouter.JENIS_TEMAN -> R.drawable.ic_stat_kyora
        PushRouter.JENIS_PENGUMUMAN -> R.drawable.ic_stat_announce
        PushRouter.JENIS_FEEDBACK -> R.drawable.ic_stat_feedback
        else -> R.drawable.ic_stat_kyora
    }

    /**
     * Tindakan **Balas** pada notifikasi chat.
     *
     * Teks balasan dikirim lewat [ChatReplyReceiver]. PendingIntent-nya harus bisa diubah sistem
     * (`FLAG_MUTABLE`) supaya teks yang diketik bisa disisipkan ke dalamnya.
     */
    private fun aksiBalas(context: Context, peer: String, notifId: Int): NotificationCompat.Action {
        val intent = Intent(context, ChatReplyReceiver::class.java).apply {
            putExtra(ChatReplyReceiver.EXTRA_PEER, peer)
            putExtra(ChatReplyReceiver.EXTRA_NOTIF_ID, notifId)
        }
        // FLAG_MUTABLE hanya dikenal sejak Android 12; di bawah itu bit-nya diabaikan, tapi
        // dijaga eksplisit supaya jelas dan aman di semua versi yang didukung aplikasi.
        val bisaDiubah = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val pending = PendingIntent.getBroadcast(
            context,
            notifId + 101,
            intent,
            bisaDiubah or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val remote = RemoteInput.Builder(ChatReplyReceiver.KEY_BALASAN)
            .setLabel("Balas pesan…")
            .build()
        return NotificationCompat.Action.Builder(R.drawable.ic_stat_reply, "Balas", pending)
            .addRemoteInput(remote)
            .setAllowGeneratedReplies(true)
            .build()
    }

    /** Warna aksen notifikasi teman/afinitas, sama dengan warna jenis hubungan di aplikasi. */
    private fun warnaSosial(jenis: String, kind: String): Int = when {
        jenis == PushRouter.JENIS_TEMAN -> 0xFF4FC3F7.toInt()
        kind == "partner" -> 0xFFFF6B9D.toInt()
        kind == "friend" -> 0xFFFFB347.toInt()
        kind == "sibling" -> 0xFF6BA8FF.toInt()
        kind == "trusted" -> 0xFFA78BFA.toInt()
        else -> 0xFFFF6B9D.toInt()
    }

    /** Tombol Terima / Tolak pada notifikasi permintaan teman atau afinitas. */
    private fun aksiPermintaan(
        context: Context,
        jenis: String,
        relasi: String,
        kind: String,
        notifId: Int,
        terima: Boolean,
    ): NotificationCompat.Action {
        val intent = Intent(context, PermintaanAksiReceiver::class.java).apply {
            putExtra(PermintaanAksiReceiver.EXTRA_JENIS, jenis)
            putExtra(PermintaanAksiReceiver.EXTRA_RELASI, relasi)
            putExtra(PermintaanAksiReceiver.EXTRA_KIND, kind)
            putExtra(PermintaanAksiReceiver.EXTRA_TERIMA, terima)
            putExtra(PermintaanAksiReceiver.EXTRA_NOTIF_ID, notifId)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            notifId + if (terima) 201 else 202,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Action.Builder(R.drawable.ic_stat_kyora, if (terima) "Terima" else "Tolak", pending).build()
    }

    /** Id notifikasi stabil per event/percakapan, supaya duplikat menimpa bukan menumpuk. */
    private fun notifId(jenis: String, data: Map<String, String>): Int {
        // Permintaan teman/afinitas: satu notifikasi per permintaan (push & cadangan berbagi id).
        if ((jenis == PushRouter.JENIS_AFINITAS || jenis == PushRouter.JENIS_TEMAN) &&
            data["aksi"] == "request" && data["relasi"].orEmpty().isNotBlank()
        ) {
            return ("$jenis|req|" + data["relasi"]).hashCode()
        }
        val inti = when (jenis) {
            // Chat & balasan Chat Global tetap satu notifikasi per percakapan/room.
            PushRouter.JENIS_CHAT -> data["dari"].orEmpty()
            PushRouter.JENIS_BALASAN_GLOBAL -> data["room"].orEmpty()
            else -> data["event_id"].orEmpty()
                .ifBlank { data["komentar"].orEmpty() }
                .ifBlank {
                    val slug = data["slug"].orEmpty()
                    val eps = data["episode"].orEmpty()
                    if (slug.isNotBlank() || eps.isNotBlank()) "$slug#$eps" else ""
                }
                .ifBlank { data["pesan"].orEmpty() }
                .ifBlank { data["relasi"].orEmpty() }
                .ifBlank { data["versi"].orEmpty() }
                .ifBlank { data["room"].orEmpty() }
                .ifBlank { data["dari"].orEmpty() }
        }
        if (inti.isBlank()) return System.currentTimeMillis().toInt()
        return "$jenis|$inti".hashCode()
    }
}
