package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.kyora.app.ui.theme.KyoraCard

/** Ungu utama halaman Clan (senada kartu menu Explore). */
internal val ClanUngu = Color(0xFF958CFF)

/** Ungu penuh untuk tombol, tab aktif, dan gelembung chat sendiri. */
internal val ClanUnguPenuh = Color(0xFF6C55E0)

/** Isi kartu biasa: kaca bersemburat ungu, rata, tanpa garis tepi. */
internal val ClanKaca = Color(0x1A958CFF)

/** Permukaan banner: gradasi aksen ala Explore + sapuan kilau (mati bila animasi dikurangi). */
@Composable
internal fun Modifier.bannerKacaClan(shape: Shape, aksen: Color = ClanUngu): Modifier {
    val dasar = this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(aksen.copy(alpha = 0.32f), aksen.copy(alpha = 0.10f), KyoraCard)))
    return if (isReduceMotion()) dasar else dasar.kilauBanner(aksen)
}
