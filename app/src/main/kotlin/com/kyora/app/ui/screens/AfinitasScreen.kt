package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AffinityEntry
import com.kyora.app.data.AffinityKind
import com.kyora.app.data.AffinityState
import com.kyora.app.data.AppUser
import com.kyora.app.ui.components.KyoraIdChip
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kacaCair
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun AfinitasScreen(onBack: () -> Unit, onOpenProfile: (String) -> Unit, refreshKey: Int = 0) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<AffinityState?>(null) }
    var people by remember { mutableStateOf<List<AppUser>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var searching by remember { mutableStateOf(false) }
    var busyId by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AppUser?>(null) }
    var endTarget by remember { mutableStateOf<AffinityEntry?>(null) }

    suspend fun refresh() {
        loading = true
        repo.cloud.affinityState().onSuccess { state = it }
            .onFailure { Toast.makeText(context, it.message ?: "Gagal memuat Afinitas", Toast.LENGTH_SHORT).show() }
        loading = false
    }

    LaunchedEffect(refreshKey) { refresh() }
    LaunchedEffect(query, repo.currentUser?.id) {
        if (repo.currentUser == null) {
            people = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(280)
        repo.cloud.searchPeople(query.trim()).onSuccess { people = it }
            .onFailure { people = emptyList() }
        searching = false
    }

    fun runAction(
        id: String = "",
        action: suspend () -> Result<Unit>,
        success: String,
        onFailure: () -> Unit = {},
    ) {
        if (busyId.isNotBlank()) return
        busyId = id.ifBlank { "action" }
        scope.launch {
            action().onSuccess {
                Toast.makeText(context, success, Toast.LENGTH_SHORT).show()
                refresh()
            }.onFailure {
                onFailure()
                Toast.makeText(context, it.message ?: "Aksi Afinitas gagal", Toast.LENGTH_LONG).show()
            }
            busyId = ""
        }
    }

    if (selected != null) {
        val user = selected!!
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text("Ajukan afinitas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pilih jenis hubungan untuk ${user.name}. Permintaan menunggu persetujuannya.")
                    AffinityKind.entries.forEach { kind ->
                        TextButton(
                            onClick = {
                                selected = null
                                runAction(user.id, { repo.cloud.requestAffinity(user.id, kind) }, "Permintaan ${kind.label.lowercase()} terkirim")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${kind.label} · batas ${kind.limit}", color = KyoraPrimary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Batal") } },
        )
    }

    if (endTarget != null) {
        val target = endTarget!!
        AlertDialog(
            onDismissRequest = { endTarget = null },
            title = { Text("Akhiri hubungan?") },
            text = { Text("Afinitas ${target.kind.label.lowercase()} dengan ${target.name} akan berakhir. Permintaan baru ke orang ini baru bisa dikirim setelah 24 jam.") },
            confirmButton = {
                TextButton(onClick = {
                    endTarget = null
                    runAction(target.id, { repo.cloud.endAffinity(target.id) }, "Hubungan diakhiri")
                }) { Text("Akhiri", color = KyoraRose) }
            },
            dismissButton = { TextButton(onClick = { endTarget = null }) { Text("Batal") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().kyoraAmbientGlow(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(KyoraCard).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(10.dp))
                KyoraPageTitle(title = "Afinitas", modifier = Modifier.weight(1f), ringkas = true)
            }
        }

        if (repo.currentUser == null) {
            item { InfoCard("Masuk ke akun Kyora untuk mengirim dan mengelola permintaan afinitas.") }
        } else {
            item {
                Column(Modifier.fillMaxWidth().kacaCair(RoundedCornerShape(18.dp)).padding(14.dp)) {
                    Text("Privasi dan permintaan", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    PreferenceSwitch(
                        label = "Tampilkan afinitas di profil",
                        checked = state?.publicEnabled ?: true,
                        onCheckedChange = { checked ->
                            val before = state ?: return@PreferenceSwitch
                            state = before.copy(publicEnabled = checked)
                            runAction(
                                action = { repo.cloud.setAffinityPreferences(checked, before.requestsEnabled) },
                                success = "Visibilitas profil diperbarui",
                                onFailure = { state = before },
                            )
                        },
                    )
                    PreferenceSwitch(
                        label = "Terima permintaan baru",
                        checked = state?.requestsEnabled ?: true,
                        onCheckedChange = { checked ->
                            val before = state ?: return@PreferenceSwitch
                            state = before.copy(requestsEnabled = checked)
                            runAction(
                                action = { repo.cloud.setAffinityPreferences(before.publicEnabled, checked) },
                                success = "Pengaturan permintaan diperbarui",
                                onFailure = { state = before },
                            )
                        },
                    )
                    Text("Hubungan yang kamu sembunyikan tetap terlihat olehmu sendiri. Pengaturan profilmu tidak mengubah tampilan profil pihak lain.", color = KyoraMutedForeground, fontSize = 10.sp, lineHeight = 14.sp)
                }
            }

            item {
                Text("Cari pengguna", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = KyoraForeground, fontSize = 13.sp),
                    cursorBrush = SolidColor(KyoraPrimary),
                    modifier = Modifier.fillMaxWidth().kacaCair(RoundedCornerShape(15.dp)).padding(horizontal = 13.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        Box {
                            if (query.isBlank()) Text("Nama, username, atau ID Kyora", color = KyoraMutedForeground, fontSize = 13.sp)
                            inner()
                        }
                    },
                )
            }

            if (searching) {
                item { CircularProgressIndicator(modifier = Modifier.size(22.dp).padding(2.dp), color = KyoraPrimary, strokeWidth = 2.dp) }
            } else if (people.isNotEmpty()) {
                items(people, key = { "search-${it.id}" }) { user ->
                    SearchPersonCard(user, onOpen = { onOpenProfile(user.id) }, onRequest = { selected = user })
                }
            } else if (query.isNotBlank()) {
                item { InfoCard("Tidak ada pengguna yang cocok dengan pencarian ini.") }
            }

            item { SectionTitle("Permintaan masuk", state?.incoming?.size ?: 0) }
            if (state?.incoming.isNullOrEmpty()) {
                item { InfoCard("Belum ada permintaan afinitas masuk.") }
            } else {
                items(state!!.incoming, key = { "incoming-${it.id}" }) { entry ->
                    RequestCard(
                        entry = entry,
                        incoming = true,
                        busy = busyId == entry.id,
                        onOpenProfile = { onOpenProfile(entry.userId) },
                        onAccept = { runAction(entry.id, { repo.cloud.decideAffinity(entry.id, entry.kind, true) }, "Afinitas disetujui") },
                        onDecline = { runAction(entry.id, { repo.cloud.decideAffinity(entry.id, entry.kind, false) }, "Permintaan ditolak") },
                        onCancel = {},
                    )
                }
            }

            item { SectionTitle("Permintaan keluar", state?.outgoing?.size ?: 0) }
            if (state?.outgoing.isNullOrEmpty()) {
                item { InfoCard("Tidak ada permintaan yang menunggu jawaban.") }
            } else {
                items(state!!.outgoing, key = { "outgoing-${it.id}" }) { entry ->
                    RequestCard(
                        entry = entry,
                        incoming = false,
                        busy = busyId == entry.id,
                        onOpenProfile = { onOpenProfile(entry.userId) },
                        onAccept = {},
                        onDecline = {},
                        onCancel = { runAction(entry.id, { repo.cloud.cancelAffinity(entry.id) }, "Permintaan dibatalkan") },
                    )
                }
            }

            AffinityKind.entries.forEach { kind ->
                val rels = state?.active.orEmpty().filter { it.kind == kind }
                item { SectionTitle(kind.label, rels.size, kind.limit) }
                if (rels.isEmpty()) {
                    item { InfoCard("Belum ada afinitas ${kind.label.lowercase()}.") }
                } else {
                    items(rels, key = { "active-${it.id}" }) { entry ->
                        ActiveCard(
                            entry = entry,
                            onOpenProfile = { onOpenProfile(entry.userId) },
                            onEnd = { endTarget = entry },
                        )
                    }
                }
            }
            if (loading && state == null) item { InfoCard("Memuat Afinitas…") }
        }
    }
}

@Composable
private fun PreferenceSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = KyoraForeground, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = KyoraPrimary),
        )
    }
}

@Composable
private fun SectionTitle(title: String, count: Int, limit: Int? = null) {
    Text(
        if (limit == null) "$title · $count" else "$title · $count/$limit",
        color = KyoraForeground,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun InfoCard(text: String) {
    Text(
        text,
        color = KyoraMutedForeground,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        modifier = Modifier.fillMaxWidth().kacaCair(RoundedCornerShape(14.dp)).padding(12.dp),
    )
}

@Composable
private fun SearchPersonCard(user: AppUser, onOpen: () -> Unit, onRequest: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().kacaCair(RoundedCornerShape(16.dp)).padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(user.avatarUrl, user.name, size = 38.dp, frameStyle = user.avatarFrame.ifBlank { null }, modifier = Modifier.clickable(onClick = onOpen))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).clickable(onClick = onOpen)) {
            Text(user.name, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (user.publicId.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                KyoraIdChip(user.publicId, fontSize = 8.5f)
            }
        }
        if (user.affinityRequestsEnabled) {
            TextButton(onClick = onRequest) { Text("Minta", color = KyoraPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        } else {
            Text("Tertutup", color = KyoraMutedForeground, fontSize = 9.sp)
        }
    }
}

@Composable
private fun RequestCard(
    entry: AffinityEntry,
    incoming: Boolean,
    busy: Boolean,
    onOpenProfile: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().kacaCair(RoundedCornerShape(16.dp)).padding(11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(entry.avatarUrl, entry.name, size = 38.dp, frameStyle = entry.avatarFrame.ifBlank { null }, modifier = Modifier.clickable(onClick = onOpenProfile))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).clickable(onClick = onOpenProfile)) {
                Text(entry.name, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("${entry.kind.label} · ${if (incoming) "meminta persetujuanmu" else "menunggu jawaban"}", color = KyoraMutedForeground, fontSize = 10.5.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (incoming) {
                ActionButton("Terima", enabled = !busy, onClick = onAccept, modifier = Modifier.weight(1f))
                TextButton(onClick = onDecline, enabled = !busy) { Text("Tolak", color = KyoraRose, fontSize = 11.sp) }
            } else {
                TextButton(onClick = onCancel, enabled = !busy) { Text("Batalkan permintaan", color = KyoraMutedForeground, fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun ActiveCard(entry: AffinityEntry, onOpenProfile: () -> Unit, onEnd: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().kacaCair(RoundedCornerShape(16.dp)).padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(entry.avatarUrl, entry.name, size = 38.dp, frameStyle = entry.avatarFrame.ifBlank { null }, modifier = Modifier.clickable(onClick = onOpenProfile))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).clickable(onClick = onOpenProfile)) {
            Text(entry.name, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(entry.kind.label, color = KyoraMutedForeground, fontSize = 10.5.sp)
        }
        TextButton(onClick = onEnd) { Text("Akhiri", color = KyoraRose, fontSize = 10.5.sp) }
    }
}

@Composable
private fun ActionButton(label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(38.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
