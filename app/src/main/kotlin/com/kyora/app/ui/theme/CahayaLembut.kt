package com.kyora.app.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * **Soft ambient glow** — cahaya tipis berwarna aksen yang menyebar halus di belakang elemen.
 *
 * Bukan neon dan bukan bayangan keras: yang digambar hanya satu gradien radial elips dengan
 * pudar bertahap (alfa turun pelan menuju transparan), jadi cahayanya larut ke latar gelap
 * tanpa tepi yang terlihat. Titik pusatnya digeser sedikit ke bawah ([geserY]) supaya terasa
 * seperti cahaya yang jatuh dari atas dan memantul lembut di bawah elemen.
 *
 * Pasang **sebelum** `clip`/`background` elemen — cahaya digambar di belakang elemen dan boleh
 * keluar dari batasnya.
 *
 * @param jangkauan seberapa jauh cahaya menyebar melewati tepi elemen.
 * @param intensitas alfa di pusat; 0.10–0.18 sudah cukup untuk kesan halus.
 * @param geserY pergeseran pusat cahaya ke bawah.
 */
fun Modifier.cahayaLembut(
    warna: Color = KyoraPrimary,
    jangkauan: Dp = 18.dp,
    intensitas: Float = 0.14f,
    geserY: Dp = 6.dp,
): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@drawBehind
    val spread = jangkauan.toPx()
    val rx = w / 2f + spread
    val ry = h / 2f + spread
    val pusat = Offset(w / 2f, h / 2f + geserY.toPx())
    // Lingkaran digambar lalu diskalakan vertikal supaya cahayanya berbentuk elips mengikuti
    // proporsi elemen (lebar ≠ tinggi) dan tidak menyebar terlalu tinggi di kartu yang lebar.
    scale(scaleX = 1f, scaleY = ry / rx, pivot = pusat) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to warna.copy(alpha = intensitas),
                0.55f to warna.copy(alpha = intensitas * 0.45f),
                0.80f to warna.copy(alpha = intensitas * 0.12f),
                1f to Color.Transparent,
                center = pusat,
                radius = rx,
            ),
            radius = rx,
            center = pusat,
        )
    }
}
