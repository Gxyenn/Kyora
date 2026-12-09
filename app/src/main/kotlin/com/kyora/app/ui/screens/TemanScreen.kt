package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AppUser
import com.kyora.app.data.FriendEntry
import com.kyora.app.data.FriendState
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class TabTeman { TEMAN, MASUK, KELUAR, CARI }

@Composable
internal fun TemanScreen(
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    refreshKey: Int = 0,
) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FriendState()) }
    var tab by remember { mutableStateOf(TabTeman.TEMAN) }
    var query by remember { mutableStateOf("") }
    var people by remember { mutableStateOf<List<AppUser>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var busyId by remember { mutableStateOf("") }

    suspend fun refresh() {
        repo.cloud.friendState().onSuccess { state = it }
            .onFailure { Toast.makeText(context, it.message ?: "Gagal memuat pertemanan", Toast.LENGTH_SHORT).show() }
        loading = false
    }

    LaunchedEffect(refreshKey) {
        refresh()
        while (true) {
            delay(30_000)
            refresh()
        }
    }
    LaunchedEffect(tab, query) {
        if (tab != TabTeman.CARI) return@LaunchedEffect
        searching = true
        delay(250)
        repo.cloud.searchPeople(query.trim()).onSuccess { people = it }
            .onFailure { people = emptyList() }
        searching = false
    }

    fun action(id: String, success: String, run: suspend () -> Result<Unit>) {
        if (busyId.isNotBlank()) return
        busyId = id.ifBlank { "action" }
        scope.launch {
            run().onSuccess {
                Toast.makeText(context, success, Toast.LENGTH_SHORT).show()
                refresh()
            }.onFailure {
                Toast.makeText(context, it.message ?: "Aksi pertemanan gagal", Toast.LENGTH_LONG).show()
                refresh()
            }
            busyId = ""
        }
    }

    val terpilih = when (tab) {
        TabTeman.TEMAN -> state.friends
        TabTeman.MASUK -> state.incoming
        TabTeman.KELUAR -> state.outgoing
        TabTeman.CARI -> emptyList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().kyoraAmbientGlow(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    KyoraIcons.ArrowBack,
                    contentDescription = "Kembali",
                    tint = KyoraForeground,
                    modifier = Modifier.size(30.dp).clickable { onBack() }.padding(4.dp),
                )
                Spacer(Modifier.width(8.dp))
                KyoraPageTitle("Teman", modifier = Modifier.weight(1f), ringkas = true)
            }
        }
        item {
            Text(
                "Chat pribadi dan permintaan Afinitas hanya tersedia di antara teman.",
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                color = KyoraMutedForeground,
                fontSize = 11.sp,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TabChip("Teman", state.friends.size, tab == TabTeman.TEMAN, Modifier.weight(1f)) { tab = TabTeman.TEMAN }
                TabChip("Masuk", state.incoming.size, tab == TabTeman.MASUK, Modifier.weight(1f)) { tab = TabTeman.MASUK }
                TabChip("Keluar", state.outgoing.size, tab == TabTeman.KELUAR, Modifier.weight(1f)) { tab = TabTeman.KELUAR }
                TabChip("Cari", null, tab == TabTeman.CARI, Modifier.weight(1f)) { tab = TabTeman.CARI }
            }
        }
        if (tab == TabTeman.CARI) {
            item {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(KyoraPrimary),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraInput).padding(horizontal = 16.dp, vertical = 14.dp),
                    decorationBox = { inner ->
                        if (query.isBlank()) Text("Cari nama, username, atau ID…", color = KyoraMutedForeground, fontSize = 12.sp)
                        inner()
                    },
                )
            }
            if (searching) item { HintTeman("Mencari pengguna…") }
            items(people.filter { it.id != repo.currentUser?.id }, key = { "search-${it.id}" }) { user ->
                val active = state.friends.any { it.userId == user.id }
                val incoming = state.incoming.firstOrNull { it.userId == user.id }
                val outgoing = state.outgoing.firstOrNull { it.userId == user.id }
                SearchFriendRow(
                    user = user,
                    isFriend = active || user.isFriend,
                    onProfile = { onOpenProfile(user.id) },
                    onRequest = { action(user.id, "Permintaan teman terkirim") { repo.cloud.requestFriend(user.id) } },
                    onAccept = { incoming?.let { action(it.id, "Sekarang kalian berteman") { repo.cloud.decideFriend(it.id, true) } } },
                    onCancel = { outgoing?.let { action(it.id, "Permintaan dibatalkan") { repo.cloud.cancelFriend(it.id) } } },
                    pendingIncoming = incoming != null,
                    pendingOutgoing = outgoing != null,
                    enabled = busyId.isBlank(),
                )
            }
            if (!searching && people.isEmpty()) item { HintTeman("Cari pengguna untuk mengirim permintaan teman.") }
        } else {
            if (!loading && terpilih.isEmpty()) {
                item {
                    HintTeman(
                        when (tab) {
                            TabTeman.MASUK -> "Belum ada permintaan teman yang masuk."
                            TabTeman.KELUAR -> "Belum ada permintaan teman yang kamu kirim."
                            else -> "Belum ada teman. Cari pengguna untuk mulai berteman."
                        },
                    )
                }
            }
            items(terpilih, key = { "${tab.name}-${it.id}" }) { friend ->
                FriendshipRow(
                    entry = friend,
                    tab = tab,
                    enabled = busyId.isBlank(),
                    onProfile = { onOpenProfile(friend.userId) },
                    onAccept = { action(friend.id, "Permintaan diterima") { repo.cloud.decideFriend(friend.id, true) } },
                    onDecline = { action(friend.id, "Permintaan ditolak") { repo.cloud.decideFriend(friend.id, false) } },
                    onCancel = { action(friend.id, "Permintaan dibatalkan") { repo.cloud.cancelFriend(friend.id) } },
                    onRemove = { action(friend.id, "Pertemanan dihapus") { repo.cloud.removeFriend(friend.id) } },
                )
            }
        }
    }
}

@Composable
private fun TabChip(label: String, count: Int?, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Text(
        if (count == null) label else "$label $count",
        modifier = modifier.clip(RoundedCornerShape(50)).background(if (selected) KyoraPrimary.copy(alpha = 0.18f) else KyoraCard)
            .clickable { onClick() }.padding(horizontal = 8.dp, vertical = 10.dp),
        color = if (selected) KyoraPrimary else KyoraMutedForeground,
        fontSize = 10.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
    )
}

@Composable
private fun FriendshipRow(
    entry: FriendEntry,
    tab: TabTeman,
    enabled: Boolean,
    onProfile: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(entry.avatarUrl, entry.name, size = 42.dp, frameStyle = entry.avatarFrame.ifBlank { null })
            Column(Modifier.weight(1f).clickable { onProfile() }.padding(start = 10.dp)) {
                Text(entry.name, color = KyoraForeground, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                Text(
                    when (tab) {
                        TabTeman.TEMAN -> "Teman"
                        TabTeman.MASUK -> "Mengirim permintaan teman"
                        TabTeman.KELUAR -> "Menunggu persetujuan"
                        TabTeman.CARI -> ""
                    },
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                )
            }
            when (tab) {
                TabTeman.TEMAN -> ActionText("Hapus", KyoraRose, enabled, onRemove)
                TabTeman.MASUK -> {
                    ActionText("Terima", KyoraPrimary, enabled, onAccept)
                    Spacer(Modifier.width(8.dp))
                    ActionText("Tolak", KyoraRose, enabled, onDecline)
                }
                TabTeman.KELUAR -> ActionText("Batalkan", KyoraMutedForeground, enabled, onCancel)
                TabTeman.CARI -> Unit
            }
        }
    }
}

@Composable
private fun SearchFriendRow(
    user: AppUser,
    isFriend: Boolean,
    pendingIncoming: Boolean,
    pendingOutgoing: Boolean,
    enabled: Boolean,
    onProfile: () -> Unit,
    onRequest: () -> Unit,
    onAccept: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(user.avatarUrl, user.displayName, size = 42.dp, frameStyle = user.avatarFrame.ifBlank { null })
        Column(Modifier.weight(1f).clickable { onProfile() }.padding(start = 10.dp)) {
            Text(user.displayName, color = KyoraForeground, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
            Text(if (user.publicId.isBlank()) "Pengguna Kyora" else "ID ${user.publicId}", color = KyoraMutedForeground, fontSize = 10.sp)
        }
        when {
            isFriend -> Text("Teman", color = KyoraPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            pendingIncoming -> ActionText("Terima", KyoraPrimary, enabled, onAccept)
            pendingOutgoing -> ActionText("Batalkan", KyoraMutedForeground, enabled, onCancel)
            else -> ActionText("Tambah", KyoraPrimary, enabled, onRequest)
        }
    }
}

@Composable
private fun ActionText(label: String, color: androidx.compose.ui.graphics.Color, enabled: Boolean, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable(enabled = enabled) { onClick() }.padding(horizontal = 7.dp, vertical = 7.dp),
        color = if (enabled) color else KyoraMutedForeground.copy(alpha = 0.5f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun HintTeman(text: String) {
    Text(text, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 6.dp), color = KyoraMutedForeground, fontSize = 11.sp)
}
