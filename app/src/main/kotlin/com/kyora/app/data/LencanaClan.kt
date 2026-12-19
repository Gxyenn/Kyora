package com.kyora.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import org.json.JSONObject

/**
 * Gaya badge clan milik satu pengguna. Semua anggota satu clan memakai gaya yang sama:
 * bentuk ([tier] dari level clan, atau [emblem] gacha bila dipasang) dan warna gacha ([warnaHex]).
 */
data class LencanaClan(
    val tag: String,
    val tier: String,
    val warnaHex: String,
    val emblem: String,
    /** ID clan; dipakai agar badge bisa diketuk untuk membuka clan-nya. Kosong = tidak bisa diketuk. */
    val clanId: String = "",
)

/** Permintaan membuka halaman clan dari badge mana pun (chat, komentar, profil, dll). */
object PembukaClan {
    var clanId by mutableStateOf<String?>(null)
}

/** Catatan gaya badge clan reaktif per pengguna di seluruh layar. */
object LencanaClanStore {
    private val peta = mutableStateMapOf<String, LencanaClan>()

    operator fun get(userId: String): LencanaClan? = if (userId.isBlank()) null else peta[userId]

    @Synchronized
    fun catat(userId: String, lencana: LencanaClan?) {
        if (userId.isBlank()) return
        Snapshot.withMutableSnapshot {
            if (lencana == null || lencana.tag.isBlank()) {
                if (peta.containsKey(userId)) peta.remove(userId)
            } else if (peta[userId] != lencana) {
                peta[userId] = lencana
            }
        }
    }

    /** Baca `clan_tag`, `clan_tier`, `clan_color`, `clan_emblem` dari JSON bila tersedia. */
    fun catatDariJson(userId: String, o: JSONObject) {
        if (userId.isBlank() || !o.has("clan_tag")) return
        val tag = o.optString("clan_tag").trim()
        if (tag.isBlank()) {
            catat(userId, null)
        } else {
            catat(
                userId,
                LencanaClan(
                    tag = tag,
                    tier = o.optString("clan_tier"),
                    warnaHex = o.optString("clan_color"),
                    emblem = o.optString("clan_emblem"),
                    clanId = o.optString("clan_id"),
                ),
            )
        }
    }
}
