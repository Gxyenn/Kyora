package com.kyora.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TAU = (2 * PI).toFloat()
private val Gelap = Color(0xFF130F2E)
private val Ungu = Color(0xFF7C6CFF)
private val Terang = Color(0xFFDAD6FF)
private val Emas = Color(0xFFFFD166)

private fun arah(sudut: Float, jari: Float) = Offset(cos(sudut) * jari, sin(sudut) * jari)

private fun bentuk(titik: List<Offset>) = Path().apply {
    moveTo(titik[0].x, titik[0].y)
    for (i in 1 until titik.size) lineTo(titik[i].x, titik[i].y)
    close()
}

private fun DrawScope.kilau(c: Offset, r: Float, warna: Color) {
    drawLine(warna, Offset(c.x - r, c.y), Offset(c.x + r, c.y), r * 0.22f, StrokeCap.Round)
    drawLine(warna, Offset(c.x, c.y - r), Offset(c.x, c.y + r), r * 0.22f, StrokeCap.Round)
}

/** Latar gua: stalaktit di atas dan rumpun kristal menyala di kiri-kanan bawah. */
private fun DrawScope.guaKristal(waktu: Float) {
    val w = size.width
    val h = size.height
    for (i in 0 until 11) {
        val x = w * i / 10f
        val panjang = h * (0.05f + 0.09f * ((i * 0.618f) % 1f))
        drawPath(bentuk(listOf(Offset(x - w * 0.07f, 0f), Offset(x + w * 0.07f, 0f), Offset(x, panjang))), Color(0xFF1D1745))
    }
    val warna = listOf(Color(0xFF67E8F9), Color(0xFFA78BFA), Color(0xFFE879F9))
    for (sisi in listOf(0f, 1f)) {
        val arahSisi = if (sisi == 0f) 1f else -1f
        for (i in 0 until 4) {
            val dasar = Offset(w * sisi + arahSisi * w * (0.02f + i * 0.055f), h * 1.02f)
            val tinggi = h * (0.30f - i * 0.045f)
            val ujung = dasar + Offset(arahSisi * w * (0.07f - i * 0.025f), -tinggi)
            val nyala = 0.55f + 0.3f * sin(waktu * 2f + i * 1.7f + sisi * 3f)
            val c = warna[(i + sisi.toInt()) % 3]
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.3f * nyala), Color.Transparent), ujung, h * 0.13f), h * 0.13f, ujung)
            drawPath(
                bentuk(listOf(dasar + Offset(-w * 0.04f, 0f), ujung, dasar + Offset(w * 0.04f, 0f))),
                Brush.verticalGradient(listOf(Color.White.copy(alpha = nyala), c.copy(alpha = 0.75f), Color(0xFF2E1065)), ujung.y, dasar.y),
            )
        }
    }
}

/** Bongkahan batu berisi Kyrstal; [retak] 0..1. */
private fun DrawScope.batuKristal(c: Offset, r: Float, retak: Float) {
    // Kristal menyembul di belakang dan atas batu.
    listOf(-2.5f to 1.55f, -0.75f to 1.7f, -0.2f to 1.35f, -2.95f to 1.25f).forEach { (a, p) ->
        val ujung = c + arah(a, r * p)
        val kiri = c + arah(a - 0.28f, r * 0.75f)
        val kanan = c + arah(a + 0.28f, r * 0.75f)
        drawPath(bentuk(listOf(kiri, ujung, c)), Terang)
        drawPath(bentuk(listOf(c, ujung, kanan)), Ungu)
    }
    val batu = List(9) { i -> c + arah(i * TAU / 9 - 1.3f, r * (if (i % 2 == 0) 1.08f else 0.9f)) }
    drawPath(bentuk(batu), Color(0xFF3B3566))
    for (i in 0 until 9 step 2) drawPath(bentuk(listOf(c, batu[i], batu[(i + 1) % 9])), Color(0xFF4C4585))
    // Urat kristal menyala; makin terang saat retak.
    for (i in 0 until 5) {
        val a = i * TAU / 5 + 0.4f
        val tengah = c + arah(a + 0.25f, r * 0.45f)
        val warna = Terang.copy(alpha = (0.35f + 0.65f * retak).coerceAtMost(1f))
        drawLine(warna, c, tengah, r * (0.035f + 0.07f * retak), StrokeCap.Round)
        drawLine(warna, tengah, c + arah(a, r * (0.55f + 0.45f * retak)), r * (0.025f + 0.05f * retak), StrokeCap.Round)
    }
}

/** Beliung berputar di poros [poros]; [sudut] dalam derajat. */
private fun DrawScope.beliung(poros: Offset, h: Float, sudut: Float) {
    rotate(sudut, poros) {
        val kepala = Offset(poros.x, poros.y - h * 0.3f)
        drawLine(Color(0xFF8B5A2B), poros, kepala, h * 0.035f, StrokeCap.Round)
        val mata = Path().apply {
            moveTo(kepala.x - h * 0.17f, kepala.y + h * 0.09f)
            quadraticBezierTo(kepala.x, kepala.y - h * 0.09f, kepala.x + h * 0.15f, kepala.y + h * 0.07f)
            quadraticBezierTo(kepala.x, kepala.y - h * 0.005f, kepala.x - h * 0.17f, kepala.y + h * 0.09f)
            close()
        }
        drawPath(mata, Color(0xFFE6E9F5))
        drawPath(mata, Color(0xFF8A90B8), style = Stroke(h * 0.008f))
        drawCircle(Emas, h * 0.022f, kepala)
    }
}

/**
 * Banner gacha **Tambang Kyrstal**: beliung menambang bongkahan kristal. Saat [mengisi] ayunan
 * dipercepat, batu retak, dan layar berguncang; [meledak] memecahkan batu. [onPukul] dipanggil
 * tiap beliung menghantam selama mengisi, supaya suaranya pas dengan gerakan.
 */
@Composable
fun BannerGacha(mengisi: Boolean, meledak: Boolean, onPukul: () -> Unit, warnaLedak: Color = Terang, modifier: Modifier = Modifier) {
    var waktu by remember { mutableStateOf(0f) }
    var ayun by remember { mutableStateOf(0.35f) }
    val sedangMengisi by rememberUpdatedState(mengisi)
    val pukul by rememberUpdatedState(onPukul)
    LaunchedEffect(Unit) {
        var lalu = withFrameNanos { it }
        while (true) {
            val kini = withFrameNanos { it }
            val dt = ((kini - lalu) / 1e9f).coerceAtMost(0.05f)
            lalu = kini
            waktu += dt
            val baru = ayun + dt * (if (sedangMengisi) 3.6f else 0.75f)
            if (baru >= 1f && sedangMengisi) pukul()
            ayun = baru % 1f
        }
    }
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
            .height(360.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF07122F), Gelap, Color(0xFF3A1463))))
            .border(2.dp, Brush.linearGradient(listOf(Emas, Color(0xFF8B5CF6), Color(0xFF67E8F9), Emas)), RoundedCornerShape(26.dp)),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val h = size.height
            val d = daya.value
            val l = ledak.value
            val p = ayun
            val c = Offset(size.width * 0.46f, h * 0.6f)
            val r = h * 0.17f

            drawRect(Brush.radialGradient(listOf(Ungu.copy(alpha = 0.35f + 0.3f * d), Color.Transparent), c, h * 0.9f))
            for (i in 0 until 14) {
                val a = i * TAU / 14 + waktu * (0.15f + d * 1.6f)
                drawPath(bentuk(listOf(c, c + arah(a, size.width), c + arah(a + 0.12f, size.width))), Ungu.copy(alpha = 0.07f + 0.1f * d))
            }
            guaKristal(waktu)
            // Debu kristal naik.
            for (i in 0 until 22) {
                val naik = (waktu * (0.06f + 0.02f * (i % 4)) + i * 0.137f) % 1f
                kilau(
                    Offset(size.width * ((i * 0.618f) % 1f), h * (1f - naik)),
                    h * (0.008f + 0.004f * (i % 3)),
                    Terang.copy(alpha = 0.7f * sin(naik * PI.toFloat())),
                )
            }

            val hantam = if (p < 0.2f) 1f - p / 0.2f else 0f
            val guncang = sin(waktu * 95f) * h * 0.012f * hantam * (0.4f + d)
            translate(guncang, guncang * 0.5f) {
                // Tanah.
                drawOval(Color(0xFF241E4A), Offset(c.x - r * 2.4f, c.y + r * 0.75f), androidx.compose.ui.geometry.Size(r * 4.8f, r * 0.8f))
                batuKristal(c, r, d)
                // Angkat pelan, lalu hantam cepat.
                val angkat = when {
                    p < 0.15f -> 0f
                    p < 0.75f -> sin((p - 0.15f) / 0.6f * PI.toFloat() / 2)
                    else -> 1f - ((p - 0.75f) / 0.25f).let { it * it }
                }
                beliung(Offset(c.x + h * 0.318f, c.y - h * 0.17f), h, -62f + 78f * angkat)
            }

            // Percikan dan serpihan saat hantaman.
            if (p < 0.35f) {
                val maju = p / 0.35f
                val titikHantam = Offset(c.x, c.y - r * 0.9f)
                for (i in 0 until 12) {
                    val a = -PI.toFloat() * (0.08f + 0.84f * i / 11f)
                    val jauh = h * (0.05f + 0.2f * maju) * (1f + 0.4f * (i % 3)) * (0.8f + d * 0.6f)
                    val jatuh = Offset(0f, h * 0.14f * maju * maju)
                    drawCircle(
                        (if (i % 3 == 0) Emas else Terang).copy(alpha = 1f - maju),
                        h * 0.012f * (1f - maju * 0.5f),
                        titikHantam + arah(a, jauh) + jatuh,
                    )
                }
                kilau(titikHantam, h * 0.09f * (1f - maju), Color.White.copy(alpha = 1f - maju))
            }

            if (l > 0f && l < 1f) {
                for (i in 0 until 30) {
                    val a = i * 2.4f
                    val pusat = c + arah(a, size.width * 0.7f * l * (0.5f + (i % 5) * 0.14f))
                    val s = h * 0.035f * (1f - l)
                    drawPath(bentuk(listOf(pusat + arah(a, s * 1.8f), pusat + arah(a + 2.2f, s), pusat + arah(a - 2.2f, s))), if (i % 3 == 0) Color.White else warnaLedak)
                }
                for (k in 0..2) {
                    val maju = (l * 1.5f - k * 0.18f).coerceIn(0f, 1f)
                    drawCircle(warnaLedak.copy(alpha = 1f - maju), size.width * maju, c, style = Stroke(h * 0.05f * (1f - maju)))
                }
                drawRect(Color.White.copy(alpha = (1f - l * 2.2f).coerceAtLeast(0f)))
            }
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "TAMBANG KYRSTAL",
                style = TextStyle(
                    brush = Brush.verticalGradient(listOf(Color.White, Emas, Color(0xFFFF9F43))),
                    shadow = Shadow(Color(0xCC000000), Offset(0f, 5f), 8f),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                ),
            )
            Text(
                "Gali bongkahannya, temukan bordermu",
                color = Terang,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .background(Color(0x66000000), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}
