package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBiruPopup
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Satu-satunya popup "tanpa internet", dipakai sejak aplikasi dibuka maupun saat koneksi putus
 * di tengah pemakaian. Semua pilihan ada di sini: buka unduhan atau periksa koneksi lagi.
 *
 * Tidak bisa ditutup dengan tombol kembali atau ketukan di luar kotak. Popup hilang sendiri
 * begitu internet tersambung.
 */
@Composable
fun OfflinePopup(
    /** Memeriksa koneksi sekarang. */
    onRetry: () -> Unit,
    onOpenDownloads: () -> Unit,
    /** true = aplikasi dibuka tanpa internet; false = koneksi putus saat dipakai. */
    saatBuka: Boolean,
    /** Jumlah episode unduhan yang siap diputar. */
    jumlahSiap: Int,
    /** false bila halaman Unduhan belum bisa dibuka (mis. masih di layar masuk akun). */
    bisaUnduhan: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    var memeriksa by remember { mutableStateOf(false) }
    var pernahGagal by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Column(
            Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .permukaanPopup()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraBiruPopup),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.CloudOff,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                if (saatBuka) "Tidak ada internet" else "Koneksi terputus",
                color = KyoraForeground,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    !bisaUnduhan -> "Sambungkan ke internet untuk melanjutkan."
                    jumlahSiap > 0 -> "$jumlahSiap episode unduhanmu tetap bisa ditonton tanpa internet."
                    else -> "Sambungkan ke internet, atau buka halaman Unduhan."
                },
                color = KyoraMutedForeground,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(20.dp))
            if (bisaUnduhan) {
                TombolOffline(
                    teks = "Buka Unduhan",
                    ikon = KyoraIcons.Download,
                    latar = KyoraBiruPopup,
                    onClick = onOpenDownloads,
                )
                Spacer(Modifier.height(10.dp))
            }
            TombolOffline(
                teks = if (memeriksa) "Memeriksa…" else "Coba lagi",
                ikon = KyoraIcons.Refresh,
                latar = if (bisaUnduhan) KyoraSecondary else KyoraBiruPopup,
                sibuk = memeriksa,
                onClick = {
                    memeriksa = true
                    scope.launch {
                        // Beri waktu putaran terlihat dulu, baru periksa koneksi.
                        delay(700)
                        onRetry()
                        memeriksa = false
                        pernahGagal = true
                    }
                },
            )

            Spacer(Modifier.height(14.dp))
            Text(
                if (pernahGagal) "Belum tersambung. Cek Wi-Fi atau data selulermu."
                else "Otomatis lanjut begitu internet tersambung.",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Tombol pil selebar popup. Kedua pilihan memakai bentuk dan ukuran yang sama. */
@Composable
private fun TombolOffline(
    teks: String,
    ikon: ImageVector,
    latar: Color,
    onClick: () -> Unit,
    sibuk: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(50))
            .background(latar)
            .clickable(enabled = !sibuk, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (sibuk) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(17.dp),
            )
        } else {
            Icon(ikon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(9.dp))
        Text(teks, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
    }
}
