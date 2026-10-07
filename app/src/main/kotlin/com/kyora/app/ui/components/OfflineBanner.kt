package com.kyora.app.ui.components

import androidx.compose.animation.core.EaseOutCubic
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
import androidx.compose.foundation.layout.height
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
 * Banner **koneksi terputus**.
 *
 * Muncul di bagian atas layar begitu perangkat benar-benar tanpa internet. Bagian paling atasnya
 * adalah **pintu masuk ke halaman Unduhan** — di keadaan seperti ini, episode yang sudah tersimpan
 * adalah satu-satunya isi yang benar-benar bisa dipakai, jadi jalannya dibuat sependek satu ketukan.
 * Di bawahnya baru keterangan keadaan "Internet terputus".
 *
 * Dibuat dengan bahan yang sudah dipakai Kyora (kaca gelap, tepi tipis, sudut 18 dp, ungu sebagai
 * aksen) supaya menyatu dengan sisa antarmuka — bukan terlihat seperti tambalan. Gerakannya hanya
 * dua: memudar sambil turun sedikit saat muncul, dan mengecil sepersekian saat ditekan.
 */
@Composable
fun OfflineBanner(
    /** Benar bila perangkat sedang tanpa internet **dan** banner perlu tampil. */
    offline: Boolean,
    /** Jumlah episode unduhan yang siap diputar tanpa internet. `0` membuat keterangannya umum. */
    jumlahSiap: Int,
    /** Membuka halaman Unduhan. */
    onOpenDownloads: () -> Unit,
    /** Menutup banner tanpa membuka Unduhan \u2014 banner hanya muncul lagi saat koneksi hilang lagi. */
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // 0f = tersembunyi, 1f = tampil penuh. Dipakai untuk memudar + menggeser saat muncul/hilang.
    val tampil by animateFloatAsState(
        targetValue = if (offline) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = EaseOutCubic),
        label = "bannerOffline",
    )

    // Sepenuhnya tersembunyi: jangan menggambar apa pun supaya tidak menghalangi sentuhan.
    if (tampil <= 0.01f) return

    val interaksi = remember { MutableInteractionSource() }
    val ditekan by interaksi.collectIsPressedAsState()
    val skala by animateFloatAsState(
        targetValue = if (ditekan) 0.985f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "skalaUnduhanBanner",
    )

    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = tampil
                translationY = (1f - tampil) * -16f
            }
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(KyoraCard.copy(alpha = 0.94f), KyoraCard.copy(alpha = 0.82f)),
                )
            )
            .border(1.dp, KyoraBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        // ── pintu masuk Unduhan, ditaruh di ATAS keterangan "internet terputus" ──────────────
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = skala
                    scaleY = skala
                }
                .clip(RoundedCornerShape(13.dp))
                .background(KyoraPrimary.copy(alpha = 0.16f))
                .border(1.dp, KyoraPrimary.copy(alpha = 0.34f), RoundedCornerShape(13.dp))
                .clickable(interactionSource = interaksi, indication = null) { onOpenDownloads() }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(KyoraPrimary.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.Download,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Buka Unduhan",
                    color = KyoraForeground,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (jumlahSiap > 0) "$jumlahSiap episode siap ditonton luring"
                    else "Lihat episode yang tersimpan di perangkat",
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                )
            }
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = KyoraMutedForeground,
                modifier = Modifier.size(16.dp),
            )
        }

        Spacer(Modifier.height(10.dp))

        // ── keterangan keadaan ─────────────────────────────────────────────────────────────
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                KyoraIcons.CloudOff,
                contentDescription = null,
                tint = KyoraRose,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                "Internet terputus",
                color = KyoraForeground,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            Text(
                "MODE LURING",
                color = KyoraMutedForeground,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
            )
            Spacer(Modifier.width(8.dp))
            // Tutup: menyembunyikan banner tanpa masuk ke Unduhan. Banner ini hanya pemberitahuan
            // \u2014 pengguna tetap bebas memilih, jadi harus ada jalan untuk mengabaikannya.
            Box(
                Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(KyoraBorder.copy(alpha = 0.32f))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.Close,
                    contentDescription = "Tutup pemberitahuan",
                    tint = KyoraMutedForeground,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}
