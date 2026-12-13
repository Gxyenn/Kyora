package com.kyora.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Format angka gaya Indonesia: 2700 → "2.700". */
fun formatAngka(n: Long): String =
    java.text.NumberFormat.getInstance(java.util.Locale("id", "ID")).format(n)

/**
 * Ikon **Kyrstal**: kristal prisma biru-ungu-magenta dengan dua serpihan pendamping, pendar,
 * dan kilau khas Kyora.
 */
@Composable
fun IkonKyrstal(ukuran: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(ukuran)) {
        val w = size.width
        val h = size.height
        fun p(x: Float, y: Float) = Offset(x * w, y * h)
        fun jalur(vararg xy: Float) = Path().apply {
            moveTo(xy[0] * w, xy[1] * h)
            for (i in 2 until xy.size step 2) lineTo(xy[i] * w, xy[i + 1] * h)
            close()
        }
        fun isi(path: Path, atas: Long, bawah: Long) =
            drawPath(path, Brush.verticalGradient(listOf(Color(atas), Color(bawah))))

        drawCircle(
            Brush.radialGradient(listOf(Color(0x99A855F7), Color.Transparent), p(0.5f, 0.55f), w * 0.62f),
            w * 0.62f, p(0.5f, 0.55f),
        )
        // Serpihan kiri & kanan.
        isi(jalur(0.14f, 0.40f, 0.34f, 0.58f, 0.34f, 0.88f, 0.10f, 0.68f), 0xFF67E8F9, 0xFF4338CA)
        isi(jalur(0.88f, 0.46f, 0.68f, 0.60f, 0.66f, 0.88f, 0.92f, 0.70f), 0xFFF0ABFC, 0xFF7E22CE)
        // Prisma utama: tiga bidang.
        isi(jalur(0.50f, 0.02f, 0.27f, 0.30f, 0.37f, 0.38f), 0xFFFFFFFF, 0xFFA5F3FC)
        isi(jalur(0.50f, 0.02f, 0.37f, 0.38f, 0.63f, 0.38f), 0xFFF5F3FF, 0xFFC4B5FD)
        isi(jalur(0.50f, 0.02f, 0.73f, 0.30f, 0.63f, 0.38f), 0xFFF5D0FE, 0xFFD946EF)
        isi(jalur(0.27f, 0.30f, 0.37f, 0.38f, 0.37f, 0.80f, 0.27f, 0.70f), 0xFF38BDF8, 0xFF3730A3)
        isi(jalur(0.37f, 0.38f, 0.63f, 0.38f, 0.63f, 0.80f, 0.50f, 0.98f, 0.37f, 0.80f), 0xFFA78BFA, 0xFF4C1D95)
        isi(jalur(0.63f, 0.38f, 0.73f, 0.30f, 0.73f, 0.70f, 0.63f, 0.80f), 0xFFE879F9, 0xFF6B21A8)
        drawPath(
            jalur(0.50f, 0.02f, 0.73f, 0.30f, 0.73f, 0.70f, 0.50f, 0.98f, 0.27f, 0.70f, 0.27f, 0.30f),
            Color.White.copy(alpha = 0.7f),
            style = Stroke(width = (w * 0.028f).coerceAtLeast(0.8f)),
        )
        drawLine(Color.White.copy(alpha = 0.8f), p(0.43f, 0.45f), p(0.43f, 0.70f), w * 0.045f, StrokeCap.Round)
        // Kilau empat titik.
        val c = p(0.82f, 0.18f)
        val j = w * 0.17f
        drawPath(
            Path().apply {
                moveTo(c.x, c.y - j)
                quadraticBezierTo(c.x, c.y, c.x + j, c.y)
                quadraticBezierTo(c.x, c.y, c.x, c.y + j)
                quadraticBezierTo(c.x, c.y, c.x - j, c.y)
                quadraticBezierTo(c.x, c.y, c.x, c.y - j)
                close()
            },
            Color.White,
        )
    }
}

/** Kapsul saldo: ikon Kyrstal + jumlahnya. */
@Composable
fun KapsulKyrstal(saldo: Long, modifier: Modifier = Modifier, takTerbatas: Boolean = false) {
    Row(
        modifier
            .background(Brush.horizontalGradient(listOf(Color(0xFF3B1D7A), Color(0xFF1B1440))), RoundedCornerShape(50))
            .border(1.dp, Brush.horizontalGradient(listOf(Color(0xFF67E8F9), Color(0xFFE879F9))), RoundedCornerShape(50))
            .padding(start = 8.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IkonKyrstal(22.dp)
        Spacer(Modifier.width(6.dp))
        Text(if (takTerbatas) "∞" else formatAngka(saldo), color = Color.White, fontSize = if (takTerbatas) 18.sp else 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}
