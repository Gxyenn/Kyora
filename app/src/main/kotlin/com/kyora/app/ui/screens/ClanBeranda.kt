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
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanDailyRewardStatus
import com.kyora.app.data.ClanDonationRow
import com.kyora.app.data.ClanMeData
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ClanNotificationItem
import com.kyora.app.data.ClanProfileData
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.components.warnaKolomPopup
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.RoleBadgeChip
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.launch
import java.util.Locale

/** 411442 → "411,4K", 6581170 → "6,6M". */
private fun ringkasAngka(n: Long): String {
    val id = Locale("id", "ID")
    return when {
        n >= 1_000_000 -> String.format(id, "%.1fM", n / 1_000_000.0)
        n >= 10_000 -> String.format(id, "%.1fK", n / 1_000.0)
        else -> String.format(id, "%,d", n)
    }
}

/**
 * Beranda untuk akun yang SUDAH punya clan: hanya clan sendiri (tanpa daftar/pencarian clan lain;
 * clan lain dilihat lewat leaderboard).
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
    onOpenHall: () -> Unit,
    onOpenPeringkat: () -> Unit,
    onChanged: () -> Unit,
) {
    val clan = myData.clan ?: return
    val clanId = clan.id
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var profil by remember(clanId) { mutableStateOf<ClanProfileData?>(null) }
    var harian by remember(clanId) { mutableStateOf<ClanDailyRewardStatus?>(null) }
    var peringkat by remember(clanId) { mutableStateOf<Int?>(null) }
    var anggota by remember(clanId) { mutableStateOf<List<ClanMemberItem>>(emptyList()) }
    var kontribusi by remember(clanId) { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var donasi by remember(clanId) { mutableStateOf<List<ClanDonationRow>>(emptyList()) }
    var targetPct by remember(clanId) { mutableIntStateOf(0) }
    var memuat by remember(clanId) { mutableStateOf(true) }
    var galat by remember(clanId) { mutableStateOf<String?>(null) }
    var notifs by remember(clanId) { mutableStateOf<List<ClanNotificationItem>>(emptyList()) }
    var belumDibaca by remember(clanId) { mutableIntStateOf(0) }
    var reload by remember { mutableIntStateOf(0) }

    var tabDonasi by remember { mutableStateOf(false) }
    var cari by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }
    var urutAnggota by remember { mutableStateOf("role") }
    var urutDonasi by remember { mutableStateOf("hari") }
    var aksiMember by remember { mutableStateOf<ClanMemberItem?>(null) }
    var bukaDonasi by remember { mutableStateOf(false) }
    var bukaGacha by remember { mutableStateOf(false) }
    var bukaBadge by remember { mutableStateOf(false) }
    var pengumumanPenuh by remember { mutableStateOf(false) }

    LaunchedEffect(clanId, refreshKey, reload) {
        galat = null
        api.getClanProfile(clanId).onSuccess { profil = it }.onFailure { galat = it.message }
        api.getDailyReward(clanId).onSuccess { harian = it }
        api.getLeaderboard("level", "all").onSuccess { list ->
            peringkat = list.firstOrNull { it.clanId == clanId }?.rank
        }
        api.getContributions(clanId).onSuccess { kontribusi = it }
        api.getDonations(clanId, "").onSuccess {
            donasi = it.items
            targetPct = it.dailyTargetPct
        }
        api.getNotifications().onSuccess { (list, unread) ->
            notifs = list
            belumDibaca = unread
        }
        // Anggota dipaginasi server (50 per halaman).
        val semua = mutableListOf<ClanMemberItem>()
        var cursor: String? = null
        do {
            val hal = api.getMembers(clanId, cursor).onFailure { galat = it.message }.getOrNull() ?: break
            semua += hal.items
            anggota = semua.distinctBy { it.userId }
            cursor = hal.nextCursor
            memuat = false
        } while (cursor != null)
        memuat = false
    }

    val donasiPerUser = donasi.associateBy { it.userId }
    val kata = cari.trim()
    fun cocok(nama: String, username: String?) =
        kata.isEmpty() || nama.contains(kata, true) || (username ?: "").contains(kata, true)

    val daftarAnggota = anggota.filter { cocok(it.name, it.username) }.let { list ->
        when (urutAnggota) {
            "donasi" -> list.sortedByDescending { donasiPerUser[it.userId]?.totalDonated ?: 0L }
            "level" -> list.sortedByDescending { it.level }
            "gabung" -> list.sortedBy { it.joinedAt }
            else -> list.sortedByDescending { peringkatJabatan(it.role) }
        }
    }
    val daftarDonasi = donasi.filter {
        cocok(it.name, it.username) && when (filter) {
            "belum_donasi" -> it.todayDonated <= 0
            "belum_target" -> !it.targetMet
            else -> true
        }
    }.sortedByDescending {
        when (urutDonasi) {
            "minggu" -> it.weekDonated
            "total" -> it.totalDonated
            else -> it.todayDonated
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            val pr = profil?.progression
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    clan.name,
                    color = KyoraForeground,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.kyoraClickable { onOpenDetail(clanId) },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmblemClan(clan.logoUrl, clan.tag, warnaClan(clanId), 56.dp)
                    Spacer(Modifier.width(10.dp))
                    Pil(clan.tag, warnaClan(clanId), 14f)
                    Spacer(Modifier.width(8.dp))
                    Pil("LEVEL ${pr?.level ?: "…"}", KyoraPrimary, 12f) { bukaBadge = true }
                    Spacer(Modifier.weight(1f))
                    Pil("Kelola", KyoraSecondary, 11.5f, onClick = onOpenKelola)
                }
                if (pr != null) {
                    Row {
                        Text(
                            "Badge ${labelTier(profil?.badgeTier ?: "bulat")}",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${ringkasAngka(pr.xp)} / ${ringkasAngka(pr.nextLevelXp)} XP",
                            color = KyoraForeground,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Bilah(pr.progress, KyoraPrimary, 8.dp)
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
                Row {
                    Statistik("${profil?.memberCount ?: clan.memberCount}/${clan.maxMembers}", "Anggota", Modifier.weight(1f))
                    Statistik(peringkat?.let { "#$it" } ?: "—", "Peringkat", Modifier.weight(1f))
                    Statistik(profil?.let { ringkasAngka(it.wallet.balance) } ?: "…", "Treasury", Modifier.weight(1f))
                }
                if (myData.pendingRequestsCount > 0) {
                    Text(
                        "${myData.pendingRequestsCount} permintaan bergabung menunggu",
                        color = KyoraGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().kyoraClickable(onClick = onOpenKelola),
                    )
                }
            }
        }

        harian?.let { d ->
            item {
                Kartu {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Donasi kamu hari ini", color = KyoraMutedForeground, fontSize = 12.sp)
                            Text(
                                "${d.todayDonated} / ${d.dailyLimit} Kyrstal",
                                color = KyoraForeground,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        TombolKecil("Donasi", KyoraAksiIsi) { bukaDonasi = true }
                    }
                    Bilah(d.todayDonated.toFloat() / d.dailyLimit.coerceAtLeast(1), KyoraPrimary, 7.dp)
                    if (d.dailyTargetPct > 0) {
                        Text(
                            if (d.targetMet) "Target ${d.dailyTargetPct}% (${d.targetKyrstal}) tercapai"
                            else "Target ${d.dailyTargetPct}% (${d.targetKyrstal}) · kurang ${(d.targetKyrstal - d.todayDonated).coerceAtLeast(0)} lagi",
                            color = if (d.targetMet) KyoraSuccess else KyoraGold,
                            fontSize = 11.5.sp,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PilGrade(d.grade)
                        Spacer(Modifier.width(10.dp))
                        val berikut = d.nextGradeThreshold
                        val awal = 50L * d.grade * d.grade
                        val frac = if (berikut != null && berikut > awal) (d.totalDonated - awal).toFloat() / (berikut - awal) else 1f
                        Box(Modifier.weight(1f)) { Bilah(frac, KyoraGold, 6.dp) }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (berikut != null) "${ringkasAngka((berikut - d.totalDonated).coerceAtLeast(0))} lagi" else "Maks",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ClanIcons.DailyArc, contentDescription = null, tint = KyoraGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Klaim harian · ${d.rewardKyrstal} Kyrstal", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Grade +${d.gradeBonusPct}% · Role +${d.roleBonusPct}%", color = KyoraMutedForeground, fontSize = 11.sp)
                        }
                        TombolKecil(
                            if (d.claimed) "Diklaim" else "Klaim",
                            if (d.claimed) KyoraSecondary else KyoraGold.copy(alpha = 0.22f),
                            if (d.claimed) KyoraMutedForeground else KyoraGold,
                        ) {
                            if (!d.claimed) scope.launch {
                                api.claimDailyReward(clanId)
                                    .onSuccess { Toast.makeText(ctx, "Hadiah harian diklaim!", Toast.LENGTH_SHORT).show(); reload++ }
                                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                            }
                        }
                    }
                }
            }
        }

        item {
            Kartu {
                Row {
                    MenuClan("Chat", ClanIcons.ClanChat, Modifier.weight(1f), onOpenChat)
                    MenuClan("Hall", ClanIcons.ClanCrestActive, Modifier.weight(1f), onOpenHall)
                    MenuClan("Gacha", ClanIcons.CosmeticBadge, Modifier.weight(1f)) { bukaGacha = true }
                    MenuClan("Peringkat", ClanIcons.LeaderboardPodium, Modifier.weight(1f), onOpenPeringkat)
                }
            }
        }

        if (clan.bulletinText.isNotBlank()) {
            item {
                Kartu {
                    Text(
                        if (clan.bulletinPinned) "PENGUMUMAN DISEMATKAN" else "PENGUMUMAN",
                        color = KyoraGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        clan.bulletinText,
                        color = KyoraForeground,
                        fontSize = 12.5.sp,
                        maxLines = if (pengumumanPenuh) Int.MAX_VALUE else 8,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().kyoraClickable { pengumumanPenuh = !pengumumanPenuh },
                    )
                }
            }
        }

        if (belumDibaca > 0) {
            item {
                Kartu {
                    Row {
                        Text("Notifikasi ($belumDibaca baru)", color = KyoraPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            "Tandai dibaca",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            modifier = Modifier.kyoraClickable { scope.launch { api.markNotificationsRead().onSuccess { reload++ } } },
                        )
                    }
                    notifs.filter { it.readAt == null }.take(3).forEach { n ->
                        Text("${n.title} · ${n.body}", color = KyoraForeground, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(KyoraCard).padding(4.dp),
                ) {
                    Segmen("Anggota", !tabDonasi, Modifier.weight(1f)) { tabDonasi = false }
                    Segmen("Donasi", tabDonasi, Modifier.weight(1f)) { tabDonasi = true }
                }
                if (tabDonasi) {
                    val harianKu = harian
                    Kartu {
                        Row {
                            Statistik("${donasi.count { it.todayDonated > 0 }}/${donasi.size}", "Donatur hari ini", Modifier.weight(1f))
                            Statistik(ringkasAngka(donasi.sumOf { it.todayDonated }), "Kyrstal hari ini", Modifier.weight(1f))
                            Statistik("${harianKu?.todayDonated ?: 0}/${harianKu?.dailyLimit ?: 0}", "Donasi kamu", Modifier.weight(1f))
                        }
                        if (targetPct > 0) {
                            Text(
                                "Target $targetPct% · ${donasi.count { it.targetMet }} memenuhi",
                                color = KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = cari,
                    onValueChange = { cari = it },
                    placeholder = { Text("Cari member (nama atau username)", color = KyoraMutedForeground, fontSize = 13.sp) },
                    singleLine = true,
                    colors = warnaKolomPopup(),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (tabDonasi) {
                        listOf("" to "Semua", "belum_donasi" to "Belum donasi", "belum_target" to "Belum target").forEach { (k, l) ->
                            ChipPilih(l, filter == k) { filter = k }
                        }
                    } else {
                        listOf("role" to "Role", "donasi" to "Donasi", "level" to "Level", "gabung" to "Gabung").forEach { (k, l) ->
                            ChipPilih(l, urutAnggota == k) { urutAnggota = k }
                        }
                    }
                }
                if (tabDonasi) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("#  Anggota", color = KyoraMutedForeground, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        listOf("hari" to "Hari ini", "minggu" to "Mingguan", "total" to "Total").forEach { (k, l) ->
                            Text(
                                if (urutDonasi == k) "$l ↓" else l,
                                color = if (urutDonasi == k) KyoraPrimary else KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(66.dp).kyoraClickable { urutDonasi = k },
                            )
                        }
                    }
                }
            }
        }

        if (memuat) {
            item { ClanSkeletonList(4) }
        } else if (tabDonasi) {
            itemsIndexed(daftarDonasi, key = { _, d -> "d-${d.userId}" }) { i, d ->
                Row(
                    Modifier.fillMaxWidth()
                        .kyoraClickable { aksiMember = anggota.firstOrNull { it.userId == d.userId } }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${i + 1}", color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
                    UserAvatar(name = d.name, avatarUrl = d.avatarUrl, size = 36.dp, userId = d.userId, animasi = false)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        RoleBadgeChip(d.role)
                    }
                    AngkaKolom((if (d.targetMet && d.todayDonated > 0) "✓ " else "") + ringkasAngka(d.todayDonated), KyoraForeground)
                    AngkaKolom(ringkasAngka(d.weekDonated), KyoraMutedForeground)
                    AngkaKolom(ringkasAngka(d.totalDonated), KyoraMutedForeground)
                }
            }
        } else {
            itemsIndexed(daftarAnggota, key = { _, m -> "a-${m.userId}" }) { _, m ->
                val d = donasiPerUser[m.userId]
                Row(
                    Modifier.fillMaxWidth().kyoraClickable { aksiMember = m }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.width(72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 52.dp, userId = m.userId, animasi = false)
                        RoleBadgeChip(m.role)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(m.name, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pil(clan.tag, warnaClan(clanId), 10.5f)
                            Pil("Lv. ${m.level}", KyoraPrimary, 10.5f)
                        }
                        PilGrade(d?.grade ?: 0)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pil("◆ ${ringkasAngka(d?.totalDonated ?: 0L)}", KyoraSecondary, 11f)
                        Pil("★ ${ringkasAngka(kontribusi[m.userId] ?: 0L)}", KyoraSecondary, 11f)
                    }
                }
            }
        }
    }

    aksiMember?.let { m ->
        SheetAksiAnggota(
            api = api,
            clanId = clanId,
            myData = myData,
            m = m,
            xp = kontribusi[m.userId] ?: 0L,
            onDismiss = { aksiMember = null },
            onOpenProfile = onOpenProfile,
            onChanged = { reload++; onChanged() },
        )
    }
    if (bukaDonasi) {
        DonasiDialog(api = api, clanId = clanId, status = harian, onDismiss = { bukaDonasi = false }, onDone = { reload++; onChanged() })
    }
    if (bukaGacha) {
        KyoraSheet(onDismiss = { bukaGacha = false }, permukaanKaca = true, tinggiMaks = 0.75f) {
            SheetHeader("Gacha Emblem & Warna", "Saldo kas ${profil?.wallet?.balance ?: 0} Kyrstal", ClanIcons.CosmeticBadge)
            GachaClanContent(
                api = api,
                clanId = clanId,
                canManage = myData.role == "leader" || myData.role == "vice",
                walletBalance = profil?.wallet?.balance ?: 0L,
                onChanged = { reload++; onChanged() },
            )
        }
    }
    if (bukaBadge) {
        profil?.let { pr -> BentukBadgeSheet(level = pr.progression.level, tier = pr.badgeTier) { bukaBadge = false } }
    }
}

@Composable
private fun Kartu(isi: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(KyoraCard).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { isi() }
}

@Composable
private fun Statistik(nilai: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(nilai, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1)
        Text(label, color = KyoraMutedForeground, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun Bilah(fraksi: Float, warna: Color, tinggi: Dp) {
    Box(Modifier.fillMaxWidth().height(tinggi).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f))) {
        Box(Modifier.fillMaxWidth(fraksi.coerceIn(0f, 1f)).fillMaxHeight().background(warna))
    }
}

@Composable
private fun Pil(teks: String, warna: Color, ukuranTeks: Float, onClick: (() -> Unit)? = null) {
    Text(
        teks,
        color = KyoraForeground,
        fontSize = ukuranTeks.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(warna.copy(alpha = 0.30f))
            .then(if (onClick != null) Modifier.kyoraClickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun PilGrade(grade: Int) {
    val warna = when {
        grade >= 25 -> Color(0xFFEF4444)
        grade >= 21 -> KyoraGold
        grade >= 11 -> KyoraPrimary
        else -> KyoraSecondary
    }
    Pil(if (grade > 0) "Grade ${angkaRomawi(grade)}" else "Grade —", warna, 10.5f)
}

@Composable
private fun MenuClan(label: String, ikon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.kyoraClickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(KyoraPrimary.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ikon, contentDescription = null, tint = KyoraForeground, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Segmen(label: String, aktif: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Text(
        label,
        color = if (aktif) Color.White else KyoraMutedForeground,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (aktif) KyoraAksiIsi else Color.Transparent)
            .kyoraClickable(onClick = onClick)
            .padding(vertical = 10.dp),
    )
}

@Composable
private fun AngkaKolom(teks: String, warna: Color) {
    Text(teks, color = warna, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(66.dp))
}
