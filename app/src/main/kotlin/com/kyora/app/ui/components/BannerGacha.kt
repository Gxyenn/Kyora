package com.kyora.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Palet mengikuti ikon Kyora: periwinkle ke ungu-biru di atas dasar gelap.
private val Gelap = Color(0xFF131219)
private val Indigo = Color(0xFF5B52E8)
private val Periwinkle = Color(0xFF958CFF)
private val Muda = Color(0xFFE3E0FF)
private const val TAU = (2 * PI).toFloat()

private fun arah(sudut: Float, jari: Float) = Offset(cos(sudut) * jari, sin(sudut) * jari)

private fun bentuk(titik: List<Offset>) = Path().apply {
    moveTo(titik[0].x, titik[0].y)
    for (i in 1 until titik.size) lineTo(titik[i].x, titik[i].y)
    close()
}

private fun DrawScope.kilau(c: Offset, r: Float, warna: Color) {
    drawPath(
        Path().apply {
            moveTo(c.x, c.y - r)
            quadraticBezierTo(c.x, c.y, c.x + r, c.y)
            quadraticBezierTo(c.x, c.y, c.x, c.y + r)
            quadraticBezierTo(c.x, c.y, c.x - r, c.y)
            quadraticBezierTo(c.x, c.y, c.x, c.y - r)
            close()
        },
        warna,
    )
}

/** Dua bilah monogram Kyora, dinormalkan ke titik tengah (koordinat sama dengan ikon aplikasi). */
private val BILAH: List<List<Offset>> = listOf(
    listOf(662f to 218f, 662f to 313f, 552f to 408f, 552f to 313f),
    listOf(628f to 369f, 703f to 432f, 703f to 527f, 571f to 419f),
).map { bilah -> bilah.map { (x, y) -> Offset((x - 627.5f) / 154.5f, (y - 372.5f) / 154.5f) } }

/** Logo Kyora 3D: monogram diberi ketebalan lalu diputar pada sumbu tegak. */
private fun DrawScope.logo3d(c: Offset, r: Float, yaw: Float, nyala: Float) {
    val lapisan = 18
    val tebal = 0.22f
    fun proyeksi(p: Offset, z: Float): Offset {
        val x = p.x * cos(yaw) + z * sin(yaw)
        val dalam = -p.x * sin(yaw) + z * cos(yaw)
        val f = 5f / (5f + dalam)
        return Offset(c.x + x * r * f, c.y + p.y * r * f)
    }
    // Lapisan digambar dari yang terjauh; urutannya berbalik saat logo menghadap belakang.
    val urutan = (0..lapisan).map { tebal - 2 * tebal * it / lapisan }
        .let { if (cos(yaw) >= 0f) it else it.reversed() }
    urutan.forEachIndexed { i, z ->
        val depan = i == urutan.lastIndex
        BILAH.forEach { bilah ->
            val titik = bilah.map { proyeksi(it, z) }
            val jalur = bentuk(titik)
            if (depan) {
                drawPath(
                    jalur,
                    Brush.linearGradient(
                        listOf(lerp(Color(0xFFD9D5FF), Color.White, nyala), Periwinkle, Indigo),
                        Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r),
                    ),
                )
                drawPath(jalur, Color.White.copy(alpha = 0.85f), style = Stroke(r * 0.018f))
            } else {
                drawPath(jalur, lerp(Color(0xFF221B6B), Indigo, i / lapisan.toFloat()))
            }
        }
    }
}

/**
 * Banner **Kyrstal Summon**: sinar berputar, cincin berkilau, dan logo Kyora 3D di tengah.
 * [mengisi] membuat logo berputar kencang; [meledak] memunculkan kilatan berwarna [warnaLedak].
 */
@Composable
fun BannerGacha(mengisi: Boolean, meledak: Boolean, warnaLedak: Color, modifier: Modifier = Modifier) {
    val putaran = rememberInfiniteTransition(label = "banner")
    val t by putaran.animateFloat(0f, 1f, infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart), label = "t")
    val daya = remember { Animatable(0f) }
    val ledak = remember { Animatable(0f) }
    LaunchedEffect(mengisi) {
        if (mengisi) daya.animateTo(1f, tween(1700, easing = LinearEasing)) else daya.snapTo(0f)
    }
    LaunchedEffect(meledak) {
        if (meledak) ledak.animateTo(1f, tween(650, easing = LinearEasing)) else ledak.snapTo(0f)
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(350.dp)
            .kilapAnime(26.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Gelap),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val d = daya.value
            val l = ledak.value
            val c = Offset(w / 2, h * 0.52f)

            drawRect(Brush.radialGradient(listOf(Periwinkle.copy(alpha = 0.55f + 0.3f * d), Indigo.copy(alpha = 0.28f), Color.Transparent), c, w * 0.75f))
            for (i in 0 until 18) {
                val a = i * TAU / 18 + t * TAU / 6 + d * d * TAU / 3
                drawPath(bentuk(listOf(c, c + arah(a, w), c + arah(a + 0.11f, w))), Periwinkle.copy(alpha = 0.12f + 0.1f * d))
            }
            for (i in 0 until 7) {
                val x = w * (i + 0.5f) / 7
                val tinggi = h * (0.10f + 0.05f * (3 - kotlin.math.abs(i - 3)))
                drawPath(bentuk(listOf(Offset(x - w * 0.06f, h), Offset(x, h - tinggi), Offset(x + w * 0.06f, h))), Indigo.copy(alpha = 0.42f))
            }
            // Dua cincin berkilau, berlawanan arah.
            for (lapis in 0..1) {
                val jari = h * (0.27f + lapis * 0.07f) * (1f - 0.18f * d)
                val sudut = (if (lapis == 0) 1f else -1f) * (t * TAU + d * d * TAU * 3)
                drawCircle(Muda.copy(alpha = 0.3f), jari, c, style = Stroke(h * 0.004f))
                for (i in 0 until 8) {
                    kilau(c + arah(sudut + i * TAU / 8, jari), h * (if (i % 2 == 0) 0.028f else 0.015f), Muda)
                }
            }
            // Partikel tersedot ke logo.
            if (d > 0f) {
                for (i in 0 until 28) {
                    val maju = (d * 4f + i * 0.137f) % 1f
                    val a = i * 2.4f
                    val luar = h * 0.6f * (1f - maju)
                    drawLine(Muda.copy(alpha = maju * d), c + arah(a, luar), c + arah(a, luar + h * 0.05f), h * 0.006f)
                }
            }
            val bayang = h * (0.14f + 0.03f * d)
            drawOval(
                Color(0x66000000),
                Offset(c.x - bayang, c.y + h * 0.24f),
                androidx.compose.ui.geometry.Size(bayang * 2, h * 0.045f),
            )
            val melayang = Offset(0f, sin(t * TAU * 3) * h * 0.016f * (1f - d))
            // d*d*2 putaran penuh berakhir di sudut semula, jadi tidak melompat saat selesai.
            logo3d(c + melayang, h * 0.19f * (1f + 0.15f * d), sin(t * TAU * 2) * 0.6f * (1f - d) + d * d * TAU * 2, d)
            kilau(c + melayang + Offset(h * 0.14f, -h * 0.17f), h * 0.04f * (0.6f + 0.4f * sin(t * TAU * 5)), Color.White)

            if (l > 0f && l < 1f) {
                for (i in 0 until 30) {
                    val pusat = c + arah(i * 2.4f, w * 0.7f * l * (0.5f + (i % 5) * 0.14f))
                    kilau(pusat, h * 0.04f * (1f - l), if (i % 3 == 0) Color.White else warnaLedak)
                }
                for (k in 0..2) {
                    val maju = (l * 1.5f - k * 0.18f).coerceIn(0f, 1f)
                    drawCircle(warnaLedak.copy(alpha = 1f - maju), w * maju, c, style = Stroke(h * 0.05f * (1f - maju)))
                }
                drawRect(Color.White.copy(alpha = (1f - l * 2.2f).coerceAtLeast(0f)))
            }
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("KYRSTAL SUMMON", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text("Koleksi border eksklusif Kyora", color = Muda.copy(alpha = 0.8f), fontSize = 11.5.sp)
        }
        Text(
            "by Kyora",
            color = Gelap,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .background(Muda, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 5.dp),
        )
    }
}
