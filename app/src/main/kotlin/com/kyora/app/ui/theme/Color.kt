package com.kyora.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet Kyora — tema gelap sinematik yang **netral**, bukan gradien neon ala "AI".
 *
 * Prinsipnya: latar hitam pekat, permukaan abu-grafit netral (tanpa semburat biru/ungu),
 * garis tipis sebagai pemisah, dan **satu** warna aksen untuk aksi. Tidak ada gradien
 * biru-ungu, tidak ada cahaya berwarna, tidak ada efek kaca berlebihan — supaya terasa
 * seperti aplikasi yang dirancang manusia, bukan hasil generate.
 *
 *  - [KyoraPrimary] — biru bersih, untuk tombol aksi utama.
 *  - [KyoraAccent]  — teal, dipakai sangat hemat untuk penanda (mis. chip genre terpilih).
 */
val KyoraBackground = Color(0xFF000000)
val KyoraForeground = Color(0xFFF4F4F5)
val KyoraCard = Color(0xFF121214)
val KyoraCardForeground = Color(0xFFF4F4F5)
val KyoraPrimary = Color(0xFF3B82F6)
val KyoraPrimaryForeground = Color(0xFFFFFFFF)
val KyoraSecondary = Color(0xFF1B1B1F)
val KyoraSecondaryForeground = Color(0xFFD4D4D8)
val KyoraMuted = Color(0xFF1B1B1F)
val KyoraMutedForeground = Color(0xFF8B8B93)
/**
 * Warna khusus percakapan: biru → ungu (senada VelyStream), bukan biru polos.
 *
 * Dipakai hanya di layar chat — gelembung pesan sendiri memakai gradien ini, sementara sisa
 * aplikasi tetap memakai aksen biru supaya identitas Kyora tidak berubah.
 */
val KyoraChatFrom = Color(0xFF4F7CFF)
val KyoraChatTo = Color(0xFF8B5CF6)
val KyoraChatAccent = Color(0xFF7C5CF6)

val KyoraAccent = Color(0xFF14B8A6)

/**
 * Ungu khas Kyora.
 *
 * Dipakai untuk penanda "sudah ditonton" dan aksen percakapan, supaya penanda di aplikasi memakai
 * warna milik Kyora sendiri — bukan hijau bawaan yang tidak nyambung dengan tema.
 */
val KyoraViolet = Color(0xFF8B5CF6)
val KyoraVioletDeep = Color(0xFF6D28D9)
val KyoraVioletSoft = Color(0xFFA78BFA)
val KyoraAccentForeground = Color(0xFF031A18)
val KyoraDestructive = Color(0xFFEF4444)
val KyoraBorder = Color(0xFF27272A)
val KyoraInput = Color(0xFF1B1B1F)
val KyoraRing = Color(0xFF3B82F6)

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
val KyoraMemberBadge = Color(0xFF8B8B93)

/**
 * Permukaan bottom sheet / popup pengaturan.
 *
 * Hitam pekat, tetapi sedikit terangkat dari latar `#000000` (dan diberi garis tipis) supaya
 * panelnya tetap terlihat dan tidak menyatu dengan halaman.
 */
val KyoraSheetSurface = Color(0xFF0C0C0E)
val KyoraSheetBorder = Color(0xFF26262A)

/** Permukaan mengambang (Mini Player, panel, kontrol pemutar). */
val GlassSurface = Color(0xE6121216)
val GlassSurfaceSoft = Color(0xA6121216)
val GlassNavSurface = Color(0xF5121216)
val GlassBorder = Color(0x1FFFFFFF)
