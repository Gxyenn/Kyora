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
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanContributionInfo
import com.kyora.app.data.ClanDailyRewardStatus
import com.kyora.app.data.ClanDonationRow
import com.kyora.app.data.ClanLevelData
import com.kyora.app.data.ClanMeData
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ClanProfileData
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.components.warnaKolomPopup
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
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

private enum class SortDonasi { HARI_INI, MINGGUAN, TOTAL }

/**
 * Beranda clan utama bergaya referensi dengan tema kaca ungu Kyora:
 * hero header terbuka, stat 3 kolom, kartu donasi + grade + klaim harian,
 * 4 pintasan (Chat / Hall / Gacha / Peringkat), pengumuman, serta tab Anggota | Donasi.
 */
@Composable
internal fun ClanSayaBeranda(
    api: ClanApi,
    myData: ClanMeData,
    refreshKey: Int,
    onOpenProfile: (String) -> Unit,
    onOpenChat: () -> Unit,
    onOpenHall: () -> Unit,
    onOpenGacha: () -> Unit,
    onOpenPeringkat: () -> Unit,
    onWalletLoaded: (Long) -> Unit = {},
    onChanged: () -> Unit,
) {
    val clan = myData.clan ?: return
    val clanId = clan.id
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var profil by remember(clanId) { mutableStateOf<ClanProfileData?>(null) }
    var harian by remember(clanId) { mutableStateOf<ClanDailyRewardStatus?>(null) }
    var donasi by remember(clanId) { mutableStateOf<List<ClanDonationRow>>(emptyList()) }
    var donasiTargetPct by remember(clanId) { mutableIntStateOf(0) }
    var anggota by remember(clanId) { mutableStateOf<List<ClanMemberItem>>(emptyList()) }
    var kontribusi by remember(clanId) { mutableStateOf<Map<String, ClanContributionInfo>>(emptyMap()) }
    var memuat by remember(clanId) { mutableStateOf(true) }
    var galat by remember(clanId) { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    var subTab by remember { mutableStateOf("anggota") }
    var cariAnggota by remember { mutableStateOf("") }
    var filterRole by remember { mutableStateOf("") }
    var urutTurun by remember { mutableStateOf(true) }
    var cariDonasi by remember { mutableStateOf("") }
    var filterDonasi by remember { mutableStateOf("semua") }
    var sortDonasi by remember { mutableStateOf(SortDonasi.HARI_INI) }

    var bukaDonasi by remember { mutableStateOf(false) }
    var bukaBadgeInfo by remember { mutableStateOf(false) }
    var pengumumanPenuh by remember { mutableStateOf(false) }
    var aksiMember by remember { mutableStateOf<ClanMemberItem?>(null) }
    var mengklaim by remember { mutableStateOf(false) }

    LaunchedEffect(clanId, refreshKey, reload) {
        galat = null
        coroutineScope {
            val dProfil = async { api.getClanProfile(clanId) }
            val dHarian = async { api.getDailyReward(clanId) }
            val dDonasi = async { api.getDonations(clanId, "") }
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
            dProfil.await().onSuccess { p ->
                profil = p
                onWalletLoaded(p.wallet.balance)
            }.onFailure { galat = it.message }
            dHarian.await().onSuccess { harian = it }
            dDonasi.await().onSuccess { rep ->
                donasi = rep.items
                donasiTargetPct = rep.dailyTargetPct
            }
            dKontribusi.await().onSuccess { kontribusi = it }
            anggota = dAnggota.await()
        }
        memuat = false
    }

    val clanTampil = (profil?.clan ?: clan).copy(memberCount = profil?.memberCount ?: clan.memberCount)
    val aksen = warnaIdentitasClan(clanTampil)
    val level = profil?.progression?.level ?: clanTampil.level
    val badgeTier = profil?.badgeTier ?: tierDariLevel(level)
    val emblemAktif = emblemIdentitasClan(clanTampil, badgeTier)
    val walletBalance = profil?.wallet?.balance ?: 0L
    val donasiByUser = remember(donasi) { donasi.associateBy { it.userId } }
    val anggotaByUser = remember(anggota) { anggota.associateBy { it.userId } }

    val roleOpsi = remember {
        listOf(
            "" to "Role",
            "leader" to "Leader",
            "vice" to "Vice",
            "admiral" to "Admiral",
            "officer" to "Officer",
            "member" to "Member",
        )
    }

    val daftarAnggota = remember(anggota, cariAnggota, filterRole, urutTurun, kontribusi, donasiByUser) {
        val q = cariAnggota.trim()
        val disaring = anggota.filter { m ->
            val cocokRole = filterRole.isBlank() || m.role.equals(filterRole, ignoreCase = true)
            val cocokCari = q.isEmpty() ||
                m.name.contains(q, ignoreCase = true) ||
                (m.username ?: "").contains(q, ignoreCase = true) ||
                m.publicId.contains(q, ignoreCase = true)
            cocokRole && cocokCari
        }
        val cmp = compareByDescending<ClanMemberItem> { peringkatJabatan(it.role) }
            .thenByDescending { donasiByUser[it.userId]?.totalDonated ?: kontribusi[it.userId]?.totalDonated ?: 0L }
            .thenByDescending { kontribusi[it.userId]?.totalXp ?: 0L }
            .thenBy { it.joinedAt }
        if (urutTurun) disaring.sortedWith(cmp) else disaring.sortedWith(cmp).reversed()
    }

    val daftarDonasi = remember(donasi, cariDonasi, filterDonasi, sortDonasi, anggotaByUser) {
        val q = cariDonasi.trim()
        val disaring = donasi.filter { r ->
            val pubId = anggotaByUser[r.userId]?.publicId.orEmpty()
            val cocokCari = q.isEmpty() ||
                r.name.contains(q, ignoreCase = true) ||
                (r.username ?: "").contains(q, ignoreCase = true) ||
                pubId.contains(q, ignoreCase = true)
            val cocokFilter = when (filterDonasi) {
                "belum_donasi" -> r.todayDonated <= 0L
                "belum_target" -> r.targetKyrstal > 0L && !r.targetMet
                else -> true
            }
            cocokCari && cocokFilter
        }
        when (sortDonasi) {
            SortDonasi.HARI_INI -> disaring.sortedWith(compareByDescending<ClanDonationRow> { it.todayDonated }.thenByDescending { it.totalDonated })
            SortDonasi.MINGGUAN -> disaring.sortedWith(compareByDescending<ClanDonationRow> { it.weekDonated }.thenByDescending { it.totalDonated })
            SortDonasi.TOTAL -> disaring.sortedWith(compareByDescending<ClanDonationRow> { it.totalDonated }.thenByDescending { it.todayDonated })
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Hero Header terbuka (tanpa kotak berat)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    clanTampil.name,
                    color = KyoraForeground,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ClanTagRibbon(
                        tag = clanTampil.tag,
                        warna = aksen,
                        emblemTier = emblemAktif,
                        showCrown = level >= 50,
                    )
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ClanKaca)
                            .kyoraClickable { bukaBadgeInfo = true }
                            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "LEVEL $level",
                            color = KyoraForeground,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp,
                        )
                        Box(
                            Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("?", color = KyoraForeground, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val nextLv = profil?.nextBadgeLevel
                    val kiri = buildString {
                        append("Badge ${labelTier(badgeTier)}")
                        if (nextLv != null) {
                            append(" · ${labelTier(tierDariLevel(nextLv))} di Lv $nextLv")
                        }
                    }
                    val kanan = if (level >= 50) {
                        "Level Maks"
                    } else {
                        "${ringkasAngka(profil?.progression?.xp ?: clanTampil.totalXp)} / ${ringkasAngka(profil?.progression?.nextLevelXp ?: 0L)} XP"
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            kiri,
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            kanan,
                            color = KyoraForeground,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                    Bilah(profil?.progression?.progress ?: 0f, ClanUngu, 5.dp)
                }
            }
        }

        // 2. Kartu Stat 3 Kolom: Anggota | Peringkat | Treasury
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ClanKaca)
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatKolom(
                    nilai = "${clanTampil.memberCount}/${clanTampil.maxMembers}",
                    label = "Anggota",
                    modifier = Modifier.weight(1f),
                )
                PemisahVertikal()
                StatKolom(
                    nilai = profil?.weeklyRank?.let { "#$it" } ?: "—",
                    label = "Peringkat",
                    modifier = Modifier.weight(1f),
                )
                PemisahVertikal()
                Column(
                    Modifier.weight(1.15f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                        Text(
                            formatRupiah(walletBalance),
                            color = KyoraForeground,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text("Treasury", color = KyoraMutedForeground, fontSize = 10.5.sp, maxLines = 1)
                }
            }
        }

        // 3. Kartu Gabungan: Donasi Hari Ini + Target + Grade + Klaim Harian
        item {
            val st = harian
            val todayDonated = st?.todayDonated ?: 0L
            val dailyLimit = (st?.dailyLimit ?: 150L).coerceAtLeast(1L)
            val targetPct = st?.dailyTargetPct ?: clanTampil.dailyTargetPct
            val targetKyrstal = st?.targetKyrstal ?: 0L
            val targetMet = st?.targetMet ?: false
            val grade = st?.grade ?: 0
            val totalDonated = st?.totalDonated ?: 0L
            val nextGrade = st?.nextGradeThreshold

            Kartu {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Donasi kamu hari ini", color = KyoraMutedForeground, fontSize = 11.5.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(15.dp))
                            Text(
                                formatRupiah(todayDonated),
                                color = KyoraForeground,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                "/ ${formatRupiah(dailyLimit)}",
                                color = KyoraMutedForeground,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(ClanUnguPenuh)
                            .kyoraClickable { bukaDonasi = true }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text("Donasi", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Bilah(todayDonated.toFloat() / dailyLimit.toFloat(), ClanUngu, 5.dp)

                if (targetPct > 0 && targetKyrstal > 0L) {
                    val kurang = (targetKyrstal - todayDonated).coerceAtLeast(0L)
                    Text(
                        if (targetMet) "Target $targetPct% (${formatRupiah(targetKyrstal)}) · tercapai"
                        else "Target $targetPct% (${formatRupiah(targetKyrstal)}) · kurang ${formatRupiah(kurang)} lagi",
                        color = if (targetMet) KyoraSuccess else KyoraGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Baris Grade
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            if (grade > 0) "Grade ${angkaRomawi(grade)}" else "Grade 0",
                            color = KyoraForeground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    val progGrade = if (nextGrade != null && nextGrade > 0L) {
                        (totalDonated.toFloat() / nextGrade.toFloat()).coerceIn(0f, 1f)
                    } else 1f
                    Box(Modifier.weight(1f)) {
                        Bilah(progGrade, ClanUngu.copy(alpha = 0.75f), 4.dp)
                    }
                    Text(
                        if (nextGrade != null) "${formatRupiah((nextGrade - totalDonated).coerceAtLeast(0L))} lagi →" else "Maks",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Pemisah tipis sebelum Klaim Harian
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))

                // Baris Klaim Harian
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        KyoraIcons.Gift,
                        contentDescription = null,
                        tint = if (st?.claimed == true) KyoraSuccess else KyoraGold,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Klaim harian", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                            Text(
                                formatRupiah(st?.rewardKyrstal ?: 0L),
                                color = KyoraForeground,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        val bonusText = buildString {
                            val totalBonus = (st?.gradeBonusPct ?: 0) + (st?.roleBonusPct ?: 0)
                            if (totalBonus > 0) append("+$totalBonus%") else append("Dasar")
                            if (grade > 0) append(" · Grade ${angkaRomawi(grade)} ${st?.gradeBonusPct ?: 0}%")
                        }
                        Text(bonusText, color = KyoraMutedForeground, fontSize = 11.sp)
                    }
                    if (st == null) {
                        Text("…", color = KyoraMutedForeground, fontSize = 12.sp)
                    } else if (st.claimed) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(KyoraSuccess.copy(alpha = 0.16f))
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text("Terklaim", color = KyoraSuccess, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(KyoraGold.copy(alpha = 0.18f))
                                .kyoraClickable {
                                    if (mengklaim) return@kyoraClickable
                                    mengklaim = true
                                    scope.launch {
                                        api.claimDailyReward(clanId)
                                            .onSuccess {
                                                Toast.makeText(ctx, "Klaim harian +${st.rewardKyrstal} Kyrstal berhasil!", Toast.LENGTH_SHORT).show()
                                                reload++; onChanged()
                                            }
                                            .onFailure { Toast.makeText(ctx, it.message ?: "Gagal klaim", Toast.LENGTH_LONG).show() }
                                        mengklaim = false
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                        ) {
                            Text(
                                if (mengklaim) "…" else "Klaim",
                                color = KyoraGold,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                galat?.let {
                    Text(
                        "$it · Ketuk untuk muat ulang",
                        color = KyoraGold,
                        fontSize = 11.sp,
                        modifier = Modifier.kyoraClickable { reload++ },
                    )
                }
            }
        }

        // 4. Kartu 4 Pintasan: Chat | Hall | Gacha | Peringkat
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ClanKaca)
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShortcutIkon("Chat", ClanIcons.ClanChat, Modifier.weight(1f), onOpenChat)
                PemisahVertikal(tinggi = 36.dp)
                ShortcutIkon("Hall", KyoraIcons.LiveTv, Modifier.weight(1f), onOpenHall)
                PemisahVertikal(tinggi = 36.dp)
                ShortcutIkon("Gacha", ClanIcons.CosmeticBadge, Modifier.weight(1f), onOpenGacha)
                PemisahVertikal(tinggi = 36.dp)
                ShortcutIkon("Peringkat", ClanIcons.LeaderboardPodium, Modifier.weight(1f), onOpenPeringkat)
            }
        }

        // 5. Kartu Pengumuman (hanya muncul bila ada isi bulletin)
        if (clanTampil.bulletinText.isNotBlank()) {
            item {
                Kartu {
                    if (clanTampil.bulletinPinned) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(ClanIcons.AnnouncementMegaphone, contentDescription = null, tint = KyoraGold, modifier = Modifier.size(14.dp))
                            Text("Disematkan", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
                    }
                    Text(
                        "PENGUMUMAN",
                        color = KyoraGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.9.sp,
                    )
                    Text(
                        clanTampil.bulletinText,
                        color = KyoraForeground,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        maxLines = if (pengumumanPenuh) Int.MAX_VALUE else 7,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().kyoraClickable { pengumumanPenuh = !pengumumanPenuh },
                    )
                }
            }
        }

        // 6. Switch Segmented 2 Tab: Anggota | Donasi
        item {
            SegmentedTabClan(
                items = listOf("anggota" to "Anggota", "donasi" to "Donasi"),
                selected = subTab,
                onSelect = { subTab = it },
            )
        }

        // 7A. Konten Tab Anggota
        if (subTab == "anggota") {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = cariAnggota,
                        onValueChange = { cariAnggota = it },
                        placeholder = { Text("Cari member (nama atau ID)", color = KyoraMutedForeground, fontSize = 12.sp) },
                        leadingIcon = { Icon(KyoraIcons.Search, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        colors = warnaKolomPopup(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    val idxSekarang = roleOpsi.indexOfFirst { it.first == filterRole }.coerceAtLeast(0)
                    Row(
                        Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (filterRole.isNotBlank()) ClanUnguPenuh else ClanKaca)
                            .kyoraClickable {
                                filterRole = roleOpsi[(idxSekarang + 1) % roleOpsi.size].first
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            roleOpsi[idxSekarang].second,
                            color = KyoraForeground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Icon(KyoraIcons.KeyboardArrowDown, contentDescription = null, tint = KyoraForeground, modifier = Modifier.size(16.dp))
                    }
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ClanKaca)
                            .kyoraClickable { urutTurun = !urutTurun },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (urutTurun) "↓" else "↑",
                            color = KyoraForeground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }

            if (memuat) {
                item { ClanSkeletonList(4) }
            } else if (daftarAnggota.isEmpty()) {
                item {
                    Text(
                        if (cariAnggota.isBlank() && filterRole.isBlank()) "Belum ada anggota." else "Tidak ada anggota yang cocok.",
                        color = KyoraMutedForeground,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    )
                }
            } else {
                items(daftarAnggota, key = { "mem-${it.userId}" }) { m ->
                    val k = kontribusi[m.userId]
                    val dRow = donasiByUser[m.userId]
                    BarisAnggotaWibuku(
                        member = m,
                        clanTag = clanTampil.tag,
                        clanColor = aksen,
                        clanEmblem = emblemAktif,
                        clanShowCrown = level >= 50,
                        grade = dRow?.grade ?: 0,
                        totalDonated = dRow?.totalDonated ?: k?.totalDonated ?: 0L,
                        totalXp = k?.totalXp ?: 0L,
                        onClick = { aksiMember = m },
                    )
                }
            }
        } else {
            // 7B. Konten Tab Donasi
            item {
                val donaturHariIni = donasi.count { it.todayDonated > 0L }
                val totalHariIni = donasi.sumOf { it.todayDonated }
                val memenuhi = donasi.count { it.targetMet }
                val targetAktif = donasiTargetPct.takeIf { it > 0 } ?: (harian?.dailyTargetPct ?: clanTampil.dailyTargetPct)
                val myToday = harian?.todayDonated ?: 0L
                val myLimit = harian?.dailyLimit ?: 150L

                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ClanKaca)
                        .padding(top = 14.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatKolom(
                            nilai = "$donaturHariIni/${anggota.size.coerceAtLeast(donasi.size)}",
                            label = "Donatur hari ini",
                            modifier = Modifier.weight(1f),
                        )
                        PemisahVertikal()
                        Column(
                            Modifier.weight(1.1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                                Text(
                                    formatRupiah(totalHariIni),
                                    color = KyoraForeground,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text("Kyrstal hari ini", color = KyoraMutedForeground, fontSize = 10.5.sp, maxLines = 1)
                        }
                        PemisahVertikal()
                        StatKolom(
                            nilai = "${formatRupiah(myToday)}/${formatRupiah(myLimit)}",
                            label = "Donasi kamu",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (targetAktif > 0) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
                        Text(
                            "Target $targetAktif% · $memenuhi memenuhi",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = cariDonasi,
                    onValueChange = { cariDonasi = it },
                    placeholder = { Text("Cari member (nama atau ID)", color = KyoraMutedForeground, fontSize = 12.sp) },
                    leadingIcon = { Icon(KyoraIcons.Search, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    colors = warnaKolomPopup(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("semua" to "Semua", "belum_donasi" to "Belum donasi", "belum_target" to "Belum target").forEach { (kode, label) ->
                        ChipPilih(label, filterDonasi == kode) { filterDonasi = kode }
                    }
                }
            }

            // Header Tabel Donasi (bisa diketuk untuk ganti urutan)
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("#", color = KyoraMutedForeground, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(22.dp))
                    Spacer(Modifier.width(48.dp))
                    Text("Anggota", color = KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.weight(1.35f))
                    Text(
                        if (sortDonasi == SortDonasi.HARI_INI) "Hari ini ↓" else "Hari ini",
                        color = if (sortDonasi == SortDonasi.HARI_INI) ClanUngu else KyoraMutedForeground,
                        fontSize = 11.sp,
                        fontWeight = if (sortDonasi == SortDonasi.HARI_INI) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.75f).kyoraClickable { sortDonasi = SortDonasi.HARI_INI },
                    )
                    Text(
                        if (sortDonasi == SortDonasi.MINGGUAN) "Mingguan ↓" else "Mingguan",
                        color = if (sortDonasi == SortDonasi.MINGGUAN) ClanUngu else KyoraMutedForeground,
                        fontSize = 11.sp,
                        fontWeight = if (sortDonasi == SortDonasi.MINGGUAN) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.7f).kyoraClickable { sortDonasi = SortDonasi.MINGGUAN },
                    )
                    Text(
                        if (sortDonasi == SortDonasi.TOTAL) "Total ↓" else "Total",
                        color = if (sortDonasi == SortDonasi.TOTAL) ClanUngu else KyoraMutedForeground,
                        fontSize = 11.sp,
                        fontWeight = if (sortDonasi == SortDonasi.TOTAL) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.65f).kyoraClickable { sortDonasi = SortDonasi.TOTAL },
                    )
                }
            }

            if (memuat) {
                item { ClanSkeletonList(4) }
            } else if (daftarDonasi.isEmpty()) {
                item {
                    Text(
                        "Belum ada data donasi yang cocok.",
                        color = KyoraMutedForeground,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    )
                }
            } else {
                val adaTarget = donasiTargetPct > 0 || (harian?.dailyTargetPct ?: 0) > 0
                itemsIndexed(daftarDonasi, key = { _, r -> "don-${r.userId}" }) { idx, row ->
                    BarisDonasiWibuku(
                        peringkat = idx + 1,
                        row = row,
                        adaTarget = adaTarget,
                        onClick = {
                            anggotaByUser[row.userId]?.let { aksiMember = it } ?: onOpenProfile(row.userId)
                        },
                    )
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

    if (bukaBadgeInfo) {
        BentukBadgeSheet(level = level, tier = badgeTier, onDismiss = { bukaBadgeInfo = false })
    }

    aksiMember?.let { m ->
        SheetAksiAnggota(
            api = api,
            clanId = clanId,
            myData = myData,
            m = m,
            kontribusiDonasi = donasiByUser[m.userId]?.totalDonated ?: kontribusi[m.userId]?.totalDonated ?: 0L,
            onDismiss = { aksiMember = null },
            onOpenProfile = onOpenProfile,
            onChanged = { reload++; onChanged() },
        )
    }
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
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca).padding(12.dp),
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
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ClanKaca)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { isi() }
}

@Composable
private fun Bilah(fraksi: Float, warna: Color, tinggi: Dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(tinggi)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraksi.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(warna),
        )
    }
}

@Composable
private fun StatKolom(nilai: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            nilai,
            color = KyoraForeground,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(label, color = KyoraMutedForeground, fontSize = 10.5.sp, maxLines = 1)
    }
}

@Composable
private fun PemisahVertikal(tinggi: Dp = 28.dp) {
    Box(Modifier.width(1.dp).height(tinggi).background(Color.White.copy(alpha = 0.08f)))
}

@Composable
private fun ShortcutIkon(
    label: String,
    ikon: ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .kyoraClickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ClanUngu.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ikon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text(
            label,
            color = KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
