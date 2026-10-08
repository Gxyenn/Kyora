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
 * **Bingkai foto profil** — hiasan beranimasi di sekeliling foto bundar.
 *
 * Fitur ini **khusus Developer dan admin** (dijaga di server lewat `/profile/avatar-frame`).
 * Banyak bingkai bisa dipakai **sekaligus** — nilainya disimpan sebagai daftar id dipisah koma,
 * mis. `"ring.aurora.orbit"`. Semua warna sengaja tanpa merah, agar menyatu dengan tema Kyora.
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

/** Warna aksen tiap bingkai — daftar kosong berarti memakai warna tema aplikasi. */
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

/** Bingkai yang aktif dari sebuah kode tersimpan (`""`/tidak dikenal → tidak ada). */
fun bingkaiAvatarAktif(kode: String?): List<GayaBingkaiAvatar> =
    (kode ?: "").trim().lowercase()
        .split(",")
        .mapNotNull { id -> GayaBingkaiAvatar.entries.firstOrNull { it.id == id.trim() } }
        .distinct()
        .take(4)

/** Menggambar satu gaya bingkai pada [DrawScope] berukuran penuh. */
private fun DrawScope.gambarBingkai(
    gaya: GayaBingkaiAvatar,
    dasar: List<Color>,
    putar: Float,
    denyut: Float,
    kilau: Float,
) {
    val c = center
    val r = size.minDimension / 2f
    val w1 = (size.minDimension * 0.030f).coerceAtLeast(1.4f)
    val w2 = w1 * 0.55f
    val warna = if (dasar.isEmpty()) listOf(Color(0xFF8B5CF6)) else dasar

    fun busur(brush: Brush, tebal: Float) {
        drawArc(
            brush = brush,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.94f, c.y - r * 0.94f),
            size = Size(r * 1.88f, r * 1.88f),
            style = Stroke(tebal),
        )
    }

    when (gaya) {
        GayaBingkaiAvatar.CINCIN -> {
            drawCircle(warna[0].copy(alpha = 0.85f), r * 0.94f, c, style = Stroke(w1))
            drawCircle(warna[0].copy(alpha = 0.35f), r * 0.82f, c, style = Stroke(w2))
        }
        GayaBingkaiAvatar.GLOW -> {
            drawCircle(warna[0].copy(alpha = 0.10f * denyut), r * 0.98f, c, style = Stroke(w1 * 3.4f))
            drawCircle(warna[0].copy(alpha = 0.55f), r * 0.94f, c, style = Stroke(w1))
        }
        GayaBingkaiAvatar.AURORA -> {
            rotate(putar, c) { busur(Brush.sweepGradient(warna, c), w1 * 1.1f) }
            drawCircle(warna[1].copy(alpha = 0.22f * denyut), r * 1.0f, c, style = Stroke(w1 * 2.6f))
        }
        GayaBingkaiAvatar.NEON -> {
            drawCircle(warna[0].copy(alpha = 0.28f * denyut), r * 0.96f, c, style = Stroke(w1 * 2.4f))
            drawCircle(warna[1].copy(alpha = 0.9f), r * 0.94f, c, style = Stroke(w1 * 0.8f))
        }
        GayaBingkaiAvatar.EMAS -> {
            drawCircle(warna[0].copy(alpha = 0.9f), r * 0.95f, c, style = Stroke(w1))
            drawCircle(warna[1].copy(alpha = 0.6f), r * 0.86f, c, style = Stroke(w2))
            rotate(putar * 1.6f, c) {
                repeat(3) { i ->
                    val a = (i * 120f) * PI.toFloat() / 180f
                    val alfa = (0.65f - abs(kilau - 0.5f) * 0.5f).coerceIn(0.15f, 0.9f)
                    drawCircle(
                        Color.White.copy(alpha = alfa),
                        w1 * 0.55f,
                        Offset(c.x + r * 0.95f * cos(a), c.y + r * 0.95f * sin(a)),
                    )
                }
            }
        }
        GayaBingkaiAvatar.ES -> {
            drawCircle(
                warna[0].copy(alpha = 0.8f), r * 0.94f, c,
                style = Stroke(w1, pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.22f, r * 0.10f), putar * 2f)),
            )
            drawCircle(warna[1].copy(alpha = 0.5f), r * 1.0f, c, style = Stroke(w2))
        }
        GayaBingkaiAvatar.SAKURA -> {
            rotate(putar, c) {
                repeat(6) { i ->
                    val a = (i * 60f) * PI.toFloat() / 180f
                    drawCircle(
                        warna[i % 2].copy(alpha = 0.85f),
                        w1 * 0.9f,
                        Offset(c.x + r * 0.96f * cos(a), c.y + r * 0.96f * sin(a)),
                    )
                }
            }
            drawCircle(warna[1].copy(alpha = 0.35f), r * 0.9f, c, style = Stroke(w2))
        }
        GayaBingkaiAvatar.NYALA -> {
            drawCircle(warna[0].copy(alpha = 0.30f * denyut), r * 1.0f, c, style = Stroke(w1 * 2.8f))
            drawCircle(warna[1].copy(alpha = 0.75f), r * 0.93f, c, style = Stroke(w1 * 0.9f))
        }
        GayaBingkaiAvatar.KILAU -> {
            drawCircle(warna[0].copy(alpha = 0.7f), r * 0.94f, c, style = Stroke(w1))
            rotate(putar * 2.4f, c) {
                repeat(4) { i ->
                    val a = (i * 90f) * PI.toFloat() / 180f
                    drawLine(
                        warna[1].copy(alpha = 0.9f),
                        Offset(c.x + r * 0.86f * cos(a), c.y + r * 0.86f * sin(a)),
                        Offset(c.x + r * 1.02f * cos(a), c.y + r * 1.02f * sin(a)),
                        strokeWidth = w1 * 0.9f,
                    )
                }
            }
        }
        GayaBingkaiAvatar.ORBIT -> {
            drawCircle(warna[0].copy(alpha = 0.35f), r * 0.96f, c, style = Stroke(w2))
            rotate(putar, c) {
                drawCircle(warna[1], w1 * 1.15f, Offset(c.x + r * 0.96f, c.y))
            }
        }
        GayaBingkaiAvatar.GRADIEN -> {
            rotate(putar, c) { busur(Brush.sweepGradient(warna, c), w1 * 1.3f) }
        }
        GayaBingkaiAvatar.DENYUT -> {
            drawCircle(warna[0].copy(alpha = 0.20f + 0.35f * denyut), r * (0.90f + 0.08f * denyut), c, style = Stroke(w1 * 1.6f))
            drawCircle(warna[1].copy(alpha = 0.8f), r * 0.95f, c, style = Stroke(w1 * 0.7f))
        }
        GayaBingkaiAvatar.SEGMEN -> {
            drawCircle(
                warna[0].copy(alpha = 0.85f), r * 0.94f, c,
                style = Stroke(w1, pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.16f, r * 0.16f), -putar * 2.2f)),
            )
            drawCircle(
                warna[1].copy(alpha = 0.45f), r * 0.86f, c,
                style = Stroke(w2, pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.10f, r * 0.22f), putar * 1.4f)),
            )
        }
        GayaBingkaiAvatar.PERAK -> {
            drawCircle(warna[0].copy(alpha = 0.9f), r * 0.95f, c, style = Stroke(w1))
            drawCircle(Color.White.copy(alpha = 0.35f), r * 0.87f, c, style = Stroke(w2))
        }
    }
}

/**
 * Foto profil dengan bingkai bergaya. Bingkai digambar di **luar** area foto, jadi wajah tidak
 * tertutup: kotak ini sedikit lebih besar dari [size], dan [content] tetap seukuran foto.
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
        Box(modifier.size(size)) { content() }
        return
    }
    val transisi = rememberInfiniteTransition(label = "bingkaiAvatar")
    val putar by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "putarBingkai",
    )
    val denyut by transisi.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "denyutBingkai",
    )
    val kilau by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing)),
        label = "kilauBingkai",
    )
    Box(modifier.size(size * 1.34f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            gaya.forEach { b -> gambarBingkai(b, warnaBingkai(b), putar, denyut, kilau) }
        }
        Box(Modifier.size(size)) { content() }
    }
}
