package com.kyora.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Ikon khusus lencana: bentuk penuh dan tebal supaya tetap terbaca di ukuran 10dp. */
private fun ikon(nama: String, isi: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(nama, 24.dp, 24.dp, 24f, 24f)
        .apply { path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd, pathBuilder = isi) }
        .build()

object BadgeIcons {
    val Mahkota = ikon("mahkota") {
        moveTo(2f, 7f); lineTo(7.5f, 11f); lineTo(12f, 3.5f); lineTo(16.5f, 11f); lineTo(22f, 7f)
        lineTo(19.8f, 17f); lineTo(4.2f, 17f); close()
        moveTo(4.2f, 18.5f); lineTo(19.8f, 18.5f); lineTo(19.8f, 21f); lineTo(4.2f, 21f); close()
    }
    val Petir = ikon("petir") {
        moveTo(14f, 1.5f); lineTo(4f, 14f); lineTo(10.5f, 14f); lineTo(9f, 22.5f)
        lineTo(20f, 9f); lineTo(13f, 9f); close()
    }
    val Permata = ikon("permata") {
        moveTo(6.5f, 3f); lineTo(17.5f, 3f); lineTo(22f, 9f); lineTo(2f, 9f); close()
        moveTo(2.5f, 10.5f); lineTo(21.5f, 10.5f); lineTo(12f, 22f); close()
    }
    val Kode = ikon("kode") {
        moveTo(8f, 5.5f); lineTo(10.2f, 7.7f); lineTo(5.9f, 12f); lineTo(10.2f, 16.3f)
        lineTo(8f, 18.5f); lineTo(1.5f, 12f); close()
        moveTo(16f, 5.5f); lineTo(22.5f, 12f); lineTo(16f, 18.5f); lineTo(13.8f, 16.3f)
        lineTo(18.1f, 12f); lineTo(13.8f, 7.7f); close()
    }
    val Perisai = ikon("perisai") {
        moveTo(12f, 1.5f); lineTo(21f, 5f); lineTo(21f, 11f)
        curveTo(21f, 16.8f, 17.2f, 21f, 12f, 22.8f)
        curveTo(6.8f, 21f, 3f, 16.8f, 3f, 11f); lineTo(3f, 5f); close()
        moveTo(12f, 6.5f); lineTo(13.5f, 10f); lineTo(17f, 10.4f); lineTo(14.4f, 12.9f)
        lineTo(15.2f, 16.6f); lineTo(12f, 14.7f); lineTo(8.8f, 16.6f); lineTo(9.6f, 12.9f)
        lineTo(7f, 10.4f); lineTo(10.5f, 10f); close()
    }
    val Kilau = ikon("kilau") {
        moveTo(10f, 3f); quadTo(11.3f, 10.7f, 19f, 12f); quadTo(11.3f, 13.3f, 10f, 21f)
        quadTo(8.7f, 13.3f, 1f, 12f); quadTo(8.7f, 10.7f, 10f, 3f); close()
        moveTo(18.5f, 1.5f); quadTo(19.2f, 4.8f, 22.5f, 5.5f); quadTo(19.2f, 6.2f, 18.5f, 9.5f)
        quadTo(17.8f, 6.2f, 14.5f, 5.5f); quadTo(17.8f, 4.8f, 18.5f, 1.5f); close()
    }
}
