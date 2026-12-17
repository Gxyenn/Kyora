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
import com.kyora.app.data.ClanDailyRewardStatus
import com.kyora.app.data.ClanDonationRow
import com.kyora.app.data.ClanMeData
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ClanProfileData
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.components.warnaKolomPopup
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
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
 * Beranda clan sendiri: hanya info penting (identitas, level, anggota, kas, progress donasi,
 * pengumuman, aktivitas terbaru) dan tombol pintasan Donasi/Gacha/Hall/Kelola.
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
    var donasi by remember(clanId) { mutableStateOf<List<ClanDonationRow>>(emptyList()) }
    var aktivitas by remember(clanId) { mutableStateOf<List<ClanActivityItem>>(emptyList()) }
    var memuat by remember(clanId) { mutableStateOf(true) }
    var galat by remember(clanId) { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var bukaDonasi by remember { mutableStateOf(false) }
    var bukaGacha by remember { mutableStateOf(false) }
    var pengumumanPenuh by remember { mutableStateOf(false) }

    LaunchedEffect(clanId, refreshKey, reload) {
        galat = null
        api.getClanProfile(clanId).onSuccess { profil = it }.onFailure { galat = it.message }
        api.getDailyReward(clanId).onSuccess { harian = it }
        api.getDonations(clanId, "").onSuccess { donasi = it.items }
        api.getActivity(clanId).onSuccess { aktivitas = it }
        memuat = false
    }

    val totalHariIni = donasi.sumOf { it.todayDonated }
    val totalTarget = donasi.sumOf { it.targetKyrstal }
    val targetPct = harian?.dailyTargetPct ?: 0
    val adaTarget = targetPct > 0 && totalTarget > 0
    val bisaKelola = myData.role == "leader" || myData.role == "vice" ||
        myData.role == "admiral" || myData.role == "officer"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Kartu {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmblemClan(clan.logoUrl, clan.tag, warnaClan(clanId), 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().kyoraClickable { onOpenDetail(clanId) },
                        ) {
                            Text(
                                clan.name,
                                color = KyoraForeground,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(KyoraIcons.ChevronRight, contentDescription = "Detail clan", tint = KyoraMutedForeground, modifier = Modifier.size(16.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pil(clan.tag, warnaClan(clanId), 10.5f)
                            Pil("Level ${profil?.progression?.level ?: "…"}", KyoraPrimary, 10.5f)
                        }
                        Text(
                            "${profil?.memberCount ?: clan.memberCount}/${clan.maxMembers} anggota",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraSecondary.copy(alpha = 0.5f)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = KyoraGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Saldo kas clan", color = KyoraMutedForeground, fontSize = 11.sp)
                        Text(
                            "${ringkasAngka(profil?.wallet?.balance ?: 0L)} Kyrstal",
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
                            if (adaTarget) "${ringkasAngka(totalHariIni)} / ${ringkasAngka(totalTarget)} Kyrstal"
                            else "${ringkasAngka(totalHariIni)} Kyrstal",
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
                    Bilah(totalHariIni.toFloat() / totalTarget.coerceAtLeast(1L), KyoraPrimary, 7.dp)
                }
                Text(
                    "Batas donasi harianmu: ${harian?.todayDonated ?: 0}/${harian?.dailyLimit ?: 100} Kyrstal",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ShortcutClan("Donasi", ClanIcons.WalletHexActive, Modifier.weight(1f)) { bukaDonasi = true }
                ShortcutClan("Gacha", ClanIcons.CosmeticBadge, Modifier.weight(1f)) { bukaGacha = true }
                ShortcutClan("Hall", ClanIcons.ClanCrestActive, Modifier.weight(1f), onOpenHall)
                if (bisaKelola) {
                    ShortcutClan("Kelola", ClanIcons.LevelOrbit, Modifier.weight(1f), onOpenKelola)
                }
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
        KyoraSheet(onDismiss = { bukaGacha = false }, permukaanKaca = true, tinggiMaks = 0.78f) {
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
    // Parameter onOpenProfile/onOpenChat/onOpenPeringkat dipertahankan agar pemanggil lama tetap stabil;
    // navigasi utama ada di 4 tab (Beranda, Chat, Anggota, Peringkat).
    @Suppress("UNUSED_EXPRESSION")
    run { onOpenProfile; onOpenChat; onOpenPeringkat }
}

/** Tab Anggota: avatar, nama, role, dan kontribusi donasi saja. */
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
    var donasi by remember(clanId) { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var cari by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var aksiMember by remember { mutableStateOf<ClanMemberItem?>(null) }

    LaunchedEffect(clanId, refreshKey, reload) {
        memuat = true
        galat = null
        api.getDonations(clanId, "").onSuccess { report ->
            donasi = report.items.associate { it.userId to it.totalDonated }
        }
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
            .thenByDescending { donasi[it.userId] ?: 0L }
            .thenBy { it.joinedAt },
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            OutlinedTextField(
                value = cari,
                onValueChange = { cari = it },
                placeholder = { Text("Cari anggota...", color = KyoraMutedForeground, fontSize = 13.sp) },
                singleLine = true,
                colors = warnaKolomPopup(),
                shape = RoundedCornerShape(22.dp),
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
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard)
                        .kyoraClickable { aksiMember = m }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 40.dp, userId = m.userId, animasi = false)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                m.name,
                                color = KyoraForeground,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (m.online) {
                                Spacer(Modifier.width(6.dp))
                                Box(Modifier.size(7.dp).clip(CircleShape).background(KyoraSuccess))
                            }
                        }
                        RoleBadgeChip(m.role)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${ringkasAngka(donasi[m.userId] ?: 0L)} Kyrstal",
                            color = KyoraForeground,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text("Kontribusi donasi", color = KyoraMutedForeground, fontSize = 10.sp)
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
            kontribusiDonasi = donasi[m.userId] ?: 0L,
            onDismiss = { aksiMember = null },
            onOpenProfile = onOpenProfile,
            onChanged = { reload++; onChanged() },
        )
    }
}

@Composable
private fun Kartu(isi: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(KyoraCard).padding(14.dp),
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
private fun Pil(teks: String, warna: Color, ukuranTeks: Float) {
    Text(
        teks,
        color = KyoraForeground,
        fontSize = ukuranTeks.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(warna.copy(alpha = 0.28f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

@Composable
private fun ShortcutClan(label: String, ikon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(76.dp).clip(RoundedCornerShape(18.dp)).background(KyoraCard).kyoraClickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(ikon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
