package com.kyora.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Bintang kilap empat titik ala anime. */
private fun DrawScope.bintang(c: Offset, r: Float) {
    if (r <= 0f) return
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.6f), Color.Transparent), c, r * 0.8f), r * 0.8f, c)
    drawPath(
        Path().apply {
            moveTo(c.x, c.y - r)
            quadraticBezierTo(c.x, c.y, c.x + r, c.y)
            quadraticBezierTo(c.x, c.y, c.x, c.y + r)
            quadraticBezierTo(c.x, c.y, c.x - r, c.y)
            quadraticBezierTo(c.x, c.y, c.x, c.y - r)
            close()
        },
        Color.White,
    )
}

/**
 * Bingkai tipis dengan **kilap anime**: seberkas cahaya menyapu bingkai, disusul bintang yang
 * berkelip di dua sudut. Dipakai hemat, hanya pada elemen yang memang ingin ditonjolkan.
 */
fun Modifier.kilapAnime(sudut: Dp, warna: Color = Color(0xFF7052E8)): Modifier = composed {
    val t by rememberInfiniteTransition(label = "kilapAnime").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2_800, easing = LinearEasing)), label = "t",
    )
    drawWithContent {
        drawContent()
        val tebal = 1.6.dp.toPx()
        val x = -size.width + 3f * size.width * t
        drawRoundRect(
            Brush.linearGradient(
                listOf(warna.copy(alpha = 0.45f), Color.White, warna.copy(alpha = 0.45f)),
                Offset(x, 0f), Offset(x + size.width * 0.6f, size.height * 0.6f),
            ),
            topLeft = Offset(tebal / 2, tebal / 2),
            size = androidx.compose.ui.geometry.Size(size.width - tebal, size.height - tebal),
            cornerRadius = CornerRadius(sudut.toPx()),
            style = Stroke(tebal),
        )
        fun kelip(mulai: Float) = sin((((t - mulai + 1f) % 1f) / 0.3f).coerceAtMost(1f) * PI.toFloat())
        val j = 9.dp.toPx()
        bintang(Offset(size.width - sudut.toPx() * 0.5f, sudut.toPx() * 0.4f), j * kelip(0.1f))
        bintang(Offset(sudut.toPx() * 0.5f, size.height - sudut.toPx() * 0.4f), j * 0.75f * kelip(0.55f))
    }
}
