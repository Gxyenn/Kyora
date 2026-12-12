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
/**
 * **Satu-satunya sumber warna latar aplikasi** (gradasi atas → bawah, sama dengan Profil).
 * Ganti empat warna ini saja: semua layar, sheet, dan popup ikut berubah.
 * Warna latar jendela Android (`kyora_bg` di colors.xml) perlu disamakan dengan [LatarTengah].
 */
val LatarAtas = Color(0xFF1C1931)
val LatarAtasTengah = Color(0xFF16142A)
val LatarTengah = Color(0xFF141220)
val LatarBawah = Color(0xFF13111B)

val KyoraBackground = LatarTengah
val KyoraForeground = Color(0xFFF5F4F8)
/**
 * Warna permukaan **diturunkan dari aksen**, bukan angka mati.
 *
 * Sengaja `var` (bukan `@Composable get()`) supaya 672 pemakaian yang sudah ada tidak perlu
 * diubah dan tidak ada satu pun yang jadi error compile. Nilainya diperbarui oleh
 * [StyleStore] setiap kali tema dimuat atau disimpan.
 */
/**
 * Permukaan kartu = **kaca putih tipis** di atas latar halaman, bukan blok gelap pekat.
 *
 * Dulu `0xFF121A2B` (gelap solid): setiap kartu tampak seperti kotak yang ditempel di halaman.
 * Sekarang putih 8% sehingga latar halaman (dan semburat warnanya) tetap terlihat menembus —
 * bahasa yang sama dengan pil statistik & panel menu di Profil.
 */
var KyoraCard = Color(0x1AFFFFFF)
    private set
val KyoraCardForeground = Color(0xFFF5F4F8)
// Warna aksen utama kini DINAMIS: berubah otomatis mengikuti pilihan aksen pengguna
// (Gaya Aplikasi). Semua pemakaian lama (tombol, badge, glow, effect on/off) ikut berubah
// tanpa perlu disentuh satu per satu. Nilai awalnya tetap violet bawaan.
val KyoraPrimary: Color
    get() = com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.primary.toInt().let { Color(it) }
/**
 * Isian solid untuk tombol/chip/penanda aktif: ungu **tembus pandang** (lihat `actionFrom`),
 * bukan [KyoraPrimary] yang kini lavender terang untuk teks & ikon.
 */
val KyoraAksiIsi: Color
    get() = Color(com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.actionFrom)
val KyoraPrimaryForeground = Color(0xFFFFFFFF)
val KyoraSecondary = Color(0x1FFFFFFF)
val KyoraSecondaryForeground = Color(0xFFD8D4E4)
val KyoraMuted = Color(0x1FFFFFFF)

var KyoraMutedForeground = Color(0xFFA1ADC4)
    private set

/**
 * Warna percakapan: violet, senada tema Kyora.
 *
 * Gelembung pesan sendiri dan cahaya latar chat memakai warna ini. Karena seluruh aplikasi
 * beraksen violet, warna ini menyatu dengan sisa antarmuka, bukan warna terpisah.
 */
val KyoraChatFrom = Color(0x996C74F0)
val KyoraChatTo = KyoraChatFrom
val KyoraChatAccent = Color(0xFF9AA6FF)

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
/** Dipakai sebagai warna ISIAN (track, chip nonaktif) — bukan garis tepi. */
var KyoraBorder = Color(0x24FFFFFF)
    private set
val KyoraInput = Color(0x1AFFFFFF)
val KyoraRing = Color(0xFF9AA6FF)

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
val KyoraSheetSurface: Color
    // Tembus pandang hanya bila latarnya bisa diburamkan (Android 12+); selain itu dibuat pekat.
    get() = if (android.os.Build.VERSION.SDK_INT >= 31) LatarAtas.copy(alpha = 0.70f) else LatarAtas.copy(alpha = 0.95f)
val KyoraSheetBorder = Color.Transparent

/** Permukaan mengambang (Mini Player, panel, kontrol pemutar) — kaca gelap bersemburat ungu. */
val GlassSurface = LatarAtas
val GlassSurfaceSoft = Color(0x24FFFFFF)
val GlassNavSurface = LatarAtas
val GlassBorder = Color.Transparent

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
val KyoraSurfaceTint = Color(0x14FFFFFF)

/** Warna semburat latar: violet gelap, senada aksen. */
val KyoraGlowTop = Color(0xFF3730A3)
val KyoraGlowBottom = KyoraGlowTop

/** Hairline putih untuk tepi kartu kaca — 8–15% saja, sesuai referensi. Netral, tanpa rona biru. */
val KyoraHairline = Color.Transparent
val KyoraHairlineSoft = Color.Transparent

/** Gradien banner/hero: violet bercahaya (kiri → kanan). */
val KyoraBannerFrom = Color(0x666C74F0)
val KyoraBannerMid = KyoraBannerFrom
val KyoraBannerTo = KyoraBannerFrom

/** Gradien tombol aksi utama di atas hero. */
val KyoraActionFrom = Color(0x666C74F0)
val KyoraActionTo = KyoraActionFrom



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
    // Permukaan & garis tetap kaca putih tipis; aksen hanya mewarnai sedikit supaya tiap tema
    // terasa berbeda tanpa kembali menjadi blok gelap.
    // Surface solid (bukan kaca tembus) dengan semburat aksen tipis; tanpa garis tepi.
    // Glassmorphism: permukaan putih tembus pandang yang NETRAL — tidak lagi diwarnai aksen.
    KyoraCard = Color(0x1AFFFFFF)
    KyoraBorder = Color(0x24FFFFFF)
    KyoraMutedForeground = Color(0xFFAAB4C8)
}

/**
 * Permukaan **panel pengaturan**: gelap pekat, bukan kaca tembus.
 *
 * Halaman pengaturan berisi kontrol (sakelar, pilihan mutu) yang harus terbaca sekali lihat,
 * jadi panelnya dibuat padat: kartu `PanelGelap` menampung baris-baris `PanelIsi` yang sedikit
 * lebih terang. Ini satu-satunya keluarga warna yang sengaja tidak memakai kaca putih transparan.
 */
val PanelGelap = Color(0x1AFFFFFF)
val PanelIsi = Color(0x14FFFFFF)
val PanelGaris = Color.Transparent

/** Permukaan kaca: putih tembus pandang di atas latar Kyora, dengan garis tepi tipis. */
val KacaIsi = Color(0x1AFFFFFF)
val KacaGaris = Color.Transparent

/** Latar popup: gelap pekat sedikit keunguan supaya teks tetap terbaca di atas konten apa pun. */
val KacaDialog = LatarAtas

/** Isian kolom teks di dalam popup: sedikit lebih terang dari [KacaDialog] supaya batasnya jelas. */
val KyoraKolomPopup = Color(0x17FFFFFF)

/** Biru pekat polos untuk isi popup: tombol, ikon, dan penanda. Tanpa gradien atau kilap putih. */
/** Garis lembut khusus kontrol form (checkbox, kolom isian) — satu-satunya tempat garis dipakai. */
val KyoraGarisForm = Color(0x40FFFFFF)

/** Tag/label kecil di dalam kartu (ONA, Tayang, Episode, skor): kapsul semburat ungu tipis. */
val KyoraTagIsi: Color
    get() = KyoraPrimary.copy(alpha = 0.16f)
val KyoraTagTeks: Color
    get() = androidx.compose.ui.graphics.lerp(KyoraPrimary, Color.White, 0.45f)

val KyoraBiruPopup: Color
    get() = KyoraAksiIsi

/**
 * Palet gradien ikon — **aneka warna** lagi, seperti versi awal Kyora.
 *
 * Sempat disederhanakan jadi satu ungu saja, akibatnya semua ikon fitur tampak sama dan kartu
 * terasa datar. Sekarang tiap fitur memakai warna pastel yang berbeda (merah muda, sian, violet,
 * magenta, amber, emas, hijau zamrud, biru), dipilih stabil dari teks supaya satu fitur selalu
 * sewarna. Warna latar tetap gelap, jadi ikon berwarna inilah yang jadi penanda tiap menu.
 */
val PaletGradien: List<List<Color>> = listOf(
    listOf(Color(0xFFFF8FB1), Color(0xFFE5388A)), // merah muda
    listOf(Color(0xFF6FE3F2), Color(0xFF2CA6C9)), // sian
    listOf(Color(0xFF818CF8), Color(0xFF4F46E5)), // indigo
    listOf(Color(0xFFF0A6FF), Color(0xFFB44BC9)), // magenta
    listOf(Color(0xFFFFC661), Color(0xFFF2761E)), // amber
    listOf(Color(0xFFFFD86B), Color(0xFFD9A21B)), // emas
    listOf(Color(0xFF6EE7B7), Color(0xFF22A06B)), // hijau zamrud
    listOf(Color(0xFF93C5FD), Color(0xFF2563EB)), // biru
    listOf(Color(0xFFFDA4AF), Color(0xFFE5484D)), // merah lembut
    listOf(Color(0xFF7DD3FC), Color(0xFF0EA5E9)), // biru langit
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
        val dasar = Color(com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.actionFrom)
        // Semburat putih tipis (28%) di ujung diagonal: hidup, tapi tidak mencolok.
        val ujung = androidx.compose.ui.graphics.lerp(dasar, Color.White, 0.28f).copy(alpha = dasar.alpha)
        return androidx.compose.ui.graphics.Brush.linearGradient(listOf(dasar, ujung))
    }

/** Isian keadaan **terpilih** (tab, chip): biru tipis di atas warna malam, bukan blok penuh. */
val KyoraPilihanBrush: androidx.compose.ui.graphics.Brush
    get() = androidx.compose.ui.graphics.SolidColor(KyoraPrimary.copy(alpha = 0.22f))

/** Gradien ikon diagonal dua warna, tanpa kilau putih. */
fun kilapBrush(c: List<Color>): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.Brush.linearGradient(c)
