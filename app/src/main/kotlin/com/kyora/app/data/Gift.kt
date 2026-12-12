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
    val taxHours: Int,
    /** Sisa Premium akun ini sudah mencapai [batasHari]: klaim ditutup sampai sisanya turun di bawah batas. */
    val full: Boolean = false,
    val batasHari: Int = 50,
    /** Bonus XP per hari Premium yang diklaim (5 level = 5.000 XP). */
    val xpPerHari: Int = XP_GIFT_PER_HARI,
)

/** Hasil klaim giveaway: jam Premium yang masuk dan bonus XP-nya. */
data class HasilKlaimGift(val jam: Int, val xp: Long)

/** Bonus gift/giveaway: tiap 1 hari Premium = 5 level = 5.000 XP (1.000 XP per level). */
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

/** "14,5" untuk 15 hari dipotong 12 jam. */
fun hariBersih(days: Int, taxHours: Int = 12): String =
    (days - taxHours / 24.0).toString().removeSuffix(".0").replace('.', ',')
