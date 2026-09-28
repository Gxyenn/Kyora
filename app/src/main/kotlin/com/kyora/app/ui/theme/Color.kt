package com.kyora.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet Kyora — tema gelap sinematik dengan **aksen ungu** yang lembut.
 *
 * Prinsipnya: latar sangat gelap, permukaan grafit yang sedikit berwarna, garis tipis sebagai
 * pemisah, dan **satu** warna aksen untuk aksi. Sebelumnya aksen utamanya biru (dengan ungu hanya
 * di beberapa tempat); sekarang seluruh aplikasi memakai keluarga warna ungu — violet untuk aksi,
 * lavender untuk penanda sekunder — supaya terasa satu tema: tenang, modern, dan premium.
 *
 *  - [KyoraPrimary] — violet utama (tombol aksi, penanda episode, tab aktif).
 *  - [KyoraAccent]  — lavender lembut, dipakai hemat untuk penanda sekunder.
 *
 * Ungunya sengaja *subtle*: muncul di aksen dan cahaya tipis, bukan membanjiri layar. Latar dan
 * permukaan tetap gelap agar konten tetap jadi bintang utamanya.
 */
val KyoraBackground = Color(0xFF07070C)
val KyoraForeground = Color(0xFFF5F4F8)
val KyoraCard = Color(0xFF14121B)
val KyoraCardForeground = Color(0xFFF5F4F8)
val KyoraPrimary = Color(0xFF8B5CF6)
val KyoraPrimaryForeground = Color(0xFFFFFFFF)
val KyoraSecondary = Color(0xFF1D1A28)
val KyoraSecondaryForeground = Color(0xFFD8D4E4)
val KyoraMuted = Color(0xFF1D1A28)

val KyoraMutedForeground = Color(0xFF9C97AC)

/**
 * Warna percakapan: violet → ungu, senada tema Kyora.
 *
 * Gelembung pesan sendiri dan cahaya latar chat memakai gradien ini. Karena seluruh aplikasi
 * sekarang beraksen ungu, warna ini menyatu dengan sisa antarmuka, bukan warna terpisah.
 */
val KyoraChatFrom = Color(0xFF7C5CF6)
val KyoraChatTo = Color(0xFFA855F7)
val KyoraChatAccent = Color(0xFF8B5CF6)

val KyoraAccent = Color(0xFFB49CFF)

/**
 * Ungu khas Kyora.
 *
 * Dipakai untuk penanda "sudah ditonton" dan aksen percakapan, supaya penanda di aplikasi memakai
 * warna milik Kyora sendiri — bukan hijau bawaan yang tidak nyambung dengan tema. Nilainya sama
 * dengan [KyoraPrimary] agar penandanya konsisten dengan aksen utama.
 */
val KyoraViolet = Color(0xFF8B5CF6)
val KyoraVioletDeep = Color(0xFF6D28D9)
val KyoraVioletSoft = Color(0xFFC4B5FD)
val KyoraAccentForeground = Color(0xFF1A1030)
val KyoraDestructive = Color(0xFFEF4444)
val KyoraBorder = Color(0xFF2B2738)
val KyoraInput = Color(0xFF1A1724)
val KyoraRing = Color(0xFF8B5CF6)

/** Warna aksen tambahan. */
val KyoraGold = Color(0xFFF5B301)
val KyoraSuccess = Color(0xFF22C55E)
val KyoraRose = Color(0xFFF43F5E)

/**
 * Warna peran pengguna.
 *
 *  - [KyoraAdminBadge] — biru verified, HANYA untuk admin (mis. gxyenndev@gmail.com).
 *  - [KyoraMemberBadge] — abu netral untuk member biasa: tanpa centang biru sama sekali,
 *    supaya tidak ada kesan "semua orang terverifikasi".
 */
val KyoraAdminBadge = Color(0xFF1D9BF0)
val KyoraMemberBadge = Color(0xFF9C97AC)

/**
 * Permukaan bottom sheet / popup pengaturan.
 *
 * Sedikit terangkat dari latar dan diberi garis tipis supaya panelnya tetap terlihat,
 * tanpa menyatu dengan halaman.
 */
val KyoraSheetSurface = Color(0xFF0E0C15)
val KyoraSheetBorder = Color(0xFF2A2536)

/** Permukaan mengambang (Mini Player, panel, kontrol pemutar) — kaca gelap bersemburat ungu. */
val GlassSurface = Color(0xE614121B)
val GlassSurfaceSoft = Color(0xA614121B)
val GlassNavSurface = Color(0xF514121C)
val GlassBorder = Color(0x26A78BFA)
