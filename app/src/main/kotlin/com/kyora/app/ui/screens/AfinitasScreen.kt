package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AffinityEntry
import com.kyora.app.data.AffinityKind
import com.kyora.app.data.AffinityState
import com.kyora.app.data.AppUser
import com.kyora.app.data.FriendState
import com.kyora.app.ui.components.KyoraIdChip
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kacaCair
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Tab di layar Afinitas: satu tab tampil sekali, jadi layar tidak memanjang ke bawah. */
private const val TAB_HUBUNGAN = 0
private const val TAB_PERMINTAAN = 1 // permintaan masuk dan terkirim digabung dalam satu tab
private const val TAB_CARI = 2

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
    var tab by remember { mutableStateOf(TAB_HUBUNGAN) }
    var showSettings by remember { mutableStateOf(false) }
    // Status pertemanan dipakai di pencarian: yang belum berteman bisa langsung diajak berteman.
    var teman by remember { mutableStateOf(FriendState()) }

    suspend fun refresh() {
        loading = true
        repo.cloud.friendState().onSuccess { teman = it }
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
                    Text(
                        "Pilih jenis hubungan untuk ${user.displayName}. Permintaan menunggu persetujuannya.",
                        fontSize = 13.sp,
                    )
                    // Dua jenis per baris, bukan satu per baris ke bawah.
                    AffinityKind.entries.chunked(2).forEach { baris ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            baris.forEach { kind ->
                                PilihJenis(
                                    kind = kind,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        selected = null
                                        runAction(user.id, { repo.cloud.requestAffinity(user.id, kind) }, "Permintaan ${kind.label.lowercase()} terkirim")
                                    },
                                )
                            }
                            if (baris.size == 1) Spacer(Modifier.weight(1f))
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

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Privasi dan permintaan") },
            text = {
                Column {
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
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Hubungan yang kamu sembunyikan tetap terlihat olehmu sendiri. Pengaturan profilmu tidak mengubah tampilan profil pihak lain.",
                        color = KyoraMutedForeground,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Selesai") } },
        )
    }

    val masuk = state?.incoming.orEmpty()
    val keluar = state?.outgoing.orEmpty()
    val aktif = state?.active.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().kyoraAmbientGlow(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KotakIkon(KyoraIcons.ArrowBack, "Kembali", onClick = onBack)
                Spacer(Modifier.width(10.dp))
                KyoraPageTitle(title = "Afinitas", modifier = Modifier.weight(1f), ringkas = true)
                if (repo.currentUser != null) {
                    KotakIkon(KyoraIcons.Settings, "Privasi dan permintaan", onClick = { showSettings = true })
                }
            }
        }

        if (repo.currentUser == null) {
            item { InfoCard("Masuk ke akun Kyora untuk mengirim dan mengelola permintaan afinitas.") }
        } else {
            // Pratinjau yang sama dengan banner di Explore dan bagian Afinitas di profil.
            item { KartuAfinitas(state = state, onKlikNode = onOpenProfile, jarakSamping = 0.dp) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChipTab("Hubungan", aktif.size, tab == TAB_HUBUNGAN, Modifier.weight(1f)) { tab = TAB_HUBUNGAN }
                    ChipTab("Permintaan", masuk.size + keluar.size, tab == TAB_PERMINTAAN, Modifier.weight(1.2f)) { tab = TAB_PERMINTAAN }
                    ChipTab("Cari", null, tab == TAB_CARI, Modifier.weight(0.8f)) { tab = TAB_CARI }
                }
            }

            when (tab) {
                TAB_HUBUNGAN -> {
                    if (aktif.isEmpty()) {
                        item {
                            InfoCard(
                                if (loading && state == null) "Memuat Afinitas…"
                                else "Belum ada hubungan. Buka tab Cari untuk mengajak seseorang.",
                            )
                        }
                    } else {
                        item(key = "judul-aktif") { JudulBagian("Hubungan Kamu", aktif.size) }
                        AffinityKind.entries.forEach { kind ->
                            val rels = aktif.filter { it.kind == kind }
                            if (rels.isNotEmpty()) {
                                item(key = "judul-${kind.wire}") { JudulJenis(kind, rels.size) }
                                // Dua orang per baris supaya daftar tidak memanjang ke bawah.
                                items(rels.chunked(2), key = { baris -> "aktif-" + baris.joinToString("-") { it.id } }) { baris ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        baris.forEach { entry ->
                                            UbinHubungan(
                                                entry = entry,
                                                modifier = Modifier.weight(1f),
                                                onOpenProfile = { onOpenProfile(entry.userId) },
                                                onEnd = { endTarget = entry },
                                            )
                                        }
                                        if (baris.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                TAB_PERMINTAAN -> {
                    if (masuk.isEmpty() && keluar.isEmpty()) {
                        item {
                            InfoCard(
                                if (loading && state == null) "Memuat permintaan…"
                                else "Belum ada permintaan.",
                            )
                        }
                    }
                    if (masuk.isNotEmpty()) {
                        item(key = "judul-masuk") { JudulBagian("Minta ke Kamu", masuk.size, "Terima atau tolak") }
                        items(masuk, key = { "masuk-${it.id}" }) { entry ->
                            BarisPermintaan(
                                entry = entry,
                                keterangan = "Mau jadi ${entry.kind.label}",
                                onOpenProfile = { onOpenProfile(entry.userId) },
                            ) {
                                val sibuk = busyId == entry.id
                                PilTombol("Terima", KyoraPrimary, Color.White, enabled = !sibuk) {
                                    runAction(entry.id, { repo.cloud.decideAffinity(entry.id, entry.kind, true) }, "Afinitas disetujui")
                                }
                                Spacer(Modifier.width(6.dp))
                                PilTombol("Tolak", KyoraRose.copy(alpha = 0.14f), KyoraRose, enabled = !sibuk) {
                                    runAction(entry.id, { repo.cloud.decideAffinity(entry.id, entry.kind, false) }, "Permintaan ditolak")
                                }
                            }
                        }
                    }
                    if (keluar.isNotEmpty()) {
                        item(key = "judul-keluar") { JudulBagian("Kamu Minta", keluar.size, "Menunggu jawaban mereka") }
                        items(keluar, key = { "keluar-${it.id}" }) { entry ->
                            BarisPermintaan(
                                entry = entry,
                                keterangan = "${entry.kind.label} · belum dijawab",
                                onOpenProfile = { onOpenProfile(entry.userId) },
                            ) {
                                PilTombol("Batalkan", KyoraMutedForeground.copy(alpha = 0.16f), KyoraForeground, enabled = busyId != entry.id) {
                                    runAction(entry.id, { repo.cloud.cancelAffinity(entry.id) }, "Permintaan dibatalkan")
                                }
                            }
                        }
                    }
                }

                else -> {
                    item(key = "judul-cari") { JudulBagian("Cari Teman", null, "Ajak temanmu jadi pasangan, sahabat, atau saudara") }
                    item {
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
                        item {
                            Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = KyoraPrimary, strokeWidth = 2.dp)
                            }
                        }
                    } else if (people.isNotEmpty()) {
                        items(people, key = { "search-${it.id}" }) { user ->
                            val sudahTeman = user.isFriend || teman.friends.any { it.userId == user.id }
                            val masukDari = teman.incoming.firstOrNull { it.userId == user.id }
                            val keluarKe = teman.outgoing.firstOrNull { it.userId == user.id }
                            val bebas = busyId.isBlank()
                            SearchPersonCard(
                                user = user,
                                keterangan = when {
                                    sudahTeman -> "Teman"
                                    masukDari != null -> "Mau berteman sama kamu"
                                    keluarKe != null -> "Menunggu dijawab"
                                    else -> "Belum berteman"
                                },
                                onOpen = { onOpenProfile(user.id) },
                            ) {
                                when {
                                    sudahTeman ->
                                        if (user.affinityRequestsEnabled) {
                                            PilTombol("Minta", KyoraPrimary, Color.White, enabled = bebas) { selected = user }
                                        } else {
                                            Text("Tertutup", color = KyoraMutedForeground, fontSize = 10.sp)
                                        }
                                    masukDari != null -> {
                                        PilTombol("Terima", KyoraPrimary, Color.White, enabled = bebas) {
                                            runAction(masukDari.id, { repo.cloud.decideFriend(masukDari.id, true) }, "Sekarang kalian berteman")
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        PilTombol("Tolak", KyoraRose.copy(alpha = 0.14f), KyoraRose, enabled = bebas) {
                                            runAction(masukDari.id, { repo.cloud.decideFriend(masukDari.id, false) }, "Permintaan ditolak")
                                        }
                                    }
                                    keluarKe != null ->
                                        PilTombol("Batalkan", KyoraMutedForeground.copy(alpha = 0.16f), KyoraForeground, enabled = bebas) {
                                            runAction(keluarKe.id, { repo.cloud.cancelFriend(keluarKe.id) }, "Permintaan dibatalkan")
                                        }
                                    else ->
                                        PilTombol("Tambah", KyoraPrimary, Color.White, enabled = bebas) {
                                            runAction(user.id, { repo.cloud.requestFriend(user.id) }, "Permintaan teman terkirim")
                                        }
                                }
                            }
                        }
                    } else if (query.isNotBlank()) {
                        item { InfoCard("Tidak ada pengguna yang cocok dengan pencarian ini.") }
                    }
                }
            }
        }
    }
}

/** Tombol persegi kecil (kembali, pengaturan) di baris judul. */
@Composable
private fun KotakIkon(ikon: androidx.compose.ui.graphics.vector.ImageVector, deskripsi: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(KyoraCard).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(ikon, contentDescription = deskripsi, tint = KyoraForeground, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun ChipTab(label: String, jumlah: Int?, aktif: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(50)
    Row(
        modifier
            .height(42.dp)
            .clip(bentuk)
            .background(if (aktif) KyoraPrimary else KyoraCard)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = if (aktif) Color.White else KyoraForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        if (jumlah != null && jumlah > 0) {
            Spacer(Modifier.width(4.dp))
            Text(
                "$jumlah",
                color = if (aktif) Color.White else KyoraPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun PreferenceSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = KyoraPrimary),
        )
    }
}

/** Judul bagian (mis. "Permintaan Masuk · 2") dengan keterangan singkat di bawahnya. */
@Composable
private fun JudulBagian(judul: String, jumlah: Int?, keterangan: String? = null) {
    Column(Modifier.padding(top = 6.dp, start = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(judul, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            if (jumlah != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "$jumlah",
                    color = KyoraPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KyoraPrimary.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
        if (keterangan != null) {
            Text(keterangan, color = KyoraMutedForeground, fontSize = 10.5.sp, modifier = Modifier.padding(top = 1.dp))
        }
    }
}

@Composable
private fun JudulJenis(kind: AffinityKind, jumlah: Int) {
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IkonRelasi(kind, 15.dp)
        Spacer(Modifier.width(6.dp))
        Text(
            "${kind.label} · $jumlah/${kind.limit}",
            color = KyoraForeground,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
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

/** Pilihan jenis hubungan di dialog ajukan: ikon + nama + batas, ringkas dalam satu kotak. */
@Composable
internal fun PilihJenis(kind: AffinityKind, modifier: Modifier, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(bentuk)
            .background(kind.warna.copy(alpha = 0.12f))
            .border(1.dp, kind.warna.copy(alpha = 0.4f), bentuk)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IkonRelasi(kind, 22.dp)
        Spacer(Modifier.height(4.dp))
        Text(
            kind.label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp,
        )
        Text("batas ${kind.limit}", color = KyoraMutedForeground, fontSize = 9.5.sp)
    }
}

@Composable
private fun SearchPersonCard(user: AppUser, keterangan: String, onOpen: () -> Unit, aksi: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().kacaCair(RoundedCornerShape(16.dp)).padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(user.avatarUrl, user.name, size = 38.dp, frameStyle = user.avatarFrame.ifBlank { null }, modifier = Modifier.clickable(onClick = onOpen))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).clickable(onClick = onOpen)) {
            Text(user.displayName, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (user.publicId.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                KyoraIdChip(user.publicId, fontSize = 8.5f)
            }
            Text(keterangan, color = KyoraMutedForeground, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(6.dp))
        aksi()
    }
}

/** Satu baris permintaan: foto, nama + jenis, dan tombol aksi di kanan (tidak bertumpuk ke bawah). */
@Composable
private fun BarisPermintaan(
    entry: AffinityEntry,
    keterangan: String,
    onOpenProfile: () -> Unit,
    aksi: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().kacaCair(RoundedCornerShape(16.dp)).padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(entry.avatarUrl, entry.name, size = 38.dp, frameStyle = entry.avatarFrame.ifBlank { null }, modifier = Modifier.clickable(onClick = onOpenProfile))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).clickable(onClick = onOpenProfile)) {
            Text(entry.name, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IkonRelasi(entry.kind, 10.dp)
                Spacer(Modifier.width(4.dp))
                Text(keterangan, color = KyoraMutedForeground, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(6.dp))
        aksi()
    }
}

/** Hubungan aktif sebagai ubin kecil: foto, nama, lencana jenis; ikon silang kecil untuk mengakhiri. */
@Composable
private fun UbinHubungan(entry: AffinityEntry, modifier: Modifier, onOpenProfile: () -> Unit, onEnd: () -> Unit) {
    val bentuk = RoundedCornerShape(16.dp)
    Row(
        modifier.kacaCair(bentuk).padding(start = 9.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clickable(onClick = onOpenProfile), contentAlignment = Alignment.Center) {
            UserAvatar(entry.avatarUrl, entry.name, size = 38.dp, frameStyle = entry.avatarFrame.ifBlank { null })
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(KyoraCard)
                    .border(1.dp, entry.kind.warna, CircleShape),
                contentAlignment = Alignment.Center,
            ) { IkonRelasi(entry.kind, 10.dp) }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            entry.name,
            color = KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).clickable(onClick = onOpenProfile),
        )
        Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onEnd), contentAlignment = Alignment.Center) {
            Icon(KyoraIcons.Close, contentDescription = "Akhiri hubungan", tint = KyoraMutedForeground, modifier = Modifier.size(17.dp))
        }
    }
}

/** Tombol kecil berbentuk pil untuk aksi di dalam baris. */
@Composable
private fun PilTombol(label: String, latar: Color, teks: Color, enabled: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = teks,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(latar.copy(alpha = if (enabled) latar.alpha else latar.alpha * 0.5f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}
