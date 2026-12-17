package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.ClanActivityItem
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanContributionInfo
import com.kyora.app.data.ClanDailyRewardStatus
import com.kyora.app.data.ClanDonationRow
import com.kyora.app.data.ClanLevelData
import com.kyora.app.data.ClanMeData
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ClanProfileData
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.components.warnaKolomPopup
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

/** 411442 → "411,4K", 6581170 → "6,6M". */
internal fun ringkasAngka(n: Long): String {
    val id = Locale("id", "ID")
    return when {
        n >= 1_000_000 -> String.format(id, "%.1fM", n / 1_000_000.0)
        n >= 10_000 -> String.format(id, "%.1fK", n / 1_000.0)
        else -> String.format(id, "%,d", n)
    }
}

/**
 * Beranda clan sendiri: header hero (logo ring, tag glow, stat, progress), pintasan fitur,
 * kas & donasi, pengumuman, dan aktivitas terbaru.
 */
@Composable
internal fun ClanSayaBeranda(
    api: ClanApi,
    myData: ClanMeData,
    refreshKey: Int,
    onOpenProfile: (String) -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenKelola: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenPeringkat: () -> Unit,
    onChanged: () -> Unit,
) {
    val clan = myData.clan ?: return
    val clanId = clan.id
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var profil by remember(clanId) { mutableStateOf<ClanProfileData?>(null) }
    var harian by remember(clanId) { mutableStateOf<ClanDailyRewardStatus?>(null) }
    var donasi by remember(clanId) { mutableStateOf<List<ClanDonationRow>>(emptyList()) }
    var aktivitas by remember(clanId) { mutableStateOf<List<ClanActivityItem>>(emptyList()) }
    var anggota by remember(clanId) { mutableStateOf<List<ClanMemberItem>>(emptyList()) }
    var kontribusi by remember(clanId) { mutableStateOf<Map<String, ClanContributionInfo>>(emptyMap()) }
    var memuat by remember(clanId) { mutableStateOf(true) }
    var galat by remember(clanId) { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var bukaDonasi by remember { mutableStateOf(false) }
    var bukaGacha by remember { mutableStateOf(false) }
    var pengumumanPenuh by remember { mutableStateOf(false) }
    var aksiMember by remember { mutableStateOf<ClanMemberItem?>(null) }
    var mengklaim by remember { mutableStateOf(false) }

    LaunchedEffect(clanId, refreshKey, reload) {
        galat = null
        coroutineScope {
            val dProfil = async { api.getClanProfile(clanId) }
            val dHarian = async { api.getDailyReward(clanId) }
            val dDonasi = async { api.getDonations(clanId, "") }
            val dAktivitas = async { api.getActivity(clanId) }
            val dKontribusi = async { api.getContributionsInfo(clanId) }
            val dAnggota = async {
                val semua = mutableListOf<ClanMemberItem>()
                var kursor: String? = null
                do {
                    val hal = api.getMembers(clanId, kursor).getOrNull() ?: break
                    semua += hal.items
                    kursor = hal.nextCursor
                } while (kursor != null)
                semua.distinctBy { it.userId }
            }
            dProfil.await().onSuccess { profil = it }.onFailure { galat = it.message }
            dHarian.await().onSuccess { harian = it }
            dDonasi.await().onSuccess { donasi = it.items }
            dAktivitas.await().onSuccess { aktivitas = it }
            dKontribusi.await().onSuccess { kontribusi = it }
            anggota = dAnggota.await()
        }
        memuat = false
    }

    val totalHariIni = donasi.sumOf { it.todayDonated }
    val totalTarget = donasi.sumOf { it.targetKyrstal }
    val targetPct = harian?.dailyTargetPct ?: 0
    val adaTarget = targetPct > 0 && totalTarget > 0
    val bisaKelola = myData.role == "leader" || myData.role == "vice" ||
        myData.role == "admiral" || myData.role == "officer"
    val bisaGacha = myData.role == "leader" || myData.role == "vice"
    val level = profil?.progression?.level ?: 1
    val xpLabel = if (level >= 50) {
        "Level maksimum tercapai"
    } else {
        "${formatRupiah(profil?.progression?.xp ?: 0L)} / ${formatRupiah(profil?.progression?.nextLevelXp ?: 0L)} EXP ke Lv ${level + 1}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            val clanTampil = (profil?.clan ?: clan).copy(memberCount = profil?.memberCount ?: clan.memberCount)
            HeroClanCard(
                clan = clanTampil,
                level = level,
                progress = profil?.progression?.progress ?: 0f,
                xpLabel = xpLabel,
                weeklyXp = profil?.weeklyXp ?: 0L,
                weeklyRank = profil?.weeklyRank,
                badgeTier = profil?.badgeTier ?: tierDariLevel(level),
                topContributors = profil?.topContributors.orEmpty(),
                onClick = { onOpenDetail(clanId) },
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ShortcutClan("Donasi", ClanIcons.WalletHexActive, Modifier.weight(1f)) { bukaDonasi = true }
                ShortcutClan("Gacha", ClanIcons.CosmeticBadge, Modifier.weight(1f)) { bukaGacha = true }
                ShortcutClan(if (bisaKelola) "Kelola" else "Menu", ClanIcons.LevelOrbit, Modifier.weight(1f), onOpenKelola)
            }
        }

        harian?.let { st ->
            item {
                Kartu {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(
                                if (st.claimed) KyoraSuccess.copy(alpha = 0.14f) else KyoraGold.copy(alpha = 0.16f),
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                ClanIcons.DailyArc,
                                contentDescription = null,
                                tint = if (st.claimed) KyoraSuccess else KyoraGold,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Hadiah Harian Clan", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (st.claimed) "Sudah diklaim hari ini · Grade ${angkaRomawi(st.grade)}"
                                else "+${formatRupiah(st.rewardKyrstal)} Kyrstal · +${formatRupiah(st.rewardXp)} XP",
                                color = KyoraMutedForeground,
                                fontSize = 11.sp,
                            )
                        }
                        if (st.claimed) {
                            Text(
                                "Terklaim",
                                color = KyoraSuccess,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(KyoraSuccess.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        } else {
                            TombolKecil(if (mengklaim) "…" else "Klaim", KyoraGold, Color(0xFF1A1426)) {
                                if (mengklaim) return@TombolKecil
                                mengklaim = true
                                scope.launch {
                                    api.claimDailyReward(clanId)
                                        .onSuccess {
                                            Toast.makeText(ctx, "Hadiah harian +${st.rewardKyrstal} Kyrstal diklaim!", Toast.LENGTH_SHORT).show()
                                            reload++; onChanged()
                                        }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal klaim", Toast.LENGTH_LONG).show() }
                                    mengklaim = false
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daftar anggota tepat di bawah banner clan.
        item {
            val onlineCount = anggota.count { it.online }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Anggota Clan", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    "${anggota.size}/${clan.maxMembers}" + if (onlineCount > 0) " · $onlineCount online" else "",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                )
            }
        }
        if (memuat) {
            item { ClanSkeletonList(3) }
        } else if (anggota.isEmpty()) {
            item {
                Text(
                    "Belum ada anggota.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
            }
        } else {
            val urut = anggota.sortedWith(
                compareByDescending<ClanMemberItem> { peringkatJabatan(it.role) }
                    .thenByDescending { kontribusi[it.userId]?.weeklyXp ?: 0L }
                    .thenByDescending { kontribusi[it.userId]?.totalXp ?: 0L }
                    .thenBy { it.joinedAt },
            )
            items(urut, key = { "anggota-${it.userId}" }) { m ->
                val k = kontribusi[m.userId]
                BarisAnggotaClan(
                    member = m,
                    weeklyXp = k?.weeklyXp ?: 0L,
                    totalXp = k?.totalXp ?: 0L,
                    onClick = { aksiMember = m },
                )
            }
        }

        item {
            Kartu {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(KyoraGold.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = KyoraGold, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Saldo kas clan", color = KyoraMutedForeground, fontSize = 11.sp)
                        Text(
                            "${formatRupiah(profil?.wallet?.balance ?: 0L)} Kyrstal",
                            color = KyoraForeground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    if (myData.pendingRequestsCount > 0) {
                        Text(
                            "${myData.pendingRequestsCount} permintaan",
                            color = KyoraGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(KyoraGold.copy(alpha = 0.16f))
                                .kyoraClickable(onClick = onOpenKelola).padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                galat?.let {
                    Text(
                        "$it · Ketuk untuk muat ulang",
                        color = KyoraGold,
                        fontSize = 11.5.sp,
                        modifier = Modifier.kyoraClickable { reload++ },
                    )
                }
            }
        }

        item {
            Kartu {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Donasi hari ini", color = KyoraMutedForeground, fontSize = 11.5.sp)
                        Text(
                            if (adaTarget) "${formatRupiah(totalHariIni)} / ${formatRupiah(totalTarget)} Kyrstal"
                            else "${formatRupiah(totalHariIni)} Kyrstal",
                            color = KyoraForeground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    if (adaTarget) {
                        Text(
                            if (totalHariIni >= totalTarget) "Target tercapai" else "Target $targetPct%",
                            color = if (totalHariIni >= totalTarget) KyoraSuccess else KyoraGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (adaTarget) {
                    Bilah(totalHariIni.toFloat() / totalTarget.coerceAtLeast(1L), KyoraPrimary, 6.dp)
                }
                Text(
                    "Batas donasi harianmu: ${harian?.todayDonated ?: 0}/${harian?.dailyLimit ?: 100} Kyrstal",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                )
            }
        }

        if (clan.bulletinText.isNotBlank()) {
            item {
                Kartu {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ClanIcons.AnnouncementMegaphone, contentDescription = null, tint = KyoraGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (clan.bulletinPinned) "PENGUMUMAN" else "PAPAN PENGUMUMAN",
                            color = KyoraGold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                        )
                    }
                    Text(
                        clan.bulletinText,
                        color = KyoraForeground,
                        fontSize = 12.5.sp,
                        maxLines = if (pengumumanPenuh) Int.MAX_VALUE else 6,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().kyoraClickable { pengumumanPenuh = !pengumumanPenuh },
                    )
                }
            }
        }

        item {
            Kartu {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(ClanIcons.ActivityPulse, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aktivitas Terbaru", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                if (memuat) {
                    Text("Memuat aktivitas…", color = KyoraMutedForeground, fontSize = 11.5.sp)
                } else if (aktivitas.isEmpty()) {
                    Text("Belum ada aktivitas clan.", color = KyoraMutedForeground, fontSize = 11.5.sp)
                } else {
                    aktivitas.take(4).forEach { a ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 5.dp).size(6.dp).clip(CircleShape).background(KyoraPrimary))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.summary, color = KyoraForeground, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${a.actorName ?: "Sistem"} · ${waktuRelatifIso(a.createdAt)}",
                                    color = KyoraMutedForeground,
                                    fontSize = 10.5.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (bukaDonasi) {
        DonasiDialog(
            api = api,
            clanId = clanId,
            status = harian,
            onDismiss = { bukaDonasi = false },
            onDone = { reload++; onChanged() },
        )
    }
    if (bukaGacha) {
        KyoraSheet(onDismiss = { bukaGacha = false }, permukaanKaca = true, tinggiMaks = 0.82f) {
            SheetHeader("Gacha Item Clan", "Saldo kas ${formatRupiah(profil?.wallet?.balance ?: 0L)} Kyrstal", ClanIcons.CosmeticBadge)
            GachaClanContent(
                api = api,
                clanId = clanId,
                canManage = bisaGacha,
                walletBalance = profil?.wallet?.balance ?: 0L,
                onChanged = { reload++; onChanged() },
            )
        }
    }
    aksiMember?.let { m ->
        SheetAksiAnggota(
            api = api,
            clanId = clanId,
            myData = myData,
            m = m,
            kontribusiDonasi = kontribusi[m.userId]?.totalDonated ?: 0L,
            onDismiss = { aksiMember = null },
            onOpenProfile = onOpenProfile,
            onChanged = { reload++; onChanged() },
        )
    }
    @Suppress("UNUSED_EXPRESSION")
    run { onOpenProfile; onOpenChat; onOpenPeringkat }
}

/** Tab Level clan: daftar tingkat dari konstanta backend + status tercapai. */
@Composable
internal fun ClanLevelTab(
    api: ClanApi,
    clanId: String,
    refreshKey: Int,
) {
    var memuat by remember(clanId) { mutableStateOf(true) }
    var galat by remember(clanId) { mutableStateOf<String?>(null) }
    var data by remember(clanId) { mutableStateOf<ClanLevelData?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(clanId, refreshKey, reload) {
        memuat = true
        galat = null
        api.getLevels(clanId).onSuccess { data = it; memuat = false }
            .onFailure { galat = it.message ?: "Gagal memuat tingkat clan."; memuat = false }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            memuat -> item { ClanSkeletonList(4) }
            galat != null || data == null -> item {
                ClanStateCard(
                    icon = ClanIcons.LevelOrbit,
                    title = "Tingkat Gagal Dimuat",
                    subtitle = galat ?: "Terjadi kesalahan.",
                    actionLabel = "Coba Lagi",
                    onAction = { reload++ },
                )
            }
            else -> {
                val d = data!!
                item {
                    BannerInfoClan(
                        "EXP clan berasal dari donasi anggota (1 Kyrstal = 10 XP, sebelum bonus). Tiap tingkat menaikkan syarat XP, kapasitas anggota mengikuti pengaturan clan, dan kuota wakil mengikuti aturan role server.",
                    )
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Level saat ini", color = KyoraMutedForeground, fontSize = 11.sp)
                            Text("Lv ${d.currentLevel} · ${d.badgeLabel}", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Black)
                            Text(
                                "${formatRupiah(d.xp)} EXP · maks ${d.maxMembers} anggota · kuota wakil dari server",
                                color = KyoraMutedForeground,
                                fontSize = 11.sp,
                            )
                        }
                        TagBadgeGlow(d.badgeLabel, warnaTierClan(d.badgeTier))
                    }
                }
                d.groups.forEach { g ->
                    item(key = "grup-${g.badgeTier}") {
                        Text(
                            g.label,
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(g.levels, key = { "lv-${it.level}" }) { lv ->
                        KartuLevelClan(lv)
                    }
                }
            }
        }
    }
}

/** Tab Anggota: avatar ber-glow, nama, role berwarna, kontribusi XP nyata. */
@Composable
internal fun ClanAnggotaTab(
    api: ClanApi,
    clanId: String,
    myData: ClanMeData,
    refreshKey: Int,
    onOpenProfile: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var memuat by remember(clanId) { mutableStateOf(true) }
    var galat by remember(clanId) { mutableStateOf<String?>(null) }
    var anggota by remember(clanId) { mutableStateOf<List<ClanMemberItem>>(emptyList()) }
    var kontribusi by remember(clanId) { mutableStateOf<Map<String, ClanContributionInfo>>(emptyMap()) }
    var cari by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var aksiMember by remember { mutableStateOf<ClanMemberItem?>(null) }

    LaunchedEffect(clanId, refreshKey, reload) {
        memuat = true
        galat = null
        api.getContributionsInfo(clanId).onSuccess { kontribusi = it }
        val semua = mutableListOf<ClanMemberItem>()
        var cursor: String? = null
        do {
            val hal = api.getMembers(clanId, cursor).onFailure {
                galat = it.message ?: "Gagal memuat anggota."
            }.getOrNull() ?: break
            semua += hal.items
            anggota = semua.distinctBy { it.userId }
            cursor = hal.nextCursor
        } while (cursor != null)
        memuat = false
    }

    val kata = cari.trim()
    val daftar = anggota.filter {
        kata.isEmpty() || it.name.contains(kata, true) || (it.username ?: "").contains(kata, true)
    }.sortedWith(
        compareByDescending<ClanMemberItem> { peringkatJabatan(it.role) }
            .thenByDescending { kontribusi[it.userId]?.weeklyXp ?: 0L }
            .thenByDescending { kontribusi[it.userId]?.totalXp ?: 0L }
            .thenBy { it.joinedAt },
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            OutlinedTextField(
                value = cari,
                onValueChange = { cari = it },
                placeholder = { Text("Cari anggota...", color = KyoraMutedForeground, fontSize = 13.sp) },
                singleLine = true,
                colors = warnaKolomPopup(),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        when {
            memuat -> item { ClanSkeletonList(4) }
            galat != null -> item {
                ClanStateCard(
                    icon = ClanIcons.ClanCrest,
                    title = "Anggota Gagal Dimuat",
                    subtitle = galat ?: "Terjadi kesalahan.",
                    actionLabel = "Coba Lagi",
                    onAction = { reload++ },
                )
            }
            daftar.isEmpty() -> item {
                Text(
                    if (kata.isBlank()) "Belum ada anggota." else "Tidak ada anggota yang cocok.",
                    color = KyoraMutedForeground,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            }
            else -> items(daftar, key = { it.userId }) { m ->
                val k = kontribusi[m.userId]
                BarisAnggotaClan(
                    member = m,
                    weeklyXp = k?.weeklyXp ?: 0L,
                    totalXp = k?.totalXp ?: 0L,
                    onClick = { aksiMember = m },
                )
            }
        }
    }

    aksiMember?.let { m ->
        SheetAksiAnggota(
            api = api,
            clanId = clanId,
            myData = myData,
            m = m,
            kontribusiDonasi = kontribusi[m.userId]?.totalDonated ?: 0L,
            onDismiss = { aksiMember = null },
            onOpenProfile = onOpenProfile,
            onChanged = { reload++; onChanged() },
        )
    }
}

@Composable
private fun Kartu(isi: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ClanKaca)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { isi() }
}

@Composable
private fun Bilah(fraksi: Float, warna: Color, tinggi: Dp) {
    Box(Modifier.fillMaxWidth().height(tinggi).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f))) {
        Box(Modifier.fillMaxWidth(fraksi.coerceIn(0f, 1f)).fillMaxHeight().background(warna))
    }
}

@Composable
private fun ShortcutClan(label: String, ikon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(76.dp).clip(RoundedCornerShape(18.dp)).background(ClanKaca)
            .kyoraClickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(ikon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
