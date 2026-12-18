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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import com.kyora.app.data.ClanSummary
import com.kyora.app.data.LencanaClan
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

private val WARNA_BANNER_CLAN = Color(0xFF38BDF8)

/** Papan peringkat clan di Leaderboard — satu daftar gabungan tanpa Season, lengkap dengan bar Clan Kamu. */
@Composable
internal fun PapanClan(
    api: ClanApi,
    onSelectClan: (String) -> Unit,
) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<ClanLeaderboardItem>>(emptyList()) }
    var clanSaya by remember { mutableStateOf<ClanSummary?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        coroutineScope {
            val dLb = async { api.getLeaderboard("xp", "all") }
            val dMe = async { api.getMyClan() }
            dMe.await().onSuccess { clanSaya = it.clan }
            dLb.await().onSuccess {
                items = it
                loading = false
            }.onFailure {
                error = it.message?.takeIf { m -> m.isNotBlank() && !m.contains("belum siap", ignoreCase = true) }
                    ?: "Peringkat clan belum bisa dimuat. Coba lagi sebentar lagi."
                loading = false
            }
        }
    }

    val urut = remember(items) { items.sortedBy { it.rank } }
    val topTiga = remember(urut) { urut.take(3) }
    val sisaDaftar = remember(urut, topTiga) {
        val idBanner = topTiga.mapTo(HashSet()) { it.clanId }
        urut.filter { it.clanId !in idBanner }
    }
    val myClan = clanSaya
    val myRank = remember(urut, myClan) {
        if (myClan == null) null else urut.firstOrNull { it.clanId == myClan.id }?.rank
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = if (myClan != null) 96.dp else 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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
                        subtitle = "Belum ada clan yang masuk papan peringkat saat ini.",
                    )
                }
                else -> {
                    // Banner TOP 3 clan (podium + badge clan beranimasi) — sama gayanya dengan banner Level & Giveaway.
                    item(key = "banner-clan") {
                        BannerTiga(
                            label = "CLAN",
                            aksen = WARNA_BANNER_CLAN,
                            baris = topTiga.map {
                                BarisPapan(
                                    rank = it.rank,
                                    nama = it.name,
                                    avatar = it.logoUrl,
                                    nilai = "Lv.${it.level}",
                                    keterangan = "${it.memberCount} anggota",
                                    aksen = warnaPeringkat(it.rank),
                                    lencanaClan = LencanaClan(
                                        tag = it.tag,
                                        tier = tierDariLevel(it.level),
                                        warnaHex = it.equippedColorHex,
                                        emblem = it.equippedEmblemIcon,
                                    ),
                                    onClick = { onSelectClan(it.clanId) },
                                )
                            },
                        )
                    }
                    // Hanya tampilkan peringkat 4 ke bawah agar tidak duplikat dengan 1-2-3 di banner atas.
                    items(sisaDaftar, key = { it.clanId }) { row ->
                        BarisClanPeringkat(
                            peringkat = row.rank,
                            logoUrl = row.logoUrl,
                            bannerUrl = row.bannerUrl,
                            equippedColorHex = row.equippedColorHex,
                            equippedEmblemIcon = row.equippedEmblemIcon,
                            tag = row.tag,
                            nama = row.name,
                            sub = "${row.memberCount} anggota · ${formatRupiah(row.totalXp)} EXP",
                            teksAksen = "",
                            level = row.level,
                            aksenId = row.clanId,
                            onClick = { onSelectClan(row.clanId) },
                        )
                    }
                }
            }
        }

        // Bar mengambang bawah untuk posisi Clan Kamu (persis referensi foto).
        if (myClan != null) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                KyoraPrimary.copy(alpha = 0.38f),
                                Color(0xEE1E1A36),
                            ),
                        ),
                    )
                    .kyoraClickable { onSelectClan(myClan.id) }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    myRank?.let { "#$it" } ?: "★",
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.width(30.dp),
                )
                LencanaClanBadge(
                    tag = myClan.tag,
                    tier = tierDariLevel(myClan.level),
                    level = myClan.level,
                    warnaHex = myClan.equippedColorHex,
                    emblem = myClan.equippedEmblemIcon,
                    tinggi = 33.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Clan kamu · ${myClan.name}",
                        color = KyoraForeground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Lv ${myClan.level}",
                            color = KyoraGold,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            " · ${namaTingkatLevelClan(myClan.level)}",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                        )
                    }
                }
                Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraForeground, modifier = Modifier.size(18.dp))
            }
        }
    }
}
