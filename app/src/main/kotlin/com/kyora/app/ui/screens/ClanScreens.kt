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
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraDestructive
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.launch
import java.util.UUID

private enum class HubTab(val label: String) {
    BERANDA("Beranda"),
    CHAT("Chat"),
    ANGGOTA("Anggota"),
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
    var showHall by remember { mutableStateOf(false) }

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
    val dataClan = myData
    if (showHall && dataClan?.clan != null) {
        ClanHallScreen(
            api = api,
            clanId = dataClan.clan.id,
            isHost = dataClan.role == "leader" || dataClan.role == "vice",
            onBack = { showHall = false },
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
                myData?.clan != null && tab == HubTab.CHAT -> "Chat Clan"
                myData?.clan != null && tab == HubTab.PERINGKAT -> "Peringkat Clan"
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
            if (myData != null && myData?.clan == null) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HubTab.entries.forEach { t ->
                        val aktif = tab == t
                        val icon = when (t) {
                            HubTab.BERANDA -> if (aktif) ClanIcons.ClanCrestActive else ClanIcons.ClanCrest
                            HubTab.CHAT -> if (aktif) ClanIcons.ClanChatActive else ClanIcons.ClanChat
                            HubTab.ANGGOTA -> if (aktif) ClanIcons.RoleLeader else ClanIcons.RoleMember
                            HubTab.PERINGKAT -> if (aktif) ClanIcons.LeaderboardPodiumActive else ClanIcons.LeaderboardPodium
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
                            Icon(icon, contentDescription = null, tint = if (aktif) Color.White else KyoraMutedForeground, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t.label, color = if (aktif) Color.White else KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    HubTab.BERANDA -> if (myData?.clan != null) ClanSayaBeranda(
                        api = api,
                        myData = myData!!,
                        refreshKey = refreshKey,
                        onOpenProfile = onOpenProfile,
                        onOpenDetail = { detailClanId = it },
                        onOpenKelola = { showKelola = true },
                        onOpenChat = { tab = HubTab.CHAT },
                        onOpenHall = { showHall = true },
                        onOpenPeringkat = { tab = HubTab.PERINGKAT },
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
                        val cid = myData?.clan?.id
                        if (cid == null) {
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
                                clanId = cid,
                                isMember = true,
                                canModerate = myData?.permissions?.contains("moderate_chat") == true,
                                onOpenProfile = onOpenProfile,
                            )
                        }
                    }
                    HubTab.ANGGOTA -> {
                        val dataAnggota = myData
                        val cid = dataAnggota?.clan?.id
                        if (dataAnggota == null || cid == null || dataAnggota.role == null) {
                            ClanStateCard(
                                icon = ClanIcons.RoleLeader,
                                title = "Belum Ada Clan",
                                subtitle = "Daftar anggota clan akan tampil setelah kamu bergabung.",
                                actionLabel = "Cari Clan",
                                onAction = { tab = HubTab.BERANDA },
                            )
                        } else {
                            ClanAnggotaTab(
                                api = api,
                                clanId = cid,
                                myData = dataAnggota,
                                refreshKey = refreshKey,
                                onOpenProfile = onOpenProfile,
                                onChanged = { refreshKey++ },
                            )
                        }
                    }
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
            onDismiss = { showKelola = false },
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
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, filter, reload) {
        listLoading = true
        listError = null
        api.getMyInvites().onSuccess { invites = it }
        api.getLeaderboard("level", "all").onSuccess { rekomendasi = it.take(3) }
        val tipe = when (filter) {
            "open" -> "public"
            "approval" -> "approval"
            else -> ""
        }
        api.listClans(query.trim(), membershipType = tipe, sort = "new").onSuccess {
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
        } else if (!myLoading && myError == null) {
            item { ClanOnboardingCard(onOpenCreate = onOpenCreate, onOpenClan = onOpenClan, api = api) }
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
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).padding(12.dp),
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
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Rekomendasi Clan", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rekomendasi.forEachIndexed { idx, c ->
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(KyoraCard).kyoraClickable { onOpenClan(c.clanId) }.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text("#${idx + 1}", color = KyoraGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                EmblemClan(c.logoUrl, c.tag, warnaClan(c.clanId), 38.dp)
                                Text(c.name, color = KyoraForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Lv.${c.level} · ${c.memberCount} anggota", color = KyoraMutedForeground, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cari Clan", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari nama atau tag clan...", color = KyoraMutedForeground, fontSize = 13.sp) },
                    singleLine = true,
                    colors = warnaKolomPopup(),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("open" to "Terbuka", "approval" to "Persetujuan", "all" to "Semua").forEach { (k, label) ->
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
                                Toast.makeText(ctx, "Berhasil bergabung ke ${c.name}", Toast.LENGTH_SHORT).show()
                                onJoinedOrChanged(); reload++
                            }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                        }
                    },
                    onRequest = {
                        scope.launch {
                            api.requestJoin(c.id).onSuccess {
                                Toast.makeText(ctx, "Permintaan bergabung dikirim", Toast.LENGTH_SHORT).show(); reload++
                            }.onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ClanOnboardingCard(api: ClanApi, onOpenCreate: () -> Unit, onOpenClan: (String) -> Unit) {
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(KyoraCard).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Belum punya clan?", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Text("Gabung ke clan yang terbuka/persetujuan di daftar bawah, terima undangan, atau buat clan sendiri.", color = KyoraMutedForeground, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ClanIcons.ClanCrestActive, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Syarat buat clan: Level 20 dan biaya 1.000 Kyrstal.", color = KyoraForeground, fontSize = 12.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ClanIcons.JoinGate, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Keluar/dikeluarkan dari clan punya jeda 24 jam sebelum bergabung lagi.", color = KyoraForeground, fontSize = 12.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(KyoraIcons.Info, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Syarat level minimal dan metode penerimaan mengikuti pengaturan tiap clan.", color = KyoraForeground, fontSize = 12.sp)
        }
        TombolKecil("Buat Clan", KyoraAksiIsi, modifier = Modifier.fillMaxWidth()) { onOpenCreate() }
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
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(KyoraCard).kyoraClickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmblemClan(clan.logoUrl, clan.tag, warnaClan(clan.id), 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${clan.name} [${clan.tag}]", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (milikku) {
                    Spacer(Modifier.width(6.dp))
                    Text("Clan kamu", color = KyoraPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(50)).background(KyoraPrimary.copy(alpha = 0.16f)).padding(horizontal = 7.dp, vertical = 2.dp))
                }
            }
            Text(
                "${clan.memberCount}/${clan.maxMembers} anggota" + if (clan.minLevel > 1) " · Min. Lv.${clan.minLevel}" else "",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
            )
            Text(badge.first, color = badge.second, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
        if (!milikku && !penuh) {
            val label = if (clan.joinPolicy == "open") "Gabung" else if (clan.joinPolicy == "approval") "Ajukan" else "Lihat"
            TombolKecil(label, KyoraAksiIsi) {
                if (clan.joinPolicy == "open") onJoin() else if (clan.joinPolicy == "approval") onRequest() else onClick()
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
    var konfirmasi by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var showDonateDialog by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val isMyClan = myData?.clan?.id == clanId
    val perms = if (isMyClan) myData?.permissions ?: emptySet() else detail?.permissions ?: emptySet()

    LaunchedEffect(clanId, reloadKey, isMyClan) {
        if (profile?.clan?.id != clanId) loading = true
        error = null
        api.getClanProfile(clanId).onSuccess { p ->
            profile = p
            loading = false
        }.onFailure {
            error = it.message ?: "Gagal memuat profil clan."
            loading = false
        }
        api.getClanDetail(clanId).onSuccess { detail = it }
        api.getMembers(clanId).onSuccess { members = it.items }
        api.getDonations(clanId, "").onSuccess { report ->
            kontribusiDonasi = report.items.associate { it.userId to it.totalDonated }
        }
        api.getAnnouncements(clanId).onSuccess { announcements = it }
        if (isMyClan) {
            api.getDailyReward(clanId).onSuccess { dailyStatus = it }
            api.getWallet(clanId).onSuccess { walletInfo = it }
            api.getActivity(clanId).onSuccess { activities = it }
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

                BannerClanProfil(
                    clan = p.clan,
                    level = p.progression.level,
                    progres = null,
                    keteranganXp = null,
                )

                if (!isMyClan && myData != null && myData.clan == null) {
                    val d = detail
                    when {
                        d == null -> Unit
                        d.isMember -> TombolBesar("Kamu anggota clan ini", ClanIcons.ClanCrestActive, utama = false, modifier = Modifier.fillMaxWidth()) { }
                        d.pendingRequestId != null -> {
                            TombolBesar("Menunggu persetujuan (batalkan)", ClanIcons.JoinGate, utama = false, modifier = Modifier.fillMaxWidth()) {
                                aksi("Permintaan dibatalkan") { api.cancelJoinRequest(d.pendingRequestId) }
                            }
                        }
                        d.pendingInviteId != null -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TombolBesar("Terima undangan", ClanIcons.JoinGate, utama = true, modifier = Modifier.weight(1f)) {
                                    aksi("Berhasil bergabung") { api.respondInvite(d.pendingInviteId, true) }
                                }
                                TombolBesar("Tolak", ClanIcons.InviteLock, utama = false, modifier = Modifier.weight(1f)) {
                                    aksi("Undangan ditolak") { api.respondInvite(d.pendingInviteId, false) }
                                }
                            }
                        }
                        p.clan.memberCount >= p.clan.maxMembers -> TombolBesar("Clan penuh", ClanIcons.InviteLock, utama = false, modifier = Modifier.fillMaxWidth()) { }
                        p.clan.joinPolicy == "open" -> TombolBesar("Gabung Clan", ClanIcons.JoinGate, utama = true, modifier = Modifier.fillMaxWidth()) {
                            aksi("Berhasil bergabung") { api.joinClan(clanId) }
                        }
                        p.clan.joinPolicy == "approval" -> TombolBesar("Ajukan Bergabung", ClanIcons.JoinGate, utama = true, modifier = Modifier.fillMaxWidth()) {
                            aksi("Permintaan bergabung dikirim") { api.requestJoin(clanId) }
                        }
                        else -> TombolBesar("Clan undangan — minta diundang", ClanIcons.InviteLock, utama = false, modifier = Modifier.fillMaxWidth()) { }
                    }
                }

                // Informasi clan
                DetailKartu("Informasi Clan", ClanIcons.ClanCrestActive) {
                    DetailBaris("Status", if (p.clan.status == "active") "Aktif" else p.clan.status)
                    DetailBaris("Level clan", "Level ${p.progression.level}")
                    DetailBaris("Anggota", "${p.memberCount}/${p.clan.maxMembers}")
                    DetailBaris("Saldo kas", "${p.wallet.balance} Kyrstal")
                    DetailBaris("Kebijakan join", when (p.clan.joinPolicy) {
                        "approval" -> "Persetujuan"
                        "invite" -> "Undangan"
                        else -> "Terbuka"
                    })
                    DetailBaris("Level minimal", "Lv.${p.clan.minLevel}")
                    if (p.clan.bulletinText.isNotBlank()) {
                        Text("Papan pengumuman", color = KyoraMutedForeground, fontSize = 11.sp)
                        Text(p.clan.bulletinText, color = KyoraForeground, fontSize = 12.sp)
                    }
                }

                if (p.clan.description.isNotBlank()) {
                    DetailKartu("Deskripsi", KyoraIcons.Info) {
                        Text(p.clan.description, color = KyoraForeground.copy(alpha = 0.86f), fontSize = 12.5.sp)
                    }
                }

                // Kontributor
                DetailKartu("Kontributor", ClanIcons.RoleLeader) {
                    if (p.topContributors.isEmpty()) {
                        Text("Belum ada kontributor.", color = KyoraMutedForeground, fontSize = 12.sp)
                    } else {
                        p.topContributors.take(3).forEachIndexed { i, k ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().kyoraClickable { onOpenProfile(k.userId) }) {
                                Text("#${i + 1}", color = KyoraGold, fontSize = 11.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(24.dp))
                                UserAvatar(name = k.name, avatarUrl = k.avatarUrl, size = 34.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(k.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${k.totalDonated} Kyrstal", color = KyoraMutedForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Anggota
                DetailKartu("Anggota", ClanIcons.ClanCrest) {
                    val urut = members.sortedWith(
                        compareByDescending<ClanMemberItem> { peringkatJabatan(it.role) }
                            .thenByDescending { kontribusiDonasi[it.userId] ?: 0L }
                            .thenBy { it.joinedAt },
                    )
                    if (urut.isEmpty()) {
                        Text("Belum ada anggota.", color = KyoraMutedForeground, fontSize = 12.sp)
                    } else {
                        urut.take(50).forEach { m ->
                            Row(
                                Modifier.fillMaxWidth().kyoraClickable { onOpenProfile(m.userId) }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 34.dp, userId = m.userId, animasi = false)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(m.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    RoleBadgeChip(m.role)
                                }
                                Text("${kontribusiDonasi[m.userId] ?: 0L} Kyrstal", color = KyoraMutedForeground, fontSize = 11.sp)
                            }
                        }
                    }
                }

                if (isMyClan) {
                    // Kas & riwayat transaksi
                    DetailKartu("Kas & Riwayat Transaksi", ClanIcons.WalletHexActive) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Saldo kas", color = KyoraMutedForeground, fontSize = 11.sp)
                                Text("${p.wallet.balance} Kyrstal", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Black)
                            }
                            TombolKecil("Donasi", KyoraAksiIsi) { showDonateDialog = true }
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

                // Pengaturan
                DetailKartu("Pengaturan", ClanIcons.LevelOrbit) {
                    val bisaAtur = perms.any { it == "edit_clan" || it == "edit_settings" || it == "review_requests" || it == "invite_member" }
                    if (bisaAtur) {
                        Text("Ubah profil, kebijakan join, level minimal, undangan, dan permintaan bergabung sesuai role-mu.", color = KyoraMutedForeground, fontSize = 12.sp)
                        TombolKecil("Buka Pengaturan Clan", KyoraAksiIsi, modifier = Modifier.fillMaxWidth()) { panel = PanelClan.PENGATURAN }
                    } else {
                        Text("Pengaturan clan hanya dapat diubah oleh pengurus sesuai hak akses role.", color = KyoraMutedForeground, fontSize = 12.sp)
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
}

@Composable
private fun DetailKartu(judul: String, ikon: ImageVector, isi: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(KyoraCard).padding(14.dp),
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
    val sisa = ((status?.dailyLimit ?: 100L) - (status?.todayDonated ?: 0L)).coerceAtLeast(0L)
    var amt by remember { mutableStateOf(minOf(50L, sisa.coerceAtLeast(1L))) }
    var note by remember { mutableStateOf("") }
    KyoraAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Donasi Kyrstal ke Clan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolKecil("-", KyoraSecondary, KyoraForeground) { amt = (amt - 10).coerceAtLeast(1) }
                    OutlinedTextField(value = amt.toString(), onValueChange = { amt = (it.filter(Char::isDigit).toLongOrNull() ?: 0L).coerceAtLeast(1) }, label = { Text("Jumlah Kyrstal") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true, modifier = Modifier.weight(1f))
                    TombolKecil("+", KyoraSecondary, KyoraForeground) { amt += 10 }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolKecil("Max", KyoraPrimary.copy(alpha = 0.2f), KyoraPrimary) { amt = sisa.coerceAtLeast(1L) }
                    TombolKecil("Reset", KyoraSecondary, KyoraForeground) { amt = 1 }
                }
                if (status != null) {
                    Text("Batas harian: ${status.todayDonated}/${status.dailyLimit} · sisa $sisa Kyrstal", color = KyoraMutedForeground, fontSize = 11.sp)
                }
                Text("Donasi masuk ke kas clan dan menaikkan progress level clan.", color = KyoraMutedForeground, fontSize = 11.sp)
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
            TextButton(onClick = {
                if (amt <= 0L) return@TextButton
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
        modifier.height(48.dp).clip(RoundedCornerShape(50)).background(if (utama) KyoraAksiIsi else KyoraSecondary).kyoraClickable(onClick = onClick),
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
internal fun TombolKecil(label: String, latar: Color = KyoraAksiIsi, teks: Color = Color.White, modifier: Modifier = Modifier, onClick: () -> Unit) {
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
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (aktif) KyoraAksiIsi else KyoraCard).kyoraClickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun BarisPanel(isi: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).padding(12.dp), verticalAlignment = Alignment.CenterVertically, content = isi)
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
    onDismiss: () -> Unit,
    onSubmit: (name: String, tag: String, desc: String, type: String, minLevel: Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("public") }
    var minLevel by remember { mutableStateOf("1") }
    KyoraAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Clan Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(24) }, label = { Text("Nama Clan (3–24)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true)
                OutlinedTextField(value = tag, onValueChange = { tag = it.uppercase().take(5) }, label = { Text("Tag (2–5 huruf/angka)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(300) }, label = { Text("Deskripsi") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp))
                Text("Syarat membuat clan: Level 20 dan 1.000 Kyrstal (dipotong saat clan dibuat). Setelah keluar atau di-kick, ada jeda 24 jam sebelum bisa bergabung lagi.", color = KyoraMutedForeground, fontSize = 11.sp)
                OutlinedTextField(value = minLevel, onValueChange = { minLevel = it.filter(Char::isDigit).take(5) }, label = { Text("Syarat Level minimal (wajib, 1 = bebas)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("public" to "Publik", "approval" to "Persetujuan", "invite_only" to "Undangan").forEach { (k, l) ->
                        ChipPilih(l, type == k) { type = k }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(name.trim(), tag.trim(), desc.trim(), type, (minLevel.toIntOrNull() ?: 1).coerceIn(1, 99999)) }) { Text("Buat") }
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
