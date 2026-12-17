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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ClanActivityItem
import com.kyora.app.data.ClanConfig
import com.kyora.app.data.ClanContributionInfo
import com.kyora.app.data.ClanLevelData
import com.kyora.app.data.ClanAnnouncementItem
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanCosmeticItem
import com.kyora.app.data.ClanDailyRewardStatus
import com.kyora.app.data.ClanDetailData
import com.kyora.app.data.ClanInviteItem
import com.kyora.app.data.ClanLeaderboardItem
import com.kyora.app.data.ClanLedgerItem
import com.kyora.app.data.ClanMeData
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ClanNotificationItem
import com.kyora.app.data.ClanProfileData
import com.kyora.app.data.ClanSummary
import com.kyora.app.data.ClanWalletSummary
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraAlertDialog
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.components.warnaKolomPopup
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.icons.RoleBadgeChip
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraDestructive
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.UUID

private enum class HubTab(val label: String) {
    BERANDA("Beranda"),
    CHAT("Chat"),
    HALL("Hall"),
    GACHA("Gacha"),
    PERINGKAT("Peringkat"),
}

/** Ubah timestamp ISO server menjadi kalimat relatif ("2 jam lalu"). */
internal fun waktuRelatifIso(iso: String): String {
    if (iso.isBlank()) return "baru saja"
    val ms = runCatching { java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli() }
        .recoverCatching { java.time.Instant.parse(iso).toEpochMilli() }
        .getOrNull()
    return if (ms == null) iso.take(16).replace("T", " ") else timeAgo(ms)
}

/** Label Indonesia untuk txType ledger wallet clan. */
internal fun labelTxType(txType: String): String = when (txType) {
    "donation" -> "Donasi"
    "spend" -> "Pengeluaran"
    "level_up_reward" -> "Bonus Naik Level"
    "season_reward" -> "Hadiah Season"
    "cosmetic_purchase" -> "Beli Kosmetik"
    "gacha_pull" -> "Gacha Emblem"
    "gacha_refund" -> "Refund Duplikat"
    "identity_change" -> "Ganti Identitas"
    else -> txType.ifBlank { "Transaksi" }
}

/** Label Indonesia untuk tipe aktivitas clan. */
internal fun labelAktivitas(actionType: String): String = when (actionType) {
    "clan_created" -> "DIBUAT"
    "member_joined" -> "GABUNG"
    "member_left" -> "KELUAR"
    "member_kicked" -> "DIKELUARKAN"
    "role_changed" -> "ROLE"
    "leader_transferred" -> "PINDAH LEADER"
    "identity_changed" -> "IDENTITAS"
    "tag_changed" -> "TAG"
    "announcement_posted" -> "PENGUMUMAN"
    "announcement_pinned" -> "PENGUMUMAN"
    "announcement_unpinned" -> "PENGUMUMAN"
    "bulletin_updated" -> "PENGUMUMAN"
    "request_created" -> "MINTA JOIN"
    "request_approved" -> "DITERIMA"
    "request_rejected" -> "DITOLAK"
    "recruitment_changed" -> "REKRUTMEN"
    "wallet_donation" -> "DONASI"
    "wallet_spend" -> "PENGELUARAN"
    "level_up" -> "NAIK LEVEL"
    "cosmetic_bought" -> "KOSMETIK"
    "season_reward" -> "HADIAH SEASON"
    "chat_muted" -> "MODERASI"
    else -> actionType.uppercase().replace('_', ' ')
}

@Composable
fun ClanHubScreen(
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val api = remember { ClanApi(KyoraApplication.repo.cloud) }
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(HubTab.BERANDA) }
    var detailClanId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showIconPreview by remember { mutableStateOf(false) }
    var showKelola by remember { mutableStateOf(false) }

    var myData by remember { mutableStateOf<ClanMeData?>(null) }
    var myLoading by remember { mutableStateOf(true) }
    var myError by remember { mutableStateOf<String?>(null) }
    var clanConfig by remember { mutableStateOf(ClanConfig()) }
    var walletBalance by remember { mutableLongStateOf(0L) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) { api.getConfig().onSuccess { clanConfig = it } }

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

    val myClan = myData?.clan
    if (myClan != null && tab == HubTab.HALL && detailClanId == null) {
        BackHandler { tab = HubTab.BERANDA }
        ClanHallScreen(
            api = api,
            clanId = myClan.id,
            isHost = myData?.role == "leader" || myData?.role == "vice",
            onBack = { tab = HubTab.BERANDA },
        )
        return
    }

    BackHandler {
        if (detailClanId != null) {
            detailClanId = null
        } else if (tab != HubTab.BERANDA) {
            tab = HubTab.BERANDA
        } else {
            onBack()
        }
    }

    Column(modifier = Modifier.fillMaxSize().kyoraAmbientGlow()) {
        com.kyora.app.ui.components.KyoraPageTitle(
            title = when {
                detailClanId != null -> "Detail Clan"
                myClan != null && tab == HubTab.BERANDA -> ""
                myClan != null && tab == HubTab.CHAT -> "Chat Clan"
                myClan != null && tab == HubTab.GACHA -> "Gacha Clan"
                myClan != null && tab == HubTab.PERINGKAT -> "Peringkat Clan"
                else -> "Clan"
            },
            onBack = {
                when {
                    detailClanId != null -> detailClanId = null
                    tab != HubTab.BERANDA -> tab = HubTab.BERANDA
                    else -> onBack()
                }
            },
            modifier = Modifier.padding(horizontal = 16.dp),
            ringkas = true,
            actions = {
                if (myClan != null && detailClanId == null && tab == HubTab.BERANDA) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ClanKaca)
                            .kyoraClickable { showKelola = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(KyoraIcons.MoreVert, contentDescription = "Menu Clan", tint = KyoraForeground, modifier = Modifier.size(20.dp))
                    }
                } else if (myClan == null && !myLoading) {
                    Text(
                        "+ Buat Clan",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ClanUnguPenuh)
                            .kyoraClickable { showCreateDialog = true }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            },
        )

        val detailId = detailClanId
        if (detailId != null) {
            ClanDetailView(
                api = api,
                clanId = detailId,
                myData = myData,
                onOpenProfile = onOpenProfile,
                onChanged = { refreshKey++ },
                onOpenIconPreview = { showIconPreview = true },
                onBackToList = { detailClanId = null },
            )
        } else {
            // Segmented tab atas hanya tampil saat belum punya clan (Beranda | Peringkat)
            if (!myLoading && myData != null && myClan == null) {
                val daftarTab = listOf(HubTab.BERANDA to "Beranda", HubTab.PERINGKAT to "Peringkat")
                if (daftarTab.none { it.first == tab }) tab = HubTab.BERANDA
                SegmentedTabClan(
                    items = daftarTab.map { it.first.name to it.second },
                    selected = tab.name,
                    onSelect = { kode -> HubTab.entries.firstOrNull { it.name == kode }?.let { tab = it } },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    HubTab.BERANDA -> if (myClan != null) ClanSayaBeranda(
                        api = api,
                        myData = myData!!,
                        refreshKey = refreshKey,
                        onOpenProfile = onOpenProfile,
                        onOpenChat = { tab = HubTab.CHAT },
                        onOpenHall = { tab = HubTab.HALL },
                        onOpenGacha = { tab = HubTab.GACHA },
                        onOpenPeringkat = { tab = HubTab.PERINGKAT },
                        onWalletLoaded = { walletBalance = it },
                        onChanged = { refreshKey++ },
                    ) else ClanBerandaTab(
                        api = api,
                        myData = myData,
                        myLoading = myLoading,
                        myError = myError,
                        onRetryMy = { refreshKey++ },
                        onOpenClan = { cid -> detailClanId = cid },
                        onJoinedOrChanged = { refreshKey++ },
                        onOpenCreate = { showCreateDialog = true },
                    )
                    HubTab.CHAT -> {
                        if (myClan == null) {
                            ClanStateCard(
                                icon = ClanIcons.ClanChat,
                                title = "Belum Ada Clan",
                                subtitle = "Gabung atau buat clan dulu untuk memakai chat clan.",
                                actionLabel = "Buat Clan Baru",
                                onAction = { showCreateDialog = true },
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
                    HubTab.GACHA -> {
                        if (myClan == null) {
                            tab = HubTab.BERANDA
                        } else {
                            ClanGachaScreen(
                                api = api,
                                clanId = myClan.id,
                                clanTag = myClan.tag,
                                canManage = myData?.role == "leader" || myData?.role == "vice",
                                walletBalance = walletBalance,
                                onChanged = { refreshKey++ },
                            )
                        }
                    }
                    HubTab.HALL -> Unit
                    HubTab.PERINGKAT -> PapanClan(api = api, onSelectClan = { detailClanId = it })
                }
            }
        }
    }

    val dataKelola = myData
    if (showKelola && dataKelola?.clan != null) {
        KelolaClanSheet(
            api = api,
            myData = dataKelola,
            walletBalance = walletBalance,
            onDismiss = { showKelola = false },
            onOpenGacha = {
                showKelola = false
                tab = HubTab.GACHA
            },
            onChanged = { refreshKey++ },
            onLeftOrDisbanded = {
                showKelola = false
                tab = HubTab.BERANDA
                refreshKey++
            },
            onOpenTutorial = {
                showKelola = false
                showIconPreview = true
            },
        )
    }

    if (showCreateDialog) {
        CreateClanDialog(
            config = clanConfig,
            onDismiss = { showCreateDialog = false },
            onSubmit = { name, tag, desc, type, minLevel ->
                scope.launch {
                    api.createClan(name, tag, desc, type, minLevel = minLevel).onSuccess { created ->
                        showCreateDialog = false
                        tab = HubTab.BERANDA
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
    onOpenCreate: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var listLoading by remember { mutableStateOf(true) }
    var listError by remember { mutableStateOf<String?>(null) }
    var clans by remember { mutableStateOf<List<ClanSummary>>(emptyList()) }
    var rekomendasi by remember { mutableStateOf<List<ClanLeaderboardItem>>(emptyList()) }
    var invites by remember { mutableStateOf<List<ClanInviteItem>>(emptyList()) }
    var config by remember { mutableStateOf(ClanConfig()) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) { api.getConfig().onSuccess { config = it } }

    LaunchedEffect(query, filter, reload) {
        listLoading = true
        listError = null
        val tipe = when (filter) {
            "open" -> "open"
            "approval" -> "approval"
            "invite" -> "invite"
            else -> ""
        }
        coroutineScope {
            val dInv = async { api.getMyInvites() }
            val dRek = async { api.getLeaderboard("level", "all") }
            val dList = async { api.listClans(query.trim(), membershipType = tipe, sort = "new") }
            dInv.await().onSuccess { invites = it }
            dRek.await().onSuccess { rekomendasi = it.take(3) }
            dList.await().onSuccess {
                clans = it.items
                listLoading = false
            }.onFailure {
                listError = it.message ?: "Gagal memuat daftar clan."
                listLoading = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp + RuangBawah.mini),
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
        } else {
            item { ClanOnboardingCard(config = config, onOpenCreate = onOpenCreate) }
        }

        if (invites.isNotEmpty()) {
            item {
                Text(
                    "UNDANGAN MASUK (${invites.size})",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                )
            }
            items(invites, key = { it.id }) { inv ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ClanKaca)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${inv.clanName} [${inv.clanTag}]", color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text("Diundang oleh ${inv.inviterName} · ${waktuRelatifIso(inv.createdAt)}", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    }
                    Text("Terima", color = KyoraSuccess, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.kyoraClickable {
                        scope.launch {
                            api.respondInvite(inv.id, true).onSuccess {
                                Toast.makeText(ctx, "Berhasil bergabung ke ${inv.clanName}", Toast.LENGTH_SHORT).show()
                                onJoinedOrChanged(); reload++
                            }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                        }
                    }.padding(horizontal = 8.dp, vertical = 4.dp))
                    Text("Tolak", color = KyoraDestructive, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.kyoraClickable {
                        scope.launch { api.respondInvite(inv.id, false).onSuccess { reload++ } }
                    }.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }

        if (rekomendasi.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("REKOMENDASI CLAN", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rekomendasi.forEachIndexed { idx, c ->
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(ClanKaca)
                                    .kyoraClickable { onOpenClan(c.clanId) }.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text("#${idx + 1}", color = KyoraGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                LogoClanBulat(c.logoUrl, c.tag, warnaClan(c.clanId), 34.dp, tier = tierDariLevel(c.level))
                                Text(c.name, color = KyoraForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Lv.${c.level} · ${c.memberCount} anggota", color = KyoraMutedForeground, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("JELAJAH CLAN", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari nama atau tag clan", color = KyoraMutedForeground, fontSize = 13.sp) },
                    singleLine = true,
                    colors = warnaKolomPopup(),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "Semua", "open" to "Terbuka", "approval" to "Persetujuan", "invite" to "Undangan").forEach { (k, label) ->
                        ChipPilih(label, filter == k) { filter = k }
                    }
                }
            }
        }

        when {
            listLoading -> item { ClanSkeletonList(4) }
            listError != null -> item {
                ClanStateCard(icon = ClanIcons.ClanCrest, title = "Gagal Memuat Daftar Clan", subtitle = listError ?: "Terjadi kesalahan.", actionLabel = "Coba Lagi", onAction = { reload++ })
            }
            clans.isEmpty() -> item {
                ClanStateCard(icon = ClanIcons.ClanCrest, title = "Clan Tidak Ditemukan", subtitle = "Belum ada clan yang cocok dengan pencarianmu.")
            }
            else -> items(clans, key = { it.id }) { c ->
                KartuClanBrowse(
                    clan = c,
                    milikku = myData?.clan?.id == c.id,
                    onClick = { onOpenClan(c.id) },
                    onJoin = {
                        scope.launch {
                            api.joinClan(c.id).onSuccess {
                                Toast.makeText(ctx, "Berhasil bergabung ke ${c.name}!", Toast.LENGTH_SHORT).show()
                                onJoinedOrChanged()
                            }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal bergabung", Toast.LENGTH_LONG).show() }
                        }
                    },
                    onRequest = {
                        scope.launch {
                            api.requestJoin(c.id).onSuccess {
                                Toast.makeText(ctx, "Permintaan bergabung ke ${c.name} terkirim!", Toast.LENGTH_SHORT).show()
                                reload++
                            }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal mengirim permintaan", Toast.LENGTH_LONG).show() }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ClanOnboardingCard(config: ClanConfig, onOpenCreate: () -> Unit) {
    val bentuk = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().bannerKacaClan(bentuk)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Bikin clan sendiri", color = KyoraForeground, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            TagBadgeGlow("TAG", KyoraPrimary)
        }
        Text(
            "Pilih nama & tag (maks 5 huruf). Tag tampil di samping nama semua anggota clan. Makin aktif anggota, makin tinggi level clan dan makin keren efek tagnya.",
            color = KyoraForeground.copy(alpha = 0.78f),
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Text(
            "Syarat buat clan: Level ${config.createMinLevel} dan ${formatRupiah(config.createCostKyrstal)} Kyrstal. Keluar/dikeluarkan dari clan punya jeda 24 jam.",
            color = KyoraMutedForeground,
            fontSize = 11.sp,
        )
        TombolPilLebar(
            label = "+ Buat clan · ${formatRupiah(config.createCostKyrstal)} Kyrstal",
            ikon = ClanIcons.ClanCrestActive,
            onClick = onOpenCreate,
        )
    }
}

@Composable
private fun KartuClanBrowse(
    clan: ClanSummary,
    milikku: Boolean,
    onClick: () -> Unit,
    onJoin: () -> Unit,
    onRequest: () -> Unit,
) {
    val penuh = clan.memberCount >= clan.maxMembers
    val badge = when {
        penuh -> "Penuh" to KyoraDestructive
        clan.joinPolicy == "approval" -> "Persetujuan" to KyoraGold
        clan.joinPolicy == "invite" -> "Undangan" to KyoraPrimary
        else -> "Terbuka" to KyoraSuccess
    }
    val aksen = warnaIdentitasClan(clan)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ClanKaca).kyoraClickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmblemClan(
            logoUrl = clan.logoUrl,
            tag = clan.tag,
            warna = aksen,
            ukuran = 46.dp,
            tier = emblemIdentitasClan(clan, tierDariLevel(clan.level)),
            level = clan.level,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    clan.name,
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                TagBadgeGlow(clan.tag, aksen)
                if (milikku) {
                    Text("Clanmu", color = KyoraPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(50)).background(KyoraPrimary.copy(alpha = 0.16f)).padding(horizontal = 7.dp, vertical = 2.dp))
                }
            }
            Text(
                "Lv ${clan.level} · ${clan.memberCount}/${clan.maxMembers} anggota" + if (clan.minLevel > 1) " · Min Lv.${clan.minLevel}" else "",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(badge.first, color = badge.second, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                if (clan.totalXp > 0L) {
                    Text("${formatRupiah(clan.totalXp)} EXP", color = ClanUngu, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (!milikku && !penuh) {
            Spacer(Modifier.width(8.dp))
            val label = when (clan.joinPolicy) {
                "open" -> "Gabung"
                "approval" -> "Ajukan"
                else -> "Lihat"
            }
            TombolKecil(label, if (clan.joinPolicy == "invite") KyoraSecondary else ClanUnguPenuh) {
                when (clan.joinPolicy) {
                    "open" -> onJoin()
                    "approval" -> onRequest()
                    else -> onClick()
                }
            }
        }
    }
}

/** Detail clan (milik sendiri atau clan lain). */
@Composable
internal fun ClanDetailView(
    api: ClanApi,
    clanId: String,
    myData: ClanMeData?,
    onOpenProfile: (String) -> Unit,
    onChanged: () -> Unit,
    onOpenIconPreview: () -> Unit,
    onBackToList: (() -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var panel by remember { mutableStateOf<PanelClan?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<ClanProfileData?>(null) }
    var detail by remember { mutableStateOf<ClanDetailData?>(null) }
    var members by remember { mutableStateOf<List<ClanMemberItem>>(emptyList()) }
    var dailyStatus by remember { mutableStateOf<ClanDailyRewardStatus?>(null) }
    var announcements by remember { mutableStateOf<List<ClanAnnouncementItem>>(emptyList()) }
    var activities by remember { mutableStateOf<List<ClanActivityItem>>(emptyList()) }
    var walletInfo by remember { mutableStateOf<Pair<ClanWalletSummary, List<ClanLedgerItem>>?>(null) }
    var kontribusiDonasi by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var kontribusiInfo by remember { mutableStateOf<Map<String, ClanContributionInfo>>(emptyMap()) }
    var konfirmasi by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var showDonateDialog by remember { mutableStateOf(false) }
    var aksiMember by remember { mutableStateOf<ClanMemberItem?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val isMyClan = myData?.clan?.id == clanId
    val perms = if (isMyClan) myData?.permissions ?: emptySet() else detail?.permissions ?: emptySet()

    LaunchedEffect(clanId, reloadKey, isMyClan) {
        if (profile?.clan?.id != clanId) loading = true
        error = null
        coroutineScope {
            val dProf = async { api.getClanProfile(clanId) }
            val dDet = async { api.getClanDetail(clanId) }
            val dMem = async {
                val semua = mutableListOf<ClanMemberItem>()
                var kursor: String? = null
                do {
                    val hal = api.getMembers(clanId, kursor).getOrNull() ?: break
                    semua += hal.items
                    kursor = hal.nextCursor
                } while (kursor != null)
                semua.distinctBy { it.userId }
            }
            val dContrib = async { api.getContributionsInfo(clanId) }
            val dAnn = async { api.getAnnouncements(clanId) }
            val dDon = if (isMyClan) async { api.getDonations(clanId, "") } else null
            val dDaily = if (isMyClan) async { api.getDailyReward(clanId) } else null
            val dWal = if (isMyClan) async { api.getWallet(clanId) } else null
            val dAct = if (isMyClan) async { api.getActivity(clanId) } else null

            dProf.await().onSuccess { p ->
                profile = p
                loading = false
            }.onFailure {
                error = it.message ?: "Gagal memuat profil clan."
                loading = false
            }
            dDet.await().onSuccess { detail = it }
            members = dMem.await()
            dContrib.await().onSuccess { kontribusiInfo = it }
            dAnn.await().onSuccess { announcements = it }
            dDon?.await()?.onSuccess { report ->
                kontribusiDonasi = report.items.associate { it.userId to it.totalDonated }
            }
            dDaily?.await()?.onSuccess { dailyStatus = it }
            dWal?.await()?.onSuccess { walletInfo = it }
            dAct?.await()?.onSuccess { activities = it }
        }
    }

    fun aksi(sukses: String, setelah: () -> Unit = { reloadKey++; onChanged() }, kerja: suspend () -> Result<Unit>) {
        scope.launch {
            kerja().onSuccess { Toast.makeText(ctx, sukses, Toast.LENGTH_SHORT).show(); setelah() }
                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
        }
    }

    val p = profile
    when {
        loading -> ClanSkeletonList(5)
        p == null -> ClanStateCard(icon = ClanIcons.ClanCrest, title = "Profil Clan Gagal Dimuat", subtitle = error ?: "Terjadi kesalahan.", actionLabel = "Coba Lagi", onAction = { reloadKey++ })
        else -> {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 120.dp + RuangBawah.mini),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (onBackToList != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.kyoraClickable(onClick = onBackToList).padding(vertical = 4.dp)) {
                        Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Kembali ke daftar clan", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                HeroClanCard(
                    clan = p.clan.copy(memberCount = p.memberCount),
                    level = p.progression.level,
                    progress = p.progression.progress,
                    xpLabel = if (p.progression.level >= 50) "Level maksimum tercapai"
                    else "${formatRupiah(p.progression.xp)} / ${formatRupiah(p.progression.nextLevelXp)} EXP ke Lv ${p.progression.level + 1}",
                    weeklyXp = p.weeklyXp,
                    weeklyRank = p.weeklyRank,
                    badgeTier = p.badgeTier,
                    topContributors = p.topContributors,
                )

                val d = detail
                val penuh = p.clan.memberCount >= p.clan.maxMembers
                if (isMyClan) {
                    TombolPilLebar(
                        if (myData?.role == "leader") "Kamu Ketua clan ini" else "Kamu anggota clan ini",
                        ClanIcons.ClanCrestActive,
                        aktif = false,
                    ) { }
                } else if (myData != null) {
                    if (myData.clan != null) {
                        TombolPilLebar("Kamu sudah tergabung di clan lain", ClanIcons.InviteLock, aktif = false) { }
                    } else when {
                        d == null -> Unit
                        d.isMember -> TombolPilLebar("Kamu anggota clan ini", ClanIcons.ClanCrestActive, aktif = false) { }
                        d.pendingRequestId != null -> {
                            TombolPilLebar("Menunggu persetujuan (batalkan)", ClanIcons.JoinGate) {
                                aksi("Permintaan dibatalkan") { api.cancelJoinRequest(d.pendingRequestId) }
                            }
                        }
                        d.pendingInviteId != null -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.weight(1f)) {
                                    TombolPilLebar("Terima undangan", ClanIcons.JoinGate) {
                                        aksi("Berhasil bergabung") { api.respondInvite(d.pendingInviteId, true) }
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    TombolBesar("Tolak", ClanIcons.InviteLock, utama = false, Modifier.fillMaxWidth()) {
                                        aksi("Undangan ditolak") { api.respondInvite(d.pendingInviteId, false) }
                                    }
                                }
                            }
                        }
                        penuh -> TombolPilLebar("Clan penuh", ClanIcons.JoinGate, aktif = false) { }
                        p.clan.joinPolicy == "open" -> TombolPilLebar("Gabung Clan", ClanIcons.JoinGate) {
                            aksi("Berhasil bergabung") { api.joinClan(clanId) }
                        }
                        p.clan.joinPolicy == "approval" -> TombolPilLebar("Minta gabung", ClanIcons.JoinGate) {
                            aksi("Permintaan bergabung dikirim") { api.requestJoin(clanId) }
                        }
                        else -> TombolPilLebar("Clan undangan — minta diundang", ClanIcons.InviteLock, aktif = false) { }
                    }
                    if (!isMyClan && myData.clan == null && penuh) {
                        BannerInfoClan("Clan ini sudah penuh.")
                    }
                }

                // Kontributor (3 teratas) di atas daftar anggota
                Text("Kontributor", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (p.topContributors.isEmpty()) {
                    Text("Belum ada kontributor.", color = KyoraMutedForeground, fontSize = 12.sp)
                } else {
                    p.topContributors.take(3).forEachIndexed { i, k ->
                        BarisKontributorClan(
                            peringkat = i + 1,
                            kontributor = k,
                            onClick = { onOpenProfile(k.userId) },
                        )
                    }
                }

                // Daftar anggota
                val urut = members.sortedWith(
                    compareByDescending<ClanMemberItem> { peringkatJabatan(it.role) }
                        .thenByDescending { kontribusiInfo[it.userId]?.weeklyXp ?: 0L }
                        .thenByDescending { kontribusiInfo[it.userId]?.totalXp ?: 0L }
                        .thenBy { it.joinedAt },
                )
                if (urut.isEmpty()) {
                    Text("Belum ada anggota.", color = KyoraMutedForeground, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    urut.forEach { m ->
                        val k = kontribusiInfo[m.userId]
                        BarisAnggotaClan(
                            member = m,
                            weeklyXp = k?.weeklyXp ?: 0L,
                            totalXp = k?.totalXp ?: 0L,
                            onClick = { if (isMyClan && myData != null) aksiMember = m else onOpenProfile(m.userId) },
                        )
                    }
                }

                // Pengumuman clan (tanpa tabel informasi terpisah)
                if (p.clan.bulletinText.isNotBlank()) {
                    DetailKartu("Papan Pengumuman", ClanIcons.AnnouncementMegaphone) {
                        Text(p.clan.bulletinText, color = KyoraForeground, fontSize = 12.5.sp, lineHeight = 18.sp)
                    }
                }

                if (isMyClan) {
                    // Kas & riwayat transaksi
                    DetailKartu("Kas & Riwayat Transaksi", ClanIcons.WalletHexActive) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Saldo kas", color = KyoraMutedForeground, fontSize = 11.sp)
                                Text("${formatRupiah(p.wallet.balance)} Kyrstal", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Black)
                            }
                            TombolKecil("Donasi", ClanUnguPenuh) { showDonateDialog = true }
                        }
                        val ledger = walletInfo?.second.orEmpty()
                        if (ledger.isEmpty()) {
                            Text("Belum ada transaksi.", color = KyoraMutedForeground, fontSize = 12.sp)
                        } else {
                            ledger.take(15).forEach { l ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(l.note.ifBlank { labelTxType(l.txType) }, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${labelTxType(l.txType)} · ${waktuRelatifIso(l.createdAt)}", color = KyoraMutedForeground, fontSize = 10.5.sp)
                                    }
                                    val keluar = l.txType == "spend" || l.txType == "cosmetic_purchase" || l.txType == "gacha_pull" || l.txType == "identity_change"
                                    Text(
                                        "${if (keluar) "-" else "+"}${l.amount}",
                                        color = if (keluar) KyoraDestructive else KyoraSuccess,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    // Gacha
                    DetailKartu("Gacha", ClanIcons.CosmeticBadge) {
                        GachaClanContent(
                            api = api,
                            clanId = clanId,
                            canManage = myData?.role == "leader" || myData?.role == "vice",
                            walletBalance = p.wallet.balance,
                            onChanged = { reloadKey++; onChanged() },
                        )
                    }

                    // Riwayat aktivitas
                    DetailKartu("Riwayat Aktivitas", ClanIcons.ActivityPulse) {
                        if (activities.isEmpty()) {
                            Text("Belum ada aktivitas.", color = KyoraMutedForeground, fontSize = 12.sp)
                        } else {
                            activities.take(15).forEach { act ->
                                Column {
                                    Text("${labelAktivitas(act.actionType)} · ${act.summary}", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${act.actorName ?: "Sistem"} · ${waktuRelatifIso(act.createdAt)}", color = KyoraMutedForeground, fontSize = 10.5.sp)
                                }
                            }
                        }
                    }
                }

                if (isMyClan) {
                    val ketua = myData?.role == "leader"
                    Text(
                        if (ketua) "Bubarkan Clan" else "Keluar Clan",
                        color = KyoraDestructive,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(KyoraDestructive.copy(alpha = 0.14f)).kyoraClickable {
                            konfirmasi = if (ketua) "Bubarkan clan ini? Tidak bisa dibatalkan." to { aksi("Clan dibubarkan") { api.disbandClan(clanId) } }
                            else "Keluar dari clan ini?" to { aksi("Berhasil keluar dari clan") { api.leaveClan(clanId) } }
                        }.padding(vertical = 12.dp),
                    )
                }
            }

            if (panel == PanelClan.PENGATURAN) {
                KyoraSheet(onDismiss = { panel = null }, permukaanKaca = true) {
                    SheetHeader("Atur Clan", icon = ClanIcons.LevelOrbit)
                    Box(Modifier.fillMaxWidth().height(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * 0.7f)) {
                        ClanSettingsTab(
                            api = api,
                            clan = p.clan,
                            settings = myData?.settings,
                            permissions = perms,
                            onUpdated = { reloadKey++; onChanged() },
                            onOpenIconPreview = { panel = null; onOpenIconPreview() },
                        )
                    }
                }
            }
        }
    }

    konfirmasi?.let { (judul, jalankan) ->
        KyoraAlertDialog(
            onDismissRequest = { konfirmasi = null },
            title = { Text(judul) },
            confirmButton = { TextButton(onClick = { konfirmasi = null; jalankan() }) { Text("Ya") } },
            dismissButton = { TextButton(onClick = { konfirmasi = null }) { Text("Batal") } },
            bahaya = true,
        )
    }

    if (showDonateDialog) {
        DonasiDialog(api = api, clanId = clanId, status = dailyStatus, onDismiss = { showDonateDialog = false }, onDone = { reloadKey++; onChanged() })
    }
    val dm = myData
    aksiMember?.let { m ->
        if (dm != null) {
            SheetAksiAnggota(
                api = api,
                clanId = clanId,
                myData = dm,
                m = m,
                kontribusiDonasi = kontribusiDonasi[m.userId] ?: kontribusiInfo[m.userId]?.totalDonated ?: 0L,
                onDismiss = { aksiMember = null },
                onOpenProfile = onOpenProfile,
                onChanged = { reloadKey++; onChanged() },
            )
        }
    }
}

@Composable
private fun DetailKartu(judul: String, ikon: ImageVector, isi: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ClanKaca).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ikon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(judul, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        isi()
    }
}

@Composable
private fun DetailBaris(label: String, nilai: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = KyoraMutedForeground, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
        Text(nilai, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun DonasiDialog(api: ClanApi, clanId: String, status: ClanDailyRewardStatus?, onDismiss: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val batasHarian = status?.dailyLimit ?: 100L
    val sisa = (batasHarian - (status?.todayDonated ?: 0L)).coerceAtLeast(0L)
    val habis = status != null && sisa <= 0L
    val maksInput = if (status != null) sisa.coerceAtLeast(1L) else 100_000L
    var amt by remember(sisa) { mutableStateOf(minOf(50L, maksInput)) }
    var note by remember { mutableStateOf("") }
    KyoraAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Donasi Kyrstal ke Clan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (habis) {
                    Text(
                        "Batas donasi harianmu (${status?.todayDonated}/${status?.dailyLimit} Kyrstal) sudah tercapai. Kembali lagi besok ya!",
                        color = KyoraGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TombolKecil("-", KyoraSecondary, KyoraForeground) { amt = (amt - 10).coerceIn(1L, maksInput) }
                        OutlinedTextField(
                            value = amt.toString(),
                            onValueChange = {
                                val parsed = it.filter(Char::isDigit).toLongOrNull() ?: 0L
                                amt = parsed.coerceIn(1L, maksInput)
                            },
                            label = { Text("Jumlah Kyrstal") },
                            colors = warnaKolomPopup(),
                            shape = RoundedCornerShape(18.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        TombolKecil("+", KyoraSecondary, KyoraForeground) { amt = (amt + 10).coerceIn(1L, maksInput) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TombolKecil("Max", KyoraPrimary.copy(alpha = 0.2f), KyoraPrimary) { amt = maksInput }
                        TombolKecil("Reset", KyoraSecondary, KyoraForeground) { amt = 1L }
                    }
                    if (status != null) {
                        Text("Batas harian: ${status.todayDonated}/${status.dailyLimit} · sisa $sisa Kyrstal", color = KyoraMutedForeground, fontSize = 11.sp)
                    }
                    Text("Estimasi kontribusi: +${formatRupiah(amt * 10L)} EXP clan (1 Kyrstal = 10 XP).", color = ClanUngu, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedTextField(value = note, onValueChange = { note = it.take(200) }, label = { Text("Catatan (opsional)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (status != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Klaim harian", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (status.claimed) "Sudah diklaim hari ini" else "+${status.rewardKyrstal} Kyrstal",
                                color = KyoraMutedForeground,
                                fontSize = 11.sp,
                            )
                        }
                        if (!status.claimed) {
                            TombolKecil("Klaim", KyoraGold.copy(alpha = 0.22f), KyoraGold) {
                                scope.launch {
                                    api.claimDailyReward(clanId)
                                        .onSuccess { Toast.makeText(ctx, "Hadiah harian diklaim!", Toast.LENGTH_SHORT).show(); onDismiss(); onDone() }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !habis && amt > 0L, onClick = {
                if (habis || amt <= 0L) return@TextButton
                val jumlah = amt
                onDismiss()
                scope.launch {
                    api.donate(clanId, jumlah, note.trim(), UUID.randomUUID().toString())
                        .onSuccess { Toast.makeText(ctx, "Donasi $jumlah Kyrstal berhasil!", Toast.LENGTH_SHORT).show(); onDone() }
                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                }
            }) { Text("Kirim") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
internal fun TombolBesar(label: String, ikon: ImageVector, utama: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(48.dp).clip(RoundedCornerShape(50)).background(if (utama) ClanUnguPenuh else KyoraSecondary).kyoraClickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ikon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun TombolMenu(label: String, ikon: ImageVector, warna: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(92.dp).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(warna.copy(alpha = 0.26f), warna.copy(alpha = 0.06f), KyoraCard))).kyoraClickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(ikon, contentDescription = null, tint = warna, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(8.dp))
        Text(label, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun TombolKecil(label: String, latar: Color = ClanUnguPenuh, teks: Color = Color.White, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        label,
        color = teks,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = modifier.clip(RoundedCornerShape(50)).background(latar).kyoraClickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
internal fun ChipPilih(label: String, aktif: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (aktif) Color.White else KyoraMutedForeground,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (aktif) ClanUnguPenuh else ClanKaca).kyoraClickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun BarisPanel(isi: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca).padding(12.dp), verticalAlignment = Alignment.CenterVertically, content = isi)
}

@Composable
private fun KosongPanel(teks: String) {
    Text(teks, color = KyoraMutedForeground, fontSize = 12.5.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
}

internal fun peringkatJabatan(role: String?): Int = when (role) {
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
        com.kyora.app.ui.components.KyoraPageTitle(title = "Clan", onBack = onBack, modifier = Modifier.padding(horizontal = 16.dp), ringkas = true)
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
    config: ClanConfig,
    onDismiss: () -> Unit,
    onSubmit: (name: String, tag: String, desc: String, type: String, minLevel: Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("public") }
    var minLevel by remember { mutableStateOf("1") }
    val valid = name.trim().length in 3..24 && tag.trim().length in 2..5
    KyoraAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Clan Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(24) }, label = { Text("Nama Clan (3–24)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true)
                OutlinedTextField(value = tag, onValueChange = { tag = it.filter { ch -> ch.isLetterOrDigit() }.uppercase().take(5) }, label = { Text("Tag (2–5 huruf/angka)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(300) }, label = { Text("Deskripsi") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp))
                Text(
                    "Syarat membuat clan: Level ${config.createMinLevel} dan ${formatRupiah(config.createCostKyrstal)} Kyrstal (dipotong saat clan dibuat). Setelah keluar atau di-kick, ada jeda 24 jam sebelum bisa bergabung lagi.",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                )
                OutlinedTextField(value = minLevel, onValueChange = { minLevel = it.filter(Char::isDigit).take(5) }, label = { Text("Syarat Level minimal (wajib, 1 = bebas)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("public" to "Terbuka", "approval" to "Persetujuan", "invite_only" to "Undangan").forEach { (k, l) ->
                        ChipPilih(l, type == k) { type = k }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { onSubmit(name.trim(), tag.trim(), desc.trim(), type, (minLevel.toIntOrNull() ?: 1).coerceIn(1, 99999)) },
            ) { Text("Buat") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

/** Panel detail yang dibuka dari tombol menu di halaman detail clan. */
private enum class PanelClan { ANGGOTA, INFO, WALLET, ITEM, LOG, PENGATURAN }


/** Angka Romawi untuk label Grade I..XXX. */
internal fun angkaRomawi(n: Int): String {
    if (n <= 0) return "—"
    val nilai = listOf(10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
    var sisa = n.coerceAtMost(39)
    val sb = StringBuilder()
    for ((v, s) in nilai) {
        while (sisa >= v) { sb.append(s); sisa -= v }
    }
    return sb.toString()
}
