package com.kyora.app.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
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
 * Tampilannya video dengan **kontrol ringkas** di bagian bawah: episode sebelumnya, putar/jeda,
 * dan episode berikutnya. Mengetuk video membuka kembali layar Tonton. Ada juga tombol tutup kecil
 * nan transparan di pojok, supaya pemutaran tetap bisa dihentikan.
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
    /** `null` = tidak ada episode sebelumnya/berikutnya; tombolnya diredupkan dan tidak aktif. */
    onPrev: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    // Status putar diikuti lewat listener, supaya ikon putar/jeda selalu sesuai pemutar sebenarnya.
    var sedangMain by remember(player) { mutableStateOf(player.playWhenReady) }
    DisposableEffect(player) {
        val pengamat = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                sedangMain = playWhenReady
            }
        }
        sedangMain = player.playWhenReady
        player.addListener(pengamat)
        onDispose { player.removeListener(pengamat) }
    }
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

        // Kontrol bawah: prev · putar/jeda · next, di atas gradien tipis supaya tetap terbaca.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))),
                )
                .padding(top = 14.dp, bottom = 4.dp),
        ) {
            Row(
                Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TombolMini(KyoraIcons.SkipPrevious, "Episode sebelumnya", aktif = onPrev != null) { onPrev?.invoke() }
                TombolMini(
                    if (sedangMain) KyoraIcons.Pause else KyoraIcons.PlayArrow,
                    if (sedangMain) "Jeda" else "Putar",
                    besar = true,
                ) {
                    if (player.playWhenReady) player.pause() else player.play()
                }
                TombolMini(KyoraIcons.SkipNext, "Episode berikutnya", aktif = onNext != null) { onNext?.invoke() }
            }
        }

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

/** Tombol bulat kecil untuk kontrol Mini Player. Area sentuh cukup besar walau ikonnya mungil. */
@Composable
private fun TombolMini(
    ikon: androidx.compose.ui.graphics.vector.ImageVector,
    deskripsi: String,
    besar: Boolean = false,
    aktif: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(if (besar) 34.dp else 28.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = if (besar) 0.22f else 0.0f))
            .clickable(enabled = aktif) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            ikon,
            contentDescription = deskripsi,
            tint = Color.White.copy(alpha = if (aktif) 1f else 0.35f),
            modifier = Modifier.size(if (besar) 22.dp else 19.dp),
        )
    }
}
