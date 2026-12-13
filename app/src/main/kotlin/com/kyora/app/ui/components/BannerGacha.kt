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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

/** Latar anime orisinal: langit malam, bulan, gerbang torii melayang, awan, dan kelopak sakura. */
private fun DrawScope.langitAnime(waktu: Float) {
    val w = size.width
    val h = size.height
    for (i in 0 until 45) {
        val kedip = 0.25f + 0.75f * (0.5f + 0.5f * sin(waktu * 2f + i))
        drawCircle(Color.White.copy(alpha = kedip), h * 0.0025f * (1 + i % 3), Offset(w * ((i * 0.618f) % 1f), h * 0.7f * ((i * 0.377f) % 1f)))
    }
    val bulan = Offset(w * 0.5f, h * 0.45f)
    drawCircle(Brush.radialGradient(listOf(Color(0x88F5D0FE), Color.Transparent), bulan, h * 0.46f), h * 0.46f, bulan)
    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFF5FD), Color(0xFFC4A7FF)), bulan.y - h * 0.27f, bulan.y + h * 0.27f), h * 0.27f, bulan)
    // Meteor.
    val m = (waktu * 0.28f) % 1f
    val kepala = Offset(w * (1.1f - 1.4f * m), h * (0.08f + 0.35f * m))
    drawLine(Brush.linearGradient(listOf(Color.White, Color.Transparent), kepala, kepala + Offset(w * 0.18f, -h * 0.045f)), kepala, kepala + Offset(w * 0.18f, -h * 0.045f), h * 0.008f, StrokeCap.Round)
    // Gerbang torii.
    val tiang = Color(0xFF2A1458)
    val dasar = h * 0.86f
    for (x in listOf(0.15f, 0.85f)) {
        drawLine(tiang, Offset(w * x, dasar), Offset(w * (x + (0.5f - x) * 0.05f), h * 0.33f), w * 0.045f)
    }
    drawLine(tiang, Offset(w * 0.1f, h * 0.43f), Offset(w * 0.9f, h * 0.43f), h * 0.028f)
    val atap = Path().apply {
        moveTo(w * 0.02f, h * 0.29f)
        quadraticBezierTo(w * 0.5f, h * 0.37f, w * 0.98f, h * 0.29f)
        lineTo(w * 0.93f, h * 0.355f)
        quadraticBezierTo(w * 0.5f, h * 0.405f, w * 0.07f, h * 0.355f)
        close()
    }
    drawPath(atap, tiang)
    drawPath(atap, Color(0xFFE879F9).copy(alpha = 0.7f), style = Stroke(h * 0.005f))
    // Awan bergerak.
    for (lapis in 0..1) {
        val warna = if (lapis == 0) Color(0x886D4BB8) else Color(0xCC24164D)
        for (i in 0 until 8) {
            val x = ((i / 7f + waktu * (0.012f + lapis * 0.01f)) % 1.15f) * w * 1.15f - w * 0.15f
            drawCircle(warna, h * (0.09f + 0.025f * (i % 3)), Offset(x, h * (0.93f + lapis * 0.07f)))
        }
    }
    // Kelopak sakura.
    for (i in 0 until 16) {
        val jatuh = (waktu * (0.05f + 0.012f * (i % 4)) + i * 0.171f) % 1f
        val pusat = Offset(w * ((i * 0.618f + jatuh * 0.25f) % 1f) + sin(waktu * 1.5f + i) * w * 0.02f, h * jatuh)
        rotate(waktu * 90f + i * 40f, pusat) {
            drawOval(Color(0xCCFFB7D5), pusat - Offset(h * 0.012f, h * 0.007f), Size(h * 0.024f, h * 0.014f))
        }
    }
}

private class Titik3(val x: Float, val y: Float, val z: Float)

/** Proyeksi perspektif setelah diputar [yaw] dan dimiringkan sedikit. */
private fun putar3(v: Titik3, yaw: Float): Titik3 {
    val x = v.x * cos(yaw) + v.z * sin(yaw)
    val z = -v.x * sin(yaw) + v.z * cos(yaw)
    val miring = 0.3f
    return Titik3(x, v.y * cos(miring) - z * sin(miring), v.y * sin(miring) + z * cos(miring))
}

private fun proyeksi(v: Titik3, c: Offset, r: Float): Offset {
    val f = 5f / (5f + v.z)
    return Offset(c.x + v.x * r * f, c.y + v.y * r * f)
}

/** Kyrstal 3D: bipiramida segi enam dengan pencahayaan per bidang. */
private fun DrawScope.kristal3d(c: Offset, r: Float, yaw: Float, nyala: Float) {
    val atas = Titik3(0f, -1.55f, 0f)
    val bawah = Titik3(0f, 1.55f, 0f)
    val cincinAtas = List(6) { Titik3(cos(it * TAU / 6) * 0.85f, -0.55f, sin(it * TAU / 6) * 0.85f) }
    val cincinBawah = List(6) { Titik3(cos(it * TAU / 6) * 0.85f, 0.55f, sin(it * TAU / 6) * 0.85f) }
    val bidang = (0 until 6).flatMap { i ->
        val j = (i + 1) % 6
        listOf(
            listOf(atas, cincinAtas[i], cincinAtas[j]),
            listOf(cincinAtas[i], cincinBawah[i], cincinBawah[j], cincinAtas[j]),
            listOf(cincinBawah[i], bawah, cincinBawah[j]),
        )
    }.map { sisi -> sisi.map { putar3(it, yaw) } }

    drawCircle(Brush.radialGradient(listOf(Color(0xFFB794FF).copy(alpha = 0.55f + 0.4f * nyala), Color.Transparent), c, r * 2.6f), r * 2.6f, c)
    // Bidang belakang digambar dulu (z besar = jauh).
    bidang.sortedByDescending { s -> s.sumOf { it.z.toDouble() } / s.size }.forEach { s ->
        val mx = s.map { it.x }.average().toFloat()
        val my = s.map { it.y }.average().toFloat()
        val mz = s.map { it.z }.average().toFloat()
        val panjang = kotlin.math.sqrt(mx * mx + my * my + mz * mz).coerceAtLeast(0.01f)
        // Cahaya datang dari kiri-atas-depan.
        val terang = (((-0.5f * mx - 0.55f * my - 0.67f * mz) / panjang + 1f) / 2f).coerceIn(0f, 1f)
        val dasar = if (terang < 0.55f) lerp(Color(0xFF2E1065), Color(0xFF8B5CF6), terang / 0.55f)
        else lerp(Color(0xFF8B5CF6), Color(0xFFCFFAFE), (terang - 0.55f) / 0.45f)
        val jalur = bentuk(s.map { proyeksi(it, c, r) })
        drawPath(jalur, lerp(dasar, Color.White, nyala * 0.45f).copy(alpha = 0.93f))
        drawPath(jalur, Color.White.copy(alpha = if (mz < 0f) 0.6f else 0.15f), style = Stroke(r * 0.02f))
    }
    kilau(proyeksi(putar3(atas, yaw), c, r), r * 0.3f, Color.White)
}

/** Cincin orbit 3D; [depan] memilih setengah lingkaran di depan atau di belakang kristal. */
private fun DrawScope.orbit3d(c: Offset, r: Float, putaran: Float, depan: Boolean) {
    for (i in 0 until 40) {
        val a = i * TAU / 40 + putaran
        val v = putar3(Titik3(cos(a) * 2f, 0.35f, sin(a) * 2f), 0f)
        if ((v.z < 0f) != depan) continue
        val p = proyeksi(v, c, r)
        val besar = r * (if (i % 8 == 0) 0.17f else 0.04f) * 5f / (5f + v.z)
        if (i % 8 == 0) {
            drawPath(bentuk(listOf(p + Offset(0f, -besar), p + Offset(besar * 0.6f, 0f), p + Offset(0f, besar), p + Offset(-besar * 0.6f, 0f))), Color(0xFFA5F3FC))
        } else {
            drawCircle(Color(0xFFF0ABFC).copy(alpha = 0.8f), besar, p)
        }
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
 * Banner **Kyrstal Summon**: beliung menambang Kyrstal 3D di depan gerbang anime. Saat [mengisi] ayunan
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
            .height(390.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF07122F), Gelap, Color(0xFF3A1463))))
            .border(2.dp, Brush.linearGradient(listOf(Emas, Color(0xFF8B5CF6), Color(0xFF67E8F9), Emas)), RoundedCornerShape(26.dp)),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val h = size.height
            val d = daya.value
            val l = ledak.value
            val p = ayun
            val c = Offset(size.width * 0.5f, h * 0.54f + sin(waktu * 1.8f) * h * 0.015f)
            val r = h * 0.12f

            drawRect(Brush.radialGradient(listOf(Ungu.copy(alpha = 0.35f + 0.3f * d), Color.Transparent), c, h * 0.9f))
            for (i in 0 until 14) {
                val a = i * TAU / 14 + waktu * (0.15f + d * 1.6f)
                drawPath(bentuk(listOf(c, c + arah(a, size.width), c + arah(a + 0.12f, size.width))), Ungu.copy(alpha = 0.07f + 0.1f * d))
            }
            langitAnime(waktu)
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
                val putaran = waktu * (0.8f + d * 7f)
                orbit3d(c, r, putaran, depan = false)
                kristal3d(c, r * (1f + 0.18f * d), putaran, maxOf(d, hantam * 0.5f))
                orbit3d(c, r, putaran, depan = true)
                // Angkat pelan, lalu hantam cepat.
                val angkat = when {
                    p < 0.15f -> 0f
                    p < 0.75f -> sin((p - 0.15f) / 0.6f * PI.toFloat() / 2)
                    else -> 1f - ((p - 0.75f) / 0.25f).let { it * it }
                }
                beliung(Offset(c.x + r * 0.6f + h * 0.254f, c.y - r * 0.9f - h * 0.018f), h * 0.8f, -62f + 78f * angkat)
            }

            // Percikan dan serpihan saat hantaman.
            if (p < 0.35f) {
                val maju = p / 0.35f
                val titikHantam = Offset(c.x + r * 0.6f, c.y - r * 0.9f)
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
                "KYRSTAL SUMMON",
                style = TextStyle(
                    brush = Brush.verticalGradient(listOf(Color.White, Emas, Color(0xFFFF9F43))),
                    shadow = Shadow(Color(0xCC000000), Offset(0f, 5f), 8f),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                ),
            )
            Text(
                "by Kyora",
                color = Terang,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .background(Color(0x66000000), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        Text(
            "Border langka akan muncul di sini setelah summon.",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(14.dp)
                .background(Color(0x99100A2A), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}
