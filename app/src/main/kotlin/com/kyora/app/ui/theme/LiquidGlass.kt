package com.kyora.app.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * LIQUID GLASS — gaya baru, MANDIRI dari aksen ungu.
 *
 * Warna datang dari [LiquidPalet], bukan dari StyleStore/aksen. Ganti [LiquidGlass.palet] dan
 * seluruh latar + kaca ikut berubah; tidak ada warna ungu yang ditanam di sini.
 */
data class LiquidPalet(
    val id: String,
    val nama: String,
    val dasar: Color,
    val gumpal1: Color,
    val gumpal2: Color,
    val gumpal3: Color,
    val aksen: Color,
)

val LIQUID_PALET = listOf(
    LiquidPalet("samudra", "Samudra", Color(0xFF06141F), Color(0xFF0EA5E9), Color(0xFF14B8A6), Color(0xFF2563EB), Color(0xFF38BDF8)),
    LiquidPalet("senja", "Senja", Color(0xFF1A0B10), Color(0xFFF97316), Color(0xFFE11D48), Color(0xFFF59E0B), Color(0xFFFB923C)),
    LiquidPalet("rimba", "Rimba", Color(0xFF07140E), Color(0xFF22C55E), Color(0xFF0D9488), Color(0xFF84CC16), Color(0xFF4ADE80)),
    LiquidPalet("grafit", "Grafit", Color(0xFF0B0C10), Color(0xFF64748B), Color(0xFF475569), Color(0xFF94A3B8), Color(0xFFE2E8F0)),
)

object LiquidGlass {
    /** Palet aktif — ubah nilainya untuk mengganti seluruh tampilan liquid. */
    var palet by mutableStateOf(LIQUID_PALET.first())
}

/** Latar liquid: warna dasar + tiga gumpalan cahaya besar yang melayang pelan. */
@Composable
fun LiquidBackdrop(modifier: Modifier = Modifier, palet: LiquidPalet = LiquidGlass.palet) {
    val t = rememberInfiniteTransition(label = "liquid")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(21000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val c by t.animateFloat(0f, 1f, infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Reverse), label = "c")
    Box(
        modifier
            .fillMaxSize()
            .background(palet.dasar)
            .drawBehind {
                fun gumpal(warna: Color, cx: Float, cy: Float, r: Float, alpha: Float) {
                    drawRect(
                        Brush.radialGradient(
                            listOf(warna.copy(alpha = alpha), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = r,
                        ),
                    )
                }
                val w = size.width
                val h = size.height
                gumpal(palet.gumpal1, w * (0.15f + 0.55f * a), h * (0.08f + 0.10f * b), w * 0.95f, 0.50f)
                gumpal(palet.gumpal2, w * (0.95f - 0.50f * b), h * (0.40f + 0.12f * c), w * 0.85f, 0.38f)
                gumpal(palet.gumpal3, w * (0.10f + 0.40f * c), h * (0.80f - 0.12f * a), w * 0.90f, 0.34f)
            },
    )
}

/** Kaca liquid: isi putih tembus pandang, tepi atas terang (pantulan), tepi bawah redup. */
fun Modifier.liquidKaca(
    shape: Shape = RoundedCornerShape(22.dp),
    terang: Float = 1f,
): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = (0.20f * terang).coerceAtMost(1f)),
            1f to Color.White.copy(alpha = (0.07f * terang).coerceAtMost(1f)),
        ),
    )
    .border(
        1.dp,
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.55f),
            0.5f to Color.White.copy(alpha = 0.10f),
            1f to Color.White.copy(alpha = 0.22f),
        ),
        shape,
    )
