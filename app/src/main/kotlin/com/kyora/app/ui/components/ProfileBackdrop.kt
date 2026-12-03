package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.graphics.Matrix
import android.view.TextureView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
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
    /** Zoom tampilan (1..3) dan geser (-0.5..0.5) — diatur pengguna di layar Atur Background. */
    scale: Float = 1f,
    shiftX: Float = 0f,
    shiftY: Float = 0f,
) {
    Box(modifier.clip(RoundedCornerShape(radius)).background(fallback)) {
        if (!url.isNullOrBlank()) {
            if (type == "video") {
                // MP4: tanpa suara, berulang terus seperti GIF. Blur tidak diterapkan pada video
                // (memproses video berlapis terlalu berat untuk HP).
                LatarVideo(url, Modifier.matchParentSize(), scale, shiftX, shiftY)
            } else {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            // Sedikit diperbesar supaya tepi blur tidak memperlihatkan ruang kosong.
                            // Zoom/geser dari pengaturan diterapkan di atasnya.
                            scaleX = 1.16f * scale
                            scaleY = 1.16f * scale
                            translationX = shiftX * size.width
                            translationY = shiftY * size.height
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
private fun LatarVideo(
    url: String,
    modifier: Modifier = Modifier,
    skalaTampilan: Float = 1f,
    geserX: Float = 0f,
    geserY: Float = 0f,
) {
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
    var ukuranVideo by remember(url) { mutableStateOf(0 to 0) }
    DisposableEffect(pemutar) {
        val pengamat = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                ukuranVideo = videoSize.width to videoSize.height
            }
        }
        pemutar.addListener(pengamat)
        onDispose {
            pemutar.removeListener(pengamat)
            pemutar.release()
        }
    }
    // TextureView (bukan SurfaceView) supaya sudut membulat dari Compose ikut terpotong rapi.
    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                pemutar.setVideoTextureView(this)
            }
        },
        update = { tv ->
            terapkanCropVideo(tv, ukuranVideo, skalaTampilan, geserX, geserY)
        },
        modifier = modifier,
    )
}

/** Isi seluruh area tanpa distorsi (center-crop) — seperti `ContentScale.Crop`. */
private fun terapkanCropVideo(
    tv: TextureView,
    ukuran: Pair<Int, Int>,
    skalaTampilan: Float = 1f,
    geserX: Float = 0f,
    geserY: Float = 0f,
) {
    val vw = ukuran.first
    val vh = ukuran.second
    if (vw <= 0 || vh <= 0 || tv.width == 0 || tv.height == 0) return
    val skala = maxOf(tv.width.toFloat() / vw, tv.height.toFloat() / vh) *
        skalaTampilan.coerceIn(1f, 3f)
    val m = Matrix()
    m.setScale(skala, skala)
    m.postTranslate(
        (tv.width - vw * skala) / 2f + geserX * tv.width,
        (tv.height - vh * skala) / 2f + geserY * tv.height,
    )
    tv.setTransform(m)
}
