package com.kyora.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Gelembung(
    val x: Float,      // posisi horizontal dasar (0..1 lebar layar)
    val awal: Float,   // titik awal siklus vertikal (0..1)
    val radiusDp: Float,
    val kecepatanDp: Float, // dp per detik, ke bawah
    val ayun: Float,   // lebar ayunan kiri-kanan (dp)
    val frek: Float,   // kecepatan ayunan (rad/detik)
    val fase: Float,
    val alpha: Float,
)

private const val JUMLAH_GELEMBUNG = 16
private val DAFTAR_GELEMBUNG: List<Gelembung> = List(JUMLAH_GELEMBUNG) { i ->
    val r = Random(i * 7919 + 13)
    Gelembung(
        x = r.nextFloat(),
        awal = r.nextFloat(),
        radiusDp = 5f + r.nextFloat() * 20f,
        kecepatanDp = 9f + r.nextFloat() * 16f,
        ayun = 6f + r.nextFloat() * 14f,
        frek = 0.25f + r.nextFloat() * 0.45f,
        fase = r.nextFloat() * (2 * PI).toFloat(),
        alpha = 0.55f + r.nextFloat() * 0.45f,
    )
}

/** Jam bersama: semua layar membaca waktu yang sama, jadi gelembung tidak "melompat" saat layar berganti. */
private val MULAI_NS = System.nanoTime()
private fun detikSekarang(): Float = (System.nanoTime() - MULAI_NS) / 1_000_000_000f

private val WARNA_TEPI = Color(0xFFBFD0FF)

/**
 * Detik animasi gelembung, diperbarui tiap frame. Dibaca hanya di fase gambar (di dalam lambda
 * Canvas/drawWithContent), jadi tidak memicu komposisi ulang.
 */
@Composable
fun rememberWaktuGelembung(): State<Float> {
    val waktu = remember { mutableFloatStateOf(detikSekarang()) }
    LaunchedEffect(Unit) {
        while (true) {
            androidx.compose.runtime.withFrameNanos { waktu.floatValue = detikSekarang() }
        }
    }
    return waktu
}

/** Gambar gelembung lembut yang jatuh pelan; dipakai splash/login DAN seluruh layar aplikasi. */
fun DrawScope.gambarGelembung(t: Float) {
    val dp = density
    DAFTAR_GELEMBUNG.forEach { b ->
        val r = b.radiusDp * dp
        val siklus = size.height + 4f * r
        val y = ((b.awal * siklus + t * b.kecepatanDp * dp) % siklus) - 2f * r
        val x = b.x * size.width + sin(t * b.frek + b.fase) * b.ayun * dp
        // Memudar di dekat tepi atas dan bawah layar.
        val jarak = (minOf(y + 2f * r, size.height - y + 2f * r) / (size.height * 0.18f)).coerceIn(0f, 1f)
        val a = b.alpha * jarak
        if (a <= 0.01f) return@forEach
        val pusat = Offset(x, y)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    WARNA_TEPI.copy(alpha = 0f),
                    WARNA_TEPI.copy(alpha = 0.035f * a),
                    WARNA_TEPI.copy(alpha = 0.11f * a),
                ),
                center = pusat,
                radius = r,
            ),
            radius = r,
            center = pusat,
        )
        drawCircle(
            color = WARNA_TEPI.copy(alpha = 0.13f * a),
            radius = r,
            center = pusat,
            style = Stroke(width = 0.8f * dp),
        )
        // Kilau kecil di sisi kiri atas, seperti pantulan cahaya pada gelembung.
        drawCircle(
            color = Color.White.copy(alpha = 0.16f * a),
            radius = r * 0.16f,
            center = Offset(x - r * 0.42f, y - r * 0.42f),
        )
    }
}

/** Lapisan gelembung layar penuh (dipasang di akar aplikasi: splash, penyambut, login). */
@Composable
fun BubbleFall(modifier: Modifier = Modifier) {
    val waktu = rememberWaktuGelembung()
    Canvas(modifier.fillMaxSize()) { gambarGelembung(waktu.value) }
}
