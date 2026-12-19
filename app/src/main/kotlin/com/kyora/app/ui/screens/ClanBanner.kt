package com.kyora.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.data.ClanSummary
import com.kyora.app.data.LencanaClan
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Warna identitas clan: tetap untuk ID yang sama, supaya tiap clan punya ciri sendiri. */
@Composable
internal fun warnaClan(id: String): Color {
    val palet = listOf(KyoraPrimary, Color(0xFF38BDF8), Color(0xFF14B8A6), KyoraGold, Color(0xFFF43F5E))
    return palet[Math.floorMod(id.hashCode(), palet.size)]
}

/** Parse kode hex warna kosmetik gacha (mis. "#F5C451"), kembali ke fallback bila kosong/tidak valid. */
internal fun parseWarnaHex(hex: String?, fallback: Color): Color {
    val clean = hex?.trim().orEmpty()
    if (!clean.startsWith("#") || (clean.length != 7 && clean.length != 9)) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(clean)) }.getOrDefault(fallback)
}

/** Warna dasar otomatis berdasarkan Level Clan (bila belum memasang warna gacha). */
internal fun warnaLevelClan(level: Int): Color = parseWarnaHex(hexLevelClan(level), Color(0xFF64748B))

internal fun hexLevelClan(level: Int): String = warnaTingkatClan(indeksTingkatClan(level))

/** Warna identitas aktif clan: utamakan warna gacha terpasang, lalu warna evolusi level clan. */
@Composable
internal fun warnaIdentitasClan(clan: ClanSummary): Color =
    parseWarnaHex(clan.equippedColorHex, warnaLevelClan(clan.level))

/** Bentuk emblem aktif clan: utamakan emblem gacha terpasang, lalu tier level clan. */
internal fun emblemIdentitasClan(clan: ClanSummary, fallbackTier: String = ""): String =
    clan.equippedEmblemIcon.ifBlank { fallbackTier.ifBlank { tierDariLevel(clan.level) } }

internal fun tierDariSeed(seed: String): String = when (Math.floorMod(seed.hashCode(), 5)) {
    0 -> "bulat"
    1 -> "perisai"
    2 -> "bintang"
    3 -> "kristal"
    else -> "mahkota"
}

/** Style badge baru terbuka tiap kelipatan 50 level: Lv 1 / 50 / 100 / 150 / 200 (maks Lv 1000). */
internal const val LEVEL_PER_STYLE_CLAN = 50
internal const val LEVEL_MAKS_CLAN = 1000

/** Kapasitas maksimal anggota clan sesuai level: 10 di Lv.1–4, +1 tiap 5 level hingga 210 di Lv.1000. */
internal fun kapasitasAnggotaClan(level: Int): Int =
    10 + (level.coerceIn(1, LEVEL_MAKS_CLAN) / 5)

/** 20 style badge: satu style baru tiap 50 level (Lv 1 – Lv 1000). Urutan sama dengan server. */
private val URUTAN_TIER_CLAN = listOf(
    "bulat", "perisai", "bintang", "kristal", "mahkota",
    "safir", "zamrud", "rubi", "topaz", "opal",
    "kobalt", "giok", "amber", "obsidian", "aurora",
    "nova", "galaksi", "petir", "fajar", "abadi",
)
private val NAMA_TINGKAT_CLAN = listOf(
    "Dasar", "Perisai", "Bintang", "Kristal", "Imperial",
    "Safir", "Zamrud", "Rubi", "Topaz", "Opal",
    "Kobalt", "Giok", "Amber", "Obsidian", "Aurora",
    "Nova", "Galaksi", "Petir", "Fajar", "Abadi",
)
private val WARNA_TINGKAT_CLAN = listOf(
    "#64748B", "#38BDF8", "#7052E8", "#F59E0B", "#F43F5E",
    "#2563EB", "#10B981", "#E11D48", "#FB923C", "#A5B4FC",
    "#1D4ED8", "#34D399", "#D97706", "#64748B", "#2DD4BF",
    "#E879F9", "#8B5CF6", "#FACC15", "#FB7185", "#FDE68A",
)

/** Indeks style (0–19) dari kode tier; kode tak dikenal dianggap style Dasar. */
internal fun indeksDariKodeTier(tier: String): Int {
    val t = tier.lowercase()
    if (t == "imperial") return 4
    return URUTAN_TIER_CLAN.indexOf(t).coerceAtLeast(0)
}

/** Kuota Officer: 2 + 1 tiap 5 level clan (sama dengan `kyora_clan_role_quota` di server). */
internal fun kuotaOfficerClan(level: Int): Int =
    2 + (level.coerceIn(1, LEVEL_MAKS_CLAN) / 5)

internal fun indeksTingkatClan(level: Int): Int =
    (level.coerceAtLeast(1) / LEVEL_PER_STYLE_CLAN).coerceIn(0, URUTAN_TIER_CLAN.lastIndex)

internal fun tierDariLevel(level: Int): String = URUTAN_TIER_CLAN[indeksTingkatClan(level)]

internal fun namaTingkatLevelClan(level: Int): String = NAMA_TINGKAT_CLAN[indeksTingkatClan(level)]

/** Level pertama style ke-[indeks] (0 = Dasar di Lv.1). */
internal fun levelAwalTingkatClan(indeks: Int): Int = if (indeks <= 0) 1 else indeks * LEVEL_PER_STYLE_CLAN

internal fun kodeTingkatClan(indeks: Int): String = URUTAN_TIER_CLAN[indeks.coerceIn(0, URUTAN_TIER_CLAN.lastIndex)]
internal fun namaTingkatClan(indeks: Int): String = NAMA_TINGKAT_CLAN[indeks.coerceIn(0, NAMA_TINGKAT_CLAN.lastIndex)]
internal fun warnaTingkatClan(indeks: Int): String = WARNA_TINGKAT_CLAN[indeks.coerceIn(0, WARNA_TINGKAT_CLAN.lastIndex)]
internal val JUMLAH_TINGKAT_CLAN: Int get() = URUTAN_TIER_CLAN.size

/** Peringkat badge 1–5 (I–V) di dalam style aktif; naik tiap 10 level. */
internal fun peringkatBadgeClan(level: Int): Int {
    val lv = level.coerceAtLeast(1)
    val awal = indeksTingkatClan(lv) * LEVEL_PER_STYLE_CLAN
    return ((lv - awal) / 10 + 1).coerceIn(1, 5)
}

internal fun romawiPeringkat(n: Int): String = when (n.coerceIn(1, 5)) { 1 -> "I"; 2 -> "II"; 3 -> "III"; 4 -> "IV"; else -> "V" }

/** Contoh: "Perisai III". */
internal fun namaBadgeLengkapClan(level: Int): String =
    "${namaTingkatLevelClan(level)} ${romawiPeringkat(peringkatBadgeClan(level))}"

/** Level berikutnya yang membuka style baru, atau null bila sudah tertinggi. */
internal fun levelStyleBerikutnyaClan(level: Int): Int? {
    val i = indeksTingkatClan(level)
    return if (i >= URUTAN_TIER_CLAN.lastIndex) null else levelAwalTingkatClan(i + 1)
}

/**
 * Gerigi (cogwheel) melingkari medali. Semakin tinggi style & peringkat: gigi lebih banyak dan lebih
 * dalam, bahan berganti (baja → perak → ungu kristal → emas → emas-mawar), dan peringkat IV–V
 * mendapat lapis gerigi kedua yang berputar berlawanan.
 */
private fun DrawScope.gambarGerigiMedali(
    pusat: Offset,
    rDasar: Float,
    gigi: Int,
    indeks: Int,
    peringkat: Int,
    rotasiDerajat: Float,
    warnaAksen: Color,
) {
    fun jalurGerigi(rAkar: Float, rUjung: Float, n: Int, offsetRad: Float): Path {
        val langkah = (2f * PI.toFloat()) / n
        val lebarGigi = langkah * 0.34f
        val lebarUjung = lebarGigi * 0.62f
        return Path().apply {
            for (i in 0 until n) {
                val a = offsetRad + i * langkah
                val a1 = a - lebarGigi
                val a2 = a - lebarUjung
                val a3 = a + lebarUjung
                val a4 = a + lebarGigi
                val p1 = Offset(pusat.x + cos(a1) * rAkar, pusat.y + sin(a1) * rAkar)
                val p2 = Offset(pusat.x + cos(a2) * rUjung, pusat.y + sin(a2) * rUjung)
                val p3 = Offset(pusat.x + cos(a3) * rUjung, pusat.y + sin(a3) * rUjung)
                val p4 = Offset(pusat.x + cos(a4) * rAkar, pusat.y + sin(a4) * rAkar)
                if (i == 0) moveTo(p1.x, p1.y) else lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
            }
            close()
        }
    }

    val kedalaman = 0.09f + 0.012f * indeks + 0.006f * (peringkat - 1)
    val rAkar = rDasar * 1.03f
    val rUjung = rDasar * (1.03f + kedalaman)
    val bahan = when (indeks) {
        0 -> listOf(Color(0xFF94A3B8), Color(0xFF64748B), Color(0xFFCBD5E1))
        1 -> listOf(Color(0xFFE2E8F0), Color(0xFF7DD3FC), Color(0xFF94A3B8))
        2 -> listOf(Color(0xFFC4B5FD), Color(0xFF7052E8), Color(0xFFE9D5FF))
        3 -> listOf(Color(0xFFFFE07D), Color(0xFFF5B301), Color(0xFFB4690E))
        else -> listOf(Color(0xFFFFE07D), Color(0xFFF43F5E), Color(0xFFFFB4C0), Color(0xFFF5B301))
    }
    rotate(rotasiDerajat, pivot = pusat) {
        val jalur = jalurGerigi(rAkar, rUjung, gigi, 0f)
        drawPath(jalur, Brush.sweepGradient(bahan, center = pusat))
        drawPath(jalur, Color.White.copy(alpha = 0.55f), style = Stroke(width = (rDasar * 0.04f).coerceAtLeast(0.6f), join = StrokeJoin.Round))
    }
    // Lapis kedua (peringkat IV–V): gerigi kecil berlawanan arah di sisi dalam cincin.
    if (peringkat >= 4) {
        rotate(-rotasiDerajat * 1.6f + 180f / gigi, pivot = pusat) {
            val jalur2 = jalurGerigi(rDasar * 0.98f, rDasar * (0.98f + kedalaman * 0.55f), gigi, 0f)
            drawPath(jalur2, warnaAksen.copy(alpha = 0.85f))
        }
    }
}

private fun campurWarnaBadge(a: Color, b: Color, t: Float): Color = Color(
    red = (a.red + (b.red - a.red) * t).coerceIn(0f, 1f),
    green = (a.green + (b.green - a.green) * t).coerceIn(0f, 1f),
    blue = (a.blue + (b.blue - a.blue) * t).coerceIn(0f, 1f),
    alpha = 1f,
)

/** Lambang clan mandiri (dipakai untuk pratinjau ikon tunggal). */
@Composable
internal fun EmblemClan(
    logoUrl: String,
    tag: String,
    warna: Color,
    ukuran: Dp,
    tier: String = "",
    level: Int = 1,
) {
    // Style 6–20 (Safir dst.) memakai bentuk tertinggi (Mahkota); bentuk gacha tidak diubah.
    val bentukAktif = tier.ifBlank { tierDariLevel(level) }.let { if (indeksDariKodeTier(it) >= 5 && it.lowercase() in URUTAN_TIER_CLAN) "mahkota" else it }
    Box(
        Modifier
            .size(ukuran)
            .clip(RoundedCornerShape(ukuran * 0.32f))
            .background(warna.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
    ) {
        GambarEmblemMedali(bentukAktif, warna, ukuran * 0.74f)
    }
}

/**
 * Gambar vektor emblem di dalam medali clan: 16 desain detail (termasuk Imortal beranimasi).
 */
@Composable
internal fun GambarEmblemMedali(
    emblem: String,
    warna: Color,
    ukuran: Dp,
    modifier: Modifier = Modifier,
    animasi: Boolean = true,
    tanpaCincin: Boolean = false,
) {
    val kode = emblem.lowercase()
    val tingkatLM = tingkatDariEmblem(kode)
    val adalahEpikKode = kode.startsWith("e_") || kode.startsWith("imortal") || tingkatLM != null
    val indeksKode = kode.substringAfter("_", "").toIntOrNull()
    val motifEfektif = when {
        kode.startsWith("b_") && indeksKode != null -> {
            val daftarBasic = listOf("perisai", "roh", "bintang", "bulan", "pedang", "api", "salib", "sayap", "kristal", "serigala", "katana", "singa")
            daftarBasic[(indeksKode - 1).coerceAtLeast(0) % daftarBasic.size]
        }
        kode.startsWith("e_") && indeksKode != null -> {
            val daftarEpik = listOf("imortal_aurora", "imortal_naga", "naga", "phoenix", "katana", "sayap", "mahkota", "kristal", "serigala", "singa")
            daftarEpik[(indeksKode - 1).coerceAtLeast(0) % daftarEpik.size]
        }
        kode.startsWith("l_") && indeksKode != null -> {
            val daftarLegenda = listOf("naga", "phoenix", "mahkota", "sayap", "katana", "singa", "serigala", "kristal", "pedang", "salib")
            daftarLegenda[(indeksKode - 1).coerceAtLeast(0) % daftarLegenda.size]
        }
        kode.startsWith("m_") && indeksKode != null -> {
            val daftarMythic = listOf("imortal_naga", "phoenix", "mahkota", "imortal_aurora", "katana", "singa")
            daftarMythic[(indeksKode - 1).coerceAtLeast(0) % daftarMythic.size]
        }
        else -> kode
    }
    val fase = if (animasi && (adalahEpikKode || motifEfektif in setOf("naga", "phoenix", "api", "mahkota", "kristal", "sayap", "salib"))) {
        rememberInfiniteTransition(label = "emblemAnim").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3_200, easing = LinearEasing), RepeatMode.Restart),
            label = "faseEmblem",
        ).value
    } else 0f

    val terang = campurWarnaBadge(warna, Color.White, 0.48f)
    val gelap = campurWarnaBadge(warna, Color.Black, 0.32f)
    val emas = Color(0xFFFFCA45)
    val cyanImortal = Color(0xFF7DF9FF)

    Canvas(modifier.size(ukuran)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.45f
        val denyut = sin(fase * 2f * PI.toFloat()) * 0.5f + 0.5f

        // Lapisan mewah di belakang motif: aura berdenyut + cincin berputar (Legendaris emas; Mythic ganda berlawanan arah).
        if (tanpaCincin) {
            // Bingkai logo bertingkat sudah menggambar cincin/aura sendiri.
        } else if (tingkatLM == 'L') {
            drawCircle(emas.copy(alpha = 0.10f + 0.10f * denyut), radius = r * 1.02f, center = Offset(cx, cy))
            rotate(fase * 360f, pivot = Offset(cx, cy)) {
                drawCircle(
                    Brush.sweepGradient(listOf(emas, Color.White, emas, Color(0xFFB4690E), emas), center = Offset(cx, cy)),
                    radius = r * 0.96f,
                    center = Offset(cx, cy),
                    style = Stroke(width = r * 0.10f),
                )
            }
        } else if (tingkatLM == 'M') {
            drawCircle(Color(0xFFFF4D6D).copy(alpha = 0.12f + 0.16f * denyut), radius = r * 1.06f, center = Offset(cx, cy))
            rotate(fase * 360f, pivot = Offset(cx, cy)) {
                drawCircle(
                    Brush.sweepGradient(listOf(Color(0xFFFF4D6D), emas, Color(0xFFB06BFF), Color(0xFF7DF9FF), Color(0xFFFF4D6D)), center = Offset(cx, cy)),
                    radius = r * 0.98f,
                    center = Offset(cx, cy),
                    style = Stroke(width = r * 0.10f),
                )
            }
            rotate(-fase * 360f, pivot = Offset(cx, cy)) {
                drawCircle(
                    Brush.sweepGradient(listOf(Color.Transparent, Color.White, Color.Transparent, Color(0xFFFFCA45), Color.Transparent), center = Offset(cx, cy)),
                    radius = r * 0.84f,
                    center = Offset(cx, cy),
                    style = Stroke(width = r * 0.05f),
                )
            }
        }

        when (motifEfektif) {
            "imortal_aurora" -> {
                // Halo prismatik berputar + sayap kristal + inti galaksi surgawi
                rotate(fase * 360f, pivot = Offset(cx, cy)) {
                    drawCircle(
                        Brush.sweepGradient(listOf(cyanImortal, Color(0xFFB06BFF), emas, Color(0xFFFF4D6D), cyanImortal)),
                        radius = r * 0.90f,
                        center = Offset(cx, cy),
                        style = Stroke(width = r * 0.14f),
                    )
                }
                for (arah in listOf(-1f, 1f)) {
                    val sayap = Path().apply {
                        moveTo(cx, cy + r * 0.25f)
                        lineTo(cx + arah * r * 0.95f, cy - r * 0.48f)
                        lineTo(cx + arah * r * 0.62f, cy + r * 0.05f)
                        lineTo(cx + arah * r * 0.85f, cy + r * 0.28f)
                        lineTo(cx + arah * r * 0.30f, cy + r * 0.52f)
                        close()
                    }
                    drawPath(sayap, Brush.verticalGradient(listOf(Color.White, cyanImortal, Color(0xFF7052E8))))
                }
                gambarKilauEmpat(Offset(cx, cy), r * (0.56f + 0.12f * denyut), Color.White)
                drawCircle(cyanImortal, radius = r * 0.18f, center = Offset(cx, cy))
            }
            "imortal_naga" -> {
                // Cincin bintang berputar + Naga Surgawi Cyan-Emas
                rotate(-fase * 360f, pivot = Offset(cx, cy)) {
                    drawCircle(
                        Brush.sweepGradient(listOf(emas, cyanImortal, Color.White, emas)),
                        radius = r * 0.92f,
                        center = Offset(cx, cy),
                        style = Stroke(width = r * 0.12f),
                    )
                }
                val p = Path().apply {
                    moveTo(cx - r * 0.72f, cy + r * 0.62f)
                    cubicTo(cx - r * 0.80f, cy - r * 0.12f, cx - r * 0.30f, cy - r * 0.80f, cx + r * 0.26f, cy - r * 0.86f)
                    lineTo(cx + r * 0.04f, cy - r * 0.44f)
                    lineTo(cx + r * 0.68f, cy - r * 0.50f)
                    lineTo(cx + r * 0.34f, cy - r * 0.14f)
                    lineTo(cx + r * 0.86f, cy + r * 0.08f)
                    lineTo(cx + r * 0.28f, cy + r * 0.36f)
                    lineTo(cx + r * 0.56f, cy + r * 0.50f)
                    cubicTo(cx + r * 0.12f, cy + r * 0.78f, cx - r * 0.35f, cy + r * 0.84f, cx - r * 0.72f, cy + r * 0.62f)
                    close()
                }
                drawPath(p, Brush.linearGradient(listOf(Color.White, cyanImortal, emas)))
                drawCircle(Color(0xFFFF4D6D), radius = r * (0.11f + 0.03f * denyut), center = Offset(cx + r * 0.14f, cy - r * 0.14f))
            }
            "naga", "naga_surya" -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.78f, cy + r * 0.68f)
                    cubicTo(cx - r * 0.85f, cy - r * 0.15f, cx - r * 0.35f, cy - r * 0.85f, cx + r * 0.28f, cy - r * 0.92f)
                    lineTo(cx + r * 0.05f, cy - r * 0.48f)
                    lineTo(cx + r * 0.72f, cy - r * 0.55f)
                    lineTo(cx + r * 0.38f, cy - r * 0.18f)
                    lineTo(cx + r * 0.92f, cy + r * 0.05f)
                    lineTo(cx + r * 0.32f, cy + r * 0.34f)
                    lineTo(cx + r * 0.62f, cy + r * 0.48f)
                    cubicTo(cx + r * 0.15f, cy + r * 0.82f, cx - r * 0.38f, cy + r * 0.88f, cx - r * 0.78f, cy + r * 0.68f)
                    close()
                }
                drawPath(p, Brush.linearGradient(listOf(terang, warna, gelap)))
                drawCircle(Color.White.copy(alpha = 0.7f + 0.3f * denyut), radius = r * 0.12f, center = Offset(cx + r * 0.16f, cy - r * 0.14f))
            }
            "serigala" -> {
                // Crest kepala serigala tajam dengan telinga & mata menyala
                val p = Path().apply {
                    moveTo(cx, cy + r * 0.88f)
                    lineTo(cx + r * 0.56f, cy + r * 0.28f)
                    lineTo(cx + r * 0.82f, cy - r * 0.10f)
                    lineTo(cx + r * 0.58f, cy - r * 0.28f)
                    lineTo(cx + r * 0.68f, cy - r * 0.88f)
                    lineTo(cx + r * 0.22f, cy - r * 0.44f)
                    lineTo(cx, cy - r * 0.56f)
                    lineTo(cx - r * 0.22f, cy - r * 0.44f)
                    lineTo(cx - r * 0.68f, cy - r * 0.88f)
                    lineTo(cx - r * 0.58f, cy - r * 0.28f)
                    lineTo(cx - r * 0.82f, cy - r * 0.10f)
                    lineTo(cx - r * 0.56f, cy + r * 0.28f)
                    close()
                }
                drawPath(p, Brush.verticalGradient(listOf(terang, warna, gelap)))
                drawLine(Color.White, Offset(cx - r * 0.38f, cy - r * 0.08f), Offset(cx - r * 0.14f, cy + r * 0.04f), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(cx + r * 0.38f, cy - r * 0.08f), Offset(cx + r * 0.14f, cy + r * 0.04f), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
            }
            "katana" -> {
                // Bulan merah/aksen + dua katana bersilang tajam
                drawCircle(warna.copy(alpha = 0.55f), radius = r * 0.68f, center = Offset(cx, cy))
                drawLine(Color.White, Offset(cx - r * 0.72f, cy - r * 0.72f), Offset(cx + r * 0.72f, cy + r * 0.72f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
                drawLine(terang, Offset(cx + r * 0.72f, cy - r * 0.72f), Offset(cx - r * 0.72f, cy + r * 0.72f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
                drawCircle(emas, radius = r * 0.18f, center = Offset(cx, cy))
            }
            "singa" -> {
                // Surai singa 8 sudut + wajah kerajaan
                val surai = Path().apply {
                    for (i in 0 until 16) {
                        val rad = if (i % 2 == 0) r * 0.94f else r * 0.66f
                        val a = (i * PI / 8.0 - PI / 2.0).toFloat()
                        val px = cx + cos(a) * rad
                        val py = cy + sin(a) * rad
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(surai, Brush.radialGradient(listOf(emas, warna, gelap)))
                drawCircle(Color(0xFF1A142B), radius = r * 0.44f, center = Offset(cx, cy))
                gambarKilauEmpat(Offset(cx, cy), r * 0.30f, emas)
            }
            "pedang", "pedang_suci" -> {
                val perisai = Path().apply {
                    moveTo(cx, cy - r * 0.90f)
                    lineTo(cx + r * 0.76f, cy - r * 0.54f)
                    lineTo(cx + r * 0.66f, cy + r * 0.22f)
                    lineTo(cx, cy + r * 0.92f)
                    lineTo(cx - r * 0.66f, cy + r * 0.22f)
                    lineTo(cx - r * 0.76f, cy - r * 0.54f)
                    close()
                }
                drawPath(perisai, Brush.verticalGradient(listOf(terang, warna)))
                drawLine(Color.White, Offset(cx, cy - r * 0.62f), Offset(cx, cy + r * 0.58f), strokeWidth = r * 0.20f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(cx - r * 0.38f, cy - r * 0.14f), Offset(cx + r * 0.38f, cy - r * 0.14f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
            }
            "roh" -> {
                val badan = Path().apply {
                    moveTo(cx, cy - r * 0.82f)
                    cubicTo(cx + r * 0.75f, cy - r * 0.62f, cx + r * 0.95f, cy + r * 0.08f, cx + r * 0.78f, cy + r * 0.60f)
                    cubicTo(cx + r * 0.52f, cy + r * 0.88f, cx - r * 0.52f, cy + r * 0.88f, cx - r * 0.78f, cy + r * 0.60f)
                    cubicTo(cx - r * 0.95f, cy + r * 0.08f, cx - r * 0.75f, cy - r * 0.62f, cx, cy - r * 0.82f)
                    close()
                }
                drawPath(badan, Brush.radialGradient(listOf(terang, warna), center = Offset(cx - r * 0.2f, cy - r * 0.2f), radius = r * 1.2f))
                drawCircle(Color(0xFF161326), radius = r * 0.13f, center = Offset(cx - r * 0.28f, cy + r * 0.08f))
                drawCircle(Color(0xFF161326), radius = r * 0.13f, center = Offset(cx + r * 0.28f, cy + r * 0.08f))
                drawCircle(Color.White, radius = r * 0.05f, center = Offset(cx - r * 0.31f, cy + r * 0.04f))
                drawCircle(Color.White, radius = r * 0.05f, center = Offset(cx + r * 0.25f, cy + r * 0.04f))
            }
            "salib" -> {
                drawCircle(warna.copy(alpha = 0.38f + 0.18f * denyut), radius = r * 0.86f, center = Offset(cx, cy))
                drawLine(emas, Offset(cx, cy - r * 0.55f), Offset(cx, cy + r * 0.68f), strokeWidth = r * 0.22f, cap = StrokeCap.Round)
                drawLine(emas, Offset(cx - r * 0.48f, cy - r * 0.05f), Offset(cx + r * 0.48f, cy - r * 0.05f), strokeWidth = r * 0.22f, cap = StrokeCap.Round)
                val m = Path().apply {
                    moveTo(cx - r * 0.42f, cy - r * 0.48f)
                    lineTo(cx - r * 0.32f, cy - r * 0.82f)
                    lineTo(cx, cy - r * 0.62f)
                    lineTo(cx + r * 0.32f, cy - r * 0.82f)
                    lineTo(cx + r * 0.42f, cy - r * 0.48f)
                    close()
                }
                drawPath(m, Color.White)
            }
            "api", "phoenix" -> {
                val luar = Path().apply {
                    moveTo(cx, cy - r * (0.92f + 0.08f * denyut))
                    cubicTo(cx + r * 0.72f, cy - r * 0.32f, cx + r * 0.86f, cy + r * 0.45f, cx, cy + r * 0.92f)
                    cubicTo(cx - r * 0.86f, cy + r * 0.45f, cx - r * 0.72f, cy - r * 0.32f, cx, cy - r * (0.92f + 0.08f * denyut))
                    close()
                }
                drawPath(luar, Brush.verticalGradient(listOf(emas, terang, warna)))
                val inti = Path().apply {
                    moveTo(cx, cy - r * 0.36f)
                    cubicTo(cx + r * 0.38f, cy + r * 0.05f, cx + r * 0.36f, cy + r * 0.55f, cx, cy + r * 0.82f)
                    cubicTo(cx - r * 0.36f, cy + r * 0.55f, cx - r * 0.38f, cy + r * 0.05f, cx, cy - r * 0.36f)
                    close()
                }
                drawPath(inti, Color.White.copy(alpha = 0.88f))
            }
            "bulan" -> {
                val sabit = Path().apply {
                    addOval(Rect(cx - r * 0.82f, cy - r * 0.82f, cx + r * 0.82f, cy + r * 0.82f))
                }
                val potong = Path().apply {
                    addOval(Rect(cx - r * 0.32f, cy - r * 0.95f, cx + r * 1.05f, cy + r * 0.55f))
                }
                val hasil = Path().apply { op(sabit, potong, androidx.compose.ui.graphics.PathOperation.Difference) }
                drawPath(hasil, Brush.linearGradient(listOf(terang, warna)))
                gambarKilauEmpat(Offset(cx + r * 0.34f, cy - r * 0.22f), r * 0.34f, Color.White)
            }
            "sayap" -> {
                for (arah in listOf(-1f, 1f)) {
                    val s = Path().apply {
                        moveTo(cx, cy + r * 0.45f)
                        cubicTo(cx + arah * r * 0.25f, cy - r * 0.25f, cx + arah * r * 0.65f, cy - r * (0.76f + 0.06f * denyut), cx + arah * r * 0.95f, cy - r * 0.68f)
                        lineTo(cx + arah * r * 0.68f, cy - r * 0.18f)
                        lineTo(cx + arah * r * 0.88f, cy + r * 0.02f)
                        lineTo(cx + arah * r * 0.52f, cy + r * 0.26f)
                        cubicTo(cx + arah * r * 0.42f, cy + r * 0.58f, cx + arah * r * 0.18f, cy + r * 0.68f, cx, cy + r * 0.45f)
                        close()
                    }
                    drawPath(s, Brush.verticalGradient(listOf(Color.White, terang, warna)))
                }
            }
            "kristal" -> {
                val p = Path().apply {
                    moveTo(cx, cy - r * 0.95f)
                    lineTo(cx + r * 0.72f, cy)
                    lineTo(cx, cy + r * 0.95f)
                    lineTo(cx - r * 0.72f, cy)
                    close()
                }
                drawPath(p, Brush.verticalGradient(listOf(Color.White, terang, warna)))
                gambarKilauEmpat(Offset(cx, cy), r * (0.30f + 0.10f * denyut), Color.White)
            }
            "mahkota" -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.80f, cy + r * 0.58f)
                    lineTo(cx - r * 0.86f, cy - r * 0.34f)
                    lineTo(cx - r * 0.32f, cy + r * 0.12f)
                    lineTo(cx, cy - r * 0.68f)
                    lineTo(cx + r * 0.32f, cy + r * 0.12f)
                    lineTo(cx + r * 0.86f, cy - r * 0.34f)
                    lineTo(cx + r * 0.80f, cy + r * 0.58f)
                    close()
                }
                drawPath(p, Brush.verticalGradient(listOf(Color.White, emas, warna)))
                drawCircle(Color.White.copy(alpha = 0.6f + 0.4f * denyut), radius = r * 0.12f, center = Offset(cx, cy + r * 0.22f))
            }
            "bintang", "bintang_nova" -> {
                val p = Path().apply {
                    for (i in 0 until 10) {
                        val rad = if (i % 2 == 0) r * 0.92f else r * 0.42f
                        val a = (i * PI / 5.0 - PI / 2.0).toFloat()
                        val px = cx + cos(a) * rad
                        val py = cy + sin(a) * rad
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(p, Brush.verticalGradient(listOf(Color.White, terang, warna)))
            }
            "perisai" -> {
                val p = Path().apply {
                    moveTo(cx, cy - r * 0.90f)
                    lineTo(cx + r * 0.76f, cy - r * 0.54f)
                    lineTo(cx + r * 0.66f, cy + r * 0.24f)
                    lineTo(cx, cy + r * 0.92f)
                    lineTo(cx - r * 0.66f, cy + r * 0.24f)
                    lineTo(cx - r * 0.76f, cy - r * 0.54f)
                    close()
                }
                drawPath(p, Brush.verticalGradient(listOf(terang, warna)))
                gambarKilauEmpat(Offset(cx, cy - r * 0.04f), r * 0.38f, Color.White)
            }
            else -> {
                drawCircle(Brush.radialGradient(listOf(Color.White, terang, warna)), radius = r * 0.76f, center = Offset(cx, cy))
            }
        }
    }
}

internal fun DrawScope.gambarKilauEmpat(pusat: Offset, jari: Float, warna: Color) {
    if (jari <= 0f) return
    val tipis = jari * 0.24f
    val p = Path().apply {
        moveTo(pusat.x, pusat.y - jari)
        lineTo(pusat.x + tipis, pusat.y - tipis)
        lineTo(pusat.x + jari, pusat.y)
        lineTo(pusat.x + tipis, pusat.y + tipis)
        lineTo(pusat.x, pusat.y + jari)
        lineTo(pusat.x - tipis, pusat.y + tipis)
        lineTo(pusat.x - jari, pusat.y)
        lineTo(pusat.x - tipis, pusat.y - tipis)
        close()
    }
    drawPath(p, warna)
}

/**
 * **Badge Clan Lengkung** (medali bundar berlapis + mahkota/sayap sesuai tier level + pita
 * lengkung meruncing berwarna gacha dengan kilau & teks TAG tebal).
 *
 * Dipakai seragam di chat, komentar, profil, daftar anggota, Cari Clan, Leaderboard Clan,
 * preview Explore, dan Gacha Clan.
 */
@Composable
fun LencanaClanBadge(
    tag: String,
    tier: String = "bulat",
    warnaHex: String = "",
    emblem: String = "",
    tinggi: Dp = 24.dp,
    modifier: Modifier = Modifier,
    /** Level clan: menentukan jumlah & kemewahan gerigi di sekeliling medali. 0 = pakai awal tier. */
    level: Int = 0,
) {
    val teksTag = tag.trim().uppercase().ifBlank { "CLAN" }.take(6)
    // Style 0–4 punya bentuk sendiri; style 5–19 memakai bentuk tertinggi dengan warna & gerigi berbeda.
    val indeksStyle = indeksDariKodeTier(tier)
    val tingkat = indeksStyle.coerceAtMost(4)
    // Gerigi medali: makin tinggi level, makin banyak gigi, makin dalam, makin mewah materialnya.
    val levelGerigi = if (level > 0) level else levelAwalTingkatClan(indeksStyle)
    val indeksGerigi = indeksTingkatClan(levelGerigi)
    val peringkatGerigi = peringkatBadgeClan(levelGerigi)
    val jumlahGigi = (8 + indeksGerigi.coerceAtMost(10) * 2 + (peringkatGerigi - 1)).coerceAtMost(30)
    val warnaFallbackTier = parseWarnaHex(warnaTingkatClan(indeksStyle), Color(0xFF64748B))
    val warnaDasar = parseWarnaHex(warnaHex, warnaFallbackTier)
    val warnaTerang = campurWarnaBadge(warnaDasar, Color.White, 0.34f)
    val warnaGelap = campurWarnaBadge(warnaDasar, Color.Black, 0.28f)
    val emblemAktif = emblem.ifBlank { tier.ifBlank { "bulat" } }
    val hexUpper = warnaHex.trim().uppercase()
    val adalahImortal = emblemAktif.lowercase().startsWith("imortal") ||
        emblemAktif.lowercase().startsWith("e_") ||
        hexUpper == "#00E5FF" || hexUpper == "#7DF9FF"
    // Gaya mewah Legendaris/Mythic: warna gacha tingkat L/M (gradasi mengalir) dan logo `l_…`/`m_…`.
    val gayaMewah = gayaWarnaClan(warnaHex)
    val tingkatEmblem = tingkatDariEmblem(emblemAktif)
    val adalahMythic = !adalahImortal && (
        emblemAktif.lowercase() in setOf("phoenix", "naga") ||
            hexUpper == "#BE123C" || hexUpper == "#581C87" || hexUpper == "#FF4D6D" ||
            gayaMewah?.tingkat == 'M' || tingkatEmblem == 'M'
        )
    val adalahLegendaris = !adalahImortal && !adalahMythic && (
        hexUpper == "#D97706" || hexUpper == "#92400E" || hexUpper == "#1E40AF" || hexUpper == "#F59E0B" ||
            gayaMewah?.tingkat == 'L' || tingkatEmblem == 'L'
        )
    val adaSayapKiri = tingkat >= 4 || adalahImortal || adalahMythic
    val adaMahkota = tingkat >= 2 || adalahImortal || adalahMythic || adalahLegendaris
    val adaPermataUjung = tingkat >= 3 || adalahImortal || adalahMythic || adalahLegendaris

    val faseAnim = if (tingkat >= 2 || adalahImortal || adalahMythic || adalahLegendaris) {
        rememberInfiniteTransition(label = "badgeClanAnim").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(if (adalahImortal) 2_400 else if (adalahMythic) 3_000 else 3_800, easing = LinearEasing),
                RepeatMode.Restart,
            ),
            label = "faseBadge",
        ).value
    } else 0f

    val faseGaya = faseGayaWarna(gayaMewah)
    val denyutGaya = if (gayaMewah?.denyut == true) (sin(faseGaya * 2f * PI.toFloat()) * 0.5f + 0.5f) else 0f

    val ekstraKiri = if (adaSayapKiri) tinggi * 0.22f else 0.dp
    val diameterMedali = tinggi * 0.80f
    // Lebar pita menyesuaikan panjang huruf TAG supaya selalu proporsional & tidak terpotong.
    val lebarTeksPerkiraan = tinggi * (0.36f * teksTag.length.coerceAtLeast(3))
    val lebarTotal = ekstraKiri + diameterMedali + lebarTeksPerkiraan + tinggi * 0.62f
    val ukuranFont = (tinggi.value * 0.37f).coerceAtLeast(8.5f).sp

    Box(
        modifier = modifier.width(lebarTotal).height(tinggi),
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val h = size.height
            val w = size.width
            val kiriSayapPx = ekstraKiri.toPx()
            val medaliR = (diameterMedali.toPx()) / 2f
            val cx = kiriSayapPx + medaliR
            val cy = h * 0.50f

            val emasTerang = Color(0xFFFFE07D)
            val emasUtama = Color(0xFFF5B301)
            val emasTua = Color(0xFFB4690E)
            val perakTerang = Color(0xFFF1F5F9)
            val perakTua = Color(0xFF94A3B8)

            // 1) Duri sayap emas melengkung di sisi kiri medali (khusus tier tertinggi / Imperial-Mahkota).
            if (adaSayapKiri) {
                val sudutSayap = listOf(-0.62f, 0f, 0.62f)
                sudutSayap.forEachIndexed { idx, s ->
                    val panjang = medaliR * (if (idx == 1) 1.48f else 1.32f)
                    val arah = PI.toFloat() + s
                    val ujungX = cx + cos(arah) * panjang
                    val ujungY = cy + sin(arah) * (panjang * 0.78f)
                    val p = Path().apply {
                        moveTo(cx - medaliR * 0.72f, cy + s * medaliR * 0.55f - medaliR * 0.22f)
                        quadraticBezierTo(
                            cx - medaliR * 1.12f,
                            ujungY - medaliR * 0.14f,
                            ujungX,
                            ujungY,
                        )
                        quadraticBezierTo(
                            cx - medaliR * 1.02f,
                            ujungY + medaliR * 0.18f,
                            cx - medaliR * 0.68f,
                            cy + s * medaliR * 0.55f + medaliR * 0.22f,
                        )
                        close()
                    }
                    drawPath(p, Brush.horizontalGradient(listOf(emasTerang, emasUtama, emasTua)))
                }
            }

            // 2) Pita lengkung meruncing di kanan medali.
            val pitaTinggi = h * 0.58f
            val atasY = cy - pitaTinggi / 2f
            val bawahY = cy + pitaTinggi / 2f
            val panahLebar = pitaTinggi * 0.44f
            val kananUjung = w - h * 0.04f
            val bahuKanan = kananUjung - panahLebar
            val lengkungDalam = pitaTinggi * 0.05f

            val pitaPath = Path().apply {
                moveTo(cx, atasY)
                quadraticBezierTo((cx + bahuKanan) * 0.5f, atasY + lengkungDalam, bahuKanan, atasY)
                lineTo(kananUjung, cy)
                lineTo(bahuKanan, bawahY)
                quadraticBezierTo((cx + bahuKanan) * 0.5f, bawahY - lengkungDalam, cx, bawahY)
                close()
            }

            val pitaBrush = when {
                gayaMewah != null -> brushAlirGaya(gayaMewah, faseGaya, cx, kananUjung)
                adalahImortal -> Brush.horizontalGradient(
                    listOf(Color(0xFF4F46E5), Color(0xFF00E5FF), Color(0xFFB06BFF), Color(0xFF7DF9FF)),
                    startX = cx,
                    endX = kananUjung,
                )
                adalahMythic -> Brush.horizontalGradient(
                    listOf(Color(0xFF2D0A1B), warnaDasar, Color(0xFFFF4D6D), Color(0xFFFFCA45)),
                    startX = cx,
                    endX = kananUjung,
                )
                adalahLegendaris -> Brush.horizontalGradient(
                    listOf(warnaGelap, warnaDasar, Color(0xFFFFC53D)),
                    startX = cx,
                    endX = kananUjung,
                )
                else -> Brush.horizontalGradient(
                    listOf(warnaGelap, warnaDasar, warnaTerang),
                    startX = cx,
                    endX = kananUjung,
                )
            }
            drawPath(pitaPath, pitaBrush)
            // Sapuan kilau diagonal berjalan di atas pita untuk tier menengah ke atas / Imortal.
            if (tingkat >= 2 || adalahImortal || adalahMythic || adalahLegendaris) {
                val sapuX = cx + (kananUjung - cx) * (faseAnim * 1.4f - 0.2f)
                val lebarSapu = (kananUjung - cx) * 0.28f
                drawPath(
                    pitaPath,
                    Brush.linearGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (adalahImortal || adalahMythic) 0.46f else 0.30f),
                            Color.Transparent,
                        ),
                        start = Offset(sapuX - lebarSapu, atasY),
                        end = Offset(sapuX + lebarSapu, bawahY),
                    ),
                )
            }
            // Denyut cahaya seluruh pita + dua kilau bintang berkedip (Mythic & warna beranimasi mewah).
            if (gayaMewah != null) {
                if (gayaMewah.denyut) {
                    drawPath(pitaPath, Color.White.copy(alpha = 0.04f + 0.16f * denyutGaya))
                }
                val kedip = sin((faseGaya * 2f + 0.15f) * PI.toFloat() * 2f) * 0.5f + 0.5f
                gambarKilauEmpat(
                    Offset(cx + (kananUjung - cx) * 0.55f, atasY + pitaTinggi * 0.2f),
                    pitaTinggi * (0.10f + 0.10f * kedip),
                    gayaMewah.kilau.copy(alpha = 0.35f + 0.65f * kedip),
                )
                gambarKilauEmpat(
                    Offset(cx + (kananUjung - cx) * 0.86f, bawahY - pitaTinggi * 0.2f),
                    pitaTinggi * (0.18f - 0.08f * kedip),
                    gayaMewah.kilau.copy(alpha = 0.95f - 0.6f * kedip),
                )
            }
            // Kilau kaca halus di paruh atas pita.
            val kilauAtas = Path().apply {
                moveTo(cx, atasY)
                quadraticBezierTo((cx + bahuKanan) * 0.5f, atasY + lengkungDalam, bahuKanan, atasY)
                lineTo((bahuKanan + kananUjung) * 0.5f, (atasY + cy) * 0.5f)
                lineTo(cx, cy - pitaTinggi * 0.04f)
                close()
            }
            drawPath(kilauAtas, Color.White.copy(alpha = 0.16f))

            val warnaGarisPita = when {
                tingkat >= 4 -> Brush.horizontalGradient(listOf(emasUtama, Color.White.copy(alpha = 0.85f), emasTerang))
                tingkat >= 2 -> Brush.horizontalGradient(listOf(perakTerang, Color.White, warnaTerang))
                else -> Brush.horizontalGradient(listOf(warnaTerang, Color.White.copy(alpha = 0.75f)))
            }
            drawPath(
                pitaPath,
                warnaGarisPita,
                style = Stroke(width = (h * 0.042f).coerceAtLeast(1f), join = StrokeJoin.Round),
            )

            // Permata ketupat kecil di ujung kanan panah pita (tier Kristal/Mahkota).
            if (adaPermataUjung) {
                val permataPusat = Offset(kananUjung - panahLebar * 0.62f, cy)
                val rPermata = pitaTinggi * 0.15f
                val ketupat = Path().apply {
                    moveTo(permataPusat.x, permataPusat.y - rPermata)
                    lineTo(permataPusat.x + rPermata, permataPusat.y)
                    lineTo(permataPusat.x, permataPusat.y + rPermata)
                    lineTo(permataPusat.x - rPermata, permataPusat.y)
                    close()
                }
                drawPath(ketupat, emasTerang)
            }

            // Kilau bintang 4 sudut di kiri-atas teks TAG & tepi bawah pita (persis referensi foto).
            gambarKilauEmpat(
                Offset(cx + medaliR * 1.18f, atasY + pitaTinggi * 0.25f),
                pitaTinggi * 0.16f,
                Color.White.copy(alpha = 0.92f),
            )
            if (tingkat >= 1) {
                gambarKilauEmpat(
                    Offset((cx + medaliR + bahuKanan) * 0.54f, bawahY - pitaTinggi * 0.04f),
                    pitaTinggi * 0.13f,
                    Color.White.copy(alpha = 0.85f),
                )
            }

            // 3) Mahkota 3 puncak bertengger di puncak medali (tier Bintang ke atas).
            if (adaMahkota) {
                val lebarM = medaliR * 0.82f
                val dasarMY = cy - medaliR * 0.82f
                val puncakMY = cy - medaliR * 1.34f
                val mahkotaPath = Path().apply {
                    moveTo(cx - lebarM * 0.78f, dasarMY)
                    lineTo(cx - lebarM * 0.92f, puncakMY + (dasarMY - puncakMY) * 0.26f)
                    lineTo(cx - lebarM * 0.34f, dasarMY - (dasarMY - puncakMY) * 0.32f)
                    lineTo(cx, puncakMY)
                    lineTo(cx + lebarM * 0.34f, dasarMY - (dasarMY - puncakMY) * 0.32f)
                    lineTo(cx + lebarM * 0.92f, puncakMY + (dasarMY - puncakMY) * 0.26f)
                    lineTo(cx + lebarM * 0.78f, dasarMY)
                    close()
                }
                val brushMahkota = if (tingkat >= 3) {
                    Brush.verticalGradient(listOf(emasTerang, emasUtama, emasTua), startY = puncakMY, endY = dasarMY)
                } else {
                    Brush.verticalGradient(listOf(Color.White, perakTerang, perakTua), startY = puncakMY, endY = dasarMY)
                }
                drawPath(mahkotaPath, brushMahkota)
            }

            // 4) Lingkaran Medali di depan sisi kiri pita (menciptakan potongan lengkung yang mulus).
            drawCircle(Color(0xAA07060E), radius = medaliR * 1.06f, center = Offset(cx, cy))
            // Gerigi di sekeliling medali (di belakang cincin) — berputar pelan di tier Bintang ke atas.
            gambarGerigiMedali(
                pusat = Offset(cx, cy),
                rDasar = medaliR,
                gigi = jumlahGigi,
                indeks = indeksGerigi,
                peringkat = peringkatGerigi,
                rotasiDerajat = if (tingkat >= 2) -faseAnim * 360f / 3f else 0f,
                warnaAksen = warnaTerang,
            )
            val cincinBrush = when {
                adalahImortal -> Brush.sweepGradient(
                    listOf(Color(0xFF7DF9FF), Color(0xFFB06BFF), emasTerang, Color(0xFFFF4D6D), Color(0xFF7DF9FF)),
                    center = Offset(cx, cy),
                )
                adalahMythic -> Brush.sweepGradient(
                    listOf(Color(0xFFFF4D6D), emasTerang, Color(0xFFB06BFF), Color(0xFF7DF9FF), Color(0xFFFF4D6D)),
                    center = Offset(cx, cy),
                )
                adalahLegendaris -> Brush.sweepGradient(
                    listOf(emasTerang, emasUtama, Color.White, emasUtama, emasTua, emasTerang),
                    center = Offset(cx, cy),
                )
                tingkat >= 3 -> Brush.linearGradient(
                    listOf(emasTerang, emasUtama, emasTua, emasTerang),
                    start = Offset(cx - medaliR, cy - medaliR),
                    end = Offset(cx + medaliR, cy + medaliR),
                )
                tingkat >= 1 -> Brush.linearGradient(
                    listOf(Color.White, warnaTerang, perakTua),
                    start = Offset(cx - medaliR, cy - medaliR),
                    end = Offset(cx + medaliR, cy + medaliR),
                )
                else -> Brush.linearGradient(
                    listOf(warnaTerang, warnaDasar),
                    start = Offset(cx - medaliR, cy - medaliR),
                    end = Offset(cx + medaliR, cy + medaliR),
                )
            }
            if (adalahImortal || adalahMythic || adalahLegendaris || tingkat >= 3) {
                rotate(faseAnim * 360f, pivot = Offset(cx, cy)) {
                    drawCircle(cincinBrush, radius = medaliR, center = Offset(cx, cy))
                }
            } else {
                drawCircle(cincinBrush, radius = medaliR, center = Offset(cx, cy))
            }
            drawCircle(
                Brush.radialGradient(
                    listOf(campurWarnaBadge(warnaDasar, Color(0xFF1A162D), 0.58f), Color(0xFF120F20)),
                    center = Offset(cx, cy),
                    radius = medaliR * 0.86f,
                ),
                radius = medaliR * 0.83f,
                center = Offset(cx, cy),
            )
        }

        // Ikon Emblem tepat di pusat lingkaran medali.
        Box(
            modifier = Modifier
                .offset(x = ekstraKiri)
                .size(diameterMedali),
            contentAlignment = Alignment.Center,
        ) {
            GambarEmblemMedali(
                emblem = emblemAktif,
                warna = campurWarnaBadge(warnaDasar, Color.White, 0.18f),
                ukuran = diameterMedali * 0.66f,
            )
        }

        // Teks TAG tebal putih tepat di tengah area pita lengkung (tanpa geser font padding).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ekstraKiri + diameterMedali + tinggi * 0.04f,
                    end = tinggi * (if (adaPermataUjung) 0.34f else 0.22f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = teksTag,
                color = Color.White,
                fontSize = ukuranFont,
                lineHeight = ukuranFont,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                    shadow = Shadow(
                        color = Color(0xBF080612),
                        offset = Offset(0f, 1f),
                        blurRadius = 2.5f,
                    ),
                ),
            )
        }
    }
}

/**
 * Badge clan kompak untuk baris nama pengguna (chat, komentar, profil, leaderboard, anggota).
 * Ukurannya disesuaikan agar jelas terbaca dan tidak kekecilan di samping nama / badge peran.
 */
@Composable
fun LencanaClanChip(lencana: LencanaClan, fontSize: Float = 10.5f, tinggiPaksa: androidx.compose.ui.unit.Dp? = null) {
    val tinggi = tinggiPaksa ?: (fontSize * 2.85f).coerceIn(30f, 46f).dp
    LencanaClanBadge(
        tag = lencana.tag,
        tier = lencana.tier.ifBlank { "bulat" },
        warnaHex = lencana.warnaHex,
        emblem = lencana.emblem,
        tinggi = tinggi,
        modifier = if (lencana.clanId.isNotBlank()) {
            Modifier.kyoraClickable { com.kyora.app.data.PembukaClan.clanId = lencana.clanId }
        } else Modifier,
    )
}

/**
 * Banner Clan ringkas — versi **terpotong** dari [HeroClanCard] (kartu di Clan Saya): permukaan
 * kaca beraksen yang sama, badge + nama + "Lv · tingkat · kebijakan", dan baris stat. Yang dibuang:
 * deskripsi, avatar kontributor, serta label EXP/progres panjang.
 */
@Composable
internal fun BannerClanProfil(
    clan: ClanSummary,
    level: Int,
    modifier: Modifier = Modifier,
    progres: Float? = null,
    keteranganXp: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val bentuk = RoundedCornerShape(24.dp)
    val aksen = warnaIdentitasClan(clan)
    val kebijakan = when (clan.joinPolicy) {
        "invite" -> "Undangan"
        "approval" -> "Persetujuan"
        else -> "Terbuka"
    }
    Column(
        modifier
            .fillMaxWidth()
            .bannerKacaClan(bentuk, aksen)
            .then(if (onClick != null) Modifier.kyoraClickable(onClick = onClick) else Modifier),
    ) {
        if (clan.bannerUrl.isNotBlank()) {
            Box(Modifier.fillMaxWidth().height(80.dp)) {
                AsyncImage(
                    model = clan.bannerUrl,
                    contentDescription = clan.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.12f), Color(0xCC12101F)))),
                )
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LencanaClanBadge(
                    tag = clan.tag,
                    tier = tierDariLevel(level),
                    warnaHex = clan.equippedColorHex,
                    emblem = clan.equippedEmblemIcon,
                    tinggi = 41.dp,
                    level = level,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        clan.name,
                        color = KyoraForeground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Lv $level", color = KyoraGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            " · ${namaTingkatLevelClan(level)} · $kebijakan",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatHero("Lv $level", "Level", Modifier.weight(1f))
                StatHero("${clan.memberCount}/${clan.maxMembers}", "Anggota", Modifier.weight(1f))
                StatHero(formatRupiah(clan.totalXp), "Total EXP", Modifier.weight(1f))
            }
            if (progres != null) {
                Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f))) {
                    Box(Modifier.fillMaxWidth(progres.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(aksen))
                }
            }
            if (keteranganXp != null) {
                Text(keteranganXp, color = KyoraMutedForeground, fontSize = 11.sp)
            }
        }
    }
}
