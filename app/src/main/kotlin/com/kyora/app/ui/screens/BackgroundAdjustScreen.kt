package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyora.app.ui.components.Button
import androidx.compose.material3.ButtonDefaults
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.components.ProfileBackdrop
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary

/**
 * **Atur tampilan background** untuk GIF/MP4.
 *
 * GIF dan video tidak dipotong (agar animasinya tetap utuh), jadi ukurannya diatur lewat
 * zoom + geser. Nilainya disimpan bersama profil dan diterapkan di semua kartu profil.
 */
@Composable
fun BackgroundAdjustScreen(
    url: String,
    type: String,
    skalaAwal: Float,
    geserXAwal: Float,
    geserYAwal: Float,
    onBatal: () -> Unit,
    onSelesai: (scale: Float, shiftX: Float, shiftY: Float) -> Unit,
) {
    var skala by remember { mutableStateOf(skalaAwal.coerceIn(1f, 3f)) }
    var geser by remember { mutableStateOf(Offset(geserXAwal, geserYAwal)) }
    var lebarPratinjau by remember { mutableStateOf(1f) }
    val state = rememberTransformableState { zoom, pan, _ ->
        skala = (skala * zoom).coerceIn(1f, 3f)
        // Geser dalam pecahan lebar/tinggi preview supaya konsisten di ukuran layar apa pun.
        val w = lebarPratinjau.coerceAtLeast(1f)
        val h = (w / (16f / 9f)).coerceAtLeast(1f)
        geser = Offset(
            (geser.x + pan.x / w).coerceIn(-0.5f, 0.5f),
            (geser.y + pan.y / h).coerceIn(-0.5f, 0.5f),
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(com.kyora.app.ui.theme.KyoraBackground)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBatal) {
                Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground)
            }
            Column {
                Text("Atur Tampilan", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (type == "video") "Video tanpa suara, diputar berulang" else "GIF beranimasi",
                    color = KyoraMutedForeground, fontSize = 10.sp,
                )
            }
        }

        Column(Modifier.weight(1f).fillMaxWidth().padding(20.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(22.dp))
                    .onSizeChanged { lebarPratinjau = it.width.toFloat() }
                    .transformable(state),
            ) {
                ProfileBackdrop(
                    url = url,
                    blur = false,
                    modifier = Modifier.fillMaxSize(),
                    radius = 22.dp,
                    type = type,
                    scale = skala,
                    shiftX = geser.x,
                    shiftY = geser.y,
                )
            }
            Spacer(Modifier.padding(top = 14.dp))
            Text(
                "Cubit untuk memperbesar, geser untuk memposisikan. Hasilnya tampil persis " +
                    "seperti di kartu profil.",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.padding(top = 6.dp))
            Text(
                "Zoom ${(skala * 100).toInt()}%",
                color = KyoraPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBatal) {
                Text("Batal", color = KyoraMutedForeground, fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { onSelesai(skala, geser.x, geser.y) },
                colors = ButtonDefaults.buttonColors(containerColor = com.kyora.app.ui.theme.KyoraAksiIsi),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(KyoraIcons.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Gunakan", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
