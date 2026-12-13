package com.kyora.app.push

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Tujuan yang dibawa sebuah notifikasi push.
 *
 * Notifikasi Kyora tidak lagi hanya "membuka aplikasi": mengetuk notifikasi balasan komentar
 * membuka episode yang tepat dengan komentar tujuan tersorot, dan mengetuk notifikasi pesan
 * pribadi membuka percakapan dengan orangnya. Penentuan tujuan ini terjadi di [PushRouter],
 * lalu dibaca oleh lapisan navigasi (`MainActivity`) saat aplikasi aktif.
 */
object PushRouter {

    /** Jenis balasan komentar — sama persis dengan yang dikirim server. */
    const val JENIS_KOMENTAR = "komentar"

    /** Permintaan atau perubahan hubungan Afinitas. */
    const val JENIS_AFINITAS = "afinitas"

    /** Permintaan pertemanan (tambah teman). */
    const val JENIS_TEMAN = "friend"

    /** Jenis pesan pribadi — sama persis dengan yang dikirim server. */
    const val JENIS_CHAT = "chat"

    /** Pengumuman baru; membuka channel-nya. */
    const val JENIS_PENGUMUMAN = "pengumuman"

    /** Pesan kita di Chat Global dibalas orang lain; membuka room-nya. */
    const val JENIS_BALASAN_GLOBAL = "balasan_global"

    /** Ada yang membuat giveaway Premium di Chat Global; membuka room-nya, melompat ke kartu gift. */
    const val JENIS_GIVEAWAY = "giveaway_global"

    /** Masukan pengguna (khusus Developer); membuka System. */
    const val JENIS_FEEDBACK = "feedback"

    /** Permintaan admin menunggu persetujuan (khusus Developer); membuka Panel Developer. */
    const val JENIS_PERMINTAAN = "staff_request"

    /** Ada yang mau membeli Premium / transaksi menunggu verifikasi (khusus Developer Utama); membuka Panel Transaksi. */
    const val JENIS_PREMIUM = "premium_trx"

    data class Target(
        val jenis: String,
        val episode: String = "",
        val komentar: String = "",
        val dari: String = "",
        val room: String = "",
        /**
         * Perbaikan #4 — id pesan yang **harus dilihat**.
         *
         * Untuk balasan komentar isinya id balasan barunya; untuk Chat Global & pesan pribadi
         * isinya balasan barunya juga (server mengirimnya sebagai `pesan`). Dengan ini mengetuk
         * notifikasi tidak berhenti di "membuka ruangan", tetapi langsung melompat ke pesannya.
         */
        val pesan: String = "",
        /**
         * Perbaikan #4 — id pesan yang **dibalas** (milik kita).
         *
         * Dipakai sebagai cadangan bila [pesan] kosong (mis. notifikasi dari server versi lama),
         * karena pesan yang dibalas itu yang paling ingin dilihat pengguna.
         */
        val dibalas: String = "",
        val relasi: String = "",
        val aksi: String = "",
    )

    /** Tujuan yang menunggu diproses lapisan navigasi. */
    var pending by mutableStateOf<Target?>(null)
        private set

    /** Awalan seluruh extra di Intent — dibaca balik oleh [isiDari]. */
    private const val EXTRA_PREFIX = "kyora_"

    /** Nama extra untuk satu kunci data dari server. */
    fun extraKey(key: String): String = EXTRA_PREFIX + key

    /**
     * Ambil tujuan dari Intent notifikasi.
     *
     * Dipanggil di `onCreate` dan `onNewIntent`. Extra langsung dihapus setelah dibaca supaya
     * Intent yang sama tidak memicu navigasi ulang (mis. saat aktivitas dibuat ulang).
     */
    fun isiDari(intent: Intent?) {
        val i = intent ?: return
        // Dua bentuk perlu dibaca:
        //  • notifikasi yang kita gambar sendiri (aplikasi di depan) memakai extra berawalan
        //    `kyora_` — lihat [PushNotifier];
        //  • notifikasi yang digambar Firebase saat aplikasi di latar belakang membawa data
        //    sebagai extra **tanpa awalan** (kunci asli dari server: `jenis`, `episode`, …).
        fun baca(nama: String): String =
            i.getStringExtra(EXTRA_PREFIX + nama)
                ?: i.getStringExtra(nama)
                ?: ""

        val jenis = baca("jenis")
        if (jenis.isBlank()) return
        pending = Target(
            jenis = jenis,
            episode = baca("episode"),
            komentar = baca("komentar"),
            dari = baca("dari"),
            room = baca("room"),
            pesan = baca("pesan"),
            dibalas = baca("dibalas"),
            relasi = baca("relasi"),
            aksi = baca("aksi"),
        )
        listOf("jenis", "episode", "komentar", "dari", "room", "pesan", "dibalas", "relasi", "aksi").forEach { nama ->
            i.removeExtra(EXTRA_PREFIX + nama)
            i.removeExtra(nama)
        }
    }

    /** Tandai tujuan sudah diproses. */
    fun kosongkan() {
        pending = null
    }
}
