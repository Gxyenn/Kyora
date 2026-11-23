package com.kyora.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Popup "tidak ada internet".
 *
 * Tidak bisa ditutup dengan tombol kembali atau menekan di luar kotak — aplikasi memang belum bisa
 * dipakai sampai jaringan kembali. Satu-satunya jalan keluar adalah menekan **Coba lagi**.
 */
@Composable
fun OfflinePopup(
    onRetry: () -> Unit,
    /** true = mode "unduhan": tombolnya "Buka Unduhan" (tanpa Coba lagi) — dipakai saat app dibuka offline. */
    modeUnduhan: Boolean = false,
    onOpenDownloads: () -> Unit = {},
) {
    Dialog(
        onDismissRequest = { },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = true,
        ),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(com.kyora.app.ui.theme.KacaDialog)
                .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(KyoraAccent.copy(alpha = 0.14f))
                    .border(1.dp, KyoraAccent.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.CloudOff,
                    contentDescription = null,
                    tint = KyoraAccent,
                    modifier = Modifier.size(27.dp),
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Tidak ada internet",
                color = KyoraForeground,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.height(7.dp))
            Text(
                "Kyora perlu koneksi untuk memuat katalog dan akunmu. " +
                    "Sambungkan ke internet, lalu tekan Coba lagi.",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(18.dp))

            if (!modeUnduhan) {
            // Tombol Coba lagi: ada umpan balik tekan (mengecil sedikit) dan putaran singkat saat
            // ditekan, jadi terasa benar-benar ditekan dan aplikasi sedang bekerja — bukan diam
            // seperti mati.
            val scope = rememberCoroutineScope()
            var sibuk by remember { mutableStateOf(false) }
            val interaksi = remember { MutableInteractionSource() }
            val ditekan by interaksi.collectIsPressedAsState()
            val skala by animateFloatAsState(
                targetValue = if (ditekan) 0.97f else 1f,
                animationSpec = tween(120),
                label = "tombolCobaLagi",
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = skala
                        scaleY = skala
                        alpha = if (sibuk) 0.88f else 1f
                    }
                    .clip(RoundedCornerShape(13.dp))
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                    .clickable(
                        interactionSource = interaksi,
                        indication = null,
                        enabled = !sibuk,
                    ) {
                        sibuk = true
                        scope.launch {
                            // Beri waktu putaran terlihat dulu, baru periksa koneksi.
                            delay(700)
                            onRetry()
                            sibuk = false
                        }
                    }
                    .padding(vertical = 12.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (sibuk) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        KyoraIcons.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    if (sibuk) "Memeriksa koneksi…" else "Coba lagi",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "Kyora akan lanjut sendiri begitu internet tersambung.",
                color = KyoraMutedForeground.copy(alpha = 0.75f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
            )
            } else {
                // Mode unduhan: tetap beri feedback tekan dan status singkat agar Dialog modal
                // tidak terasa mati saat pengguna membuka halaman unduhan.
                val scope = rememberCoroutineScope()
                var membuka by remember { mutableStateOf(false) }
                val interaksi = remember { MutableInteractionSource() }
                val ditekan by interaksi.collectIsPressedAsState()
                val skala by animateFloatAsState(
                    targetValue = if (ditekan) 0.97f else 1f,
                    animationSpec = tween(120),
                    label = "tombolBukaUnduhan",
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer { scaleX = skala; scaleY = skala; alpha = if (membuka) .88f else 1f }
                        .clip(RoundedCornerShape(14.dp))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        .clickable(
                            interactionSource = interaksi,
                            indication = null,
                            enabled = !membuka,
                        ) {
                            membuka = true
                            scope.launch {
                                delay(260)
                                onOpenDownloads()
                            }
                        }
                        .padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (membuka) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(KyoraIcons.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(if (membuka) "Membuka Unduhan…" else "Buka Unduhan", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                // "Coba lagi" ikut di dalam popup: tombol di layar belakang tidak terjangkau
                // karena dialog ini modal dan tidak bisa ditutup.
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !membuka) { onRetry() }
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Coba lagi",
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Episode yang sudah diunduh tetap bisa ditonton tanpa internet.",
                    color = KyoraMutedForeground.copy(alpha = 0.75f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
