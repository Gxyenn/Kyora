package com.kyora.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraPrimary

/**
 * Tanda Kyora (logo).
 *
 * Satu bentuk saja: kotak membulat dengan gradien biru → teal khas Kyora, dan monogram **K**
 * putih tebal di tengahnya. Dua goresan diagonal + satu batang tegak, berujung bulat.
 *
 * Geometrinya **persis sama** dengan ikon peluncur (`ic_launcher_foreground.xml` dan PNG
 * `ic_launcher`): kanvas 108 unit, batang `x=38`, lengan ke `x=74`, tebal goresan 13.
 * Karena digambar sebagai vektor, tandanya tetap tajam dari 16 dp di header sampai 108 dp
 * di ikon peluncur — dan tidak pernah "beda bentuk" dengan ikon di launcher.
 */
@Composable
fun KyoraLogoMark(
    size: Dp = 38.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val unit = s / 108f

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(KyoraPrimary, KyoraAccent),
                start = Offset.Zero,
                end = Offset(s, s),
            ),
            size = Size(s, s),
            cornerRadius = CornerRadius(s * 0.24f, s * 0.24f),
        )

        val stroke = 13f * unit
        fun p(x: Float, y: Float) = Offset(x * unit, y * unit)

        drawLine(Color.White, p(38f, 26f), p(38f, 82f), stroke, StrokeCap.Round)
        drawLine(Color.White, p(38f, 54f), p(74f, 26f), stroke, StrokeCap.Round)
        drawLine(Color.White, p(38f, 54f), p(74f, 82f), stroke, StrokeCap.Round)
    }
}

/** Logo lengkap: tanda + tulisan "Kyora". Dipakai di header beranda dan layar splash. */
@Composable
fun KyoraLogo(
    markSize: Dp = 38.dp,
    titleSize: Int = 19,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        KyoraLogoMark(size = markSize)
        Spacer(Modifier.width(10.dp))
        Text(
            "Kyora",
            color = KyoraForeground,
            fontSize = titleSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.4).sp,
        )
    }
}
