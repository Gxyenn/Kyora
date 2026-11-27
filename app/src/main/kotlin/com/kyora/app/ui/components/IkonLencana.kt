package com.kyora.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Ikon khusus lencana: siluet tebal (kanvas 24x24) supaya tetap jelas di ukuran sangat kecil. */
object IkonLencana {
    val Mahkota: ImageVector by lazy { ikon("Mahkota", "M2 7L7 11L12 3L17 11L22 7L20 17H4Z M4 19H20V22H4Z") }
    val Permata: ImageVector by lazy { ikon("Permata", "M6 3H18L23 9L12 22L1 9Z M4.5 9L12 18.5L9 9Z") }
    val Petir: ImageVector by lazy { ikon("Petir", "M14 1L3 14H10L9 23L21 9H13Z") }
    val Roket: ImageVector by lazy { ikon("Roket", "M12 1C17 5 18 10 16 16H8C6 10 7 5 12 1Z M12 7A2.2 2.2 0 1 0 12 11.4A2.2 2.2 0 1 0 12 7Z M7 11L3 15V20L8 17Z M17 11L21 15V20L16 17Z M9.5 18H14.5L12 23Z") }
    val Bintang: ImageVector by lazy { ikon("Bintang", "M12 1.5L15.1 8.2L22.5 9.1L17 14.1L18.5 21.4L12 17.7L5.5 21.4L7 14.1L1.5 9.1L8.9 8.2Z") }
    val Kilau: ImageVector by lazy { ikon("Kilau", "M10 3C11 9 13 11 19 12C13 13 11 15 10 21C9 15 7 13 1 12C7 11 9 9 10 3Z M19 1C19.5 3.5 20.5 4.5 23 5C20.5 5.5 19.5 6.5 19 9C18.5 6.5 17.5 5.5 15 5C17.5 4.5 18.5 3.5 19 1Z") }
    val Centang: ImageVector by lazy { ikon("Centang", "M3 12.5L7 8.5L10 11.5L18 3.5L22 7.5L10 19.5Z") }
    val Perisai: ImageVector by lazy { ikon("Perisai", "M12 1L21 5V11C21 17 17 21.500 12 23C7 21.500 3 17 3 11V5Z M7 12L10.800 15.800L17.500 9L15.500 7L10.800 11.800L9 10Z") }
    val Api: ImageVector by lazy { ikon("Api", "M13 1C14 6 20 8 20 15C20 19.500 16.500 23 12 23C7.500 23 4 19.500 4 15C4 12 5.500 9.500 8 8C8 10 9 11.500 10.500 12C9.500 8 10.500 4 13 1Z M12 14C10 16 9 17 9 18.500C9 20 10.300 21 12 21C13.700 21 15 20 15 18.500C15 17 14 16 12 14Z") }
    val Kode: ImageVector by lazy { ikon("Kode", "M8 5L1 12L8 19L10.500 16.500L6 12L10.500 7.500Z M16 5L23 12L16 19L13.500 16.500L18 12L13.500 7.500Z") }
    val Hati: ImageVector by lazy { ikon("Hati", "M12 22C5 16.500 1.500 13 1.500 8.500C1.500 5.200 4 3 7 3C9.200 3 11 4.200 12 6C13 4.200 14.800 3 17 3C20 3 22.500 5.200 22.500 8.500C22.500 13 19 16.500 12 22Z") }
    val Bulan: ImageVector by lazy { ikon("Bulan", "M14 2C9 4 7 8 7.500 12C8 17 13 20 21 17C19 21 16 23 12 23C6 23 2 18.500 2 12.500C2 6.500 7 2 14 2Z") }
    val Play: ImageVector by lazy { ikon("Play", "M5 3L21 12L5 21Z") }
    val Kunci: ImageVector by lazy { ikon("Kunci", "M7 10V7C7 4 9 2 12 2C15 2 17 4 17 7V10H20V22H4V10Z M9.500 10H14.500V7C14.500 5.500 13.500 4.500 12 4.500C10.500 4.500 9.500 5.500 9.500 7Z") }

    private fun ikon(nama: String, data: String): ImageVector =
        ImageVector.Builder(nama, 24.dp, 24.dp, 24f, 24f)
            .addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                pathFillType = PathFillType.EvenOdd,
                fill = SolidColor(Color.Black),
            )
            .build()
}
