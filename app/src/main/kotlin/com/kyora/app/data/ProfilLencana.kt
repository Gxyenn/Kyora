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
    )

    private val peta = mutableStateMapOf<String, Info>()

    operator fun get(id: String): Info? = if (id.isBlank()) null else peta[id]

    /** [lengkapDeveloper] = sumbernya memang menyebut status Developer. */
    fun catat(id: String, info: Info, lengkapDeveloper: Boolean = true) {
        if (id.isBlank()) return
        val lama = peta[id]
        val baru = info.copy(
            developer = if (lengkapDeveloper) info.developer else info.developer || lama?.developer == true,
        )
        if (lama != baru) peta[id] = baru
    }
}
