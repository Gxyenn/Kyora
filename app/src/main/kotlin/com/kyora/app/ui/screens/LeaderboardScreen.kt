package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.DonationLeaderEntry
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.LoadingDots
import com.kyora.app.ui.components.StateMessage
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraViolet

/**
 * Halaman **Leaderboard**.
 *
 * Tab pertama (Donatur) menampilkan peringkat pendukung developer utama lewat Saweria. Tab kedua
 * (Level) masih berupa kerangka — isinya menyusul setelah leaderboard XP disiapkan.
 *
 * Semua data donatur berasal dari endpoint publik `/leaderboard/donations`; halaman ini tidak
 * memerlukan login, sama seperti donasinya sendiri.
 */
@Composable
fun LeaderboardScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var periode by rememberSaveable { mutableStateOf("all") }
    var daftar by remember { mutableStateOf<List<DonationLeaderEntry>>(emptyList()) }
    var memuat by remember { mutableStateOf(true) }
    var galat by remember { mutableStateOf<String?>(null) }
    var percobaan by remember { mutableIntStateOf(0) }

    LaunchedEffect(tab, periode, percobaan) {
        if (tab != 0) return@LaunchedEffect
        memuat = true
        galat = null
        repo.leaderboardDonasi(periode)
            .onSuccess { daftar = it }
            .onFailure { galat = it.message ?: "Tidak bisa memuat leaderboard" }
        memuat = false
    }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
    ) {
        KyoraPageTitle(
            title = "Leaderboard",
            subtitle = "Dukungan untuk developer utama",
            onBack = onBack,
            modifier = Modifier.padding(horizontal = 16.dp),
            ringkas = true,
        )

        // Dua tab: Donatur (aktif) dan Level (kerangka).
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraCard)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TabLeaderboard("Donatur", tab == 0, Modifier.weight(1f)) { tab = 0 }
            TabLeaderboard("Level", tab == 1, Modifier.weight(1f)) { tab = 1 }
        }

        if (tab == 0) {
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(PERIODE) { (nilai, label) ->
                    ChipPeriode(label, periode == nilai) { periode = nilai }
                }
            }
            Spacer(Modifier.height(4.dp))

            Box(Modifier.weight(1f)) {
                when {
                    memuat -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingDots()
                    }

                    galat != null -> ErrorState(galat!!) { percobaan++ }

                    daftar.isEmpty() -> StateMessage(
                        title = "Belum ada donasi",
                        subtitle = "Jadilah pendukung pertama developer utama lewat Saweria.",
                        icon = KyoraIcons.Favorite,
                    )

                    else -> LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 40.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Text(
                                "Terima kasih untuk semua yang sudah mendukung Kyora.",
                                color = KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }
                        items(daftar, key = { "${it.rank}-${it.donorName}" }) { entri ->
                            KartuDonatur(entri)
                        }
                    }
                }
            }
        } else {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                StateMessage(
                    title = "Segera hadir",
                    subtitle = "Leaderboard Level akan menampilkan penonton dengan XP tertinggi.",
                    icon = KyoraIcons.Star,
                )
            }
        }
    }
}

private val PERIODE = listOf(
    "all" to "Semua",
    "month" to "Bulan ini",
    "week" to "Minggu ini",
)

@Composable
private fun TabLeaderboard(
    label: String,
    aktif: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (aktif) KyoraPrimary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (aktif) Color.White else KyoraMutedForeground,
            fontSize = 13.sp,
            fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun ChipPeriode(label: String, aktif: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (aktif) Color.White else KyoraMutedForeground,
        fontSize = 12.sp,
        fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (aktif) KyoraPrimary else KyoraCard)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun KartuDonatur(entri: DonationLeaderEntry) {
    val bentuk = RoundedCornerShape(18.dp)
    val aksen = warnaPeringkat(entri.rank)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(KyoraCard)
            .border(
                width = if (entri.rank <= 3) 1.dp else 0.dp,
                color = if (entri.rank <= 3) aksen.copy(alpha = 0.45f) else Color.Transparent,
                shape = bentuk,
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Peringkat: medali untuk tiga teratas, angka biasa untuk sisanya.
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(50))
                .background(aksen.copy(alpha = if (entri.rank <= 3) 0.22f else 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            if (entri.rank <= 3) {
                Icon(
                    KyoraIcons.Star,
                    contentDescription = "Peringkat ${entri.rank}",
                    tint = aksen,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Text(
                    "${entri.rank}",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(10.dp))

        // Avatar inisial — dipakai karena sebagian donatur tidak punya akun Kyora.
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.linearGradient(
                        listOf(aksen.copy(alpha = 0.55f), KyoraViolet.copy(alpha = 0.45f)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                entri.initials,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Spacer(Modifier.width(11.dp))

        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entri.donorName,
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (entri.rank <= 3) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "#${entri.rank}",
                        color = aksen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "${entri.count} kali donasi",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
            )
            if (entri.lastMessage.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    "\u201C${entri.lastMessage}\u201D",
                    color = KyoraMutedForeground.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(8.dp))
        Text(
            "Rp${formatRupiah(entri.total)}",
            color = if (entri.rank <= 3) aksen else KyoraForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.End,
        )
    }
}

/** Warna medali: emas, perak, perunggu; sisanya ungu netral. */
private fun warnaPeringkat(rank: Int): Color = when (rank) {
    1 -> KyoraGold
    2 -> Color(0xFFC0C7D4)
    3 -> Color(0xFFCD7F32)
    else -> KyoraPrimary
}

/** Format angka ala Indonesia: 1234567 → "1.234.567". */
private fun formatRupiah(nilai: Long): String =
    java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID")).format(nilai)
