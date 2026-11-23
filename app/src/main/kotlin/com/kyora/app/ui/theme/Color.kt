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
/**
 * Warna permukaan **diturunkan dari aksen**, bukan angka mati.
 *
 * Sengaja `var` (bukan `@Composable get()`) supaya 672 pemakaian yang sudah ada tidak perlu
 * diubah dan tidak ada satu pun yang jadi error compile. Nilainya diperbarui oleh
 * [StyleStore] setiap kali tema dimuat atau disimpan.
 */
var KyoraCard = Color(0xFF14121B)
    private set
val KyoraCardForeground = Color(0xFFF5F4F8)
// Warna aksen utama kini DINAMIS: berubah otomatis mengikuti pilihan aksen pengguna
// (Gaya Aplikasi). Semua pemakaian lama (tombol, badge, glow, effect on/off) ikut berubah
// tanpa perlu disentuh satu per satu. Nilai awalnya tetap violet bawaan.
val KyoraPrimary: Color
    get() = com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.primary.toInt().let { Color(it) }
val KyoraPrimaryForeground = Color(0xFFFFFFFF)
val KyoraSecondary = Color(0xFF1D1A28)
val KyoraSecondaryForeground = Color(0xFFD8D4E4)
val KyoraMuted = Color(0xFF1D1A28)

var KyoraMutedForeground = Color(0xFF9C97AC)
    private set

/**
 * Warna percakapan: violet → ungu, senada tema Kyora.
 *
 * Gelembung pesan sendiri dan cahaya latar chat memakai gradien ini. Karena seluruh aplikasi
 * sekarang beraksen ungu, warna ini menyatu dengan sisa antarmuka, bukan warna terpisah.
 */
val KyoraChatFrom = Color(0xFF7C5CF6)
val KyoraChatTo = Color(0xFFA855F7)
val KyoraChatAccent = Color(0xFF8B5CF6)

val KyoraAccent: Color
    get() = Color(com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.primary.toInt())

/**
 * Ungu khas Kyora.
 *
 * Dipakai untuk penanda "sudah ditonton" dan aksen percakapan, supaya penanda di aplikasi memakai
 * warna milik Kyora sendiri — bukan hijau bawaan yang tidak nyambung dengan tema. Nilainya sama
 * dengan [KyoraPrimary] agar penandanya konsisten dengan aksen utama.
 */
val KyoraViolet: Color
    get() = Color(com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.primary.toInt())
val KyoraVioletDeep: Color
    get() = Color(com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.glowTop.toInt())
val KyoraVioletSoft: Color
    get() = Color(com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.actionTo.toInt())
val KyoraAccentForeground = Color(0xFF1A1030)
val KyoraDestructive = Color(0xFFEF4444)
var KyoraBorder = Color(0xFF2B2738)
    private set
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

/* ══════════════════════════════════════════════════════════════════════════════════════════
 *  Tema global (Opsi A) — bahasa visual "kaca & cahaya".
 *
 *  Semua layar memakai satu keluarga warna ini supaya terasa satu aplikasi, bukan kumpulan
 *  halaman. Aturannya dijaga ketat:
 *   • Latar tetap **hitam pekat**; warna hanya hadir sebagai *semburat* tipis di belakang konten.
 *   • Cahaya hanya di elemen aktif/premium — bukan di mana-mana.
 *   • Garis pemisah selalu hairline putih transparan, bukan garis ungu tebal.
 * ══════════════════════════════════════════════════════════════════════════════════════════ */

/** Ungu paling gelap untuk semburat permukaan — terbaca di atas hitam tanpa menerangi konten. */
val KyoraSurfaceTint = Color(0xFF1A1526)

/** Warna semburat latar: ungu dingin di atas, violet hangat di bawah. */
val KyoraGlowTop = Color(0xFF6D4BD0)
val KyoraGlowBottom = Color(0xFF8B5CF6)

/** Hairline putih untuk tepi kartu kaca — 8–15% saja, sesuai referensi. */
val KyoraHairline = Color(0x1FFFFFFF)
val KyoraHairlineSoft = Color(0x14FFFFFF)

/** Gradien banner/hero: violet bercahaya menuju lavender (kiri → kanan). */
val KyoraBannerFrom = Color(0xFF635BEC)
val KyoraBannerMid = Color(0xFF9581F4)
val KyoraBannerTo = Color(0xFFBC9CFF)

/** Gradien tombol aksi utama di atas hero. */
val KyoraActionFrom = Color(0xFF8B5CF6)
val KyoraActionTo = Color(0xFFB98CFF)



/** Campur dua warna; 0 = [a], 1 = [b]. */
private fun campur(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha,
)

/**
 * Hitung ulang warna permukaan dari aksen aktif.
 *
 * Kartu, garis, dan teks redup ikut berubah warna tema — sebelumnya hanya aksen yang berubah,
 * sehingga permukaan terasa tidak nyambung. Rasio dijaga kecil supaya latar tetap gelap dan
 * kontras teks tidak rusak.
 */
fun turunkanWarnaPermukaan(aksen: Aksen) {
    val dasar = Color(aksen.primary)
    KyoraCard = campur(Color(0xFF14121B), dasar, 0.10f)
    KyoraBorder = campur(Color(0xFF2B2738), dasar, 0.22f)
    KyoraMutedForeground = campur(Color(0xFF9C97AC), dasar, 0.14f)
}

/** Permukaan kaca: putih tembus pandang di atas latar Kyora, dengan garis tepi tipis. */
val KacaIsi = Color(0x1AFFFFFF)
val KacaGaris = Color(0x33FFFFFF)

/** Latar popup: gelap pekat sedikit keunguan supaya teks tetap terbaca di atas konten apa pun. */
val KacaDialog = Color(0xFF1B1826)

/** Palet gradien ikon — aneka warna, dipilih stabil dari teks supaya satu fitur selalu sewarna. */
val PaletGradien: List<List<Color>> = listOf(
    listOf(Color(0xFFFF7EB6), Color(0xFFE5389B)),
    listOf(Color(0xFF5EE7F0), Color(0xFF2B8CF0)),
    listOf(Color(0xFF5DE2C0), Color(0xFF14A38B)),
    listOf(Color(0xFFFFB86B), Color(0xFFF2761E)),
    listOf(Color(0xFFB69CFF), Color(0xFF6C4DF0)),
    listOf(Color(0xFF7FA8FF), Color(0xFF3B5BDB)),
    listOf(Color(0xFF8BE28B), Color(0xFF2EA043)),
    listOf(Color(0xFFFF8A8A), Color(0xFFE5484D)),
)
fun gradienDari(seed: String): List<Color> =
    PaletGradien[(seed.hashCode() and 0x7fffffff) % PaletGradien.size]

/** Kilau putih tipis di bagian atas permukaan kaca, memudar ke bawah. */
val KacaBrush: androidx.compose.ui.graphics.Brush = androidx.compose.ui.graphics.Brush.verticalGradient(
    listOf(Color(0x2EFFFFFF), Color(0x0DFFFFFF)),
)
val KacaGarisBrush: androidx.compose.ui.graphics.Brush = androidx.compose.ui.graphics.Brush.verticalGradient(
    listOf(Color(0x59FFFFFF), Color(0x14FFFFFF)),
)

/** Ungu aksen dengan kilau putih di atas — untuk tombol, chip aktif, dan tab aktif. */
val KyoraPrimaryBrush: androidx.compose.ui.graphics.Brush
    get() = androidx.compose.ui.graphics.Brush.verticalGradient(
        listOf(androidx.compose.ui.graphics.lerp(KyoraPrimary, Color.White, 0.30f), KyoraPrimary),
    )

/** Gradien ikon dengan kilau putih di atas. */
fun kilapBrush(c: List<Color>): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.Brush.verticalGradient(
        listOf(androidx.compose.ui.graphics.lerp(c.first(), Color.White, 0.38f), c.first(), c.last()),
    )
