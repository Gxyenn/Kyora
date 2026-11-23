package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.MaintenanceState
import com.kyora.app.ui.components.KyoraFaceAvatar
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.delay

/**
 * Layar **mode perawatan** — menggantikan seluruh aplikasi, tanpa tombol tutup.
 *
 * Aturan yang dipegang:
 *
 *  • Pengguna biasa tidak bisa masuk selama perawatan berlaku, dan tidak ada cara menutup layar
 *    ini — tombol kembali perangkat tidak berpengaruh karena layar ini bukan dialog.
 *  • Perawatan berhenti dengan dua cara: pemilik mematikannya, atau [MaintenanceState.untilMs]
 *    sudah lewat. Bila ada batas waktu, sisa waktunya dihitung mundur setiap detik.
 *  • **Pemilik tidak terkena perawatan.** Bila tidak begitu, satu kali salah tekan bisa
 *    mengunci pemiliknya sendiri dari aplikasi — dan tidak ada jalan masuk untuk mematikannya.
 *  • "Coba lagi" selalu ada, supaya pengguna tidak perlu menutup-paksa aplikasi hanya untuk
 *    memeriksa apakah perawatan sudah selesai.
 */
@Composable
fun MaintenanceScreen(
    state: MaintenanceState,
    isOwner: Boolean,
    checking: Boolean,
    onCheckAgain: () -> Unit,
    onOwnerEnter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Detak satu detik untuk hitung mundur. Hanya hidup selama layar ini tampil.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasDeadline = state.untilMs > 0L
    LaunchedEffect(hasDeadline) {
        while (hasDeadline) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(KyoraBackground)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                KyoraFaceAvatar(size = 92.dp)
                // Lencana "sedang dibenahi" di sudut potret — jelas terbaca sebagai perawatan,
                // bukan sebagai kesalahan aplikasi.
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(30.dp)
                        .clip(RoundedCornerShape(50))
                        .background(KyoraAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Settings,
                        contentDescription = null,
                        tint = KyoraBackground,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                state.title,
                color = KyoraForeground,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                state.message,
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
            )

            if (hasDeadline) {
                Spacer(Modifier.height(18.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(com.kyora.app.ui.theme.KacaBrush)
                        .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(14.dp))
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Perkiraan selesai dalam",
                            color = KyoraMutedForeground,
                            fontSize = 10.5.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            formatRemaining(state.untilMs - now),
                            color = KyoraPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onCheckAgain, enabled = !checking) {
                    if (checking) {
                        CircularProgressIndicator(
                            color = KyoraPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (checking) "Memeriksa…" else "Coba lagi",
                        color = KyoraPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    )
                }
            }

            if (isOwner) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Kamu Developer aplikasi — perawatan ini tidak berlaku untukmu.",
                    color = KyoraAccent,
                    fontSize = 10.5.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onOwnerEnter) {
                    Text(
                        "Masuk sebagai Developer",
                        color = KyoraAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                    )
                }
            }
        }
    }
}

/** Hitung mundur sederhana: hari/jam/menit/detik sesuai besarnya sisa waktu. */
private fun formatRemaining(remainingMs: Long): String {
    if (remainingMs <= 0L) return "sebentar lagi"
    val totalSeconds = remainingMs / 1000
    val days = totalSeconds / 86_400
    val hours = (totalSeconds % 86_400) / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return when {
        days > 0 -> "$days hari $hours jam"
        hours > 0 -> "$hours jam $minutes menit"
        minutes > 0 -> "$minutes menit $seconds detik"
        else -> "$seconds detik"
    }
}

/** Tampilan singkat "sedang dirawat" untuk pemilik — dipakai sebagai pengingat di panel pemilik. */
@Composable
fun MaintenanceBanner(state: MaintenanceState, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraAccent.copy(alpha = 0.10f))
            .border(1.dp, KyoraAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(KyoraIcons.Settings, contentDescription = null, tint = KyoraAccent, modifier = Modifier.size(15.dp))
        Column {
            Text("Mode perawatan AKTIF", color = KyoraAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Text(
                if (state.untilMs > 0L) "Berakhir otomatis sesuai jadwal." else "Berjalan sampai kamu matikan.",
                color = KyoraMutedForeground,
                fontSize = 10.sp,
            )
        }
    }
}
