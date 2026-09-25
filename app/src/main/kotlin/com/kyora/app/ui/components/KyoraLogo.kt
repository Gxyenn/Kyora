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
 * Geometri tanda Kyora pada kanvas 108 unit.
 *
 * **Nilai-nilai ini dipakai bersama tiga tempat** dan tidak boleh diubah sendiri-sendiri:
 *   1. berkas ini (tanda di dalam aplikasi),
 *   2. `res/drawable/ic_launcher_foreground.xml` (ikon peluncur, Android 8+),
 *   3. berkas PNG di folder `mipmap-*` (ikon peluncur untuk perangkat lama).
 *
 * Catatan: jangan menuliskan pola berkas yang memuat pasangan garis-miring-bintang di dalam
 * komentar Kotlin — deret itu menutup komentar lebih awal dan berkasnya gagal dikompilasi.
 *
 * Kotak pembatasnya x 34..74 dan y 25..83, jadi pusatnya tepat (54, 54) — monogram tidak
 * terlihat bergeser, dan tidak mungkin terpotong mask peluncur karena seluruhnya ada di dalam
 * safe zone 72 unit (18..90).
 */
private const val GRID = 108f
private const val STEM_X = 40f
private const val ARM_X = 68f
private const val TOP_Y = 31f
private const val MID_Y = 54f
private const val BOTTOM_Y = 77f
private const val STROKE = 12f

/**
 * Tanda Kyora.
 *
 * Kotak membulat dengan **gradien vertikal** biru → teal, dan monogram **K** putih tebal di
 * tengahnya. Gradiennya vertikal (bukan diagonal) supaya warna di bagian tengah tetap bersih,
 * tidak keruh karena biru dan teal tercampur.
 *
 * Digambar sebagai vektor, jadi tetap tajam dari 16 dp di header sampai 108 dp di ikon peluncur.
 */
@Composable
fun KyoraLogoMark(
    size: Dp = 38.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val unit = s / GRID

        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(KyoraPrimary, KyoraAccent),
                startY = 0f,
                endY = s,
            ),
            size = Size(s, s),
            cornerRadius = CornerRadius(s * 0.24f, s * 0.24f),
        )

        val stroke = STROKE * unit
        fun p(x: Float, y: Float) = Offset(x * unit, y * unit)
        val white = Color.White

        drawLine(white, p(STEM_X, TOP_Y), p(STEM_X, BOTTOM_Y), stroke, StrokeCap.Round)
        drawLine(white, p(STEM_X, MID_Y), p(ARM_X, TOP_Y), stroke, StrokeCap.Round)
        drawLine(white, p(STEM_X, MID_Y), p(ARM_X, BOTTOM_Y), stroke, StrokeCap.Round)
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
