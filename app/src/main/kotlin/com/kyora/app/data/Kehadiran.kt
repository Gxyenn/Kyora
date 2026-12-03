package com.kyora.app.data

import androidx.compose.runtime.mutableStateMapOf

/**
 * Catatan status online tiap pengguna.
 *
 * Daftar percakapan, pesan Chat Global, dan profil publik sama-sama membawa `online` dari server.
 * Sumber mana pun yang baru dimuat mencatatnya ke sini, dan semua layar (Chat Manager, Chat Global,
 * gelembung chat) membaca dari satu tempat supaya titiknya selalu seragam.
 *
 * `null` = belum diketahui (tidak ada titik yang digambar).
 */
object Kehadiran {
    private val peta = mutableStateMapOf<String, Boolean>()

    operator fun get(id: String): Boolean? = if (id.isBlank()) null else peta[id]

    fun catat(id: String, online: Boolean) {
        if (id.isBlank()) return
        if (peta[id] != online) peta[id] = online
    }
}
