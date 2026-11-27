package com.kyora.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.kyora.app.data.UserRole
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent

/**
 * Tag **DEVELOPER** yang bisa diatur Developer sendiri.
 *
 * Gayanya dirakit dari **tiga pilihan yang berdiri sendiri** — [WarnaTagDev] (warna),
 * [BentukTagDev] (ujung/pinggiran), dan [IkonTagDev] (ikon, boleh kosong). Ketiganya bisa
 * dikombinasikan bebas, jadi jumlah gayanya 14 × 6 × 12 tanpa perlu mendaftarkan satu per satu.
 *
 * Warnanya pekat dan bergradien (lihat [TagDevBanner]).
 */
data class GayaTagDev(
    val warna: WarnaTagDev = WARNA_TAG_DEV.first(),
    val bentuk: BentukTagDev = BentukTagDev.KAPSUL,
    val ikon: IkonTagDev = IKON_BAWAAN,
    /** Paduan warna siap pakai. `null` = gradien dari [warna]. */
    val tema: TemaTagDev? = null,
) {
    /** Bentuk tersimpan di server: `warna.bentuk.ikon[.tema]`, mis. `violet.pita.mahkota.aurora`. */
    val kode: String get() = buildString {
        append(warna.id); append('.'); append(bentuk.id); append('.'); append(ikon.id)
        tema?.takeIf { it.id != "klasik" }?.let { append('.'); append(it.id) }
    }

    /** Tiga warna gradien yang benar-benar digambar. */
    val paduan: List<Color>
        get() = tema?.warna?.takeIf { it.isNotEmpty() } ?: listOf(
            lerp(warna.warna, Color.White, 0.22f),
            warna.warna,
            lerp(warna.warna, Color(0xFF1E0B4B), 0.42f),
        )
}

/** **Tema** pita — paduan tiga warna. Daftar kosong berarti mengikuti warna dasar. */
data class TemaTagDev(val id: String, val nama: String, val warna: List<Color>)

private fun tema(id: String, nama: String, a: Long, b: Long, c: Long) =
    TemaTagDev(id, nama, listOf(Color(a), Color(b), Color(c)))

val TEMA_TAG_DEV: List<TemaTagDev> = listOf(
    TemaTagDev("klasik", "Ikut warna", emptyList()),
    tema("aurora", "Aurora", 0xFF06B6D4, 0xFF6366F1, 0xFFA855F7),
    tema("galaksi", "Galaksi", 0xFF1E1B4B, 0xFF6D28D9, 0xFFDB2777),
    tema("neon", "Neon", 0xFFF000B8, 0xFF7C3AED, 0xFF00D4FF),
    tema("emas", "Emas", 0xFF92400E, 0xFFF59E0B, 0xFFB45309),
    tema("es", "Es", 0xFF0369A1, 0xFF38BDF8, 0xFF2563EB),
    tema("sakura", "Sakura", 0xFFDB2777, 0xFFF472B6, 0xFFA855F7),
    tema("hutan", "Hutan", 0xFF065F46, 0xFF10B981, 0xFF0F766E),
    tema("pelangi", "Pelangi", 0xFFEF4444, 0xFF16A34A, 0xFF7C3AED),
    tema("magma", "Magma", 0xFF7F1D1D, 0xFFEF4444, 0xFFF97316),
    tema("laut", "Laut", 0xFF1E3A8A, 0xFF0EA5E9, 0xFF0D9488),
    tema("senja", "Senja", 0xFF7C3AED, 0xFFE11D48, 0xFFF97316),
    tema("permen", "Permen", 0xFFEC4899, 0xFF8B5CF6, 0xFF0EA5E9),
    tema("obsidian", "Obsidian", 0xFF020617, 0xFF475569, 0xFF0F172A),
)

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
    IkonTagDev("mahkota", "Mahkota", IkonLencana.Mahkota),
    IkonTagDev("permata", "Permata", IkonLencana.Permata),
    IkonTagDev("petir", "Petir", IkonLencana.Petir),
    IkonTagDev("roket", "Roket", IkonLencana.Roket),
    IkonTagDev("star", "Bintang", IkonLencana.Bintang),
    IkonTagDev("kilau", "Kilau", IkonLencana.Kilau),
    IkonTagDev("verified", "Centang", IkonLencana.Centang),
    IkonTagDev("perisai", "Perisai", IkonLencana.Perisai),
    IkonTagDev("api", "Api", IkonLencana.Api),
    IkonTagDev("kode", "Kode", IkonLencana.Kode),
    IkonTagDev("hati", "Hati", IkonLencana.Hati),
    IkonTagDev("bulan", "Bulan", IkonLencana.Bulan),
    IkonTagDev("film", "Play", IkonLencana.Play),
    IkonTagDev("kunci", "Kunci", IkonLencana.Kunci),
    IkonTagDev("pengumuman", "Pengumuman", KyoraIcons.Campaign),
    IkonTagDev("orang", "Orang", KyoraIcons.Person),
)

/** Ikon bawaan saat belum memilih apa pun. */
private val IKON_BAWAAN: IkonTagDev = IKON_TAG_DEV.first { it.id == "mahkota" }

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
    return GayaTagDev(
        warna = WARNA_TAG_DEV.firstOrNull { it.id == idWarna } ?: WARNA_TAG_DEV.first(),
        bentuk = BENTUK_TAG_DEV.firstOrNull { it.id == bagian.getOrNull(1) } ?: BentukTagDev.KAPSUL,
        ikon = IKON_TAG_DEV.firstOrNull { it.id == bagian.getOrNull(2) } ?: IKON_BAWAAN,
        tema = TEMA_TAG_DEV.firstOrNull { it.id == bagian.getOrNull(3) && it.warna.isNotEmpty() },
    )
}

/** Gaya admin; kode kosong memakai bawaan biru berperisai (beda dari bawaan Developer). */
fun gayaTagAdmin(kode: String?): GayaTagDev =
    gayaTagDev(kode?.takeIf { it.isNotBlank() } ?: "azure.kapsul.perisai")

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

/**
 * Pita lencana: gradien pekat, garis tepi mengilap, ikon dalam bulatan, teks putih berbayang,
 * dan kilau yang menyapu. [animasi] dimatikan bila tidak diperlukan.
 */
@Composable
fun TagDevBanner(
    style: GayaTagDev,
    modifier: Modifier = Modifier,
    teks: String = "DEVELOPER",
    fontSize: Float = 8.5f,
    animasi: Boolean = true,
) {
    val bentuk = remember(style.bentuk) { BentukTag(style.bentuk) }
    val paduan = style.paduan
    val kilau = if (animasi) {
        val transisi = rememberInfiniteTransition(label = "tagDev")
        transisi.animateFloat(
            initialValue = -0.6f,
            targetValue = 2.2f,
            animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
            label = "kilauTag",
        )
    } else {
        null
    }
    val tinggi = fontSize.dp + 6.dp
    val padUjung = tinggi * style.bentuk.padUjung * 0.8f

    Row(
        modifier
            .height(tinggi)
            .clip(bentuk)
            .background(Brush.horizontalGradient(paduan))
            .drawWithContent {
                // Separuh atas lebih terang supaya terlihat timbul.
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.Transparent, Color.Black.copy(alpha = 0.18f)),
                    ),
                )
                kilau?.value?.let { k ->
                    val x = k * size.width
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                            start = Offset(x, 0f),
                            end = Offset(x + size.height * 1.6f, size.height),
                        ),
                    )
                }
                drawContent()
            }
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.75f), paduan.last())), bentuk)
            .padding(start = 4.dp + padUjung, end = 7.dp + padUjung),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        style.ikon.ikon?.let { vektor ->
            Box(
                Modifier
                    .size(tinggi - 3.dp)
                    .background(Color.Black.copy(alpha = 0.24f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(vektor, contentDescription = null, tint = Color.White, modifier = Modifier.size(tinggi - 5.5.dp))
            }
            Spacer(Modifier.width(3.5.dp))
        } ?: Spacer(Modifier.width(3.dp))
        Text(
            text = teks,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontSize = fontSize.sp,
                lineHeight = fontSize.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
                shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1.5f), 3f),
            ),
        )
    }
}

/** Developer = pemilik asli, atau akun yang diberi label "Developer". */
fun sebagaiDeveloper(isOwner: Boolean, tag: String): Boolean =
    isOwner || tag.trim().equals("developer", ignoreCase = true)

/**
 * **Satu-satunya** lencana peran. Dipakai di chat, komentar, beranda, daftar, dan profil, jadi
 * gaya yang dipilih tampil sama persis di semua tempat. Member tanpa label tidak menggambar apa pun.
 */
@Composable
fun LencanaPeran(
    isOwner: Boolean,
    role: UserRole,
    modifier: Modifier = Modifier,
    tag: String = "",
    devTagStyle: String = "",
    adminTagStyle: String = "",
    fontSize: Float = 8f,
) {
    val dev = sebagaiDeveloper(isOwner, tag)
    when {
        dev -> TagDevBanner(gayaTagDev(devTagStyle), modifier, "DEVELOPER", fontSize)
        role == UserRole.ADMIN -> TagDevBanner(
            gayaTagAdmin(adminTagStyle), modifier, tag.ifBlank { "ADMIN" }.uppercase(), fontSize,
        )
        tag.isNotBlank() -> Box(
            modifier
                .clip(RoundedCornerShape(50))
                .background(KyoraAccent.copy(alpha = 0.18f))
                .padding(horizontal = 6.dp, vertical = 1.dp),
        ) {
            Text(tag.uppercase(), color = KyoraAccent, fontSize = fontSize.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}
