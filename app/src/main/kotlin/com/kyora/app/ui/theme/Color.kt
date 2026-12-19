package com.kyora.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet Kyora — tema gelap sinematik dengan **satu aksen yang bisa diganti pengguna**.
 *
 * Prinsipnya: latar sangat gelap, permukaan kaca putih tipis, garis rambut sebagai pemisah, dan
 * **satu** warna aksen untuk aksi. Aksen itu tidak ditanam di sini: nilainya dibaca dari
 * [StyleStore] (`aksen.primary`, `aksen.actionFrom`, `aksen.glowTop`, …) sehingga kedelapan tema
 * di `KATALOG_AKSEN` benar-benar mengubah seluruh aplikasi — bukan hanya tombol.
 *
 * Aturan yang dijaga:
 *  - Warna yang **bermakna aksen** (aksi, cahaya, banner, chat, tag, pilihan, ikon) selalu
 *    diturunkan dari aksen aktif lewat `get()`, tidak pernah angka mati.
 *  - Warna yang **bermakna struktur** (latar, kaca, garis rambut, teks) tetap netral: putih
 *    transparan di atas latar gelap. Netral itu disengaja supaya kaca bekerja untuk semua aksen.
 *  - Garis pemisah selalu garis rambut putih transparan, bukan garis berwarna tebal.
 */

/**
 * **Satu-satunya sumber warna latar aplikasi** (gradasi atas → bawah, sama dengan Profil).
 * Ganti empat warna ini saja: semua layar, sheet, dan popup ikut berubah.
 * Warna latar jendela Android (`kyora_bg` di colors.xml) perlu disamakan dengan [LatarTengah].
 */
val LatarAtas = Color(0xFF1C1A24)
val LatarAtasTengah = Color(0xFF1A1822)
val LatarTengah = Color(0xFF16151D)
val LatarBawah = Color(0xFF111017)

val KyoraBackground = LatarTengah
val KyoraForeground = Color(0xFFF5F4F8)

/* ────────────────────────────────────────────────────────────── aksen aktif ── */

/** Aksen yang sedang dipakai. Satu pintu masuk supaya tidak ada pembacaan ganda. */
private fun aksenAktif(): Aksen = StyleStore.aktif.value.aksen

/**
 * Permukaan kartu = **kaca putih tipis** di atas latar halaman, bukan blok gelap pekat.
 *
 * Sengaja `var` (bukan `@Composable get()`) supaya 672 pemakaian yang sudah ada tidak perlu
 * diubah dan tidak ada satu pun yang jadi error compile. Nilainya diperbarui oleh
 * [turunkanWarnaPermukaan] setiap kali tema dimuat atau disimpan.
 */
var KyoraCard = Color(0x1AFFFFFF)
    private set
val KyoraCardForeground = Color(0xFFF5F4F8)

/** Warna aksen utama (teks, ikon, tombol): selalu mengikuti pilihan pengguna di Gaya Aplikasi. */
val KyoraPrimary: Color
    get() = Color(aksenAktif().primary)

/**
 * Isian solid untuk tombol/chip/penanda aktif: warna aksen **pekat** (`actionFrom`),
 * bukan [KyoraPrimary] yang lebih terang untuk teks & ikon.
 */
val KyoraAksiIsi: Color
    get() = Color(aksenAktif().actionFrom)

val KyoraPrimaryForeground = Color(0xFFFFFFFF)
val KyoraSecondary = Color(0x1FFFFFFF)
val KyoraSecondaryForeground = Color(0xFFD8D4E4)
val KyoraMuted = Color(0x1FFFFFFF)

var KyoraMutedForeground = Color(0xFFA1ADC4)
    private set

/**
 * Warna percakapan: gelembung pesan sendiri dan cahaya latar chat memakai `chatFrom`/`chatTo`
 * dari aksen aktif, jadi ruang chat selalu senada dengan sisa antarmuka.
 */
val KyoraChatFrom: Color
    get() = Color(aksenAktif().chatFrom)
val KyoraChatTo: Color
    get() = Color(aksenAktif().chatTo)
val KyoraChatAccent: Color
    get() = Color(aksenAktif().primary)

val KyoraAccent: Color
    get() = Color(aksenAktif().primary)

/**
 * Nama lama untuk warna aksen ([KyoraViolet], [KyoraVioletDeep], [KyoraVioletSoft]).
 *
 * Namanya warisan masa aksen violet tetap, tetapi nilainya sudah mengikuti aksen aktif: dipakai
 * penanda "sudah ditonton", aksen percakapan, dan beberapa semburat. Dipertahankan supaya
 * puluhan pemakaian lama tidak perlu diubah sekaligus.
 */
val KyoraViolet: Color
    get() = Color(aksenAktif().primary)
val KyoraVioletDeep: Color
    get() = Color(aksenAktif().glowTop)
val KyoraVioletSoft: Color
    get() = Color(aksenAktif().actionTo)
val KyoraAccentForeground = Color(0xFF1A1030)
val KyoraDestructive = Color(0xFFEF4444)

/** Dipakai sebagai warna ISIAN (track, chip nonaktif) — bukan garis tepi. */
var KyoraBorder = Color(0x24FFFFFF)
    private set
val KyoraInput = Color(0x1AFFFFFF)

/** Cincin fokus: warna aksen aktif, supaya kolom yang sedang diisi terlihat menyala. */
val KyoraRing: Color
    get() = Color(aksenAktif().primary)

/** Warna aksen tambahan (status & lencana) — tetap, tidak ikut tema. */
val KyoraGold = Color(0xFFF5B301)
val KyoraSuccess = Color(0xFF22C55E)
val KyoraRose = Color(0xFFF43F5E)

/**
 * Warna peran pengguna.
 *
 *  - [KyoraAdminBadge] — biru verified, HANYA untuk admin (mis. gxyenndev@gmail.com). Biru ini
 *    bukan sisa tema lama: ia sengaja tetap biru karena artinya "terverifikasi", sama seperti
 *    lencana centang di layanan lain.
 *  - [KyoraMemberBadge] — abu netral untuk member biasa: tanpa centang biru sama sekali,
 *    supaya tidak ada kesan "semua orang terverifikasi".
 */
val KyoraAdminBadge = Color(0xFF1D9BF0)
val KyoraMemberBadge = Color(0xFF9C97AC)

/**
 * Permukaan bottom sheet / popup pengaturan.
 *
 * Sedikit terangkat dari latar dan diberi garis rambut supaya panelnya tetap terlihat,
 * tanpa menyatu dengan halaman.
 */
val KyoraSheetSurface: Color
    // Kaca blur semi-transparan: latar di belakang popup diburamkan (Android 12+) dan tetap samar
    // terlihat; selain itu dibuat hampir pekat supaya teks terbaca.
    get() = if (android.os.Build.VERSION.SDK_INT >= 31) LatarAtas.copy(alpha = 0.72f) else LatarAtas.copy(alpha = 0.95f)

/** Garis tepi sheet: garis rambut putih 12% — dulu `Transparent`, jadi sheet tampak tanpa tepi. */
val KyoraSheetBorder = Color(0x1FFFFFFF)

/** Permukaan mengambang (Mini Player, panel, kontrol pemutar) — kaca gelap di atas latar. */
val GlassSurface = LatarAtas
val GlassSurfaceSoft = Color(0x24FFFFFF)
val GlassNavSurface = LatarAtas

/** Garis tepi permukaan mengambang — garis rambut, bukan `Transparent`. */
val GlassBorder = Color(0x1FFFFFFF)

/* ══════════════════════════════════════════════════════════════════════════════════════════════
 *  Tema global (Opsi A) — bahasa visual "kaca & cahaya".
 *
 *  Semua layar memakai satu keluarga warna ini supaya terasa satu aplikasi, bukan kumpulan
 *  halaman. Aturannya dijaga ketat:
 *   • Latar tetap **hitam pekat**; warna hanya hadir sebagai *semburat* tipis di belakang konten.
 *   • Cahaya hanya di elemen aktif/premium — bukan di mana-mana.
 *   • Garis pemisah selalu garis rambut putih transparan, bukan garis berwarna tebal.
 *   • Semua warna bercahaya diturunkan dari aksen aktif, jadi mengganti tema ikut mengganti
 *     semburat latar, banner, tombol, dan gelembung chat sekaligus.
 * ══════════════════════════════════════════════════════════════════════════════════════════════ */

/** Semburat tipis permukaan — terbaca di atas hitam tanpa menerangi konten. */
val KyoraSurfaceTint = Color(0x14FFFFFF)

/** Warna semburat latar: diambil dari aksen aktif (`glowTop` → `glowBottom`). */
val KyoraGlowTop: Color
    get() = Color(aksenAktif().glowTop)
val KyoraGlowBottom: Color
    get() = Color(aksenAktif().glowBottom)

/**
 * Garis rambut putih untuk tepi kartu kaca — 8–15% saja.
 *
 * Sebelumnya `Transparent`: setiap kartu, sheet, dan panel kehilangan tepinya sehingga permukaan
 * kaca menyatu dengan latar dan terlihat seperti kotak tanpa bentuk. Nilainya netral (putih),
 * jadi tetap benar untuk kedelapan aksen.
 */
val KyoraHairline = Color(0x1FFFFFFF)
val KyoraHairlineSoft = Color(0x0FFFFFFF)

/** Gradien banner/hero (kiri → kanan), mengikuti `bannerFrom`/`bannerTo` aksen aktif. */
val KyoraBannerFrom: Color
    get() = Color(aksenAktif().bannerFrom)
val KyoraBannerMid: Color
    get() = campur(Color(aksenAktif().bannerFrom), Color(aksenAktif().bannerTo), 0.5f)
val KyoraBannerTo: Color
    get() = Color(aksenAktif().bannerTo)

/** Gradien tombol aksi utama di atas hero: `actionFrom` → `actionTo` aksen aktif. */
val KyoraActionFrom: Color
    get() = Color(aksenAktif().actionFrom)
val KyoraActionTo: Color
    get() = Color(aksenAktif().actionTo)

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
 * Dipanggil [StyleStore] setiap kali tema dimuat atau disimpan. Permukaan Kyora adalah kaca
 * putih **netral**, jadi yang perlu dipastikan hanya bahwa nilainya kembali ke netral (bukan
 * sisa semburat aksen sebelumnya) dan teks redup tetap terbaca di atas latar gelap.
 */
@Suppress("UNUSED_PARAMETER")
fun turunkanWarnaPermukaan(aksen: Aksen) {
    // Kaca tetap netral: aksen hanya mewarnai cahaya, banner, tombol, dan penanda — bukan
    // permukaan. Dengan begitu mengganti aksen tidak pernah membuat teks kehilangan kontras.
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

/** Garis pemisah baris pengaturan — garis rambut, bukan `Transparent`. */
val PanelGaris = Color(0x1FFFFFFF)

/** Permukaan kaca: putih tembus pandang di atas latar Kyora, dengan garis tepi tipis. */
val KacaIsi = Color(0x1AFFFFFF)
val KacaGaris = Color(0x1FFFFFFF)

/** Latar popup: gelap pekat sedikit keunguan supaya teks tetap terbaca di atas konten apa pun. */
val KacaDialog = LatarAtas

/** Isian kolom teks di dalam popup: sedikit lebih terang dari [KacaDialog] supaya batasnya jelas. */
val KyoraKolomPopup = Color(0x17FFFFFF)

/** Garis lembut khusus kontrol form (checkbox, kolom isian) — satu-satunya tempat garis dipakai. */
val KyoraGarisForm = Color(0x40FFFFFF)

/**
 * Tag/label kecil di dalam kartu (ONA, Tayang, Episode, skor): kapsul semburat aksen tipis.
 *
 * Dulu violet mati `#413364`, jadi tag tetap ungu walaupun temanya hijau atau oranye. Sekarang
 * isinya aksen aktif 30% dan teksnya putih yang digeser sedikit ke arah aksen.
 */
val KyoraTagIsi: Color
    get() = Color(aksenAktif().actionFrom).copy(alpha = 0.30f)
val KyoraTagTeks: Color
    get() = campur(Color(0xFFF5F4F8), Color(aksenAktif().primary), 0.35f)

val KyoraBiruPopup: Color
    get() = KyoraAksiIsi

/**
 * Palet gradien ikon: tiga variasi dari aksen aktif, dipilih stabil dari teks.
 *
 * Dulu tiga pasang periwinkle–violet mati, sehingga ikon tetap ungu di tema apa pun.
 */
val PaletGradien: List<List<Color>>
    get() {
        val a = aksenAktif()
        val p = Color(a.primary)
        val f = Color(a.actionFrom)
        return listOf(
            listOf(campur(p, Color.White, 0.10f), f),
            listOf(p, campur(f, Color.Black, 0.18f)),
            listOf(campur(p, Color.White, 0.24f), campur(f, Color.White, 0.12f)),
        )
    }

fun gradienDari(seed: String): List<Color> {
    val palet = PaletGradien
    return palet[(seed.hashCode() and 0x7fffffff) % palet.size]
}

/** Permukaan kaca cair: isi bergradien dan garis tepi berefraksi (lihat `Kaca.kt`). */
val KacaBrush: androidx.compose.ui.graphics.Brush = KacaCairIsi
val KacaGarisBrush: androidx.compose.ui.graphics.Brush = KacaCairGaris

/**
 * Isian aksi utama (tombol, chip aktif, tab aktif).
 *
 * Memakai aksen **pekat** (`actionFrom`) supaya teks putih di atasnya tetap terbaca jelas;
 * aksen terang [KyoraPrimary] dipakai untuk teks dan ikon di atas latar gelap. Ujung atas
 * gradien dicampur putih sedikit supaya tombolnya terlihat menyala, bukan rata.
 */
val KyoraPrimaryBrush: androidx.compose.ui.graphics.Brush
    get() {
        val dasar = Color(aksenAktif().actionFrom)
        return androidx.compose.ui.graphics.Brush.linearGradient(
            0f to campur(dasar, Color.White, 0.06f),
            1f to dasar,
        )
    }

/** Isian keadaan **terpilih** (tab, chip): semburat aksen tipis, bukan blok penuh. */
val KyoraPilihanBrush: androidx.compose.ui.graphics.Brush
    get() = androidx.compose.ui.graphics.SolidColor(Color(aksenAktif().actionFrom).copy(alpha = 0.28f))

/** Gradien ikon diagonal dua warna, tanpa kilau putih. */
fun kilapBrush(c: List<Color>): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.Brush.linearGradient(c)

/** Gradien ikon beraksen: aksen terang ke aksen pekat, tanpa sorot putih. */
val KyoraIkonBrush: androidx.compose.ui.graphics.Brush
    get() {
        val a = aksenAktif()
        return androidx.compose.ui.graphics.Brush.linearGradient(
            0f to Color(a.primary),
            1f to Color(a.actionFrom),
        )
    }
