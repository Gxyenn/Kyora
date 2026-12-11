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
import androidx.compose.ui.graphics.drawscope.translate
import com.kyora.app.ui.theme.StyleStore
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Latar hidup Kyora: **partikel debu bintang** — titik-titik kecil putih keunguan yang melayang
 * sangat pelan dan berkedip, sebagian besar berhalo lembut. Bukan gelembung: tidak ada tepi,
 * pantulan, atau lingkaran kosong; hanya cahaya titik seperti langit malam.
 *
 * Tiap partikel naik pelan dengan ayunan kiri-kanan tipis, memudar di tepi atas/bawah layar, dan
 * berkedip dengan fase sendiri. Alfanya rendah supaya isi layar tetap yang utama.
 */
private class TitikDebu(
    val x: Float,          // posisi horizontal dasar (0..1 lebar)
    val awal: Float,       // titik awal siklus vertikal (0..1)
    val radiusDp: Float,
    val kecepatanDp: Float, // dp/detik ke atas
    val ayun: Float,       // lebar ayunan kiri-kanan (dp)
    val frek: Float,       // kecepatan ayunan (rad/detik)
    val kedip: Float,      // kecepatan kedip (rad/detik)
    val fase: Float,
    val alpha: Float,
    val warna: Color,
)

private val WARNA_PARTIKEL = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFE6E1FF),
    Color(0xFFC9C2FF),
    Color(0xFFB4B8FF),
)

private val DAFTAR_PARTIKEL: List<TitikDebu> = List(24) { i ->
    val r = Random(i * 7919 + 31)
    // Sebaran ukuran condong kecil: kebanyakan titik halus, segelintir yang besar dan berhalo.
    val u = r.nextFloat()
    val radius = 0.7f + u * u * u * 2.2f
    TitikDebu(
        x = r.nextFloat(),
        awal = r.nextFloat(),
        radiusDp = radius,
        kecepatanDp = 2.5f + r.nextFloat() * 6f,
        ayun = 3f + r.nextFloat() * 9f,
        frek = 0.15f + r.nextFloat() * 0.3f,
        kedip = 0.35f + r.nextFloat() * 0.9f,
        fase = r.nextFloat() * (2 * PI).toFloat(),
        alpha = 0.07f + r.nextFloat() * 0.13f,
        warna = WARNA_PARTIKEL[r.nextInt(WARNA_PARTIKEL.size)],
    )
}

/** Satu kuas halo per warna, dibuat sekali lalu digeser/diskalakan saat menggambar. */
private val KUAS_HALO: Map<Color, Brush> = WARNA_PARTIKEL.associateWith { warna ->
    Brush.radialGradient(
        0f to warna,
        0.45f to warna.copy(alpha = 0.35f),
        1f to Color.Transparent,
        center = Offset.Zero,
        radius = 100f,
    )
}

/** Jam bersama: semua layar membaca waktu yang sama, jadi gerakan tidak "melompat" saat layar berganti. */
private val MULAI_NS = System.nanoTime()
private fun detikSekarang(): Float = (System.nanoTime() - MULAI_NS) / 1_000_000_000f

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

/** Gambar seluruh latar hidup: partikel debu bintang dari jauh ke dekat (kecil → besar). */
fun DrawScope.gambarGelembung(t: Float, aksenTerang: Color = Color.White, aksenDalam: Color = Color.White) {
    val dp = density
    val h = size.height
    val w = size.width

    DAFTAR_PARTIKEL.forEach { p ->
        val r = p.radiusDp * dp
        val siklus = h + 6f * r
        // Naik pelan; titik besar (terasa lebih dekat) sedikit lebih cepat, memberi kedalaman.
        val laju = p.kecepatanDp * (0.8f + p.radiusDp * 0.14f)
        val y = h + 3f * r - ((p.awal * siklus + t * laju * dp) % siklus)
        // Dua gelombang bertumpuk supaya ayunannya mengalir, tidak bolak-balik kaku.
        val x = p.x * w + (
            sin(t * p.frek + p.fase) + 0.35f * sin(t * p.frek * 2.3f + p.fase * 1.7f)
            ) * p.ayun * dp
        // Memudar halus di dekat tepi atas dan bawah layar.
        val jarak = (minOf(y + 2f * r, h - y + 2f * r) / (h * 0.16f)).coerceIn(0f, 1f)
        val tepi = jarak * jarak * (3f - 2f * jarak)
        val kedip = 0.72f + 0.28f * sin(t * p.kedip * 0.8f + p.fase)
        val a = p.alpha * tepi * kedip
        if (a <= 0.01f) return@forEach
        val pusat = Offset(x, y)
        if (p.radiusDp > 2.0f) {
            // Halo lembut untuk partikel besar.
            val kuas = KUAS_HALO.getValue(p.warna)
            translate(x, y) {
                scale(r * 3.2f / 100f, pivot = Offset.Zero) {
                    drawCircle(kuas, radius = 100f, center = Offset.Zero, alpha = (a * 0.6f).coerceIn(0f, 1f))
                }
            }
        }
        drawCircle(p.warna.copy(alpha = a), r, pusat)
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
