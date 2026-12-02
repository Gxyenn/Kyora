package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kyora.app.ui.theme.KyoraPrimaryBrush

/**
 * Latar (background) kartu profil.
 *
 * Kalau pengguna memasang foto, foto itu memenuhi area dan diberi lapisan gelap tipis supaya
 * nama/ID di atasnya tetap terbaca. `blur = true` membuat fotonya diburamkan — pilihan pengguna,
 * bukan olahan server; URL asli tetap disimpan apa adanya.
 *
 * Tanpa foto, latar kembali ke gradien tema supaya kartu tidak pernah kosong.
 */
@Composable
fun ProfileBackdrop(
    url: String?,
    blur: Boolean,
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
    fallback: Brush = KyoraPrimaryBrush,
) {
    Box(modifier.clip(RoundedCornerShape(radius)).background(fallback)) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        // Sedikit diperbesar supaya tepi blur tidak memperlihatkan ruang kosong.
                        scaleX = 1.16f
                        scaleY = 1.16f
                    }
                    .then(if (blur) Modifier.blur(22.dp) else Modifier),
            )
            // Lapisan gelap: menjaga teks tetap kontras di atas foto apa pun.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.10f),
                                Color.Black.copy(alpha = 0.28f),
                                Color.Black.copy(alpha = 0.48f),
                            ),
                        ),
                    ),
            )
        }
    }
}
