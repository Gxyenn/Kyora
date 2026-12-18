package com.kyora.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Gaya warna pita badge clan tingkat **Legendaris** dan **Mythic**.
 *
 * Warna gacha di database hanya menyimpan satu kode hex; gaya gradasi beranimasinya digambar aplikasi
 * dari tabel ini (kunci = hex huruf besar). Hex yang tidak ada di tabel memakai gaya warna biasa.
 */
internal class GayaWarnaClan(
    /** "L" = Legendaris, "M" = Mythic. */
    val tingkat: Char,
    /** Titik warna gradasi yang mengalir (minimal 3). */
    val warna: List<Color>,
    /** Lama satu putaran aliran warna (md); makin kecil makin cepat. */
    val durasiMs: Int,
    /** Cahaya berdenyut (khusus Mythic). */
    val denyut: Boolean = false,
    /** Warna kilau bintang kecil di atas pita. */
    val kilau: Color = Color.White,
)

private fun hx(hex: Long) = Color(0xFF000000 or hex)

private val DAFTAR_GAYA_WARNA: Map<String, GayaWarnaClan> = mapOf(
    // ── Legendaris ───────────────────────────────────────────────────────────────────────
    "#FFC933" to GayaWarnaClan('L', listOf(hx(0x8A5A00), hx(0xFFC933), hx(0xFFF3B0), hx(0xFFC933), hx(0xB87800)), 3_400, kilau = hx(0xFFFBE0)),
    "#FFA726" to GayaWarnaClan('L', listOf(hx(0xFFD54A), hx(0xFF8F1F), hx(0xE0243C), hx(0xFF8F1F), hx(0xFFD54A)), 3_600),
    "#3D7BFF" to GayaWarnaClan('L', listOf(hx(0x0B2A8A), hx(0x3D7BFF), hx(0xB8E6FF), hx(0x3D7BFF), hx(0x0B2A8A)), 3_400, kilau = hx(0xE6F6FF)),
    "#1FD18B" to GayaWarnaClan('L', listOf(hx(0x04654A), hx(0x1FD18B), hx(0xFFE08A), hx(0x1FD18B), hx(0x04654A)), 3_500),
    "#FF3355" to GayaWarnaClan('L', listOf(hx(0x6E0720), hx(0xFF3355), hx(0xFFB3C0), hx(0xFF3355), hx(0x6E0720)), 3_200, kilau = hx(0xFFE3E8)),
    "#A66BFF" to GayaWarnaClan('L', listOf(hx(0x3B1486), hx(0xA66BFF), hx(0xE9D5FF), hx(0xA66BFF), hx(0x3B1486)), 3_600),
    "#CFE3FF" to GayaWarnaClan('L', listOf(hx(0x7C8BA6), hx(0xCFE3FF), hx(0xFFFFFF), hx(0xCFE3FF), hx(0x7C8BA6)), 3_000, kilau = hx(0xFFFFFF)),
    "#F4A58A" to GayaWarnaClan('L', listOf(hx(0xB4553F), hx(0xF4A58A), hx(0xFFE3D6), hx(0xF4A58A), hx(0xB4553F)), 3_600),
    "#3CF2C5" to GayaWarnaClan('L', listOf(hx(0x0EA37F), hx(0x3CF2C5), hx(0x6A8CFF), hx(0xB66BFF), hx(0x3CF2C5)), 4_000),
    "#D9A441" to GayaWarnaClan('L', listOf(hx(0x14110C), hx(0x5B4216), hx(0xD9A441), hx(0xFFE08A), hx(0x14110C)), 3_800, kilau = hx(0xFFE8A8)),
    "#6FE3F2" to GayaWarnaClan('L', listOf(hx(0x1580A0), hx(0x6FE3F2), hx(0xFFFFFF), hx(0x6FE3F2), hx(0x1580A0)), 3_200),
    "#FF7A59" to GayaWarnaClan('L', listOf(hx(0xFFB347), hx(0xFF7A59), hx(0xE040A0), hx(0x7B3FE4), hx(0xFF7A59)), 4_000),
    // ── Mythic ───────────────────────────────────────────────────────────────────────────
    "#7B2FFF" to GayaWarnaClan('M', listOf(hx(0x2A0B6E), hx(0x7B2FFF), hx(0xE040FB), hx(0x22D3EE), hx(0x7B2FFF)), 2_400, denyut = true),
    "#FF4D2E" to GayaWarnaClan('M', listOf(hx(0x1A0505), hx(0xE0200F), hx(0xFF6A00), hx(0xFFD24A), hx(0xE0200F)), 2_200, denyut = true, kilau = hx(0xFFE08A)),
    "#FF4DA6" to GayaWarnaClan('M', listOf(hx(0xFF4DA6), hx(0xFFB020), hx(0x4ADE80), hx(0x38BDF8), hx(0xA855F7), hx(0xFF4DA6)), 2_600, denyut = true),
    "#FFF1A8" to GayaWarnaClan('M', listOf(hx(0xFFFFFF), hx(0xFFE680), hx(0xFFB020), hx(0x7DF9FF), hx(0xFFFFFF)), 2_400, denyut = true, kilau = hx(0xFFFFFF)),
    "#00F0FF" to GayaWarnaClan('M', listOf(hx(0x0A2A8F), hx(0x00F0FF), hx(0xFFFFFF), hx(0xFF2BD6), hx(0x00F0FF)), 2_000, denyut = true),
    "#FFB000" to GayaWarnaClan('M', listOf(hx(0x08050A), hx(0x3A2300), hx(0xFFB000), hx(0xFFF2B0), hx(0x08050A)), 2_600, denyut = true, kilau = hx(0xFFF2B0)),
    "#B8F2FF" to GayaWarnaClan('M', listOf(hx(0xFF8AD8), hx(0xB8F2FF), hx(0xFFF59E), hx(0x9FFFC6), hx(0xC4A8FF), hx(0xFF8AD8)), 2_400, denyut = true),
    "#FF6B35" to GayaWarnaClan('M', listOf(hx(0xC1121F), hx(0xFF6B35), hx(0xFFD60A), hx(0xFFFFFF), hx(0xFF6B35)), 2_200, denyut = true, kilau = hx(0xFFF3B0)),
)

/** Gaya mewah untuk kode hex warna gacha, atau `null` bila bukan warna Legendaris/Mythic. */
internal fun gayaWarnaClan(hex: String?): GayaWarnaClan? =
    hex?.trim()?.uppercase()?.let { DAFTAR_GAYA_WARNA[it] }

/** Warna ikon/aksen representatif untuk gaya mewah (titik tengah gradasi). */
internal fun warnaAksenGaya(g: GayaWarnaClan): Color = g.warna[g.warna.size / 2]

/** Kode tingkat dari awalan kode emblem gacha: `l_…` → 'L', `m_…` → 'M', lainnya `null`. */
internal fun tingkatDariEmblem(emblem: String?): Char? {
    val k = emblem?.trim()?.lowercase().orEmpty()
    return when {
        k.length > 2 && k.startsWith("l_") && k[2].isDigit() -> 'L'
        k.length > 2 && k.startsWith("m_") && k[2].isDigit() -> 'M'
        else -> null
    }
}

/** Fase 0..1 yang berulang terus untuk menggerakkan gradasi mewah. */
@Composable
internal fun faseGayaWarna(g: GayaWarnaClan?): Float {
    if (g == null) return 0f
    val t = rememberInfiniteTransition(label = "gayaWarnaClan")
    return t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(g.durasiMs, easing = LinearEasing), RepeatMode.Restart),
        label = "faseGayaWarna",
    ).value
}

/**
 * Brush gradasi mengalir horizontal. Mode Mirror berulang tiap 2× panjang gradasi, jadi menggeser
 * tepat 2× panjang selama satu putaran [fase] 0..1 membuat gerakannya mulus tanpa loncatan.
 */
internal fun brushAlirGaya(g: GayaWarnaClan, fase: Float, kiri: Float, kanan: Float): Brush {
    val panjang = (kanan - kiri).coerceAtLeast(1f)
    val geser = fase * panjang * 2f
    return Brush.linearGradient(
        colors = g.warna,
        start = Offset(kiri + geser, 0f),
        end = Offset(kiri + geser + panjang, 0f),
        tileMode = TileMode.Mirror,
    )
}

/**
 * Bola warna beranimasi untuk pratinjau item "Warna" gacha clan: gradasi mengalir di dalam bola,
 * kilau berputar, dan (khusus Mythic) denyut cahaya. Warna biasa tampil sebagai bola gradasi statis.
 */
@Composable
internal fun OrbWarnaClan(warna: Color, hex: String, ukuran: Dp, modifier: Modifier = Modifier) {
    val gaya = gayaWarnaClan(hex)
    val fase = faseGayaWarna(gaya)
    Box(modifier.size(ukuran), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(ukuran)) {
            val r = size.minDimension / 2f
            val pusat = Offset(size.width / 2f, size.height / 2f)
            if (gaya == null) {
                drawCircle(warna.copy(alpha = 0.24f), radius = r, center = pusat)
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.65f), warna), center = pusat, radius = r * 0.64f),
                    radius = r * 0.64f,
                    center = pusat,
                )
                return@Canvas
            }
            val denyut = if (gaya.denyut) (sin(fase * 2f * PI.toFloat()) * 0.5f + 0.5f) else 0f
            val aksen = warnaAksenGaya(gaya)
            // Aura luar berdenyut.
            drawCircle(aksen.copy(alpha = 0.20f + 0.18f * denyut), radius = r, center = pusat)
            drawCircle(aksen.copy(alpha = 0.12f), radius = r * 0.86f, center = pusat)
            // Bola gradasi mengalir.
            val rb = r * (0.68f + 0.04f * denyut)
            drawCircle(
                brushAlirGaya(gaya, fase, pusat.x - rb, pusat.x + rb),
                radius = rb,
                center = pusat,
            )
            // Sorot kaca melengkung di kiri-atas.
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(pusat.x - rb * 0.34f, pusat.y - rb * 0.38f),
                    radius = rb * 0.7f,
                ),
                radius = rb,
                center = pusat,
            )
            // Kilau bintang kecil yang berkedip bergantian.
            val kedip = (sin((fase * 2f + 0.25f) * PI.toFloat() * 2f) * 0.5f + 0.5f)
            drawCircle(gaya.kilau.copy(alpha = 0.35f + 0.6f * kedip), radius = r * 0.07f, center = Offset(pusat.x + rb * 0.55f, pusat.y - rb * 0.5f))
            drawCircle(gaya.kilau.copy(alpha = 0.95f - 0.6f * kedip), radius = r * 0.05f, center = Offset(pusat.x - rb * 0.5f, pusat.y + rb * 0.55f))
        }
    }
}
