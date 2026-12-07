package com.kyora.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import coil.compose.SubcomposeAsyncImage
import com.kyora.app.ui.theme.KyoraPrimaryBrush

/**
 * **Skeleton loading** untuk latar profil: kilau (shimmer) tunggal yang menyapu lembut **di atas
 * gradien tema** — bukan blok gelap, jadi kartu tetap menyatu dengan tema Kyora selama media
 * latar dimuat dan berubah mulus jadi gambar/videonya.
 */
@Composable
fun SkeletonLatar(modifier: Modifier = Modifier) {
    // Skeleton: dasar abu-abu kebiruan + satu pita cahaya lembut yang menyapu dari kiri ke kanan.
    val geser by rememberInfiniteTransition(label = "skeletonLatar").animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "geserSkeleton",
    )
    Box(
        modifier
            .background(Color(0xFF110D1C))
            .drawBehind {
                val lebar = size.width
                val x = geser * lebar
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color(0xFF7C3AED).copy(alpha = 0.16f), Color.Transparent),
                        startX = x - lebar * 0.35f,
                        endX = x + lebar * 0.35f,
                    ),
                )
            },
    )
}

/**
 * Latar (background) kartu profil.
 *
 * Kalau pengguna memasang foto, foto itu memenuhi area dan diberi lapisan gelap tipis supaya
 * nama/ID di atasnya tetap terbaca. `blur = true` membuat fotonya diburamkan — pilihan pengguna,
 * bukan olahan server; URL asli tetap disimpan apa adanya.
 *
 * Selama gambar/video masih dimuat, **skeleton beranimasi** (lihat [SkeletonLatar]) mengisi
 * areanya — dengan penyesuaian bentuk membulat yang sama seperti kontennya.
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
            // Skeleton selalu ada di belakang media: terlihat selama gambar/video dimuat, lalu
            // tertutup medianya sendiri.
            SkeletonLatar(Modifier.matchParentSize())
            if (type == "video") {
                // MP4: tanpa suara, berulang terus seperti GIF. Blur tidak diterapkan pada video
                // (memproses video berlapis terlalu berat untuk HP). Skeleton tergambar DI
                // BELAKANG pemutar, jadi terlihat sampai bingkai pertama video siap.
                LatarVideo(url, Modifier.matchParentSize(), scale, shiftX, shiftY)
            } else {
                SubcomposeAsyncImage(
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
                    loading = {
                        SkeletonLatar(Modifier.matchParentSize())
                    },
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
 * Selama video belum siap diputar, [SkeletonLatar] tampil di belakangnya.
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
    // Skeleton tampil sampai bingkai pertama benar-benar siap dirender.
    var siap by remember(url) { mutableStateOf(false) }
    DisposableEffect(pemutar) {
        val pengamat = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                ukuranVideo = videoSize.width to videoSize.height
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY || state == Player.STATE_ENDED) siap = true
            }
        }
        pemutar.addListener(pengamat)
        if (pemutar.playbackState == Player.STATE_READY) siap = true
        onDispose {
            pemutar.removeListener(pengamat)
            pemutar.release()
        }
    }
    Box(modifier) {
        if (!siap) SkeletonLatar(Modifier.matchParentSize())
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
            modifier = Modifier.matchParentSize(),
        )
    }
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


/**
 * Tepi bawah sampul profil yang **menyatu** dengan latar halaman.
 *
 * Dua lapis: (1) salinan sampul yang di-blur, muncul bertahap ke arah bawah (di-mask), supaya
 * tepi bawah gambar yang tajam jadi lembut; (2) gradien ke warna latar dengan banyak titik
 * (eased) — gradien dua titik biasa meninggalkan "garis" samar di ujungnya. Lapisan blur
 * dilewati untuk video (memproses video berlapis terlalu berat) dan di Android < 12 blur
 * tidak berefek, sehingga hanya gradien yang tampil.
 *
 * Letakkan di dasar kotak sampul (`Alignment.BottomCenter`); [tinggiSampul] = tinggi
 * [ProfileBackdrop] di atasnya supaya salinan blur sejajar dengan sampul aslinya.
 */
@Composable
fun PudarBawahSampul(
    url: String?,
    type: String,
    scale: Float,
    shiftX: Float,
    shiftY: Float,
    modifier: Modifier = Modifier,
    tinggi: Dp = 150.dp,
    tinggiSampul: Dp = 232.dp,
) {
    Box(modifier.fillMaxWidth().height(tinggi).clipToBounds()) {
        if (!url.isNullOrBlank() && type != "video") {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        // Mask: transparan di atas, penuh di bawah.
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.40f to Color.Black.copy(alpha = 0.65f),
                                0.70f to Color.Black.copy(alpha = 0.45f),
                                0.88f to Color.Black.copy(alpha = 0.12f),
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                SubcomposeAsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .requiredHeight(tinggiSampul)
                        .graphicsLayer {
                            scaleX = 1.16f * scale
                            scaleY = 1.16f * scale
                            translationX = shiftX * size.width
                            translationY = shiftY * size.height
                        }
                        .blur(22.dp),
                    loading = {},
                )
            }
        }
    }
}


/**
 * Memudarkan **tepi bawah** konten (sampul profil, termasuk video) jadi benar-benar transparan,
 * bukan berubah ke satu warna tertentu. Dengan begitu sampul menyatu dengan latar halaman apa pun
 * (gradasi ungu, hitam, tema lain) dan tidak meninggalkan garis. Titik-titiknya dibuat bertahap
 * (eased) supaya tidak ada pita samar di ujung gradien.
 */
fun Modifier.pudarBawahTransparan(mulai: Float = 0.42f): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(
                0f to Color.Black,
                mulai to Color.Black,
                mulai + (1f - mulai) * 0.25f to Color.Black.copy(alpha = 0.86f),
                mulai + (1f - mulai) * 0.50f to Color.Black.copy(alpha = 0.58f),
                mulai + (1f - mulai) * 0.75f to Color.Black.copy(alpha = 0.26f),
                mulai + (1f - mulai) * 0.90f to Color.Black.copy(alpha = 0.07f),
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
