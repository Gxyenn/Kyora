package com.kyora.app.ui.components

import androidx.compose.animation.core.EaseInOutSine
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * **Bingkai foto profil** \u2014 hiasan beranimasi di sekeliling foto bundar.
 *
 * Fitur ini **khusus Developer dan admin** (dijaga di server lewat `/profile/avatar-frame`).
 * Banyak bingkai bisa dipakai **sekaligus** \u2014 nilainya disimpan sebagai daftar id dipisah koma,
 * mis. `"ring,aurora,orbit"`. Warna sengaja lembut agar menyatu dengan tema Kyora.
 */
enum class GayaBingkaiAvatar(val id: String, val nama: String) {
    CINCIN("ring", "Cincin"),
    GLOW("glow", "Glow"),
    AURORA("aurora", "Aurora"),
    NEON("neon", "Neon"),
    EMAS("emas", "Emas"),
    ES("es", "Es"),
    SAKURA("sakura", "Sakura"),
    NYALA("nyala", "Nyala"),
    KILAU("kilau", "Kilau"),
    ORBIT("orbit", "Orbit"),
    GRADIEN("gradien", "Gradien"),
    DENYUT("denyut", "Denyut"),
    SEGMEN("segmen", "Segmen"),
    PERAK("perak", "Perak"),
}

/**
 * Seberapa besar kotak bingkai dibanding foto. Cincin digambar **di luar** tepi foto, jadi kotak
 * harus sedikit lebih besar dari foto agar cincin (dan pendarannya) punya ruang. Nilainya dibuat
 * kecil (1.18\u00d7) supaya bingkai tidak melebar berlebihan di dalam daftar/baris yang rapat.
 */
private const val FAKTOR_BINGKAI = 1.18f

/** Warna aksen tiap bingkai \u2014 daftar kosong berarti memakai warna tema aplikasi. */
private fun warnaBingkai(b: GayaBingkaiAvatar): List<Color> = when (b) {
    GayaBingkaiAvatar.AURORA -> listOf(Color(0xFF22D3EE), Color(0xFF8B5CF6), Color(0xFF34D399))
    GayaBingkaiAvatar.NEON -> listOf(Color(0xFFEC4899), Color(0xFF22D3EE))
    GayaBingkaiAvatar.EMAS -> listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))
    GayaBingkaiAvatar.ES -> listOf(Color(0xFF7DD3FC), Color(0xFFBAE6FD))
    GayaBingkaiAvatar.SAKURA -> listOf(Color(0xFFF9A8D4), Color(0xFFFBCFE8))
    GayaBingkaiAvatar.NYALA -> listOf(Color(0xFFFB923C), Color(0xFFFBBF24))
    GayaBingkaiAvatar.KILAU -> listOf(Color(0xFFC4B5FD), Color.White)
    GayaBingkaiAvatar.ORBIT -> listOf(Color(0xFF8B5CF6), Color(0xFF22D3EE))
    GayaBingkaiAvatar.GRADIEN -> listOf(Color(0xFF8B5CF6), Color(0xFF22D3EE), Color(0xFF6366F1))
    GayaBingkaiAvatar.DENYUT -> listOf(Color(0xFF14B8A6), Color(0xFF34D399))
    GayaBingkaiAvatar.SEGMEN -> listOf(Color(0xFF6366F1), Color(0xFF22D3EE))
    GayaBingkaiAvatar.PERAK -> listOf(Color(0xFFC0C7D4), Color(0xFF94A3B8))
    GayaBingkaiAvatar.CINCIN -> listOf(Color(0xFF8B5CF6))
    GayaBingkaiAvatar.GLOW -> listOf(Color(0xFF8B5CF6))
}

/** Bingkai yang aktif dari sebuah kode tersimpan (`""`/tidak dikenal \u2192 tidak ada). */
fun bingkaiAvatarAktif(kode: String?): List<GayaBingkaiAvatar> =
    (kode ?: "").trim().lowercase()
        .split(",")
        .mapNotNull { id -> GayaBingkaiAvatar.entries.firstOrNull { it.id == id.trim() } }
        .distinct()
        .take(4)

/**
 * Menggambar satu gaya bingkai.
 *
 * Semua ukuran dihitung dari [rFoto] (radius foto sebenarnya) dan [rBingkai] (garis tengah cincin,
 * tepat di tepi foto) \u2014 jadi cincin selalu **menempel rapi** di keliling foto, bukan melayang
 * jauh atau menutupi wajah.
 */
private fun DrawScope.gambarBingkai(
    gaya: GayaBingkaiAvatar,
    dasar: List<Color>,
    rFoto: Float,
    rBingkai: Float,
    w1: Float,
    w2: Float,
    putar: Float,
    denyut: Float,
    kilau: Float,
) {
    val c = center
    val w = if (dasar.isEmpty()) listOf(Color(0xFF8B5CF6)) else dasar

    /** Cincin gradien penuh (untuk gaya yang berputar). */
    fun busur(brush: Brush, tebal: Float, radius: Float = rBingkai) {
        drawArc(
            brush = brush,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(c.x - radius, c.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(tebal),
        )
    }

    /** Titik pada lingkaran [radius] dengan sudut [derajat]. */
    fun titik(derajat: Float, radius: Float): Offset {
        val a = derajat * PI.toFloat() / 180f
        return Offset(c.x + radius * cos(a), c.y + radius * sin(a))
    }

    when (gaya) {
        GayaBingkaiAvatar.CINCIN -> {
            drawCircle(w[0].copy(alpha = 0.95f), rBingkai, c, style = Stroke(w1))
            drawCircle(w[0].copy(alpha = 0.30f), rFoto + w1 * 1.7f, c, style = Stroke(w2))
        }
        GayaBingkaiAvatar.GLOW -> {
            drawCircle(w[0].copy(alpha = 0.16f * denyut), rFoto + w1 * 1.2f, c, style = Stroke(w1 * 4.2f))
            drawCircle(w[0].copy(alpha = 0.90f), rBingkai, c, style = Stroke(w1 * 0.9f))
        }
        GayaBingkaiAvatar.AURORA -> {
            rotate(putar, c) { busur(Brush.sweepGradient(w, c), w1 * 1.25f) }
            drawCircle(w[1].copy(alpha = 0.22f * denyut), rFoto + w1 * 2.2f, c, style = Stroke(w1 * 3.0f))
        }
        GayaBingkaiAvatar.NEON -> {
            drawCircle(w[0].copy(alpha = 0.32f * denyut), rBingkai, c, style = Stroke(w1 * 2.8f))
            drawCircle(w[1].copy(alpha = 0.98f), rBingkai, c, style = Stroke(w1 * 0.7f))
        }
        GayaBingkaiAvatar.EMAS -> {
            drawCircle(w[0].copy(alpha = 0.95f), rBingkai, c, style = Stroke(w1))
            drawCircle(w[1].copy(alpha = 0.50f), rFoto + w1 * 1.6f, c, style = Stroke(w2))
            rotate(putar * 1.6f, c) {
                repeat(3) { i ->
                    val alfa = (0.9f - abs(kilau - 0.5f) * 0.7f).coerceIn(0.20f, 0.95f)
                    drawCircle(Color.White.copy(alpha = alfa), w1 * 0.60f, titik(i * 120f, rBingkai))
                }
            }
        }
        GayaBingkaiAvatar.ES -> {
            drawCircle(
                w[0].copy(alpha = 0.90f), rBingkai, c,
                style = Stroke(
                    w1,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(rFoto * 0.32f, rFoto * 0.16f),
                        putar * 2f,
                    ),
                ),
            )
            drawCircle(w[1].copy(alpha = 0.45f), rFoto + w1 * 1.9f, c, style = Stroke(w2))
        }
        GayaBingkaiAvatar.SAKURA -> {
            drawCircle(w[1].copy(alpha = 0.30f), rFoto + w1 * 0.5f, c, style = Stroke(w2))
            rotate(putar, c) {
                repeat(6) { i ->
                    val p = titik(i * 60f, rBingkai)
                    drawCircle(w[i % 2].copy(alpha = 0.90f), w1 * 0.95f, p)
                    drawCircle(Color.White.copy(alpha = 0.55f), w1 * 0.35f, p)
                }
            }
        }
        GayaBingkaiAvatar.NYALA -> {
            drawCircle(w[0].copy(alpha = 0.30f * denyut), rFoto + w1 * 2.0f, c, style = Stroke(w1 * 3.4f))
            drawCircle(w[1].copy(alpha = 0.85f), rBingkai, c, style = Stroke(w1 * 0.85f))
            rotate(putar * 1.2f, c) {
                repeat(8) { i ->
                    drawCircle(w[0].copy(alpha = 0.50f), w1 * 0.40f, titik(i * 45f, rBingkai))
                }
            }
        }
        GayaBingkaiAvatar.KILAU -> {
            drawCircle(w[0].copy(alpha = 0.80f), rBingkai, c, style = Stroke(w1))
            rotate(putar * 2.4f, c) {
                repeat(4) { i ->
                    val a = i * 90f
                    drawLine(
                        w[1].copy(alpha = 0.95f),
                        titik(a, rFoto + w1 * 0.2f),
                        titik(a, rFoto + w1 * 2.4f),
                        strokeWidth = w1 * 0.85f,
                    )
                }
            }
        }
        GayaBingkaiAvatar.ORBIT -> {
            drawCircle(w[0].copy(alpha = 0.30f), rBingkai, c, style = Stroke(w2))
            rotate(putar, c) { drawCircle(w[1], w1 * 1.10f, titik(0f, rBingkai)) }
            rotate(-putar * 0.7f, c) { drawCircle(w[0], w1 * 0.70f, titik(90f, rBingkai)) }
        }
        GayaBingkaiAvatar.GRADIEN -> {
            rotate(putar, c) { busur(Brush.sweepGradient(w, c), w1 * 1.4f) }
        }
        GayaBingkaiAvatar.DENYUT -> {
            val rp = rFoto + w1 * 0.5f + (rFoto * 0.42f) * kilau
            drawCircle(w[0].copy(alpha = 0.50f * (1f - kilau)), rp, c, style = Stroke(w1 * 1.3f))
            drawCircle(w[1].copy(alpha = 0.90f), rBingkai, c, style = Stroke(w1 * 0.7f))
        }
        GayaBingkaiAvatar.SEGMEN -> {
            drawCircle(
                w[0].copy(alpha = 0.90f), rBingkai, c,
                style = Stroke(
                    w1,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(rFoto * 0.24f, rFoto * 0.24f),
                        -putar * 2.2f,
                    ),
                ),
            )
            drawCircle(
                w[1].copy(alpha = 0.45f), rFoto + w1 * 1.8f, c,
                style = Stroke(
                    w2,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(rFoto * 0.14f, rFoto * 0.30f),
                        putar * 1.4f,
                    ),
                ),
            )
        }
        GayaBingkaiAvatar.PERAK -> {
            drawCircle(w[0].copy(alpha = 0.95f), rBingkai, c, style = Stroke(w1))
            drawCircle(Color.White.copy(alpha = 0.35f), rFoto + w1 * 1.6f, c, style = Stroke(w2))
        }
    }
}

/**
 * Foto profil dengan bingkai bergaya.
 *
 * Bingkai digambar **di luar** area foto, jadi wajah tidak tertutup dan cincin menempel rapi di
 * tepi foto. Kotak hanya sedikit lebih besar dari [size] ([FAKTOR_BINGKAI]\u00d7) sehingga aman
 * dipakai di dalam baris/daftar yang rapat.
 */
@Composable
fun BingkaiAvatar(
    frameStyle: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val gaya = remember(frameStyle) { bingkaiAvatarAktif(frameStyle) }
    if (gaya.isEmpty()) {
        Box(modifier.size(size), contentAlignment = Alignment.Center) { content() }
        return
    }
    val transisi = rememberInfiniteTransition(label = "bingkaiAvatar")
    val putar by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "putarBingkai",
    )
    val denyut by transisi.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "denyutBingkai",
    )
    val kilau by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "kilauBingkai",
    )
    Box(modifier.size(size * FAKTOR_BINGKAI), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val rBox = this.size.minDimension / 2f
            val rFoto = rBox / FAKTOR_BINGKAI
            val w1 = (this.size.minDimension * 0.030f).coerceAtLeast(1.6f)
            val w2 = w1 * 0.55f
            // Garis tengah cincin: sedikit menempel ke tepi foto supaya tak ada celah.
            val rBingkai = rFoto + w1 * 0.42f
            gaya.forEach { b ->
                gambarBingkai(b, warnaBingkai(b), rFoto, rBingkai, w1, w2, putar, denyut, kilau)
            }
        }
        Box(Modifier.size(size), contentAlignment = Alignment.Center) { content() }
    }
}
