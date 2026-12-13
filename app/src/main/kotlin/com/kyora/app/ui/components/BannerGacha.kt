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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.RaritasBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Tema satu banner gacha. Seluruh gambarnya dilukis di Canvas, khusus untuk banner. */
data class TemaBanner(
    val raritas: RaritasBorder,
    val judul: String,
    val slogan: String,
    val gelap: Color,
    val utama: Color,
    val terang: Color,
)

val BANNER_GACHA = listOf(
    TemaBanner(RaritasBorder.LEGENDARIS, "Takhta Surya", "Kemegahan para Legendaris", Color(0xFF2A1503), Color(0xFFFFB020), Color(0xFFFFF1C2)),
    TemaBanner(RaritasBorder.EPIK, "Gerbang Nebula", "Kekuatan Epik dari celah dimensi", Color(0xFF170630), Color(0xFFA855F7), Color(0xFFF0D5FF)),
    TemaBanner(RaritasBorder.SUPER_LANGKA, "Rasi Biru", "Super Langka di antara bintang", Color(0xFF04132E), Color(0xFF3B9BFF), Color(0xFFD5ECFF)),
    TemaBanner(RaritasBorder.LANGKA, "Rimba Zamrud", "Cahaya Langka dari hutan kristal", Color(0xFF03201A), Color(0xFF34D399), Color(0xFFD4FFEA)),
    TemaBanner(RaritasBorder.BASIC, "Fajar Kyora", "Awal perjalanan kolektor", Color(0xFF12142B), Color(0xFF8B93D9), Color(0xFFE4E7FF)),
)

private const val TAU = (2 * PI).toFloat()

private fun DrawScope.titik(pusat: Offset, jari: Float, sudut: Float) =
    Offset(pusat.x + cos(sudut) * jari, pusat.y + sin(sudut) * jari)

private fun poligon(a: Offset, b: Offset, c: Offset, d: Offset? = null) = Path().apply {
    moveTo(a.x, a.y)
    lineTo(b.x, b.y)
    lineTo(c.x, c.y)
    d?.let { lineTo(it.x, it.y) }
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

/** Motif latar, berbeda tiap tingkat. [t] berputar 0..1. */
private fun DrawScope.motif(tema: TemaBanner, t: Float, c: Offset) {
    val w = size.width
    val h = size.height
    when (tema.raritas) {
        RaritasBorder.LEGENDARIS -> {
            // Sinar matahari berputar + pilar mahkota.
            for (i in 0 until 18) {
                val a = i * TAU / 18 + t * TAU / 6
                drawPath(poligon(c, titik(c, w, a), titik(c, w, a + 0.11f)), tema.utama.copy(alpha = 0.13f))
            }
            for (i in 0 until 7) {
                val x = w * (i + 0.5f) / 7
                val tinggi = h * (0.10f + 0.05f * (3 - kotlin.math.abs(i - 3)))
                drawPath(poligon(Offset(x - w * 0.05f, h), Offset(x, h - tinggi), Offset(x + w * 0.05f, h)), tema.utama.copy(alpha = 0.28f))
            }
        }
        RaritasBorder.EPIK -> {
            // Portal: busur spiral berlapis.
            for (i in 0 until 9) {
                val r = h * (0.18f + i * 0.09f)
                rotate(t * 360f * (if (i % 2 == 0) 1 else -1) + i * 47f, c) {
                    drawArc(
                        tema.utama.copy(alpha = 0.42f - i * 0.04f), 0f, 140f, false,
                        Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(h * 0.014f),
                    )
                }
            }
        }
        RaritasBorder.SUPER_LANGKA -> {
            // Rasi bintang yang saling terhubung.
            val bintang = List(14) { i ->
                Offset(
                    w * ((i * 0.618f) % 1f) + sin(t * TAU + i) * w * 0.012f,
                    h * ((i * 0.377f + 0.11f) % 1f) + cos(t * TAU + i) * h * 0.025f,
                )
            }
            for (i in 0 until bintang.size - 1) {
                drawLine(tema.utama.copy(alpha = 0.25f), bintang[i], bintang[i + 1], h * 0.005f)
            }
            bintang.forEachIndexed { i, p -> kilau(p, h * (0.02f + 0.012f * (i % 3)), tema.terang.copy(alpha = 0.75f)) }
        }
        RaritasBorder.LANGKA -> {
            // Kristal tumbuh dari bawah dan atas.
            for (i in 0 until 12) {
                val x = w * i / 11f
                val tinggi = h * (0.14f + 0.2f * ((i * 0.41f) % 1f))
                val denyut = 0.18f + 0.14f * (0.5f + 0.5f * sin(t * TAU + i))
                val dasar = if (i % 2 == 0) h else 0f
                val arah = if (i % 2 == 0) -1 else 1
                drawPath(
                    poligon(Offset(x - w * 0.035f, dasar), Offset(x + w * 0.01f, dasar + arah * tinggi), Offset(x + w * 0.035f, dasar)),
                    tema.utama.copy(alpha = denyut),
                )
            }
        }
        RaritasBorder.BASIC -> {
            // Gelombang fajar.
            for (k in 0 until 3) {
                val jalur = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    while (x <= w + 12f) {
                        lineTo(x, h * (0.66f + k * 0.1f) + sin(x / w * TAU * 1.4f + t * TAU + k * 2f) * h * 0.07f)
                        x += 12f
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(jalur, tema.utama.copy(alpha = 0.16f))
            }
        }
    }
}

/** Permata Kyrstal di tengah banner; [daya] 0..1 = tingkat pengisian energi. */
private fun DrawScope.permataPusat(tema: TemaBanner, t: Float, daya: Float, c: Offset) {
    val r = size.height * 0.19f * (1f + 0.22f * daya)
    drawCircle(
        Brush.radialGradient(
            listOf(tema.terang.copy(alpha = 0.35f + 0.55f * daya), tema.utama.copy(alpha = 0.22f), Color.Transparent),
            center = c, radius = r * (2.1f + 1.4f * daya),
        ),
        radius = r * (2.1f + 1.4f * daya), center = c,
    )
    // Dua cincin rune berlawanan arah; makin cepat saat mengisi.
    for (lapis in 0..1) {
        val jari = r * (1.55f + lapis * 0.42f) * (1f - 0.2f * daya)
        val arah = if (lapis == 0) 1f else -1f
        val putar = arah * (t * TAU + daya * daya * TAU * 3)
        drawCircle(tema.terang.copy(alpha = 0.28f), jari, c, style = Stroke(r * 0.02f))
        for (i in 0 until 8) {
            val p = titik(c, jari, putar + i * TAU / 8)
            kilau(p, r * (if (i % 2 == 0) 0.13f else 0.07f), tema.terang.copy(alpha = 0.85f))
        }
    }
    // Partikel tersedot ke pusat.
    if (daya > 0f) {
        for (i in 0 until 28) {
            val maju = (daya * 4f + i * 0.137f) % 1f
            val a = i * 2.4f
            val luar = r * 4.2f * (1f - maju)
            drawLine(tema.terang.copy(alpha = maju * daya), titik(c, luar, a), titik(c, luar + r * 0.35f, a), r * 0.035f)
        }
    }
    val getar = if (daya > 0.45f) sin(daya * 260f) * r * 0.09f * (daya - 0.45f) else 0f
    val naik = sin(t * TAU * 3) * r * 0.09f * (1f - daya)
    translate(getar, naik) {
        val atas = Offset(c.x, c.y - r * 1.15f)
        val bawah = Offset(c.x, c.y + r * 1.15f)
        val kiri = Offset(c.x - r * 0.78f, c.y - r * 0.2f)
        val kanan = Offset(c.x + r * 0.78f, c.y - r * 0.2f)
        val tengah = Offset(c.x, c.y + r * 0.02f)
        drawPath(poligon(atas, tengah, kiri), tema.terang)
        drawPath(poligon(atas, kanan, tengah), tema.utama)
        drawPath(poligon(kiri, tengah, bawah), tema.utama.copy(alpha = 0.85f))
        drawPath(poligon(tengah, kanan, bawah), tema.gelap)
        drawPath(poligon(atas, kanan, bawah, kiri), tema.terang, style = Stroke(r * 0.04f))
        kilau(Offset(c.x + r * 0.6f, c.y - r * 0.85f), r * 0.26f, Color.White)
    }
}

/**
 * Banner gacha beranimasi. [mengisi] = permata mengumpulkan energi, [meledak] = kilatan
 * saat hasil sudah datang.
 */
@Composable
fun BannerGacha(tema: TemaBanner, mengisi: Boolean, meledak: Boolean, modifier: Modifier = Modifier) {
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

    Box(modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(24.dp)).background(tema.gelap)) {
        Canvas(Modifier.matchParentSize()) {
            val c = Offset(size.width / 2, size.height * 0.52f)
            drawRect(Brush.radialGradient(listOf(tema.utama.copy(alpha = 0.34f), Color.Transparent), c, size.width * 0.75f))
            motif(tema, t, c)
            permataPusat(tema, t, daya.value, c)
            val l = ledak.value
            if (l > 0f && l < 1f) {
                for (k in 0..2) {
                    val maju = (l * 1.5f - k * 0.18f).coerceIn(0f, 1f)
                    drawCircle(tema.terang.copy(alpha = 1f - maju), size.width * maju, c, style = Stroke(size.height * 0.05f * (1f - maju)))
                }
                drawRect(Color.White.copy(alpha = (1f - l * 2.2f).coerceAtLeast(0f)))
            }
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tema.judul.uppercase(), color = tema.terang, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text(tema.slogan, color = tema.terang.copy(alpha = 0.75f), fontSize = 11.sp)
        }
        Text(
            tema.raritas.label,
            color = tema.gelap,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .background(tema.terang, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 4.dp),
        )
    }
}
