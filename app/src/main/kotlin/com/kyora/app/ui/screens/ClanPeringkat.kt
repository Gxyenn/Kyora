package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanLeaderboardItem
import com.kyora.app.data.ClanSeasonInfo
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary

/** Papan peringkat clan — tab "Clan" di [LeaderboardScreen]. */
@Composable
internal fun PapanClan(
    api: ClanApi,
    onSelectClan: (String) -> Unit,
) {
    var metric by remember { mutableStateOf("xp") }
    var period by remember { mutableStateOf("all") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var season by remember { mutableStateOf<ClanSeasonInfo?>(null) }
    var items by remember { mutableStateOf<List<ClanLeaderboardItem>>(emptyList()) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(metric, period, reloadKey) {
        loading = true
        error = null
        api.getSeasons().onSuccess { season = it }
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
        contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        season?.let { s ->
            item {
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(KyoraPrimary.copy(alpha = 0.14f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(ClanIcons.LeaderboardPodiumActive, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text("Berakhir: ${s.endsAt.take(10)}", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("xp" to "XP", "level" to "Level", "activity" to "Aktivitas").forEach { (k, label) ->
                    val aktif = metric == k
                    Text(
                        label,
                        color = if (aktif) Color.White else KyoraMutedForeground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (aktif) KyoraAksiIsi else KyoraCard)
                            .kyoraClickable { metric = k }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        if (metric != "level") item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("weekly" to "Mingguan", "monthly" to "Bulanan", "all" to "Semua").forEach { (k, label) ->
                    val aktif = period == k
                    Text(
                        label,
                        color = if (aktif) KyoraPrimary else KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (aktif) KyoraPrimary.copy(alpha = 0.18f) else KyoraCard)
                            .kyoraClickable { period = k }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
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
            else -> {
                item(key = "podium-clan") {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        BannerTiga(
                            label = "CLAN",
                            aksen = KyoraPrimary,
                            baris = items.map {
                                BarisPapan(
                                    it.rank, it.name, it.logoUrl,
                                    nilaiClan(metric, it), "${it.memberCount} anggota",
                                    warnaPeringkat(it.rank),
                                )
                            },
                        )
                    }
                }
                items(items, key = { it.clanId }) { row -> KartuClan(row, nilaiClan(metric, row)) { onSelectClan(row.clanId) } }
            }
        }
    }
}

private fun nilaiClan(metric: String, c: ClanLeaderboardItem): String = when (metric) {
    "level" -> "Lv.${c.level}"
    "activity" -> "${formatRupiah(c.score)} aktivitas"
    else -> "${formatRupiah(c.score)} XP"
}

@Composable
private fun KartuClan(row: ClanLeaderboardItem, nilai: String, onClick: () -> Unit) {
    val atas = row.rank <= 3
    val aksen = warnaPeringkat(row.rank)
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(if (atas) aksen.copy(alpha = 0.18f) else KyoraCard, KyoraCard, KyoraCard)))
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LencanaPeringkat(row.rank, ukuran = 32.dp)
        Spacer(Modifier.width(10.dp))
        EmblemClan(row.logoUrl, row.tag, warnaClan(row.clanId), 46.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(row.name, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("[${row.tag}] · Lv.${row.level} · ${row.memberCount} anggota", color = KyoraMutedForeground, fontSize = 11.5.sp, maxLines = 1)
        }
        Spacer(Modifier.width(8.dp))
        Text(nilai, color = if (atas) aksen else KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}
