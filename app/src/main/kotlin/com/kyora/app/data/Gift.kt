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
)

/** "14,5" untuk 15 hari dipotong 12 jam. */
fun hariBersih(days: Int, taxHours: Int = 12): String =
    (days - taxHours / 24.0).toString().removeSuffix(".0").replace('.', ',')
