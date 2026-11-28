package com.kyora.app.player

import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraPrimaryBrush
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import kotlinx.coroutines.delay

/**
 * Mini Player.
 *
 * Muncul mengambang di atas navbar saat pengguna membuka halaman selain layar Tonton, dan
 * memakai ExoPlayer yang sama dari [PlayerHub] — jadi video benar-benar berlanjut, bukan diputar
 * ulang. Mengetuk kartunya membuka kembali layar Tonton; tombol tutup menghentikan pemutaran.
 */
@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(
    nowPlaying: NowPlaying,
    player: Player,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    var kemajuan by remember { mutableStateOf(0f) }
    LaunchedEffect(player) {
        while (true) {
            val playing = player.isPlaying
            if (isPlaying != playing) isPlaying = playing
            val durasi = player.duration
            kemajuan = if (durasi > 0) {
                (player.currentPosition.toFloat() / durasi).coerceIn(0f, 1f)
            } else 0f
            delay(400)
        }
    }

    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            // Dasar pekat supaya isi daftar di belakangnya tidak tembus.
            .background(KyoraCard)
            .background(
                Brush.horizontalGradient(
                    listOf(KyoraPrimary.copy(alpha = 0.30f), Color.Transparent)
                )
            )
            .border(1.dp, KyoraPrimary.copy(alpha = 0.45f), shape)
            .clickable { onExpand() },
    ) {
    Row(
        Modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 100.dp, height = 58.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        setPlayer(player)
                    }
                },
                update = { it.player = player },
                onRelease = { it.player = null },
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                nowPlaying.title,
                color = KyoraForeground,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                nowPlaying.episodeLabel,
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(6.dp))
        MiniButton(
            icon = if (isPlaying) KyoraIcons.Pause else KyoraIcons.PlayArrow,
            label = if (isPlaying) "Jeda" else "Putar",
            utama = true,
            onClick = { if (player.isPlaying) player.pause() else player.play() },
        )
        Spacer(Modifier.width(4.dp))
        MiniButton(
            icon = KyoraIcons.Close,
            label = "Tutup",
            onClick = onClose,
        )
    }
    // Garis kemajuan pemutaran.
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 7.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(kemajuan)
                .height(3.dp)
                .background(KyoraPrimaryBrush),
        )
    }
    }
}

@Composable
private fun MiniButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    utama: Boolean = false,
) {
    Box(
        Modifier
            .size(if (utama) 44.dp else 40.dp)
            .clip(RoundedCornerShape(50))
            .then(
                if (utama) Modifier.background(KyoraPrimaryBrush)
                else Modifier.background(Color.White.copy(alpha = 0.07f))
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (utama) Color.White else KyoraMutedForeground,
            modifier = Modifier.size(if (utama) 22.dp else 18.dp),
        )
    }
}
