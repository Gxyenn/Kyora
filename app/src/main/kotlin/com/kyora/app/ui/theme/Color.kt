package com.kyora.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet Kyora — **monokrom abu netral**.
 *
 * Versi sebelumnya memakai indigo-ungu (`hsl(230 70% 65%)` + `hsl(260 55% 65%)`). Kombinasi
 * biru-ke-ungu plus gradien di latar itulah yang membuat aplikasi terkesan "AI generatif".
 * Palet di sini menggantinya dengan tangga abu netral: hitam pekat untuk latar, abu untuk kartu,
 * dan putih tulang sebagai satu-satunya aksen. Tidak ada lagi warna yang "berteriak", jadi
 * poster anime-lah yang jadi bintang, bukan temanya.
 *
 * Aksen `KyoraPrimary` sengaja dibuat terang (hampir putih). Karena itu teks di atas bidang
 * `KyoraPrimary` WAJIB memakai [KyoraPrimaryForeground] (gelap), bukan putih.
 */
val KyoraBackground = Color(0xFF0D0D0F)
val KyoraForeground = Color(0xFFEDEDEF)
val KyoraCard = Color(0xFF17171A)
val KyoraCardForeground = Color(0xFFEDEDEF)
val KyoraPrimary = Color(0xFFE8E8EA)
val KyoraPrimaryForeground = Color(0xFF0D0D0F)
val KyoraSecondary = Color(0xFF1F1F23)
val KyoraSecondaryForeground = Color(0xFFCFCFD4)
val KyoraMuted = Color(0xFF232327)
val KyoraMutedForeground = Color(0xFF8A8A92)
val KyoraAccent = Color(0xFF9A9AA2)
val KyoraAccentForeground = Color(0xFF0D0D0F)
val KyoraDestructive = Color(0xFFE23636)
val KyoraBorder = Color(0xFF2A2A2F)
val KyoraInput = Color(0xFF2A2A2F)
val KyoraRing = Color(0xFFE8E8EA)

/** Warna aksen tambahan — ikut diredam agar tetap monokrom. */
val KyoraGold = Color(0xFFD9D9DE)
val KyoraSuccess = Color(0xFF9A9AA2)
val KyoraRose = Color(0xFF9A9AA2)

/** Latar glassmorphism untuk panel melayang & kontrol player. */
val GlassSurface = Color(0xE616161A)
val GlassSurfaceSoft = Color(0xB016161A)

/** Permukaan navbar bawah — hampir opak supaya tidak tembus pandang berlebihan. */
val GlassNavSurface = Color(0xF5151519)
val GlassBorder = Color(0x24FFFFFF)
