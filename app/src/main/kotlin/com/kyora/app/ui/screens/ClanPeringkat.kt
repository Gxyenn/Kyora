package com.kyora.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanLeaderboardItem
import com.kyora.app.data.ClanSeasonInfo
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground

/** Papan peringkat clan — tab "Peringkat" di hub Clan. */
@Composable
internal fun PapanClan(
    api: ClanApi,
    onSelectClan: (String) -> Unit,
) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var season by remember { mutableStateOf<ClanSeasonInfo?>(null) }
    var items by remember { mutableStateOf<List<ClanLeaderboardItem>>(emptyList()) }
    var metric by remember { mutableStateOf("xp") }
    var period by remember { mutableStateOf("all") }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        api.getSeasons().onSuccess { season = it }
    }

    LaunchedEffect(metric, period, reloadKey) {
        loading = true
        error = null
        api.getLeaderboard(metric, period).onSuccess {
            items = it
            loading = false
        }.onFailure {
            error = it.message ?: "Gagal memuat leaderboard."
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        season?.let { s ->
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .bannerKacaClan(RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(ClanIcons.LeaderboardPodiumActive, contentDescription = null, tint = ClanUngu, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text("Berakhir: ${s.endsAt.take(10)}", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "Semua", "weekly" to "Mingguan", "monthly" to "Bulanan").forEach { (k, label) ->
                        ChipPilih(label, period == k) { period = k }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("xp" to "EXP", "level" to "Level", "activity" to "Aktivitas").forEach { (k, label) ->
                        ChipPilih(label, metric == k) { metric = k }
                    }
                }
            }
        }

        when {
            loading -> item { ClanSkeletonList(5) }
            error != null -> item {
                ClanStateCard(
                    icon = ClanIcons.LeaderboardPodium,
                    title = "Leaderboard Gagal Dimuat",
                    subtitle = error ?: "Terjadi kesalahan.",
                    actionLabel = "Coba Lagi",
                    onAction = { reloadKey++ },
                )
            }
            items.isEmpty() -> item {
                ClanStateCard(
                    icon = ClanIcons.LeaderboardPodium,
                    title = "Belum Ada Peringkat",
                    subtitle = "Belum ada clan yang masuk papan peringkat pada periode ini.",
                )
            }
            else -> items(items, key = { it.clanId }) { row ->
                val aksenTeks = when (metric) {
                    "level" -> "Lv ${row.level} · ${formatRupiah(row.totalXp)} EXP"
                    "activity" -> "${formatRupiah(row.score)} aktivitas"
                    else -> "${formatRupiah(row.score)} EXP"
                }
                BarisClanPeringkat(
                    peringkat = row.rank,
                    logoUrl = row.logoUrl,
                    tag = row.tag,
                    nama = row.name,
                    sub = "Lv ${row.level} · ${row.memberCount} anggota",
                    teksAksen = aksenTeks,
                    level = row.level,
                    aksenId = row.clanId,
                    onClick = { onSelectClan(row.clanId) },
                )
            }
        }
    }
}
