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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bingkai logo gacha clan per tingkat — makin tinggi makin mewah:
 *  • Basic (b_)     : bingkai polos tipis, tanpa animasi.
 *  • Epik (e_)      : latar gelap berpendar + tepi gradasi ungu mengalir.
 *  • Legendaris (l_): tepi emas ganda mengalir + kilau bintang di sudut.
 *  • Mythic (m_)    : aura berdenyut + tepi pelangi kosmik ganda mengalir + kilau bintang.
 * Bentuk bingkai (kotak membulat / lingkaran / segi enam / segi delapan) bervariasi per nomor logo.
 */
private fun pathBingkai(bentuk: Int, s: Float): Path {
    val inset = s * 0.03f
    val r = s / 2f - inset
    val p = Path()
    when (bentuk) {
        0 -> p.addRoundRect(RoundRect(inset, inset, s - inset, s - inset, CornerRadius(s * 0.28f)))
        1 -> p.addOval(Rect(inset, inset, s - inset, s - inset))
        else -> {
            val n = if (bentuk == 2) 6 else 8
            val awal = if (bentuk == 2) -PI / 2.0 else -PI / 2.0 + PI / 8.0
            for (i in 0 until n) {
                val a = (awal + i * 2.0 * PI / n).toFloat()
                val x = s / 2f + cos(a) * r
                val y = s / 2f + sin(a) * r
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
        }
    }
    return p
}

@Composable
internal fun LogoBertingkatClan(tingkat: Char, kode: String, warna: Color, ukuran: Dp) {
    val idx = kode.substringAfter("_", "").toIntOrNull() ?: 1
    val bentuk = when (tingkat) {
        'b' -> ((idx - 1) / 12) % 3
        'e' -> ((idx - 1) / 10) % 3
        'l' -> if ((idx - 1) / 10 == 0) 2 else 3
        else -> if ((idx - 1) / 6 == 0) 3 else 2
    }
    val fase = if (tingkat == 'b') 0f else rememberInfiniteTransition(label = "logoTingkat").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(
                when (tingkat) {
                    'e' -> 4_200
                    'l' -> 3_200
                    else -> 2_600
                },
                easing = LinearEasing,
            ),
            RepeatMode.Restart,
        ),
        label = "faseLogoTingkat",
    ).value
    val denyut = sin(fase * 2f * PI.toFloat()) * 0.5f + 0.5f
    val emas = Color(0xFFFFCA45)

    Box(Modifier.size(ukuran), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(ukuran)) {
            val s = size.minDimension
            val path = pathBingkai(bentuk, s)
            // Brush tepi yang mengalir diagonal (Mirror, periode 2× panjang → mulus saat berulang).
            fun alir(warnaTepi: List<Color>) = Brush.linearGradient(
                colors = warnaTepi,
                start = Offset(fase * 2f * s, fase * 2f * s),
                end = Offset(fase * 2f * s + s, fase * 2f * s + s),
                tileMode = TileMode.Mirror,
            )
            when (tingkat) {
                'b' -> {
                    drawPath(path, warna.copy(alpha = 0.16f))
                    drawPath(path, warna.copy(alpha = 0.50f), style = Stroke(s * 0.025f))
                }
                'e' -> {
                    drawPath(path, Brush.verticalGradient(listOf(warna.copy(alpha = 0.34f), Color(0xFF14102A))))
                    drawPath(path, warna.copy(alpha = 0.16f + 0.14f * denyut), style = Stroke(s * 0.09f))
                    drawPath(path, alir(listOf(warna, Color.White, Color(0xFFB06BFF), warna)), style = Stroke(s * 0.04f))
                }
                'l' -> {
                    drawPath(path, Brush.verticalGradient(listOf(Color(0xFF3A2A08), Color(0xFF120D04))))
                    drawPath(path, emas.copy(alpha = 0.14f + 0.12f * denyut), style = Stroke(s * 0.10f))
                    drawPath(path, alir(listOf(Color(0xFFB4690E), emas, Color.White, emas, Color(0xFFB4690E))), style = Stroke(s * 0.05f))
                    scale(0.86f) {
                        drawPath(path, alir(listOf(emas, Color(0xFFFFE07D), emas)), style = Stroke(s * 0.018f))
                    }
                    val k = s * (0.06f + 0.05f * denyut)
                    gambarKilauEmpat(Offset(s * 0.16f, s * 0.16f), k, Color.White)
                    gambarKilauEmpat(Offset(s * 0.86f, s * 0.84f), k * 0.8f, emas)
                }
                else -> {
                    drawPath(path, Color(0xFFFF4D6D).copy(alpha = 0.14f + 0.22f * denyut), style = Stroke(s * 0.15f))
                    drawPath(path, Brush.verticalGradient(listOf(Color(0xFF2A0B24), Color(0xFF0C0510))))
                    drawPath(
                        path,
                        alir(listOf(Color(0xFFFF4D6D), emas, Color(0xFFB06BFF), Color(0xFF7DF9FF), Color(0xFFFF4D6D))),
                        style = Stroke(s * 0.055f),
                    )
                    scale(0.84f) {
                        drawPath(path, Color.White.copy(alpha = 0.55f + 0.35f * denyut), style = Stroke(s * 0.016f))
                    }
                    val k = s * (0.07f + 0.06f * denyut)
                    gambarKilauEmpat(Offset(s * 0.15f, s * 0.2f), k, Color.White)
                    gambarKilauEmpat(Offset(s * 0.86f, s * 0.8f), k * 0.85f, emas)
                    gambarKilauEmpat(Offset(s * 0.84f, s * 0.14f), k * 0.6f, Color(0xFF7DF9FF))
                }
            }
        }
        GambarEmblemMedali(emblem = kode, warna = warna, ukuran = ukuran * 0.62f, tanpaCincin = true)
    }
}
