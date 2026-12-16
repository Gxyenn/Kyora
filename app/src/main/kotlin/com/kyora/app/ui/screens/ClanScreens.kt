package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ClanActivityItem
import com.kyora.app.data.ClanAnnouncementItem
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanCosmeticItem
import com.kyora.app.data.ClanDailyRewardStatus
import com.kyora.app.data.ClanInviteItem
import com.kyora.app.data.ClanLeaderboardItem
import com.kyora.app.data.ClanLedgerItem
import com.kyora.app.data.ClanMeData
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ClanProfileData
import com.kyora.app.data.ClanProgression
import com.kyora.app.data.ClanSummary
import com.kyora.app.data.ClanWalletSummary
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.icons.RoleBadgeChip
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraDestructive
import com.kyora.app.ui.theme.KyoraSuccess
import com.kyora.app.ui.theme.LatarAtas
import kotlinx.coroutines.launch
import java.util.UUID

private enum class HubTab(val label: String) {
    BERANDA("Beranda"),
    CLAN_SAYA("Clan"),
    CHAT("Chat"),
}

private enum class DetailSubTab(val label: String) {
    ANGGOTA("Anggota"),
    INFO("Info & Log"),
    EKONOMI("Wallet & Item"),
    PENGATURAN("Atur"),
}

/**
 * Hub utama fitur Clan di dalam tab Explore:
 * Beranda Clan, Clan Saya / Detail Clan, Clan Chat, Leaderboard & Season, Pengaturan, dan Preview Ikon.
 */
@Composable
fun ClanHubScreen(
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val api = remember { ClanApi(KyoraApplication.repo.cloud) }
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(HubTab.BERANDA) }
    var selectedClanId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showIconPreview by remember { mutableStateOf(false) }

    var myData by remember { mutableStateOf<ClanMeData?>(null) }
    var myLoading by remember { mutableStateOf(true) }
    var myError by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        myLoading = true
        myError = null
        api.getMyClan().onSuccess {
            myData = it
            myLoading = false
        }.onFailure {
            myError = it.message ?: "Gagal memuat status clan."
            myLoading = false
        }
    }

    if (showIconPreview) {
        BackHandler { showIconPreview = false }
        ClanIconPreviewScreen(onBack = { showIconPreview = false })
        return
    }

    BackHandler {
        if (selectedClanId != null && tab == HubTab.CLAN_SAYA && selectedClanId != myData?.clan?.id) {
            selectedClanId = myData?.clan?.id
            tab = HubTab.BERANDA
        } else if (tab != HubTab.BERANDA) {
            tab = HubTab.BERANDA
        } else {
            onBack()
        }
    }

    val activeClanId = selectedClanId ?: myData?.clan?.id

    Column(
        modifier = Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
    ) {
        // Header: komponen judul yang sama dengan Leaderboard/Afinitas (sudah memakai statusBarsPadding).
        com.kyora.app.ui.components.KyoraPageTitle(
            title = "Clan",
            onBack = onBack,
            modifier = Modifier.padding(horizontal = 16.dp),
            ringkas = true,
            actions = {
                if (myData?.clan == null && !myLoading) {
                    Text(
                        "+ Buat Clan",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KyoraAksiIsi)
                            .kyoraClickable { showCreateDialog = true }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            },
        )

        // Tab Bar dengan ikon aktif/non-aktif
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HubTab.entries.forEach { t ->
                val aktif = tab == t
                val icon = when (t) {
                    HubTab.BERANDA -> if (aktif) ClanIcons.ClanCrestActive else ClanIcons.ClanCrest
                    HubTab.CLAN_SAYA -> if (aktif) ClanIcons.LevelOrbitActive else ClanIcons.LevelOrbit
                    HubTab.CHAT -> if (aktif) ClanIcons.ClanChatActive else ClanIcons.ClanChat
                }
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (aktif) KyoraAksiIsi else KyoraCard)
                        .kyoraClickable { tab = t }
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, contentDescription = null, tint = if (aktif) Color.White else KyoraMutedForeground, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        t.label,
                        color = if (aktif) Color.White else KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                HubTab.BERANDA -> ClanBerandaTab(
                    api = api,
                    myData = myData,
                    myLoading = myLoading,
                    myError = myError,
                    onRetryMy = { refreshKey++ },
                    onOpenClan = { cid ->
                        selectedClanId = cid
                        tab = HubTab.CLAN_SAYA
                    },
                    onJoinedOrChanged = { refreshKey++ },
                )
                HubTab.CLAN_SAYA -> {
                    val cid = activeClanId
                    if (myLoading) {
                        ClanSkeletonList(4)
                    } else if (cid == null) {
                        ClanStateCard(
                            icon = ClanIcons.JoinGate,
                            title = "Kamu Belum Punya Clan",
                            subtitle = "Gabung ke clan yang ada atau buat clan baru untuk membuka fitur ini.",
                            actionLabel = "Buat Clan Baru",
                            onAction = { showCreateDialog = true },
                        )
                    } else {
                        ClanDetailView(
                            api = api,
                            clanId = cid,
                            myData = myData,
                            onOpenProfile = onOpenProfile,
                            onChanged = {
                                selectedClanId = null
                                refreshKey++
                            },
                            onOpenIconPreview = { showIconPreview = true },
                        )
                    }
                }
                HubTab.CHAT -> {
                    val myClan = myData?.clan
                    if (myLoading) {
                        ClanSkeletonList(4)
                    } else if (myClan == null) {
                        ClanStateCard(
                            icon = ClanIcons.ClanChat,
                            title = "Belum Ada Clan",
                            subtitle = "Kamu perlu bergabung ke clan terlebih dahulu untuk mengakses chat clan.",
                            actionLabel = "Jelajahi Clan",
                            onAction = { tab = HubTab.BERANDA },
                        )
                    } else {
                        ClanChatTab(
                            api = api,
                            clanId = myClan.id,
                            isMember = true,
                            canModerate = myData?.permissions?.contains("moderate_chat") == true,
                            onOpenProfile = onOpenProfile,
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateClanDialog(
            onDismiss = { showCreateDialog = false },
            onSubmit = { name, tag, desc, type ->
                scope.launch {
                    api.createClan(name, tag, desc, type).onSuccess { created ->
                        showCreateDialog = false
                        selectedClanId = created.id
                        tab = HubTab.CLAN_SAYA
                        refreshKey++
                        Toast.makeText(ctx, "Clan ${created.name} berhasil dibuat!", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(ctx, it.message ?: "Gagal membuat clan", Toast.LENGTH_LONG).show()
                    }
                }
            },
        )
    }
}

@Composable
private fun ClanBerandaTab(
    api: ClanApi,
    myData: ClanMeData?,
    myLoading: Boolean,
    myError: String?,
    onRetryMy: () -> Unit,
    onOpenClan: (String) -> Unit,
    onJoinedOrChanged: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("") }
    var listLoading by remember { mutableStateOf(true) }
    var listError by remember { mutableStateOf<String?>(null) }
    var clans by remember { mutableStateOf<List<ClanSummary>>(emptyList()) }
    var invites by remember { mutableStateOf<List<ClanInviteItem>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    var peringkat by remember { mutableStateOf<Map<String, ClanLeaderboardItem>>(emptyMap()) }
    var progresSaya by remember { mutableStateOf<ClanProgression?>(null) }

    LaunchedEffect(myData?.clan?.id) {
        val id = myData?.clan?.id ?: return@LaunchedEffect
        api.getClanProfile(id).onSuccess { progresSaya = it.progression }
    }

    LaunchedEffect(query, filterType, reload) {
        listLoading = true
        listError = null
        api.getMyInvites().onSuccess { invites = it }
        api.getLeaderboard("xp", "all").onSuccess { daftar -> peringkat = daftar.associateBy { it.clanId } }
        api.listClans(query.trim(), filterType).onSuccess {
            clans = it.items
            listLoading = false
        }.onFailure {
            listError = it.message ?: "Gagal memuat daftar clan."
            listLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (myLoading) {
            item { ClanSkeletonList(1) }
        } else if (myError != null) {
            item {
                ClanStateCard(
                    icon = ClanIcons.ClanCrest,
                    title = "Gagal Memuat Clan Saya",
                    subtitle = myError,
                    actionLabel = "Coba Lagi",
                    onAction = onRetryMy,
                )
            }
        } else if (myData?.clan != null) {
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Clan Saya", color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    BannerClanProfil(
                        clan = myData.clan,
                        level = progresSaya?.level ?: 1,
                        progres = progresSaya?.progress,
                        onClick = { onOpenClan(myData.clan.id) },
                    )
                }
            }
        }

        if (invites.isNotEmpty()) {
            item {
                Text(
                    "Undangan Masuk (${invites.size})",
                    color = KyoraPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            items(invites, key = { it.id }) { inv ->
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(KyoraCard)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${inv.clanName} [${inv.clanTag}]", color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text("Diundang oleh ${inv.inviterName}", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    }
                    Text(
                        "Terima",
                        color = KyoraSuccess,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.kyoraClickable {
                            scope.launch {
                                api.respondInvite(inv.id, true).onSuccess {
                                    Toast.makeText(ctx, "Berhasil bergabung ke ${inv.clanName}", Toast.LENGTH_SHORT).show()
                                    onJoinedOrChanged()
                                    reload++
                                }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                            }
                        }.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    Text(
                        "Tolak",
                        color = KyoraDestructive,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.kyoraClickable {
                            scope.launch {
                                api.respondInvite(inv.id, false).onSuccess { reload++ }
                            }
                        }.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari nama atau tag clan...", color = KyoraMutedForeground, fontSize = 13.sp) },
                    singleLine = true,
                    colors = clanFieldColors(),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("" to "Semua", "public" to "Publik", "approval" to "Persetujuan").forEach { (k, label) ->
                        val aktif = filterType == k
                        Text(
                            label,
                            color = if (aktif) Color.White else KyoraMutedForeground,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (aktif) KyoraAksiIsi else KyoraCard)
                                .kyoraClickable { filterType = k }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        when {
            listLoading -> item { ClanSkeletonList(4) }
            listError != null -> item {
                ClanStateCard(
                    icon = ClanIcons.ClanCrest,
                    title = "Gagal Memuat Daftar Clan",
                    subtitle = listError ?: "Terjadi kesalahan.",
                    actionLabel = "Coba Lagi",
                    onAction = { reload++ },
                )
            }
            clans.isEmpty() -> item {
                ClanStateCard(
                    icon = ClanIcons.ClanCrest,
                    title = "Clan Tidak Ditemukan",
                    subtitle = "Belum ada clan yang cocok dengan pencarianmu.",
                )
            }
            else -> items(clans.sortedBy { peringkat[it.id]?.rank ?: Int.MAX_VALUE }, key = { it.id }) { c ->
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(KyoraCard)
                        .kyoraClickable { onOpenClan(c.id) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EmblemClan(c.logoUrl, c.tag, warnaClan(c.id), 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${c.name} [${c.tag}]", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            (peringkat[c.id]?.let { "#${it.rank} · Lv.${it.level} · " } ?: "") +
                            "${c.memberCount}/${c.maxMembers} anggota · " + when (c.membershipType) {
                                "public" -> "Publik"
                                "approval" -> "Persetujuan"
                                else -> "Undangan"
                            },
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                        )
                    }
                    if (myData?.clan == null) {
                        val aksiLabel = when (c.membershipType) {
                            "public" -> "Gabung"
                            "approval" -> "Minta"
                            else -> "Lihat"
                        }
                        Text(
                            aksiLabel,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(KyoraAksiIsi)
                                .kyoraClickable {
                                    when (c.membershipType) {
                                        "public" -> scope.launch {
                                            api.joinClan(c.id).onSuccess {
                                                Toast.makeText(ctx, "Berhasil bergabung ke ${c.name}", Toast.LENGTH_SHORT).show()
                                                onJoinedOrChanged()
                                                onOpenClan(c.id)
                                            }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                        }
                                        "approval" -> scope.launch {
                                            api.requestJoin(c.id).onSuccess {
                                                Toast.makeText(ctx, "Permintaan bergabung dikirim", Toast.LENGTH_SHORT).show()
                                            }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                        }
                                        else -> onOpenClan(c.id)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ClanDetailView(
    api: ClanApi,
    clanId: String,
    myData: ClanMeData?,
    onOpenProfile: (String) -> Unit,
    onChanged: () -> Unit,
    onOpenIconPreview: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = isReduceMotion()

    var subTab by remember { mutableStateOf(DetailSubTab.ANGGOTA) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<ClanProfileData?>(null) }
    var members by remember { mutableStateOf<List<ClanMemberItem>>(emptyList()) }
    var dailyStatus by remember { mutableStateOf<ClanDailyRewardStatus?>(null) }
    var announcements by remember { mutableStateOf<List<ClanAnnouncementItem>>(emptyList()) }
    var activities by remember { mutableStateOf<List<ClanActivityItem>>(emptyList()) }
    var walletInfo by remember { mutableStateOf<Pair<ClanWalletSummary, List<ClanLedgerItem>>?>(null) }
    var cosmetics by remember { mutableStateOf<List<ClanCosmeticItem>>(emptyList()) }
    var kontribusi by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var konfirmasi by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var showDonateDialog by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val isMyClan = myData?.clan?.id == clanId
    val perms = if (isMyClan) myData?.permissions ?: emptySet() else emptySet()

    LaunchedEffect(clanId, reloadKey, isMyClan) {
        loading = true
        error = null
        api.getClanProfile(clanId).onSuccess { p ->
            profile = p
            loading = false
        }.onFailure {
            error = it.message ?: "Gagal memuat profil clan."
            loading = false
        }
        api.getMembers(clanId).onSuccess { members = it.items }
        api.getContributions(clanId).onSuccess { kontribusi = it }
        api.getAnnouncements(clanId).onSuccess { announcements = it }
        api.getCosmetics(clanId).onSuccess { cosmetics = it }
        if (isMyClan) {
            api.getDailyReward(clanId).onSuccess { dailyStatus = it }
            api.getWallet(clanId).onSuccess { walletInfo = it }
            api.getActivity(clanId).onSuccess { activities = it }
        }
    }

    when {
        loading -> ClanSkeletonList(5)
        error != null -> ClanStateCard(
            icon = ClanIcons.ClanCrest,
            title = "Profil Clan Gagal Dimuat",
            subtitle = error ?: "Terjadi kesalahan.",
            actionLabel = "Coba Lagi",
            onAction = { reloadKey++ },
        )
        profile != null -> {
            val p = profile!!
            val progAnim by animateFloatAsState(
                targetValue = p.progression.progress.coerceIn(0f, 1f),
                animationSpec = if (reduceMotion) tween(0) else tween(500),
                label = "xpBar",
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp + RuangBawah.mini),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    BannerClanProfil(
                        clan = p.clan,
                        level = p.progression.level,
                        progres = progAnim,
                        keteranganXp = "${p.progression.xp} XP · kurang ${p.progression.xpToNextLevel} XP ke level berikutnya",
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                if (p.topContributors.isNotEmpty()) {
                    item {
                        Column(
                            Modifier
                                .padding(horizontal = 16.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(KyoraCard)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Kontributor Teratas", color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth()) {
                                p.topContributors.take(3).forEachIndexed { i, k ->
                                    Column(
                                        Modifier.weight(1f).kyoraClickable { onOpenProfile(k.userId) },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        UserAvatar(name = k.name, avatarUrl = k.avatarUrl, size = 44.dp)
                                        Text("#${i + 1} ${k.name}", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${k.totalXp} XP", color = KyoraMutedForeground, fontSize = 10.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Daily reward & aksi cepat bila anggota
                if (isMyClan) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val claimed = dailyStatus?.claimed == true
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (claimed) KyoraCard else KyoraPrimary.copy(alpha = 0.18f))
                                    .kyoraClickable(enabled = !claimed) {
                                        scope.launch {
                                            api.claimDailyReward(clanId).onSuccess {
                                                Toast.makeText(ctx, "Hadiah harian diklaim!", Toast.LENGTH_SHORT).show()
                                                reloadKey++
                                            }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                        }
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(ClanIcons.DailyArc, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(if (claimed) "Sudah Klaim" else "Klaim Harian", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Text("+${dailyStatus?.rewardKyrstal ?: 10} Kyrstal", color = KyoraMutedForeground, fontSize = 11.sp)
                                }
                            }

                            Row(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KyoraCard)
                                    .kyoraClickable { showDonateDialog = true }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = KyoraGold, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Donasi Clan", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Text("Wallet: ${p.wallet.balance}", color = KyoraMutedForeground, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // Sub-tabs
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DetailSubTab.entries.filter {
                            when (it) {
                                DetailSubTab.ANGGOTA, DetailSubTab.INFO -> true
                                DetailSubTab.EKONOMI -> isMyClan
                                DetailSubTab.PENGATURAN -> perms.any { izin -> izin in setOf("edit_clan", "review_requests", "invite_member") }
                            }
                        }.forEach { st ->
                            val sel = subTab == st
                            Text(
                                st.label,
                                color = if (sel) Color.White else KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) KyoraAksiIsi else KyoraCard)
                                    .kyoraClickable { subTab = st }
                                    .padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                when (subTab) {
                    DetailSubTab.ANGGOTA -> {
                        if (members.isEmpty()) {
                            item {
                                ClanStateCard(ClanIcons.ClanCrest, "Belum Ada Anggota", "Daftar anggota kosong.")
                            }
                        } else {
                            val urut = members.sortedWith(
                                compareByDescending<ClanMemberItem> { peringkatJabatan(it.role) }
                                    .thenByDescending { kontribusi[it.userId] ?: 0L }
                                    .thenBy { it.joinedAt },
                            )
                            items(urut, key = { it.userId }) { m ->
                                Row(
                                    Modifier
                                        .padding(horizontal = 16.dp)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(KyoraCard)
                                        .kyoraClickable { onOpenProfile(m.userId) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 36.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(m.name, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                            if (m.online) {
                                                Spacer(Modifier.width(6.dp))
                                                Box(Modifier.size(7.dp).clip(CircleShape).background(KyoraSuccess))
                                            }
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            RoleBadgeChip(m.role)
                                            Spacer(Modifier.width(8.dp))
                                            Text("${kontribusi[m.userId] ?: 0L} XP", color = KyoraMutedForeground, fontSize = 11.sp)
                                        }
                                    }
                                    if (isMyClan && perms.contains("kick_member") && peringkatJabatan(myData?.role) > peringkatJabatan(m.role)) {
                                        Text(
                                            "Kick",
                                            color = KyoraDestructive,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.kyoraClickable {
                                                konfirmasi = "Keluarkan ${m.name} dari clan?" to { scope.launch {
                                                    api.kickMember(clanId, m.userId).onSuccess { reloadKey++ }
                                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                                }; Unit }
                                            }.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (isMyClan) {
                            item {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (myData?.role == "leader") {
                                        Text(
                                            "Bubarkan Clan",
                                            color = KyoraDestructive,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(50))
                                                .background(KyoraDestructive.copy(alpha = 0.14f))
                                                .kyoraClickable {
                                                    konfirmasi = "Bubarkan clan ini? Tidak bisa dibatalkan." to { scope.launch {
                                                        api.disbandClan(clanId).onSuccess {
                                                            Toast.makeText(ctx, "Clan dibubarkan", Toast.LENGTH_SHORT).show()
                                                            onChanged()
                                                        }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                                    }; Unit }
                                                }
                                                .padding(vertical = 10.dp),
                                        )
                                    } else {
                                        Text(
                                            "Keluar Clan",
                                            color = KyoraDestructive,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(50))
                                                .background(KyoraDestructive.copy(alpha = 0.14f))
                                                .kyoraClickable {
                                                    konfirmasi = "Keluar dari clan ini?" to { scope.launch {
                                                        api.leaveClan(clanId).onSuccess {
                                                            Toast.makeText(ctx, "Berhasil keluar dari clan", Toast.LENGTH_SHORT).show()
                                                            onChanged()
                                                        }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                                    }; Unit }
                                                }
                                                .padding(vertical = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DetailSubTab.INFO -> {
                        item {
                            Text("Pengumuman", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (announcements.isEmpty()) {
                            item {
                                ClanStateCard(ClanIcons.AnnouncementMegaphone, "Belum Ada Pengumuman", "Pengurus belum membuat pengumuman.")
                            }
                        } else {
                            items(announcements, key = { it.id }) { a ->
                                Column(
                                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(ClanIcons.AnnouncementMegaphone, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(a.title, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        if (a.pinned) Text("PIN", color = KyoraPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text(a.body, color = KyoraForeground.copy(alpha = 0.88f), fontSize = 12.5.sp)
                                    Text("Oleh ${a.authorName}", color = KyoraMutedForeground, fontSize = 11.sp)
                                }
                            }
                        }

                        if (isMyClan) {
                            item {
                                Text("Aktivitas Terbaru", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                            if (activities.isEmpty()) {
                                item { ClanStateCard(ClanIcons.ActivityPulse, "Belum Ada Aktivitas", "Jejak aktivitas clan akan muncul di sini.") }
                            } else {
                                items(activities, key = { it.id }) { act ->
                                    Row(
                                        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard).padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(ClanIcons.ActivityPulse, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(act.summary, color = KyoraForeground, fontSize = 12.5.sp)
                                            Text(act.createdAt.take(16).replace("T", " "), color = KyoraMutedForeground, fontSize = 10.5.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DetailSubTab.EKONOMI -> {
                        if (!isMyClan) {
                            item {
                                ClanStateCard(ClanIcons.InviteLock, "Khusus Anggota Clan", "Wallet dan riwayat transaksi hanya terlihat oleh anggota clan.")
                            }
                        } else {
                            item {
                                Text("Kosmetik Clan", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                            items(cosmetics, key = { it.id }) { cos ->
                                Row(
                                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(ClanIcons.CosmeticBadge, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("${cos.name} (${cos.kind})", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(cos.description, color = KyoraMutedForeground, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    when {
                                        cos.equipped -> Text("Dipakai", color = KyoraSuccess, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        cos.owned && perms.contains("edit_clan") -> Text(
                                            "Pasang",
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clip(RoundedCornerShape(50)).background(KyoraAksiIsi).kyoraClickable {
                                                scope.launch {
                                                    api.equipCosmetic(clanId, cos.id).onSuccess { reloadKey++ }
                                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                                }
                                            }.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                        !cos.owned && perms.contains("buy_cosmetic") && cos.unlockType != "season" -> Text(
                                            if (cos.priceKyrstal > 0) "${cos.priceKyrstal} K" else "Klaim",
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clip(RoundedCornerShape(50)).background(KyoraAksiIsi).kyoraClickable {
                                                scope.launch {
                                                    api.buyCosmetic(clanId, cos.id).onSuccess { reloadKey++ }
                                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                                }
                                            }.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }

                            val ledger = walletInfo?.second.orEmpty()
                            item {
                                Text("Riwayat Wallet", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                            if (ledger.isEmpty()) {
                                item { ClanStateCard(ClanIcons.WalletHex, "Belum Ada Transaksi", "Riwayat pemasukan dan pengeluaran wallet akan muncul di sini.") }
                            } else {
                                items(ledger, key = { it.id }) { l ->
                                    Row(
                                        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard).padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(l.note.ifBlank { l.txType }, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text("${l.txType} · saldo akhir ${l.balanceAfter}", color = KyoraMutedForeground, fontSize = 11.sp)
                                        }
                                        val isOut = l.txType == "spend" || l.txType == "cosmetic_purchase"
                                        Text(
                                            "${if (isOut) "-" else "+"}${l.amount}",
                                            color = if (isOut) KyoraDestructive else KyoraSuccess,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DetailSubTab.PENGATURAN -> {
                        item {
                            Box(Modifier.height(520.dp)) {
                                ClanSettingsTab(
                                    api = api,
                                    clan = p.clan,
                                    settings = myData?.settings,
                                    permissions = perms,
                                    onUpdated = { reloadKey++; onChanged() },
                                    onOpenIconPreview = onOpenIconPreview,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    konfirmasi?.let { (judul, aksi) ->
        AlertDialog(
            onDismissRequest = { konfirmasi = null },
            containerColor = LatarAtas,
            title = { Text(judul, color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            confirmButton = {
                TextButton(onClick = { konfirmasi = null; aksi() }) {
                    Text("Ya", color = KyoraDestructive, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { konfirmasi = null }) { Text("Batal", color = KyoraMutedForeground) }
            },
        )
    }

    if (showDonateDialog) {
        var amt by remember { mutableStateOf("50") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDonateDialog = false },
            containerColor = LatarAtas,
            title = { Text("Donasi Kyrstal ke Clan", color = KyoraForeground, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amt, onValueChange = { amt = it.filter(Char::isDigit) }, label = { Text("Jumlah Kyrstal") }, colors = clanFieldColors(), singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it.take(200) }, label = { Text("Catatan (opsional)") }, colors = clanFieldColors(), singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val valAmt = amt.toLongOrNull() ?: 0L
                    if (valAmt <= 0L) return@TextButton
                    showDonateDialog = false
                    scope.launch {
                        api.donate(clanId, valAmt, note.trim(), UUID.randomUUID().toString())
                            .onSuccess { Toast.makeText(ctx, "Donasi $valAmt Kyrstal berhasil!", Toast.LENGTH_SHORT).show(); reloadKey++ }
                            .onFailure { Toast.makeText(ctx, it.message ?: "Donasi gagal", Toast.LENGTH_LONG).show() }
                    }
                }) { Text("Kirim", color = KyoraPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDonateDialog = false }) { Text("Batal", color = KyoraMutedForeground) }
            },
        )
    }
}

/** Urutan jabatan, sama dengan `PERINGKAT_ROLE` di server. */
private fun peringkatJabatan(role: String?): Int = when (role) {
    "leader" -> 50
    "vice" -> 40
    "admiral" -> 30
    "officer" -> 20
    "member" -> 10
    else -> 0
}

/** Halaman detail satu clan di luar hub — dibuka dari Leaderboard. */
@Composable
internal fun ClanDetailLayar(clanId: String, onBack: () -> Unit, onOpenProfile: (String) -> Unit) {
    val api = remember { ClanApi(KyoraApplication.repo.cloud) }
    var myData by remember { mutableStateOf<ClanMeData?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var lihatIkon by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) { api.getMyClan().onSuccess { myData = it } }

    if (lihatIkon) {
        BackHandler { lihatIkon = false }
        ClanIconPreviewScreen(onBack = { lihatIkon = false })
        return
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().kyoraAmbientGlow()) {
        com.kyora.app.ui.components.KyoraPageTitle(
            title = "Clan",
            onBack = onBack,
            modifier = Modifier.padding(horizontal = 16.dp),
            ringkas = true,
        )
        ClanDetailView(
            api = api,
            clanId = clanId,
            myData = myData,
            onOpenProfile = onOpenProfile,
            onChanged = { refreshKey++ },
            onOpenIconPreview = { lihatIkon = true },
        )
    }
}

@Composable
private fun CreateClanDialog(
    onDismiss: () -> Unit,
    onSubmit: (name: String, tag: String, desc: String, type: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("public") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LatarAtas,
        title = { Text("Buat Clan Baru", color = KyoraForeground, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(24) }, label = { Text("Nama Clan (3–24)") }, colors = clanFieldColors(), singleLine = true)
                OutlinedTextField(value = tag, onValueChange = { tag = it.uppercase().take(5) }, label = { Text("Tag (2–5 huruf/angka)") }, colors = clanFieldColors(), singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(300) }, label = { Text("Deskripsi") }, colors = clanFieldColors())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("public" to "Publik", "approval" to "Persetujuan", "invite_only" to "Undangan").forEach { (k, l) ->
                        val sel = type == k
                        Text(
                            l,
                            color = if (sel) Color.White else KyoraMutedForeground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) KyoraAksiIsi else KyoraSecondary)
                                .kyoraClickable { type = k }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(name.trim(), tag.trim(), desc.trim(), type) }) {
                Text("Buat", color = KyoraPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = KyoraMutedForeground) }
        },
    )
}
