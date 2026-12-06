package com.kyora.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.kyora.app.ui.theme.StyleStore
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Latar hidup Kyora: **gelembung kaca berlapis kedalaman** + cahaya aksen yang bernapas pelan.
 *
 * Tiga lapis supaya terasa punya ruang (parallax): lapis jauh kecil, pelan, nyaris tak terlihat;
 * lapis tengah; lapis dekat besar dengan tepi berwarna-warni (seperti film sabun) dan kilau
 * pantulan. Gelembung sedikit "bergoyang" bentuknya saat jatuh, memudar di tepi atas/bawah, dan
 * semua alfanya rendah — hidup, tetapi tidak merebut perhatian dari isi layar.
 */
private class Gelembung(
    val lapis: Int,        // 0 jauh, 1 tengah, 2 dekat
    val x: Float,          // posisi horizontal dasar (0..1 lebar)
    val awal: Float,       // titik awal siklus vertikal (0..1)
    val radiusDp: Float,
    val kecepatanDp: Float, // dp/detik ke bawah
    val ayun: Float,       // lebar ayunan kiri-kanan (dp)
    val frek: Float,       // kecepatan ayunan (rad/detik)
    val fase: Float,
    val alpha: Float,
    val goyang: Float,     // kecepatan goyang bentuk (rad/detik)
    val putar: Float,      // derajat/detik putaran warna tepi
)

private class Debu(val x: Float, val awal: Float, val radiusDp: Float, val laju: Float, val frek: Float, val fase: Float)

private val DAFTAR_GELEMBUNG: List<Gelembung> = buildList {
    fun tambah(lapis: Int, jumlah: Int, rMin: Float, rMaks: Float, vMin: Float, vMaks: Float, a: Float) {
        repeat(jumlah) { i ->
            val r = Random(lapis * 1_000 + i * 7919 + 13)
            add(
                Gelembung(
                    lapis = lapis,
                    x = r.nextFloat(),
                    awal = r.nextFloat(),
                    radiusDp = rMin + r.nextFloat() * (rMaks - rMin),
                    kecepatanDp = vMin + r.nextFloat() * (vMaks - vMin),
                    ayun = 5f + r.nextFloat() * 12f,
                    frek = 0.22f + r.nextFloat() * 0.4f,
                    fase = r.nextFloat() * (2 * PI).toFloat(),
                    alpha = a * (0.75f + r.nextFloat() * 0.25f),
                    goyang = 0.6f + r.nextFloat() * 0.8f,
                    putar = (if (r.nextBoolean()) 1f else -1f) * (6f + r.nextFloat() * 10f),
                ),
            )
        }
    }
    tambah(0, 9, 3f, 8f, 6f, 11f, 0.55f)
    tambah(1, 7, 8f, 16f, 11f, 18f, 0.8f)
    tambah(2, 4, 17f, 30f, 17f, 26f, 1f)
}

private val DAFTAR_DEBU: List<Debu> = List(14) { i ->
    val r = Random(i * 104_729 + 7)
    Debu(
        x = r.nextFloat(), awal = r.nextFloat(), radiusDp = 0.6f + r.nextFloat() * 0.9f,
        laju = 0.004f + r.nextFloat() * 0.006f, frek = 0.5f + r.nextFloat() * 1.1f,
        fase = r.nextFloat() * (2 * PI).toFloat(),
    )
}

/** Jam bersama: semua layar membaca waktu yang sama, jadi gerakan tidak "melompat" saat layar berganti. */
private val MULAI_NS = System.nanoTime()
private fun detikSekarang(): Float = (System.nanoTime() - MULAI_NS) / 1_000_000_000f

private val TEPI = Color(0xFFBFD0FF)
private val CYAN = Color(0xFF9FE8FF)
private val UNGU = Color(0xFFC9ADFF)
private val MERAH_MUDA = Color(0xFFFFBDE6)

/**
 * Detik animasi, diperbarui tiap frame. Dibaca hanya di fase gambar (di dalam lambda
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

/** Gambar seluruh latar hidup: cahaya aksen, debu berkilau, lalu gelembung dari jauh ke dekat. */
fun DrawScope.gambarGelembung(t: Float, aksenTerang: Color, aksenDalam: Color) {
    val dp = density
    val w = size.width
    val h = size.height

    // Cahaya aksen yang bernapas pelan — dua gumpal, bergeser berlawanan arah.
    val gerak = 0.5f + 0.5f * sin(t * 0.33f)
    val napas = 0.80f + 0.20f * sin(t * 0.55f + 1f)
    val atas = Offset(w * (0.22f + 0.5f * gerak), h * (0.10f + 0.05f * gerak))
    drawCircle(
        brush = Brush.radialGradient(listOf(aksenDalam.copy(alpha = 0.15f * napas), Color.Transparent), atas, h * 0.55f),
        radius = h * 0.55f, center = atas,
    )
    val bawah = Offset(w * (0.82f - 0.38f * gerak), h * (0.97f - 0.05f * gerak))
    drawCircle(
        brush = Brush.radialGradient(listOf(aksenTerang.copy(alpha = 0.09f * napas), Color.Transparent), bawah, h * 0.5f),
        radius = h * 0.5f, center = bawah,
    )

    // Debu cahaya: titik kecil yang berkedip pelan.
    DAFTAR_DEBU.forEach { d ->
        val y = ((d.awal + t * d.laju) % 1f) * h
        val x = d.x * w + sin(t * 0.3f + d.fase) * 6f * dp
        val kedip = 0.5f + 0.5f * sin(t * d.frek + d.fase)
        drawCircle(Color.White.copy(alpha = 0.03f + 0.11f * kedip), d.radiusDp * dp, Offset(x, y))
    }

    DAFTAR_GELEMBUNG.forEach { b ->
        val r = b.radiusDp * dp
        val siklus = h + 4f * r
        val y = ((b.awal * siklus + t * b.kecepatanDp * dp) % siklus) - 2f * r +
            sin(t * b.frek * 0.7f + b.fase) * 3f * dp
        val x = b.x * w + sin(t * b.frek + b.fase) * b.ayun * dp
        // Memudar halus di dekat tepi atas dan bawah layar.
        val jarak = (minOf(y + 2f * r, h - y + 2f * r) / (h * 0.20f)).coerceIn(0f, 1f)
        val a = b.alpha * jarak * jarak * (3f - 2f * jarak) // smoothstep: pudar sangat halus
        if (a <= 0.01f) return@forEach
        val pusat = Offset(x, y)
        // Bentuk sedikit bergoyang seperti gelembung sungguhan.
        val g = 0.035f * sin(t * b.goyang + b.fase)
        scale(scaleX = 1f + g, scaleY = 1f - g, pivot = pusat) {
            // Badan: bening di tengah, makin berwarna ke tepi.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        TEPI.copy(alpha = 0f),
                        TEPI.copy(alpha = 0.025f * a),
                        TEPI.copy(alpha = (if (b.lapis == 0) 0.07f else 0.10f) * a),
                    ),
                    center = pusat, radius = r,
                ),
                radius = r, center = pusat,
            )
            if (b.lapis == 0) {
                drawCircle(TEPI.copy(alpha = 0.08f * a), r, pusat, style = Stroke(0.7f * dp))
            } else {
                // Tepi warna-warni (film sabun) yang berputar sangat pelan.
                val tebal = (if (b.lapis == 2) 1.2f else 0.9f) * dp
                rotate(degrees = t * b.putar, pivot = pusat) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                CYAN.copy(alpha = 0.26f * a), UNGU.copy(alpha = 0.26f * a),
                                MERAH_MUDA.copy(alpha = 0.18f * a), CYAN.copy(alpha = 0.26f * a),
                            ),
                            center = pusat,
                        ),
                        radius = r, center = pusat, style = Stroke(tebal),
                    )
                }
                // Pantulan melengkung di kiri atas + pantulan tipis di kanan bawah.
                val sisi = Size(r * 1.64f, r * 1.64f)
                drawArc(
                    color = Color.White.copy(alpha = 0.26f * a), startAngle = 200f, sweepAngle = 52f,
                    useCenter = false, topLeft = Offset(x - r * 0.82f, y - r * 0.82f), size = sisi,
                    style = Stroke(width = max(1f * dp, r * 0.07f), cap = StrokeCap.Round),
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.10f * a), startAngle = 22f, sweepAngle = 30f,
                    useCenter = false, topLeft = Offset(x - r * 0.82f, y - r * 0.82f), size = sisi,
                    style = Stroke(width = max(0.8f * dp, r * 0.045f), cap = StrokeCap.Round),
                )
                if (b.lapis == 2) {
                    drawCircle(Color.White.copy(alpha = 0.20f * a), r * 0.09f, Offset(x - r * 0.46f, y - r * 0.46f))
                }
            }
        }
    }
}

/** Lapisan layar penuh (akar aplikasi: splash, penyambut, login). */
@Composable
fun BubbleFall(modifier: Modifier = Modifier) {
    val waktu = rememberWaktuGelembung()
    val aksen = StyleStore.aktif.value.aksen
    val terang = Color(aksen.primary)
    val dalam = Color(aksen.glowTop)
    Canvas(modifier.fillMaxSize()) { gambarGelembung(waktu.value, terang, dalam) }
}

/**
 * Pasang SETELAH `.background(...)` di layar yang punya latar sendiri (chat, profil, panel…),
 * supaya latar hidup yang sama muncul di semua layar. Dilewati bila pengguna memilih efek latar
 * lain di Pengaturan.
 */
@Composable
fun Modifier.latarGelembung(): Modifier {
    val gaya = StyleStore.aktif.value
    if (gaya.efek.id != "mati") return this
    val waktu = rememberWaktuGelembung()
    val terang = Color(gaya.aksen.primary)
    val dalam = Color(gaya.aksen.glowTop)
    return this.drawWithContent {
        gambarGelembung(waktu.value, terang, dalam)
        drawContent()
    }
}
