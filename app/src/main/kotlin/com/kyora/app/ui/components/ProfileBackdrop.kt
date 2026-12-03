package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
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
    /** `image` (statis), `gif` (animasi), atau `video` (diputar tanpa suara & berulang). */
    type: String = "image",
) {
    Box(modifier.clip(RoundedCornerShape(radius)).background(fallback)) {
        if (!url.isNullOrBlank()) {
            if (type == "video") {
                // MP4: tanpa suara, berulang terus seperti GIF. Blur tidak diterapkan pada video
                // (memproses video berlapis terlalu berat untuk HP).
                LatarVideo(url, Modifier.matchParentSize())
            } else {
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
                        .then(if (blur) Modifier.blur(7.dp) else Modifier),
                )
            }
            // Lapisan gelap: menjaga teks tetap kontras di atas media apa pun.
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

/**
 * Pemutar video latar: **bisu**, **berulang**, dan memenuhi area (zoom/crop).
 *
 * Memakai `PlayerView` dengan TextureView supaya bisa mengikuti sudut membulat dari Compose.
 * Pemutar dilepas saat layar/popup ditutup agar tidak ada video yang jalan di latar belakang.
 */
@Composable
private fun LatarVideo(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val pemutar = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }
    DisposableEffect(pemutar) {
        onDispose { pemutar.release() }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                setUseTextureView(true)
                player = pemutar
            }
        },
        update = { it.player = pemutar },
        modifier = modifier,
    )
}
