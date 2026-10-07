package com.kyora.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose

/**
 * Pemberitahuan **koneksi terputus**.
 *
 * Satu baris ringkas: ikon, keterangan keadaan, pintasan ke halaman Unduhan, dan tombol tutup.
 * Sengaja dibuat **satu baris** supaya tingginya tetap kecil dan tidak pernah menutupi isi layar
 * di bawahnya \u2014 banner ini diletakkan di dalam alur tata letak (bukan melayang di atas konten),
 * jadi halaman di bawahnya ikut turun dan tidak ada yang tertutup.
 *
 * Seluruh barisnya bisa ditekan untuk membuka Unduhan; tombol tutup di ujung kanan hanya
 * menyembunyikan pemberitahuan tanpa berpindah halaman. Bahan yang dipakai sama dengan sisa Kyora
 * (kaca gelap, tepi tipis, sudut 16 dp, ungu sebagai aksen) supaya menyatu, bukan terlihat seperti
 * tambalan.
 */
@Composable
fun OfflineBanner(
    /** Jumlah episode unduhan yang siap diputar tanpa internet. `0` membuat keterangannya umum. */
    jumlahSiap: Int,
    /** Membuka halaman Unduhan. */
    onOpenDownloads: () -> Unit,
    /** Menutup pemberitahuan tanpa membuka Unduhan. */
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val interaksi = remember { MutableInteractionSource() }
    val ditekan by interaksi.collectIsPressedAsState()
    val skala by animateFloatAsState(
        targetValue = if (ditekan) 0.985f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "skalaBannerOffline",
    )

    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = skala
                scaleY = skala
            }
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(KyoraCard.copy(alpha = 0.96f), KyoraCard.copy(alpha = 0.88f)),
                )
            )
            .border(1.dp, KyoraBorder, RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaksi, indication = null) { onOpenDownloads() }
            .padding(start = 11.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(KyoraRose.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.CloudOff,
                contentDescription = null,
                tint = KyoraRose,
                modifier = Modifier.size(15.dp),
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(Modifier.weight(1f)) {
            Text(
                "Internet terputus",
                color = KyoraForeground,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (jumlahSiap > 0) "$jumlahSiap episode siap ditonton luring"
                else "Buka unduhan untuk menonton luring",
                color = KyoraMutedForeground,
                fontSize = 10.sp,
                lineHeight = 13.sp,
            )
        }

        Spacer(Modifier.width(8.dp))

        // Pintasan ke halaman Unduhan \u2014 satu ketukan, tanpa perlu mencari menu.
        Row(
            Modifier
                .clip(RoundedCornerShape(11.dp))
                .background(KyoraPrimary.copy(alpha = 0.18f))
                .border(1.dp, KyoraPrimary.copy(alpha = 0.36f), RoundedCornerShape(11.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                KyoraIcons.Download,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                "Unduhan",
                color = KyoraPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.width(4.dp))

        // Tutup: menyembunyikan pemberitahuan tanpa berpindah halaman. Banner ini hanya
        // pemberitahuan \u2014 pengguna tetap bebas memilih, jadi harus ada jalan mengabaikannya.
        Box(
            Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(9.dp))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.Close,
                contentDescription = "Tutup pemberitahuan",
                tint = KyoraMutedForeground,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}
