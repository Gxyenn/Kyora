package com.kyora.app.ui.components

import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.icons.KyoraIcons

/**
 * Tag **DEVELOPER** yang bisa diatur Developer sendiri.
 *
 * Gayanya dirakit dari **tiga pilihan yang berdiri sendiri** — [WarnaTagDev] (warna),
 * [BentukTagDev] (ujung/pinggiran), dan [IkonTagDev] (ikon, boleh kosong). Ketiganya bisa
 * dikombinasikan bebas, jadi jumlah gayanya 14 × 6 × 12 tanpa perlu mendaftarkan satu per satu.
 *
 * Semuanya diwarnai lembut: warna dasar disimpan di [WarnaTagDev], lalu diterangkan dan dibuat
 * sedikit tembus pandang saat digambar (lihat [TagDevBanner]). Dengan begitu tag menyatu dengan
 * latar gelap Kyora, bukan tampak seperti stiker yang menempel.
 */
data class GayaTagDev(
    val warna: WarnaTagDev = WARNA_TAG_DEV.first(),
    val bentuk: BentukTagDev = BENTUK_TAG_DEV.first(),
    val ikon: IkonTagDev = IKON_BAWAAN,
    /** Tema tampilan pita (gradien + glow). `null` = gaya klasik. */
    val tema: TemaTagDev? = null,
    /** Gaya bingkai di sekeliling centang Developer. `null` = bingkai bawaan. */
    val bingkai: BingkaiTagDev? = null,
    /** Warna centang di samping nama (id dari [WARNA_CENTANG]); "off" = centang disembunyikan. */
    val centang: String = "biru",
) {
    /** Bentuk tersimpan di server: `warna.bentuk.ikon[.tema][.bingkai]`, mis. `violet.pita.star.aurora.glow`. */
    val kode: String get() = buildString {
        append(warna.id); append('.'); append(bentuk.id); append('.'); append(ikon.id)
        if (tema != null || bingkai != null || centang != "biru") { append('.'); append(tema?.id ?: "klasik") }
        if (bingkai != null || centang != "biru") { append('.'); append(bingkai?.id ?: "bawaan") }
        if (centang != "biru") { append(".c-"); append(centang) }
    }
}

/**
 * **Tema** pita — paket tampilan siap-pakai di atas warna dasar: masing-masing punya gradien
 * dua warna dan intensitas cahaya (glow) sendiri, jadi pita terlihat jauh lebih hidup daripada
 * isian rata, tanpa perlu mengubah warna yang dipilih pengguna.
 */
data class TemaTagDev(val id: String, val nama: String, val warnaKedua: Color, val glow: Float)

val TEMA_TAG_DEV: List<TemaTagDev> = listOf(
    TemaTagDev("klasik", "Klasik", Color.Transparent, 0f),          // isian rata versi lama
    TemaTagDev("aurora", "Aurora", Color(0xFF22D3EE), 0.30f),       // utara: ungu→cyan
    TemaTagDev("galaksi", "Galaksi", Color(0xFF6366F1), 0.34f),     // ungu dalam→indigo
    TemaTagDev("neon", "Neon", Color(0xFFEC4899), 0.42f),           // menyala kontras
    TemaTagDev("emas", "Emas", Color(0xFFFBBF24), 0.36f),           // mewah hangat
    TemaTagDev("es", "Es", Color(0xFF7DD3FC), 0.26f),               // dingin jernih
    TemaTagDev("sakura", "Sakura", Color(0xFFF9A8D4), 0.28f),       // lembut pucat
    TemaTagDev("hutan", "Hutan", Color(0xFF34D399), 0.26f),         // hijau segar
    TemaTagDev("senja", "Senja", Color(0xFFF97316), 0.34f),
    TemaTagDev("laut", "Laut", Color(0xFF0EA5E9), 0.30f),
    TemaTagDev("lava", "Lava", Color(0xFFDC2626), 0.40f),
    TemaTagDev("permen", "Permen", Color(0xFFA855F7), 0.34f),
    TemaTagDev("malam", "Malam", Color(0xFF1E1B4B), 0.20f),
)

/**
 * Tema **khusus Developer Utama** — hanya tampil di pemilih gaya milik pemilik asli. Kodenya
 * tetap dibaca [gayaTagDev] di semua perangkat, jadi pita tetap tampak benar untuk orang lain
 * walaupun mereka tidak punya akses memilih tema ini.
 */
val TEMA_TAG_DEV_UTAMA: List<TemaTagDev> = listOf(
    TemaTagDev("utama", "Utama", Color(0xFFFFD54A), 0.52f),         // emas putih cemerlang
    TemaTagDev("kosmik", "Kosmik", Color(0xFFC026D3), 0.46f),       // magenta luar angkasa
    TemaTagDev("spektrum", "Spektrum", Color(0xFF2DD4BF), 0.44f),   // teal prisma
    TemaTagDev("obsidian", "Obsidian", Color(0xFF64748B), 0.26f),   // krom gelap
)

/** **Bingkai** di sekeliling centang Developer — masing-masing gaya gambar efeknya sendiri. */
enum class BingkaiTagDev(val id: String, val nama: String) {
    BAWAAN("bawaan", "Bawaan"),
    GLOW("glow", "Glow"),
    CINCIN("cincin", "Cincin Ganda"),
    ORBIT("orbit", "Orbit Berputar"),
    BERLIAN("berlian", "BerliAN"),
    API("api", "Nyala"),
    /** Dua bingkai terakhir khusus Developer Utama — tidak muncul di pemilih milik orang lain. */
    AURORA("aurora", "Aurora"),
    KAISAR("kaisar", "Kaisar"),
}

/**
 * Warna dasar tag. Hanya **satu** warna yang disimpan; versi terang, tembus pandang, dan garis
 * tepinya dihitung otomatis saat digambar — itulah yang membuat semua gaya terasa satu keluarga.
 */
data class WarnaTagDev(val id: String, val nama: String, val warna: Color)

/** Bentuk ujung/pinggiran tag. [padUjung] adalah ruang ekstra (pecahan tinggi) agar teks tidak
 *  menabrak ujung yang lancip atau berlekuk. */
enum class BentukTagDev(val id: String, val nama: String, val padUjung: Float) {
    PITA("pita", "Pita", 0.30f),
    WALET("walet", "Walet", 0.50f),
    LANCIP("lancip", "Lancip", 0.55f),
    MIRING("miring", "Miring", 0.34f),
    LURUS("lurus", "Kotak", 0f),
    KAPSUL("kapsul", "Kapsul", 0f),
    /** Ujung runcing satu sisi — seperti panah menunjuk ke kanan. */
    PANAH("panah", "Panah", 0.45f),
    /** Sisi kiri rata, sisi kanan bergerigi zig-zag — tiketbioskop/kupon. */
    TIKET("tiket", "Tiket", 0.34f),
    /** Sudut terpotong 45° di kedua ujung — bergaya "sci-fi". */
    POTONG("potong", "Potong", 0.30f),
    /** Ujung bulat ke dalam seperti daun. */
    DAUN("daun", "Daun", 0.36f),
    /** Kapsul dengan titik berlian di kedua ujung. */
    BERLIAN("berlian", "Berlian", 0.42f),
    /** Bawah lurus, atas melengkung seperti busur panggung. */
    LENGKUNG("lengkung", "Lengkung", 0f),
}

/** Ikon tag. `ikon = null` berarti **tanpa ikon** (hanya teks). */
data class IkonTagDev(val id: String, val nama: String, val ikon: ImageVector?)

/** 14 warna dasar — sengaja tidak terlalu pekat supaya hasil akhirnya lembut. */
val WARNA_TAG_DEV: List<WarnaTagDev> = listOf(
    WarnaTagDev("violet", "Violet", Color(0xFF8B5CF6)),
    WarnaTagDev("indigo", "Indigo", Color(0xFF6366F1)),
    WarnaTagDev("azure", "Azure", Color(0xFF3B82F6)),
    WarnaTagDev("cyan", "Cyan", Color(0xFF22D3EE)),
    WarnaTagDev("teal", "Teal", Color(0xFF14B8A6)),
    WarnaTagDev("emerald", "Emerald", Color(0xFF10B981)),
    WarnaTagDev("lime", "Lime", Color(0xFF84CC16)),
    WarnaTagDev("amber", "Amber", Color(0xFFF59E0B)),
    WarnaTagDev("orange", "Oranye", Color(0xFFFB923C)),
    WarnaTagDev("crimson", "Crimson", Color(0xFFEF4444)),
    WarnaTagDev("rose", "Rose", Color(0xFFF43F5E)),
    WarnaTagDev("pink", "Pink", Color(0xFFEC4899)),
    WarnaTagDev("magenta", "Magenta", Color(0xFFD946EF)),
    WarnaTagDev("slate", "Kelabu", Color(0xFF94A3B8)),
)

val BENTUK_TAG_DEV: List<BentukTagDev> = BentukTagDev.entries.toList()

/** Urutan di sini adalah urutan di pemilih; "Tanpa ikon" sengaja paling depan. */
val IKON_TAG_DEV: List<IkonTagDev> = listOf(
    IkonTagDev("none", "Tanpa ikon", null),
    IkonTagDev("mahkota", "Mahkota", BadgeIcons.Mahkota),
    IkonTagDev("petir", "Petir", BadgeIcons.Petir),
    IkonTagDev("permata", "Permata", BadgeIcons.Permata),
    IkonTagDev("star", "Bintang", KyoraIcons.Star),
    IkonTagDev("verified", "Centang", KyoraIcons.Verified),
    IkonTagDev("api", "Api", KyoraIcons.Whatshot),
    IkonTagDev("kilau", "Kilau", BadgeIcons.Kilau),
    IkonTagDev("kode", "Kode", BadgeIcons.Kode),
    IkonTagDev("perisai", "Perisai", BadgeIcons.Perisai),
    IkonTagDev("hati", "Hati", KyoraIcons.Favorite),
    IkonTagDev("film", "Film", KyoraIcons.MovieCreation),
    IkonTagDev("kunci", "Kunci", KyoraIcons.Lock),
    IkonTagDev("pengumuman", "Pengumuman", KyoraIcons.Campaign),
    IkonTagDev("orang", "Orang", KyoraIcons.Person),
)

/** Ikon bawaan saat Developer belum memilih apa pun. */
private val IKON_BAWAAN: IkonTagDev = IKON_TAG_DEV.first()

/** Id gaya versi lama (sebelum ada pilihan terpisah) → warna yang paling dekat sekarang. */
private val ALIAS_WARNA = mapOf(
    "sunset" to "orange",
    "royal" to "indigo",
    "mint" to "teal",
    "obsidian" to "slate",
)

/**
 * Baca kode gaya dari server.
 *
 * Toleran terhadap nilai lama: kode yang cuma berisi satu kata (mis. `"azure"` dari versi
 * sebelumnya) tetap dianggap warna, dengan ujung dan ikon bawaan. Apa pun yang tidak dikenal jatuh
 * ke gaya bawaan — tag tidak boleh gagal tampil hanya karena kodenya asing.
 */
fun gayaTagDev(kode: String?): GayaTagDev {
    val bagian = (kode ?: "").trim().lowercase().split(".")
    val idWarna = ALIAS_WARNA[bagian.getOrNull(0)] ?: bagian.getOrNull(0)
    val tema = bagian.getOrNull(3)?.takeIf { it.isNotBlank() && it != "klasik" }
        ?.let { id -> (TEMA_TAG_DEV + TEMA_TAG_DEV_UTAMA).firstOrNull { it.id == id } }
    val bingkai = bagian.getOrNull(4)?.takeIf { it.isNotBlank() && it != "bawaan" && !it.startsWith("c-") }
        ?.let { id -> BingkaiTagDev.entries.firstOrNull { it.id == id } }
    return GayaTagDev(
        warna = WARNA_TAG_DEV.firstOrNull { it.id == idWarna } ?: WARNA_TAG_DEV.first(),
        bentuk = BENTUK_TAG_DEV.firstOrNull { it.id == bagian.getOrNull(1) } ?: BENTUK_TAG_DEV.first(),
        // Logo di dalam badge dihapus: pita selalu teks saja.
        ikon = IKON_TAG_DEV.first(),
        tema = tema,
        bingkai = bingkai,
        // Cari bagian "c-…" di posisi mana pun: kode lama yang tersimpan bergeser tetap terbaca.
        centang = bagian.lastOrNull { it.startsWith("c-") }?.removePrefix("c-")
            ?.takeIf { id -> id == "off" || WARNA_CENTANG.any { it.first == id } } ?: "biru",
    )
}

/** Pilihan warna centang verifikasi di samping nama. */
val WARNA_CENTANG: List<Pair<String, Color>> = listOf(
    "biru" to Color(0xFF1D9BF0),
    "emas" to Color(0xFFF5B301),
    "hijau" to Color(0xFF22C55E),
    "ungu" to Color(0xFFA855F7),
    "pink" to Color(0xFFEC4899),
    "putih" to Color(0xFFE5E7EB),
)

/** Warna centang dari kode gaya; `null` bila dimatikan. */
fun warnaCentangDariGaya(kode: String?): Color? {
    val id = gayaTagDev(kode).centang
    if (id == "off") return null
    return WARNA_CENTANG.firstOrNull { it.first == id }?.second ?: WARNA_CENTANG.first().second
}

/** Warna teks/ikon: warna dasar yang diterangkan, supaya terbaca tanpa terlalu menyala. */
fun warnaTeksTag(warna: Color): Color = lerp(warna, Color.White, 0.68f)

/** Warna kedua gradien: dari tema bila dipilih, selain itu pasangan serasi warna dasarnya. */
fun warnaPasangan(warna: Color, tema: TemaTagDev? = null): Color {
    if (tema != null && tema.id != "klasik") return tema.warnaKedua
    val i = WARNA_TAG_DEV.indexOfFirst { it.warna == warna }
    return if (i < 0) lerp(warna, Color.White, 0.3f)
    else WARNA_TAG_DEV[(i + 2) % (WARNA_TAG_DEV.size - 1)].warna
}

/** Isian tag: gradien penuh. Sedikit digelapkan supaya teks putih tetap terbaca. */
fun isianTag(warna: Color, tema: TemaTagDev? = null): Brush {
    val kedua = warnaPasangan(warna, tema)
    return Brush.horizontalGradient(
        listOf(lerp(warna, Color.Black, 0.18f), lerp(kedua, Color.Black, 0.26f))
    )
}

/** Garis tepi tag: versi terang dari kedua warnanya. */
fun tepiTag(warna: Color, tema: TemaTagDev? = null): Color =
    lerp(lerp(warna, warnaPasangan(warna, tema), 0.5f), Color.White, 0.45f).copy(alpha = 0.85f)

/** Bentuk tag sesuai [BentukTagDev]. */
class BentukTag(private val jenis: BentukTagDev) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = size.width
        val h = size.height
        val path = Path()
        when (jenis) {
            // Lekuk V ke dalam di kedua ujung — bentuk paling mendekati referensi.
            BentukTagDev.PITA -> {
                val d = h * 0.30f
                path.moveTo(0f, 0f)
                path.lineTo(w, 0f)
                path.lineTo(w - d, h / 2f)
                path.lineTo(w, h)
                path.lineTo(0f, h)
                path.lineTo(d, h / 2f)
                path.close()
            }
            // Lekuk lebih dalam, seperti ekor burung walet.
            BentukTagDev.WALET -> {
                val d = h * 0.48f
                path.moveTo(0f, 0f)
                path.lineTo(w, 0f)
                path.lineTo(w - d, h / 2f)
                path.lineTo(w, h)
                path.lineTo(0f, h)
                path.lineTo(d, h / 2f)
                path.close()
            }
            // Kedua ujungnya runcing ke luar.
            BentukTagDev.LANCIP -> {
                val t = h * 0.55f
                path.moveTo(0f, h / 2f)
                path.lineTo(t, 0f)
                path.lineTo(w - t, 0f)
                path.lineTo(w, h / 2f)
                path.lineTo(w - t, h)
                path.lineTo(t, h)
                path.close()
            }
            // Jajar genjang: ujung miring searah.
            BentukTagDev.MIRING -> {
                val o = h * 0.34f
                path.moveTo(o, 0f)
                path.lineTo(w, 0f)
                path.lineTo(w - o, h)
                path.lineTo(0f, h)
                path.close()
            }
            BentukTagDev.LURUS -> path.addRoundRect(RoundRect(0f, 0f, w, h, h * 0.26f, h * 0.26f))
            BentukTagDev.KAPSUL -> path.addRoundRect(RoundRect(0f, 0f, w, h, h / 2f, h / 2f))
            // Panah: sisi kiri rata, ujung kanan runcing keluar.
            BentukTagDev.PANAH -> {
                path.moveTo(0f, 0f)
                path.lineTo(w - h * 0.5f, 0f)
                path.lineTo(w, h / 2f)
                path.lineTo(w - h * 0.5f, h)
                path.lineTo(0f, h)
                path.close()
            }
            // Tiket: kiri rata, kanan bergerigi zig-zag kecil (3 gigi).
            BentukTagDev.TIKET -> {
                val gigi = 3
                val tinggiGigi = h / (gigi * 2f)
                path.moveTo(0f, 0f)
                path.lineTo(w - h * 0.18f, 0f)
                var y = 0f
                for (i in 0 until gigi) {
                    path.lineTo(w - h * 0.18f - tinggiGigi, y + tinggiGigi)
                    y += tinggiGigi * 2f
                    path.lineTo(w - h * 0.18f, y)
                }
                path.lineTo(0f, h)
                path.close()
            }
            // Potong: kedua sudut kiri-atas dan kanan-bawah terpotong 45°.
            BentukTagDev.POTONG -> {
                val d = h * 0.55f
                path.moveTo(d, 0f)
                path.lineTo(w, 0f)
                path.lineTo(w, h - d)
                path.lineTo(w - d, h)
                path.lineTo(0f, h)
                path.lineTo(0f, d)
                path.close()
            }
            // Daun: kedua ujung melengkung ke dalam (kuadratik), terasa organik.
            BentukTagDev.DAUN -> {
                val d = h * 0.42f
                path.moveTo(0f, 0f)
                path.lineTo(w, 0f)
                path.quadraticBezierTo(w - d, h / 2f, w, h)
                path.lineTo(0f, h)
                path.quadraticBezierTo(d, h / 2f, 0f, 0f)
                path.close()
            }
            // Berlian: kapsul dengan titik runcing kecil di tengah tiap ujung.
            BentukTagDev.BERLIAN -> {
                val d = h * 0.5f
                val r = h * 0.5f
                path.moveTo(r, 0f)
                path.lineTo(w - r, 0f)
                path.lineTo(w, h / 2f)
                path.lineTo(w - r, h)
                path.lineTo(r, h)
                path.lineTo(0f, h / 2f)
                path.close()
            }
            // Lengkung: atas berbentuk busur, bawah lurus — seperti papan nama panggung.
            BentukTagDev.LENGKUNG -> {
                val r = h * 0.5f
                path.moveTo(r, 0f)
                path.lineTo(w - r, 0f)
                path.quadraticBezierTo(w + r * 0.35f, h * 0.5f, w - r * 0.4f, h)
                path.lineTo(r * 0.4f, h)
                path.quadraticBezierTo(-r * 0.35f, h * 0.5f, r, 0f)
                path.close()
            }
        }
        return Outline.Generic(path)
    }
}

/** Waktu animasi lencana 0..1 yang berulang mulus; diam di satu pose bila [animasi] mati. */
@Composable
internal fun waktuLencana(animasi: Boolean = true): State<Float> =
    if (animasi) {
        rememberInfiniteTransition(label = "lencana").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
            label = "waktuLencana",
        )
    } else {
        rememberUpdatedState(0.08f)
    }

/** Bulu/kerlip: dua lengkung dari pangkal ke ujung. */
internal fun jalurBulu(dari: Offset, ke: Offset, lebar: Float): Path {
    val tengah = Offset((dari.x + ke.x) / 2f, (dari.y + ke.y) / 2f)
    val panjang = hypot(ke.x - dari.x, ke.y - dari.y).coerceAtLeast(1f)
    val n = Offset(-(ke.y - dari.y) / panjang * lebar, (ke.x - dari.x) / panjang * lebar)
    return Path().apply {
        moveTo(dari.x, dari.y)
        quadraticBezierTo(tengah.x + n.x, tengah.y + n.y, ke.x, ke.y)
        quadraticBezierTo(tengah.x - n.x, tengah.y - n.y, dari.x, dari.y)
        close()
    }
}

/** Kerlip empat sudut. */
internal fun DrawScope.kerlipLencana(p: Offset, besar: Float, warna: Color = Color.White) {
    if (besar <= 0.5f) return
    drawCircle(warna.copy(alpha = 0.28f), besar * 0.75f, p)
    drawPath(jalurBulu(Offset(p.x - besar, p.y), Offset(p.x + besar, p.y), besar * 0.28f), warna)
    drawPath(jalurBulu(Offset(p.x, p.y - besar), Offset(p.x, p.y + besar), besar * 0.28f), warna)
}

/** Tingkat kemewahan pita: Developer paling megah (permata emas), Admin di bawahnya. */
enum class TingkatTagDev { DEVELOPER, ADMIN }

/**
 * Pita tag DEVELOPER/ADMIN.
 *
 *  • [TingkatTagDev.DEVELOPER] — paling mewah: permata emas di kedua
 *    ujung, pendar berdenyut, gradien mengalir, pantulan kaca, kilau menyapu, dan kerlip.
 *  • [TingkatTagDev.ADMIN] — satu tingkat di bawahnya: tanpa permata dan kerlip, tetapi tetap punya
 *    gradasi mengalir, pantulan kaca, kilau menyapu, dan pendar lembut.
 *
 * [animasi] dimatikan di daftar pemilih gaya supaya tidak ada puluhan animasi berjalan sekaligus.
 */
@Composable
fun TagDevBanner(
    style: GayaTagDev,
    modifier: Modifier = Modifier,
    teks: String = "DEVELOPER",
    fontSize: Float = 8.5f,
    animasi: Boolean = true,
    /** Kompatibilitas pemanggil lama: `true` = Developer, `false` = Admin. */
    megah: Boolean = true,
    tingkat: TingkatTagDev = if (megah) TingkatTagDev.DEVELOPER else TingkatTagDev.ADMIN,
) {
    // Tidak ada lagi beda Admin/Developer: semua pita tampil sama.
    val dev = false
    // Dibaca hanya saat menggambar, jadi animasinya tidak memicu recompose.
    val waktu = waktuLencana(animasi)

    val bentuk = remember(style.bentuk) { BentukTag(style.bentuk) }
    val temaAktif = style.tema?.takeIf { it.id != "klasik" }
    val warna = style.warna.warna
    val kedua = warnaPasangan(warna, temaAktif)
    val kuatPendar = if (dev) 0.7f + (temaAktif?.glow ?: 0.2f) else 0.42f

    // Tinggi pita diperkirakan dari ukuran teksnya; dipakai untuk menghitung ruang ujung.
    val tinggi = fontSize.dp + 7.dp
    val padUjung = tinggi * style.bentuk.padUjung

    Box(
        modifier = modifier
            // Ruang kecil untuk permata di kedua ujung (hanya Developer).
            .padding(horizontal = if (dev) tinggi * 0.28f else 0.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val path = (bentuk.createOutline(size, layoutDirection, this) as Outline.Generic).path
                val gelapA = lerp(warna, Color.Black, 0.12f)
                val gelapB = lerp(kedua, Color.Black, 0.18f)
                val terang = lerp(warna, Color.White, 0.45f)
                onDrawWithContent {
                    val t = waktu.value
                    val dua = 2f * PI.toFloat()
                    val napas = 0.5f + 0.5f * sin(dua * t * 3f)

                    // Pendar berlapis yang berdenyut.
                    listOf(6.dp to 0.10f, 3.5.dp to 0.20f, 1.8.dp to 0.38f).forEach { (tebal, a) ->
                        drawPath(
                            path,
                            lerp(warna, kedua, napas).copy(
                                alpha = (a * kuatPendar * (0.55f + 0.45f * napas)).coerceIn(0f, 1f),
                            ),
                            style = Stroke(tebal.toPx()),
                        )
                    }

                    // Isian gradien mengalir (periode cermin 2w, jadi sambungannya mulus).
                    val geser = t * (if (dev) 4f else 2f) * w
                    drawPath(
                        path,
                        Brush.linearGradient(
                            listOf(gelapA, gelapB, lerp(warna, kedua, 0.5f)),
                            start = Offset(geser, 0f),
                            end = Offset(geser + w, 0f),
                            tileMode = TileMode.Mirror,
                        ),
                    )
                    clipPath(path) {
                        // Pantulan kaca di separuh atas.
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = if (dev) 0.42f else 0.34f),
                                0.5f to Color.White.copy(alpha = 0.08f),
                                0.51f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.18f),
                            ),
                        )
                        // Kilau miring: Developer dua kali per siklus, Admin sekali (lebih kalem).
                        val x = ((t * (if (dev) 2f else 1f)) % 1f) * (w * 2.4f) - w * 0.7f
                        drawLine(
                            Color.White.copy(alpha = if (dev) 0.50f else 0.38f),
                            Offset(x + h * 0.5f, -2f), Offset(x - h * 0.5f, h + 2f), h * 0.38f,
                        )
                        if (dev) drawLine(
                            Color.White.copy(alpha = 0.30f),
                            Offset(x + h * 1.1f, -2f), Offset(x + h * 0.1f, h + 2f), h * 0.12f,
                        )
                    }
                    // Garis tepi dengan cahaya yang berlari.
                    drawPath(
                        path,
                        Brush.linearGradient(
                            listOf(Color.White, terang.copy(alpha = 0.75f), kedua),
                            start = Offset(-geser, 0f),
                            end = Offset(-geser + w * 0.5f, h),
                            tileMode = TileMode.Mirror,
                        ),
                        style = Stroke(if (dev) 1.2.dp.toPx() else 1.dp.toPx()),
                    )

                    drawContent()

                    // Permata emas di kedua ujung (Developer saja), pengganti sayap.
                    if (dev) listOf(0f, w).forEach { x ->
                        val j = h * 0.24f
                        fun wajik(jari: Float) = Path().apply {
                            moveTo(x, h / 2f - jari)
                            lineTo(x + jari * 0.8f, h / 2f)
                            lineTo(x, h / 2f + jari)
                            lineTo(x - jari * 0.8f, h / 2f)
                            close()
                        }
                        drawPath(wajik(j * 1.35f), Color(0xFFFFE7A3))
                        drawPath(wajik(j * 0.8f), lerp(warna, kedua, napas))
                        drawCircle(Color.White, j * 0.18f, Offset(x - j * 0.12f, h / 2f - j * 0.2f))
                    }

                    // Kerlip bergantian di sekitar pita (Developer saja).
                    if (dev) listOf(Offset(w * 0.14f, 0f), Offset(w * 0.86f, h * 0.06f), Offset(w * 0.64f, h))
                        .forEachIndexed { i, o ->
                            val nyala = sin(dua * (t * 4f + i / 3f)).coerceAtLeast(0f)
                            kerlipLencana(o, h * 0.30f * nyala)
                        }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.padding(
                start = 7.dp + padUjung,
                end = 7.dp + padUjung,
                top = 2.dp,
                bottom = 2.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            style.ikon.ikon?.let { vektor ->
                Icon(
                    imageVector = vektor,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size((fontSize + 1.5f).dp)
                        .graphicsLayer {
                            val skala = 1f + (if (dev) 0.14f else 0.08f) * sin(2f * PI.toFloat() * waktu.value * 6f)
                            scaleX = skala
                            scaleY = skala
                        },
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = teks,
                color = Color.White,
                fontSize = fontSize.sp,
                fontWeight = if (dev) FontWeight.Black else FontWeight.ExtraBold,
                letterSpacing = if (dev) 0.7.sp else 0.5.sp,
                lineHeight = (fontSize * 1.2f).sp,
                style = TextStyle(
                    shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1.5f), 4f),
                ),
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}
