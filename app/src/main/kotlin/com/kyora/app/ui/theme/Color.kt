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
val KyoraBackground = Color(0xFF090D16)
val KyoraForeground = Color(0xFFF5F4F8)
/**
 * Warna permukaan **diturunkan dari aksen**, bukan angka mati.
 *
 * Sengaja `var` (bukan `@Composable get()`) supaya 672 pemakaian yang sudah ada tidak perlu
 * diubah dan tidak ada satu pun yang jadi error compile. Nilainya diperbarui oleh
 * [StyleStore] setiap kali tema dimuat atau disimpan.
 */
var KyoraCard = Color(0xFF121A2B)
    private set
val KyoraCardForeground = Color(0xFFF5F4F8)
// Warna aksen utama kini DINAMIS: berubah otomatis mengikuti pilihan aksen pengguna
// (Gaya Aplikasi). Semua pemakaian lama (tombol, badge, glow, effect on/off) ikut berubah
// tanpa perlu disentuh satu per satu. Nilai awalnya tetap violet bawaan.
val KyoraPrimary: Color
    get() = com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.primary.toInt().let { Color(it) }
val KyoraPrimaryForeground = Color(0xFFFFFFFF)
val KyoraSecondary = Color(0xFF1B253A)
val KyoraSecondaryForeground = Color(0xFFD8D4E4)
val KyoraMuted = Color(0xFF1B253A)

var KyoraMutedForeground = Color(0xFFA1ADC4)
    private set

/**
 * Warna percakapan: violet → ungu, senada tema Kyora.
 *
 * Gelembung pesan sendiri dan cahaya latar chat memakai gradien ini. Karena seluruh aplikasi
 * sekarang beraksen ungu, warna ini menyatu dengan sisa antarmuka, bukan warna terpisah.
 */
val KyoraChatFrom = Color(0xFF2563EB)
val KyoraChatTo = Color(0xFF0EA5E9)
val KyoraChatAccent = Color(0xFF3B82F6)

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
var KyoraBorder = Color(0xFF25324B)
    private set
val KyoraInput = Color(0xFF172136)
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
val KyoraMemberBadge = Color(0xFF9C97AC)

/**
 * Permukaan bottom sheet / popup pengaturan.
 *
 * Sedikit terangkat dari latar dan diberi garis tipis supaya panelnya tetap terlihat,
 * tanpa menyatu dengan halaman.
 */
val KyoraSheetSurface = Color(0xFF0E1523)
val KyoraSheetBorder = Color(0xFF25324B)

/** Permukaan mengambang (Mini Player, panel, kontrol pemutar) — kaca gelap bersemburat ungu. */
val GlassSurface = Color(0xFF101829)
val GlassSurfaceSoft = Color(0xFF121A2B)
val GlassNavSurface = Color(0xF7101829)
val GlassBorder = Color(0x2693C5FD)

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
val KyoraSurfaceTint = Color(0xFF172136)

/** Warna semburat latar: ungu dingin di atas, violet hangat di bawah. */
val KyoraGlowTop = Color(0xFF1D4ED8)
val KyoraGlowBottom = Color(0xFF3B82F6)

/** Hairline putih untuk tepi kartu kaca — 8–15% saja, sesuai referensi. */
val KyoraHairline = Color(0x2693C5FD)
val KyoraHairlineSoft = Color(0x1893C5FD)

/** Gradien banner/hero: violet bercahaya menuju lavender (kiri → kanan). */
val KyoraBannerFrom = Color(0xFF2563EB)
val KyoraBannerMid = Color(0xFF60A5FA)
val KyoraBannerTo = Color(0xFF93C5FD)

/** Gradien tombol aksi utama di atas hero. */
val KyoraActionFrom = Color(0xFF3B82F6)
val KyoraActionTo = Color(0xFF7DB8FF)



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
    KyoraCard = campur(Color(0xFF121A2B), dasar, 0.02f)
    KyoraBorder = campur(Color(0xFF25324B), dasar, 0.06f)
    KyoraMutedForeground = campur(Color(0xFFA1ADC4), dasar, 0.04f)
}

/** Permukaan kaca: putih tembus pandang di atas latar Kyora, dengan garis tepi tipis. */
val KacaIsi = Color(0xFF172136)
val KacaGaris = Color(0x2693C5FD)

/** Latar popup: gelap pekat sedikit keunguan supaya teks tetap terbaca di atas konten apa pun. */
val KacaDialog = Color(0xFF121A2B)

/** Biru pekat polos untuk isi popup: tombol, ikon, dan penanda. Tanpa gradien atau kilap putih. */
val KyoraBiruPopup = Color(0xFF2563EB)

/** Palet gradien ikon — aneka warna, dipilih stabil dari teks supaya satu fitur selalu sewarna. */
val PaletGradien: List<List<Color>> = listOf(
    listOf(Color(0xFF3B82F6), Color(0xFF3B82F6)),
)
fun gradienDari(seed: String): List<Color> =
    PaletGradien[(seed.hashCode() and 0x7fffffff) % PaletGradien.size]

/** Permukaan kaca cair: isi bergradien dan garis tepi berefraksi (lihat `Kaca.kt`). */
val KacaBrush: androidx.compose.ui.graphics.Brush = KacaCairIsi
val KacaGarisBrush: androidx.compose.ui.graphics.Brush = KacaCairGaris

/**
 * Isian aksi utama (tombol, chip aktif, tab aktif).
 *
 * Memakai ungu **pekat** (`actionFrom`) supaya teks putih di atasnya tetap terbaca jelas;
 * ungu terang [KyoraPrimary] dipakai untuk teks dan ikon di atas latar gelap.
 */
val KyoraPrimaryBrush: androidx.compose.ui.graphics.Brush
    get() {
        val pekat = Color(com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.actionFrom)
        return androidx.compose.ui.graphics.Brush.linearGradient(
            0f to pekat,
            1f to androidx.compose.ui.graphics.lerp(pekat, Color(0xFF1D4ED8), 0.80f),
        )
    }

/** Isian keadaan **terpilih** (tab, chip): ungu tipis di atas warna malam, bukan blok ungu penuh. */
val KyoraPilihanBrush: androidx.compose.ui.graphics.Brush
    get() = androidx.compose.ui.graphics.SolidColor(KyoraPrimary.copy(alpha = 0.22f))

/** Gradien ikon diagonal dua warna, tanpa kilau putih. */
fun kilapBrush(c: List<Color>): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.Brush.linearGradient(c)
