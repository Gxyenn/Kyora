package com.kyora.app.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.kyora.app.ui.icons.KyoraIcons

/**
 * Mini Player.
 *
 * Muncul mengambang di atas navbar saat pengguna membuka halaman selain layar Tonton, dan
 * memakai ExoPlayer yang sama dari [PlayerHub] — jadi video benar-benar berlanjut, bukan diputar
 * ulang.
 *
 * Tampilannya **hanya video**: tanpa judul, tombol putar/jeda, atau garis kemajuan. Mengetuk
 * video membuka kembali layar Tonton (di sana semua kontrol ada). Satu-satunya tambahan adalah
 * tombol tutup kecil nan transparan di pojok, supaya pemutaran tetap bisa dihentikan.
 *
 * [nowPlaying] tidak lagi ditampilkan; parameternya dipertahankan agar pemanggil tidak berubah.
 */
@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(
    @Suppress("UNUSED_PARAMETER") nowPlaying: NowPlaying,
    player: Player,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .width(216.dp)
            .aspectRatio(16f / 9f)
            .clip(shape)
            // Dasar hitam pekat supaya isi daftar di belakangnya tidak tembus.
            .background(Color.Black)
            .clickable { onExpand() },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    setPlayer(player)
                }
            },
            update = { it.player = player },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )

        // Tombol tutup kecil di pojok kanan atas.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(24.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable { onClose() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.Close,
                contentDescription = "Tutup",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
