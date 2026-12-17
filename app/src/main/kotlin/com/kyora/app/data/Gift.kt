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
    /** Klaim ditutup karena sisa Premium sudah mencapai [klaimMaksHari] (bawaan 30 hari). */
    val klaimTutup: Boolean = false,
    /** Alasan siap-pakai dari server, ditampilkan di kartu klaim. */
    val alasanKlaimTutup: String = "",
    /** Sisa Premium akun ini dalam jam (dibulatkan ke bawah). */
    val premiumJam: Int = 0,
    /** Batas sisa Premium untuk klaim/gift dalam HARI (bawaan 30, selaras Wibuku). */
    val klaimMaksHari: Int = 30,
    /** Bonus XP pemberi per hari Premium yang diberikan (3 level = 3.000 XP). */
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

/** Hasil klaim giveaway: jam & hari Premium yang benar-benar masuk ke akun pengklaim. */
data class HasilKlaimGift(val jam: Int, val hari: Int = 0)

/**
 * Konteks pengiriman gift — menentukan limit server mana yang dipakai. Nilainya HARUS sama
 * dengan yang dikenal backend (`profil`, `chat_global`, `komentar`).
 */
const val KONTEKS_GIFT_PROFIL = "profil"
const val KONTEKS_GIFT_CHAT = "chat_global"
const val KONTEKS_GIFT_KOMENTAR = "komentar"

/** Hasil kirim gift. */
data class HasilKirimGift(
    val id: String = "",
    val hari: Int = 0,
    val orang: Int = 1,
)

/** Bonus untuk PEMBERI gift/giveaway: tiap 1 hari Premium yang diberikan = 3 level = 3.000 XP. */
const val XP_GIFT_PER_HARI = 3000
const val LEVEL_GIFT_PER_HARI = 3

/** Batas giveaway: maks 30 hari per orang dan 100 orang. Sama dengan di server. */
const val GIFT_MAKS_HARI = 30
/** Gift pribadi tidak dibatasi; hanya pagar teknis, sama dengan di server. */
const val GIFT_PRIBADI_MAKS_TEKNIS = 36_500
const val GIFT_MAKS_ORANG = 100

/** "5.000" — pemisah ribuan titik. */
fun formatAngka(n: Long): String = "%,d".format(java.util.Locale.US, n).replace(',', '.')

/** "+3 Level · 3.000 XP" untuk [days] hari. */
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
