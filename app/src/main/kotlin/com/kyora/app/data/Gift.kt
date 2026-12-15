package com.kyora.app.data

/** Giveaway Premium di chat/komentar disimpan sebagai isi pesan `#gift <id>` yang dibuat server. */
const val PENANDA_GIFT = "#gift "

fun idGift(body: String): String? =
    body.trim().takeIf { it.startsWith(PENANDA_GIFT) }?.removePrefix(PENANDA_GIFT)?.trim()?.takeIf { it.isNotEmpty() }

data class StatusGift(
    val days: Int,
    val slots: Int,
    val claimed: Int,
    /** Akun ini sudah klaim. */
    val mine: Boolean,
    /** Akun ini pemberinya. */
    val own: Boolean,
    val ended: Boolean,
    /** Sisa Premium akun ini sudah mencapai [batasHari]: klaim ditutup sampai sisanya turun di bawah batas. */
    val full: Boolean = false,
    val batasHari: Int = 50,
    /** Klaim ditutup karena sisa Premium sudah mencapai [klaimMaksJam] (bawaan 60 jam). */
    val klaimTutup: Boolean = false,
    /** Alasan siap-pakai dari server, ditampilkan di kartu klaim. */
    val alasanKlaimTutup: String = "",
    /** Sisa Premium akun ini dalam jam (dibulatkan ke bawah). */
    val premiumJam: Int = 0,
    val klaimMaksJam: Int = 60,
    /** Bonus XP pemberi per hari Premium yang diberikan (5 level = 5.000 XP). */
    val xpPerHari: Int = XP_GIFT_PER_HARI,
    /** Pesan dari pemberi. */
    val pesan: String = "",
    /** Waktu HP (epoch ms) saat klaim dibuka; 0 = tanpa timer. */
    val bukaPada: Long = 0L,
) {
    /** Sudah tidak bisa diklaim siapa pun: pesannya baru boleh dihapus. */
    val selesai: Boolean get() = ended || claimed >= slots
}

/** Status gift terakhir yang diketahui, dipakai bersama oleh kartu, popup, dan menu hapus. */
object StatusGiftCache {
    val peta = androidx.compose.runtime.mutableStateMapOf<String, StatusGift>()
}

/** Hasil klaim giveaway: jam Premium yang masuk ke akun pengklaim. */
data class HasilKlaimGift(val jam: Int)

/**
 * Konteks pengiriman gift — menentukan limit server mana yang dipakai. Nilainya HARUS sama
 * dengan yang dikenal backend (`profil`, `chat_global`, `komentar`).
 */
const val KONTEKS_GIFT_PROFIL = "profil"
const val KONTEKS_GIFT_CHAT = "chat_global"
const val KONTEKS_GIFT_KOMENTAR = "komentar"

/**
 * Hasil kirim gift. [hari]/[orang] adalah angka yang BENAR-BENAR dipakai server — bisa lebih
 * kecil dari permintaan bila sisa jatah jendela tinggal sedikit (server memotong, tidak menolak).
 */
data class HasilKirimGift(
    val id: String = "",
    val hari: Int = 0,
    val orang: Int = 1,
    val dipotong: Boolean = false,
    val sisaHari: Int = 0,
    val resetDalamMs: Long = 0L,
)

/** Sisa jatah gift untuk satu tujuan/konteks (`GET /premium/gift/quota`). */
data class JatahGift(
    val limitHari: Int = GIFT_MAKS_HARI,
    val terpakai: Int = 0,
    val sisaHari: Int = GIFT_MAKS_HARI,
    /** Maks hari dalam satu gift (pribadi) atau per orang (giveaway). */
    val maksPerGift: Int = GIFT_MAKS_HARI,
    val klaimHari: Int = GIFT_MAKS_HARI,
    val resetDalamMs: Long = 0L,
    val jendelaHari: Int = 1,
    val resetJam: Int = 6,
) {
    val adaJatah: Boolean get() = sisaHari > 0

    /** Batas hari yang boleh dipilih sekarang: jatah tersisa atau batas per gift, mana yang kecil. */
    val batasHari: Int get() = minOf(maksPerGift, sisaHari).coerceAtLeast(1)
}

/** Bonus untuk PEMBERI gift/giveaway: tiap 1 hari Premium yang diberikan = 5 level = 5.000 XP. */
const val XP_GIFT_PER_HARI = 5000
const val LEVEL_GIFT_PER_HARI = 5

/** Batas satu gift/giveaway: maks 30 hari per orang dan 100 orang. Sama dengan di server. */
const val GIFT_MAKS_HARI = 30
const val GIFT_MAKS_ORANG = 100

/** "5.000" — pemisah ribuan titik. */
fun formatAngka(n: Long): String = "%,d".format(java.util.Locale.US, n).replace(',', '.')

/** "+5 Level · 5.000 XP" untuk [days] hari. */
fun labelBonusGift(days: Int, xpPerHari: Int = XP_GIFT_PER_HARI): String {
    val xp = days.toLong() * xpPerHari
    val level = xp / 1000
    return "+$level Level · ${formatAngka(xp)} XP"
}

/**
 * Potongan giveaway/gift: 0,5 hari per 1 hari Premium yang dibagikan, dibulatkan ke atas ke hari
 * penuh (tanpa jam), diambil dari Premium pemberi. 20 hari → 10; 3 hari → 2.
 */
fun potonganGiftHari(dibagikan: Long): Long = (dibagikan + 1) / 2
