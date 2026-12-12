package com.kyora.app.data

import androidx.compose.runtime.mutableStateMapOf

/**
 * Catatan lencana & bingkai tiap pengguna.
 *
 * Tiap endpoint mengirim kelengkapan yang berbeda (daftar percakapan, pesan, profil), sehingga
 * orang yang sama bisa tampil dengan warna badge atau bingkai berbeda antar layar. Sumber yang
 * lengkap mencatat ke sini, dan semua layar membaca dari sini.
 */
object ProfilLencana {
    data class Info(
        val developer: Boolean,
        val role: UserRole,
        val tag: String,
        val devTagStyle: String,
        val adminTagStyle: String,
        val bingkai: String,
        /**
         * Peringkat **Leaderboard Level** (1..3, 0 = bukan top 3) — dihitung server dan
         * selalu ikut posisi terbaru di papan, jadi bingkai/tag peringkat otomatis berganti
         * bila pemiliknya turun/naik peringkat.
         */
        val levelRank: Int = 0,
        /** Peringkat **Leaderboard Donatur** (1..3, 0 = bukan top 3). */
        val donorRank: Int = 0,
        /** Peringkat Leaderboard Giveaway (1..3, 0 = bukan top 3). */
        val giveawayRank: Int = 0,
        /**
         * Premium aktif (dikirim server sebagai `premium_aktif`). `null` = sumber tidak menyebutnya,
         * jadi nilai yang sudah tercatat dipertahankan. Dipisah dari [tag] supaya Developer/Admin
         * yang membeli Premium menampilkan DUA badge: peran + PREMIUM.
         */
        val premium: Boolean? = null,
        /**
         * Kode gaya badge PREMIUM milik Developer/Admin yang membeli Premium (`premium_tag_style`).
         * Kosong/`null` = pakai gaya bawaan. `null` = sumber tidak menyebutnya, nilai lama dipertahankan.
         */
        val premiumStyle: String? = null,
    )

    private val peta = mutableStateMapOf<String, Info>()

    operator fun get(id: String): Info? = if (id.isBlank()) null else peta[id]

    /** [lengkapDeveloper] = sumbernya memang menyebut status Developer. */
    fun catat(id: String, info: Info, lengkapDeveloper: Boolean = true) {
        if (id.isBlank()) return
        val lama = peta[id]
        val baru = info.copy(
            developer = if (lengkapDeveloper) info.developer else info.developer || lama?.developer == true,
            premium = info.premium ?: lama?.premium,
            premiumStyle = info.premiumStyle ?: lama?.premiumStyle,
        )
        if (lama != baru) peta[id] = baru
    }
}
