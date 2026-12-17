package com.kyora.app.data

import java.util.concurrent.ConcurrentHashMap

/**
 * Gaya badge clan milik satu pengguna. Semua anggota satu clan memakai gaya yang sama:
 * bentuk ([tier] dari level clan, atau [emblem] gacha bila dipasang) dan warna gacha ([warnaHex]).
 */
data class LencanaClan(
    val tag: String,
    val tier: String,
    val warnaHex: String,
    val emblem: String,
)

/** Catatan gaya badge clan per pengguna, diisi tiap kali payload penulis (chat/komentar) diurai. */
object LencanaClanStore {
    private val peta = ConcurrentHashMap<String, LencanaClan>()

    operator fun get(userId: String): LencanaClan? = if (userId.isBlank()) null else peta[userId]

    fun catat(userId: String, lencana: LencanaClan?) {
        if (userId.isBlank()) return
        if (lencana == null || lencana.tag.isBlank()) peta.remove(userId) else peta[userId] = lencana
    }
}
