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
    /** Bonus XP pemberi per hari Premium yang diberikan (5 level = 5.000 XP). */
    val xpPerHari: Int = XP_GIFT_PER_HARI,
)

/** Hasil klaim giveaway: jam Premium yang masuk ke akun pengklaim. */
data class HasilKlaimGift(val jam: Int)

/** Bonus untuk PEMBERI gift/giveaway: tiap 1 hari Premium yang diberikan = 5 level = 5.000 XP. */
const val XP_GIFT_PER_HARI = 5000
const val LEVEL_GIFT_PER_HARI = 5

/** "5.000" — pemisah ribuan titik. */
fun formatAngka(n: Long): String = "%,d".format(java.util.Locale.US, n).replace(',', '.')

/** "+5 Level · 5.000 XP" untuk [days] hari. */
fun labelBonusGift(days: Int, xpPerHari: Int = XP_GIFT_PER_HARI): String {
    val xp = days.toLong() * xpPerHari
    val level = xp / 1000
    return "+$level Level · ${formatAngka(xp)} XP"
}

/** Potongan giveaway/gift: 0,2 hari per 1 hari Premium yang dibagikan, diambil dari Premium pemberi. */
const val POTONGAN_GIFT_PERSEPULUH_PER_HARI = 2

/** Format nilai dalam persepuluh hari: 40 -> "4", 36 -> "3,6". */
fun hariDariPersepuluh(persepuluh: Long): String {
    val bulat = persepuluh / 10
    val sisa = persepuluh % 10
    return if (sisa == 0L) "$bulat" else "$bulat,$sisa"
}
