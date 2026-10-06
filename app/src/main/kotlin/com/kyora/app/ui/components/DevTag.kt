package com.kyora.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.icons.KyoraIcons

/**
 * Gaya **pita tag DEVELOPER**.
 *
 * Setiap gaya hanya menyimpan warna dan ikonnya; bentuk pitanya sama untuk semua (lihat
 * [BentukPita]). Dengan begitu menambah gaya baru cukup menambah satu baris di [GAYA_TAG_DEV].
 */
data class GayaTagDev(
    val id: String,
    val nama: String,
    val mulai: Color,
    val akhir: Color,
    val tepi: Color,
    val teks: Color,
    val ikon: ImageVector,
)

/**
 * Daftar gaya yang bisa dipilih Developer.
 *
 * Urutan pertama ([GAYA_TAG_DEV] indeks 0) adalah gaya bawaan saat Developer belum memilih apa pun,
 * jadi gaya itu sengaja dibuat paling menyatu dengan tema Kyora (violet).
 */
val GAYA_TAG_DEV: List<GayaTagDev> = listOf(
    GayaTagDev("violet", "Violet Kyora", Color(0xFF6D28D9), Color(0xFFA855F7), Color(0xFFD8CCFF), Color.White, KyoraIcons.Star),
    GayaTagDev("azure", "Azure", Color(0xFF1D4ED8), Color(0xFF3B82F6), Color(0xFFBFDBFE), Color.White, KyoraIcons.Verified),
    GayaTagDev("crimson", "Crimson", Color(0xFF991B1B), Color(0xFFDC2626), Color(0xFFFCA5A5), Color.White, KyoraIcons.Whatshot),
    GayaTagDev("amber", "Amber", Color(0xFFB45309), Color(0xFFF59E0B), Color(0xFFFDE68A), Color(0xFF2A1B02), KyoraIcons.Star),
    GayaTagDev("emerald", "Emerald", Color(0xFF047857), Color(0xFF10B981), Color(0xFF6EE7B7), Color.White, KyoraIcons.CheckCircle),
    GayaTagDev("magenta", "Magenta", Color(0xFF86198F), Color(0xFFD946EF), Color(0xFFF0ABFC), Color.White, KyoraIcons.NewReleases),
    GayaTagDev("cyan", "Cyan", Color(0xFF155E75), Color(0xFF06B6D4), Color(0xFF67E8F9), Color.White, KyoraIcons.Campaign),
    GayaTagDev("obsidian", "Obsidian", Color(0xFF1F2937), Color(0xFF4B5563), Color(0xFFD1D5DB), Color.White, KyoraIcons.AdminPanelSettings),
    GayaTagDev("sunset", "Sunset", Color(0xFF9A3412), Color(0xFFF97316), Color(0xFFFED7AA), Color.White, KyoraIcons.Whatshot),
    GayaTagDev("royal", "Royal", Color(0xFF312E81), Color(0xFF6366F1), Color(0xFFC7D2FE), Color.White, KyoraIcons.AdminPanelSettings),
    GayaTagDev("mint", "Mint", Color(0xFF115E59), Color(0xFF14B8A6), Color(0xFF99F6E4), Color.White, KyoraIcons.CheckCircle),
    GayaTagDev("rose", "Rose", Color(0xFF9F1239), Color(0xFFF43F5E), Color(0xFFFECDD3), Color.White, KyoraIcons.Favorite),
)

/** Gaya untuk sebuah id. Id tak dikenal (atau kosong) jatuh ke gaya bawaan. */
fun gayaTagDev(id: String?): GayaTagDev =
    GAYA_TAG_DEV.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: GAYA_TAG_DEV.first()

/**
 * Bentuk pita: persegi dengan **lekuk V di kedua ujung** — sama seperti tag di referensi.
 *
 * [lekuk] adalah kedalaman lekuk sebagai pecahan dari tinggi pita (0,28 = 28% tinggi).
 */
class BentukPita(private val lekuk: Float = 0.28f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = size.width
        val h = size.height
        val d = h * lekuk
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w - d, h / 2f)
            lineTo(w, h)
            lineTo(0f, h)
            lineTo(d, h / 2f)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Pita tag DEVELOPER: ikon + teks di dalam bentuk [BentukPita], dengan kilau tipis yang menyapu.
 *
 * Dipakai di komentar, obrolan, dan kartu profil — semuanya memakai gaya yang dipilih Developer,
 * sehingga tampilannya sama di mana pun tag itu muncul.
 */
@Composable
fun TagDevBanner(
    style: GayaTagDev,
    modifier: Modifier = Modifier,
    teks: String = "DEVELOPER",
    fontSize: Float = 9f,
) {
    val transisi = rememberInfiniteTransition(label = "tagDev")
    val kilau by transisi.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "kilauTag",
    )

    val bentuk = remember { BentukPita(0.28f) }

    Box(
        modifier
            .clip(bentuk)
            .background(Brush.horizontalGradient(listOf(style.mulai, style.akhir))),
    ) {
        // Kilau tipis yang menyapu seluruh pita.
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = 0.30f * (1f - kotlin.math.abs(kilau - 0.5f)).coerceIn(0f, 1f)
                }
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White, Color.Transparent),
                        start = Offset(x = kilau * 120f, y = 0f),
                        end = Offset(x = kilau * 120f + 60f, y = 18f),
                    ),
                ),
        )
        // Garis tepi tipis supaya pitanya tegas di latar gelap.
        Box(
            Modifier
                .matchParentSize()
                .border(1.dp, style.tepi.copy(alpha = 0.85f), bentuk),
        )
        Row(
            Modifier.padding(start = 12.dp, end = 12.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = style.ikon,
                contentDescription = null,
                tint = style.teks,
                modifier = Modifier.size((fontSize + 2.5f).dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = teks,
                color = style.teks,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp,
            )
        }
    }
}
