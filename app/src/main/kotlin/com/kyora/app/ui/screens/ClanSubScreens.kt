package com.kyora.app.ui.screens

import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanChatMsg
import com.kyora.app.data.ClanJoinRequestItem
import com.kyora.app.data.ClanLeaderboardItem
import com.kyora.app.data.ClanSeasonInfo
import com.kyora.app.data.ClanSettings
import com.kyora.app.data.ClanSummary
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.ShimmerBox
import com.kyora.app.ui.components.UserAvatar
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun isReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember(ctx) {
        runCatching {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

@Composable
internal fun clanFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = KyoraForeground,
    unfocusedTextColor = KyoraForeground,
    focusedBorderColor = KyoraPrimary,
    unfocusedBorderColor = KyoraSecondary,
    cursorColor = KyoraPrimary,
    focusedLabelColor = KyoraPrimary,
    unfocusedLabelColor = KyoraMutedForeground,
)

@Composable
internal fun ClanSkeletonList(rows: Int = 4) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(rows) {
            ShimmerBox(Modifier.fillMaxWidth().height(74.dp), RoundedCornerShape(20.dp))
        }
    }
}

@Composable
internal fun ClanStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = KyoraPrimary,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(KyoraCard)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = KyoraMutedForeground, fontSize = 12.5.sp, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                actionLabel,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KyoraAksiIsi)
                    .kyoraClickable(onClick = onAction)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }
    }
}

/** Layar Clan Chat dengan polling 3,5 detik, status online, dan moderasi. */
@Composable
internal fun ClanChatTab(
    api: ClanApi,
    clanId: String,
    isMember: Boolean,
    canModerate: Boolean,
    onOpenProfile: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var onlineCount by remember { mutableIntStateOf(0) }
    var messages by remember { mutableStateOf<List<ClanChatMsg>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    if (!isMember) {
        ClanStateCard(
            icon = ClanIcons.InviteLock,
            title = "Khusus Anggota Clan",
            subtitle = "Gabung ke clan ini dulu untuk membaca dan mengirim pesan di chat clan.",
        )
        return
    }

    LaunchedEffect(clanId, refreshKey) {
        while (true) {
            api.getChat(clanId).onSuccess { (online, list) ->
                onlineCount = online
                messages = list
                error = null
                loading = false
            }.onFailure {
                if (loading) error = it.message ?: "Gagal memuat chat clan."
                loading = false
            }
            delay(3500)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(ClanIcons.ClanChatActive, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Chat Clan", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "$onlineCount online",
                color = KyoraSuccess,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KyoraSuccess.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                loading -> ClanSkeletonList(4)
                error != null -> ClanStateCard(
                    icon = ClanIcons.ClanChat,
                    title = "Chat Gagal Dimuat",
                    subtitle = error ?: "Terjadi kesalahan.",
                    actionLabel = "Coba Lagi",
                    onAction = { loading = true; refreshKey++ },
                )
                messages.isEmpty() -> ClanStateCard(
                    icon = ClanIcons.ClanChat,
                    title = "Belum Ada Pesan",
                    subtitle = "Mulai obrolan pertama dengan anggota clanmu.",
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(messages, key = { it.id }) { m ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(KyoraCard)
                                .padding(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.kyoraClickable { onOpenProfile(m.userId) }) {
                                    UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 28.dp)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(m.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                RoleBadgeChip(m.role)
                                if (m.online) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(KyoraSuccess))
                                }
                                Spacer(Modifier.weight(1f))
                                if (canModerate) {
                                    Text(
                                        "Hapus",
                                        color = KyoraDestructive,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.kyoraClickable {
                                            scope.launch {
                                                api.deleteChat(clanId, m.id).onSuccess { refreshKey++ }
                                                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                            }
                                        },
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(m.body, color = KyoraForeground.copy(alpha = 0.92f), fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 1000) draft = it },
                placeholder = { Text("Tulis pesan clan...", color = KyoraMutedForeground, fontSize = 13.sp) },
                singleLine = true,
                colors = clanFieldColors(),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (draft.isNotBlank() && !sending) KyoraAksiIsi else KyoraCard)
                    .kyoraClickable(enabled = draft.isNotBlank() && !sending) {
                        val txt = draft.trim()
                        if (txt.isEmpty()) return@kyoraClickable
                        sending = true
                        scope.launch {
                            api.sendChat(clanId, txt).onSuccess {
                                draft = ""
                                refreshKey++
                            }.onFailure {
                                Toast.makeText(ctx, it.message ?: "Gagal mengirim pesan", Toast.LENGTH_SHORT).show()
                            }
                            sending = false
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(KyoraIcons.Send, contentDescription = "Kirim", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Layar Leaderboard & Season Clan. */
@Composable
internal fun ClanLeaderboardTab(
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
        contentPadding = PaddingValues(bottom = 120.dp + RuangBawah.mini),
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

        item {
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
            else -> items(items, key = { it.clanId }) { row ->
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(KyoraCard)
                        .kyoraClickable { onSelectClan(row.clanId) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "#${row.rank}",
                        color = if (row.rank <= 3) KyoraGold else KyoraMutedForeground,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.width(36.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${row.name} [${row.tag}]",
                            color = KyoraForeground,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Lv.${row.level} · ${row.memberCount} anggota",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                        )
                    }
                    Text(
                        "${row.score}",
                        color = KyoraPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

/** Layar Pengaturan Clan (edit profil, pengaturan invite, tinjau request, preview ikon). */
@Composable
internal fun ClanSettingsTab(
    api: ClanApi,
    clan: ClanSummary,
    settings: ClanSettings?,
    permissions: Set<String>,
    onUpdated: () -> Unit,
    onOpenIconPreview: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val canEdit = permissions.contains("edit_clan")
    val canReview = permissions.contains("review_requests")
    val canInvite = permissions.contains("invite_member")

    if (!canEdit && !canReview && !canInvite) {
        ClanStateCard(
            icon = ClanIcons.InviteLock,
            title = "Tanpa Izin Pengaturan",
            subtitle = "Hanya pengurus clan berizin (Leader, Vice, Admiral, Officer) yang dapat membuka pengaturan ini.",
            actionLabel = "Lihat Preview Ikon Clan",
            onAction = onOpenIconPreview,
        )
        return
    }

    var name by remember(clan.id) { mutableStateOf(clan.name) }
    var tag by remember(clan.id) { mutableStateOf(clan.tag) }
    var desc by remember(clan.id) { mutableStateOf(clan.description) }
    var memType by remember(clan.id) { mutableStateOf(clan.membershipType) }
    var cooldown by remember(settings) { mutableStateOf((settings?.inviteCooldownSeconds ?: 30).toString()) }
    var maxInv by remember(settings) { mutableStateOf((settings?.maxActiveInvites ?: 20).toString()) }
    var inviteUserId by remember { mutableStateOf("") }
    var requests by remember { mutableStateOf<List<ClanJoinRequestItem>>(emptyList()) }
    var reqLoading by remember { mutableStateOf(canReview) }

    LaunchedEffect(clan.id, canReview) {
        if (canReview) {
            reqLoading = true
            api.getRequests(clan.id).onSuccess { requests = it }
            reqLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (canEdit) {
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(KyoraCard).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Profil & Tipe Keanggotaan", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Clan") }, colors = clanFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tag, onValueChange = { tag = it.uppercase().take(5) }, label = { Text("Tag (2–5)") }, colors = clanFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(300) }, label = { Text("Deskripsi") }, colors = clanFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("public" to "Publik", "approval" to "Persetujuan", "invite_only" to "Undangan").forEach { (k, l) ->
                            val sel = memType == k
                            Text(
                                l,
                                color = if (sel) Color.White else KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) KyoraAksiIsi else KyoraSecondary)
                                    .kyoraClickable { memType = k }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Text(
                        "Simpan Profil",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(KyoraAksiIsi)
                            .kyoraClickable {
                                scope.launch {
                                    api.updateClan(clan.id, name = name, tag = tag, description = desc, membershipType = memType)
                                        .onSuccess { Toast.makeText(ctx, "Profil clan diperbarui", Toast.LENGTH_SHORT).show(); onUpdated() }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal menyimpan", Toast.LENGTH_LONG).show() }
                                }
                            }
                            .padding(vertical = 11.dp),
                    )
                }
            }
        }

        if (permissions.contains("edit_settings")) {
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(KyoraCard).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Pengaturan Undangan", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cooldown, onValueChange = { cooldown = it.filter(Char::isDigit) }, label = { Text("Cooldown (dtk)") }, colors = clanFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxInv, onValueChange = { maxInv = it.filter(Char::isDigit) }, label = { Text("Maks Aktif") }, colors = clanFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Text(
                        "Simpan Pengaturan",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(KyoraAksiIsi)
                            .kyoraClickable {
                                scope.launch {
                                    api.updateSettings(clan.id, cooldown.toIntOrNull() ?: 30, maxInv.toIntOrNull() ?: 20)
                                        .onSuccess { Toast.makeText(ctx, "Pengaturan disimpan", Toast.LENGTH_SHORT).show(); onUpdated() }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                                }
                            }
                            .padding(vertical = 10.dp),
                    )
                }
            }
        }

        if (canInvite) {
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(KyoraCard).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Undang Anggota", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = inviteUserId,
                            onValueChange = { inviteUserId = it },
                            label = { Text("User ID Tujuan") },
                            colors = clanFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "Kirim",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(KyoraAksiIsi)
                                .kyoraClickable {
                                    val target = inviteUserId.trim()
                                    if (target.isEmpty()) return@kyoraClickable
                                    scope.launch {
                                        api.inviteMember(clan.id, target)
                                            .onSuccess { inviteUserId = ""; Toast.makeText(ctx, "Undangan terkirim", Toast.LENGTH_SHORT).show() }
                                            .onFailure { Toast.makeText(ctx, it.message ?: "Gagal mengundang", Toast.LENGTH_LONG).show() }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        if (canReview) {
            item {
                Text("Permintaan Bergabung (${requests.size})", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            if (reqLoading) {
                item { ClanSkeletonList(2) }
            } else if (requests.isEmpty()) {
                item {
                    Text("Tidak ada permintaan bergabung yang menunggu.", color = KyoraMutedForeground, fontSize = 12.5.sp)
                }
            } else {
                items(requests, key = { it.id }) { r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserAvatar(name = r.name, avatarUrl = r.avatarUrl, size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.name, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            if (r.message.isNotBlank()) Text(r.message, color = KyoraMutedForeground, fontSize = 11.5.sp)
                        }
                        Text(
                            "Terima",
                            color = KyoraSuccess,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.kyoraClickable {
                                scope.launch {
                                    api.decideRequest(clan.id, r.id, true)
                                        .onSuccess { requests = requests.filterNot { it.id == r.id }; onUpdated() }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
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
                                    api.decideRequest(clan.id, r.id, false)
                                        .onSuccess { requests = requests.filterNot { it.id == r.id } }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                }
                            }.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KyoraCard)
                    .kyoraClickable(onClick = onOpenIconPreview)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Preview Sistem Ikon Clan Kyora", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Icon(ClanIcons.CosmeticBadge, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(20.dp))
            }
        }

        item { Spacer(Modifier.height(100.dp + RuangBawah.mini)) }
    }
}

/** Halaman preview untuk mengecek konsistensi seluruh ikon kustom Clan (16/20/24/32dp + badge peran). */
@Composable
internal fun ClanIconPreviewScreen(onBack: () -> Unit) {
    val all = remember { ClanIcons.semuaUntukPreview() }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground, modifier = Modifier.size(24.dp).kyoraClickable(onClick = onBack))
                Spacer(Modifier.width(12.dp))
                Text("Preview Ikon Clan Kyora", color = KyoraForeground, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("leader", "vice", "admiral", "officer", "member").forEach { RoleBadgeChip(it) }
            }
        }
        items(all, key = { it.first }) { (label, icon) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(label, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(16.dp))
                    Icon(icon, contentDescription = null, tint = KyoraForeground, modifier = Modifier.size(20.dp))
                    Icon(icon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(24.dp))
                    Icon(icon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}
