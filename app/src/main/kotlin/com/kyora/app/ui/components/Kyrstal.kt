package com.kyora.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.theme.KyoraForeground

/** Format angka gaya Indonesia: 2700 → "2.700". */
fun formatAngka(n: Long): String =
    java.text.NumberFormat.getInstance(java.util.Locale("id", "ID")).format(n)

/**
 * Ikon **Kyrstal** — permata ala berlian, tetapi dengan ciri khas Kyora: rona ungu-periwinkle
 * (bukan biru berlian biasa), mahkota lebar dengan meja rata, dan kilau empat titik di pojok
 * kanan atas yang jadi "tanda tangan" Kyora.
 */
@Composable
fun IkonKyrstal(ukuran: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(ukuran)) {
        val w = size.width
        val h = size.height
        fun p(x: Float, y: Float) = Offset(x * w, y * h)
        fun segi(warna: Color, t: List<Offset>) {
            val jalur = Path().apply {
                moveTo(t[0].x, t[0].y)
                for (i in 1 until t.size) lineTo(t[i].x, t[i].y)
                close()
            }
            drawPath(jalur, warna)
        }

        val a = p(0.26f, 0.14f); val b = p(0.74f, 0.14f)
        val c = p(0.98f, 0.38f); val e = p(0.02f, 0.38f)
        val d = p(0.50f, 0.96f)
        val f = p(0.37f, 0.38f); val g = p(0.63f, 0.38f)

        segi(Color(0xFFD9D6FF), listOf(a, b, g, f))            // meja (paling terang)
        segi(Color(0xFFAFA9FF), listOf(a, f, e))               // mahkota kiri
        segi(Color(0xFF8F88FF), listOf(b, c, g))               // mahkota kanan
        segi(Color(0xFF6C63FF), listOf(e, f, d))               // pavilion kiri
        segi(Color(0xFF8A82FF), listOf(f, g, d))               // pavilion tengah
        segi(Color(0xFF4F46D9), listOf(g, c, d))               // pavilion kanan

        // Garis tepi tipis supaya facet tetap terbaca di ukuran kecil.
        val garis = Path().apply {
            moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); lineTo(d.x, d.y); lineTo(e.x, e.y); close()
        }
        drawPath(garis, Color.White.copy(alpha = 0.55f), style = Stroke(width = (w * 0.035f).coerceAtLeast(1f)))

        // Kilau empat titik khas Kyora.
        val cx = 0.88f * w; val cy = 0.16f * h; val r = 0.15f * w
        val kilau = Path().apply {
            moveTo(cx, cy - r)
            quadraticBezierTo(cx, cy, cx + r, cy)
            quadraticBezierTo(cx, cy, cx, cy + r)
            quadraticBezierTo(cx, cy, cx - r, cy)
            quadraticBezierTo(cx, cy, cx, cy - r)
            close()
        }
        drawPath(kilau, Color.White)
    }
}

/** Kapsul saldo: ikon Kyrstal + jumlahnya. */
@Composable
fun KapsulKyrstal(saldo: Long, modifier: Modifier = Modifier, takTerbatas: Boolean = false) {
    Row(
        modifier
            .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
            .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IkonKyrstal(18.dp)
        Spacer(Modifier.width(6.dp))
        Text(if (takTerbatas) "∞" else formatAngka(saldo), color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
