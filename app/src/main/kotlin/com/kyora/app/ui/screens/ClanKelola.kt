package com.kyora.app.ui.screens

import android.widget.Toast
import com.kyora.app.ui.components.warnaKolomPopup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Checkbox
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
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanActivityItem
import com.kyora.app.data.ClanIdentityCheck
import com.kyora.app.data.ClanIdentityReview
import com.kyora.app.data.ClanInviteCandidate
import com.kyora.app.data.ClanJoinRequestItem
import com.kyora.app.data.ClanMeData
import com.kyora.app.data.ClanDonationRow
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ImageUpload
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraAlertDialog
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraClickable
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SubKelola { TAMPILAN, IDENTITAS, BULLETIN, KEBIJAKAN, MIN_LEVEL, TARGET, PERMINTAAN, ROLE, UNDANG, TRANSFER, TUTORIAL }

@Composable
internal fun KelolaClanSheet(
    api: ClanApi,
    myData: ClanMeData,
    onDismiss: () -> Unit,
    onChanged: () -> Unit,
    onLeftOrDisbanded: () -> Unit,
    onOpenTutorial: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    val role = myData.role ?: "member"
    val perms = myData.permissions
    var sub by remember { mutableStateOf<SubKelola?>(null) }
    var konfirmasi by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    KyoraSheet(onDismiss = onDismiss, permukaanKaca = true, tinggiMaks = 0.82f) {
        if (sub == null) {
            SheetHeader("Kelola Clan", "${clan.name} [${clan.tag}]", ClanIcons.LevelOrbit)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tampilan", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (perms.contains("edit_clan")) MenuKelola("Logo & Warna", ClanIcons.CosmeticBadge, "Ganti logo clan") { sub = SubKelola.TAMPILAN }
                if (perms.contains("edit_clan")) MenuKelola("Ganti Nama & Tag", ClanIcons.RoleMember, "Nama 500 · Tag 300 Kyrstal · cooldown 30 hari") { sub = SubKelola.IDENTITAS }
                if (perms.contains("post_announcement")) MenuKelola("Papan Pengumuman", ClanIcons.AnnouncementMegaphone, "Satu teks, bisa disematkan di Beranda") { sub = SubKelola.BULLETIN }
                Text("Keanggotaan", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (perms.contains("edit_clan")) MenuKelola("Kebijakan Join", ClanIcons.JoinGate, "Terbuka / Persetujuan / Undangan") { sub = SubKelola.KEBIJAKAN }
                if (perms.contains("edit_clan")) MenuKelola("Level Minimal", ClanIcons.LevelOrbit, "Syarat level masuk clan") { sub = SubKelola.MIN_LEVEL }
                if (role == "leader") MenuKelola("Target Donasi Harian", ClanIcons.DailyArc, "0–100% dari klaim harian") { sub = SubKelola.TARGET }
                if (perms.contains("review_requests")) MenuKelola("Permintaan Bergabung", ClanIcons.RoleAdmiral, "${myData.pendingRequestsCount} menunggu") { sub = SubKelola.PERMINTAAN }
                if (perms.contains("change_role")) MenuKelola("Role & Kuota", ClanIcons.RoleLeader, "Atur jabatan anggota") { sub = SubKelola.ROLE }
                if (perms.contains("invite_member")) MenuKelola("Undang Teman", ClanIcons.JoinGate, "Dari daftar teman Kyora") { sub = SubKelola.UNDANG }
                if (role == "leader") MenuKelola("Pindah Leader", ClanIcons.RoleLeader, "Serahkan kepemimpinan") { sub = SubKelola.TRANSFER }
                Text("Lainnya", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                MenuKelola("Tutorial Clan", ClanIcons.AnnouncementMegaphone, "Panduan singkat fitur clan") { sub = SubKelola.TUTORIAL }
                if (role == "leader") {
                    MenuKelola("Bubarkan Clan", ClanIcons.InviteLock, "Tidak bisa dibatalkan", bahaya = true) {
                        konfirmasi = "Bubarkan clan ${clan.name}? Tidak bisa dibatalkan." to {
                            scope.launch {
                                api.disbandClan(clan.id).onSuccess { onLeftOrDisbanded() }
                                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                            }
                        }
                    }
                } else {
                    MenuKelola("Keluar Clan", ClanIcons.InviteLock, "Ada jeda 24 jam untuk bergabung lagi", bahaya = true) {
                        konfirmasi = "Keluar dari clan ${clan.name}?" to {
                            scope.launch {
                                api.leaveClan(clan.id).onSuccess { onLeftOrDisbanded() }
                                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                            }
                        }
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground, modifier = Modifier.size(22.dp).kyoraClickable { sub = null })
                Spacer(Modifier.width(10.dp))
                Text(
                    when (sub) {
                        SubKelola.TAMPILAN -> "Logo & Warna"
                        SubKelola.IDENTITAS -> "Ganti Nama & Tag"
                        SubKelola.BULLETIN -> "Papan Pengumuman"
                        SubKelola.KEBIJAKAN -> "Kebijakan Join"
                        SubKelola.MIN_LEVEL -> "Level Minimal"
                        SubKelola.TARGET -> "Target Donasi Harian"
                        SubKelola.PERMINTAAN -> "Permintaan Bergabung"
                        SubKelola.ROLE -> "Role & Kuota"
                        SubKelola.UNDANG -> "Undang Teman"
                        SubKelola.TRANSFER -> "Pindah Leader"
                        SubKelola.TUTORIAL -> "Tutorial Clan"
                        else -> ""
                    },
                    color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(Modifier.height(12.dp))
            when (sub) {
                SubKelola.TAMPILAN -> KelolaTampilan(api, myData, onChanged)
                SubKelola.IDENTITAS -> KelolaIdentitas(api, myData, onChanged)
                SubKelola.BULLETIN -> KelolaBulletin(api, myData, onChanged)
                SubKelola.KEBIJAKAN -> KelolaKebijakan(api, myData, onChanged)
                SubKelola.MIN_LEVEL -> KelolaMinLevel(api, myData, onChanged)
                SubKelola.TARGET -> KelolaTarget(api, myData, onChanged)
                SubKelola.PERMINTAAN -> KelolaPermintaan(api, clan.id, onChanged)
                SubKelola.ROLE -> KelolaRole(api, myData, onChanged)
                SubKelola.UNDANG -> KelolaUndang(api, clan.id, onChanged)
                SubKelola.TRANSFER -> KelolaTransfer(api, myData, onChanged)
                SubKelola.TUTORIAL -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Atur kebijakan join dan level minimal di menu Kelola Clan.", color = KyoraForeground, fontSize = 12.5.sp)
                    Text("2. Ajak teman lewat menu Undang Teman; mereka menerima undangan di Beranda.", color = KyoraForeground, fontSize = 12.5.sp)
                    Text("3. Kumpulkan Kyrstal lewat donasi untuk naik level, buka gacha emblem, dan ganti identitas.", color = KyoraForeground, fontSize = 12.5.sp)
                    Text("4. Officer ke atas dapat menulis papan pengumuman dan menyematkannya di Beranda.", color = KyoraForeground, fontSize = 12.5.sp)
                    Spacer(Modifier.height(4.dp))
                    TombolKecil("Buka Panduan Ikon Clan", KyoraAksiIsi) { onOpenTutorial() }
                }
                null -> Unit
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
}

@Composable
private fun MenuKelola(label: String, ikon: androidx.compose.ui.graphics.vector.ImageVector, sub: String, bahaya: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).kyoraClickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(if (bahaya) KyoraDestructive.copy(alpha = 0.16f) else KyoraPrimary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(ikon, contentDescription = null, tint = if (bahaya) KyoraDestructive else KyoraPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = if (bahaya) KyoraDestructive else KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = KyoraMutedForeground, fontSize = 11.sp)
        }
        Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun KelolaTampilan(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var mengunggah by remember { mutableStateOf(false) }
    val pilihLogo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            mengunggah = true
            ImageUpload.uploadMedia(ctx, uri, "image")
                .mapCatching { url -> api.updateClan(clan.id, logoUrl = url).getOrThrow() }
                .onSuccess { Toast.makeText(ctx, "Logo clan diperbarui", Toast.LENGTH_SHORT).show(); onChanged() }
                .onFailure { Toast.makeText(ctx, it.message ?: "Unggahan gagal", Toast.LENGTH_LONG).show() }
            mengunggah = false
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmblemClan(clan.logoUrl, clan.tag, warnaClan(clan.id), 64.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Logo Clan", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Warna clan mengikuti ID clan: ${clan.tag}", color = KyoraMutedForeground, fontSize = 11.5.sp)
            }
        }
        TombolKecil(if (mengunggah) "Mengunggah..." else "Ganti Logo", KyoraAksiIsi, modifier = Modifier.fillMaxWidth()) {
            if (!mengunggah) pilihLogo.launch("image/*")
        }
        Text("Banner clan dan identitas lengkap dapat diatur lewat ganti nama/tag di menu identitas.", color = KyoraMutedForeground, fontSize = 11.sp)
    }
}

private fun sisaHari(iso: String?): Int {
    if (iso.isNullOrBlank()) return 0
    val ms = runCatching { java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli() }.getOrNull() ?: return 0
    val diff = ms - System.currentTimeMillis()
    return if (diff <= 0) 0 else Math.ceil(diff / 86400000.0).toInt()
}

@Composable
private fun KelolaIdentitas(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var name by remember(clan.id) { mutableStateOf(clan.name) }
    var tag by remember(clan.id) { mutableStateOf(clan.tag) }
    var cek by remember { mutableStateOf<ClanIdentityCheck?>(null) }
    var memeriksa by remember { mutableStateOf(false) }
    var reviews by remember { mutableStateOf<List<ClanIdentityReview>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(clan.id, reload) {
        api.getIdentityReviews(clan.id).onSuccess { reviews = it }
    }
    LaunchedEffect(name, tag) {
        val ubahNama = name.trim() != clan.name
        val ubahTag = tag.trim().uppercase() != clan.tag
        if (!ubahNama && !ubahTag) { cek = null; return@LaunchedEffect }
        delay(450)
        memeriksa = true
        api.checkIdentity(clan.id, if (ubahNama) name.trim() else "", if (ubahTag) tag.trim() else "")
            .onSuccess { cek = it }
        memeriksa = false
    }
    val cooldownNama = sisaHari(clan.nameCooldownUntil)
    val cooldownTag = sisaHari(clan.tagCooldownUntil)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Biaya dari kas clan: nama 500 Kyrstal, tag 300 Kyrstal. Cooldown 30 hari per kolom. Perubahan masuk antrian ditinjau admin.", color = KyoraMutedForeground, fontSize = 11.sp)
        OutlinedTextField(value = name, onValueChange = { name = it.take(24) }, label = { Text("Nama Clan (3–24)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
        if (cooldownNama > 0) Text("Nama masih cooldown $cooldownNama hari lagi.", color = KyoraGold, fontSize = 11.sp)
        if (name.trim() != clan.name && cek != null) {
            Text(if (cek!!.nameAvailable) "Nama tersedia" else (cek!!.nameReason ?: "Nama tidak tersedia"), color = if (cek!!.nameAvailable) KyoraSuccess else KyoraDestructive, fontSize = 11.sp)
        }
        OutlinedTextField(value = tag, onValueChange = { tag = it.uppercase().take(5) }, label = { Text("Tag (2–5)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
        if (cooldownTag > 0) Text("Tag masih cooldown $cooldownTag hari lagi.", color = KyoraGold, fontSize = 11.sp)
        if (tag.trim().uppercase() != clan.tag && cek != null) {
            Text(if (cek!!.tagAvailable) "Tag tersedia" else (cek!!.tagReason ?: "Tag tidak tersedia"), color = if (cek!!.tagAvailable) KyoraSuccess else KyoraDestructive, fontSize = 11.sp)
        }
        Text("Status review: nama ${clan.nameReviewStatus}, tag ${clan.tagReviewStatus}", color = KyoraMutedForeground, fontSize = 11.sp)
        if (memeriksa) Text("Memeriksa ketersediaan...", color = KyoraMutedForeground, fontSize = 10.5.sp)
        TombolKecil("Simpan Identitas", KyoraAksiIsi, modifier = Modifier.fillMaxWidth()) {
            val namaBaru = name.trim().takeIf { it != clan.name }
            val tagBaru = tag.trim().uppercase().takeIf { it != clan.tag }
            if (namaBaru == null && tagBaru == null) return@TombolKecil
            scope.launch {
                api.changeIdentity(clan.id, namaBaru, tagBaru)
                    .onSuccess { Toast.makeText(ctx, "Identitas clan diperbarui & masuk review", Toast.LENGTH_SHORT).show(); reload++; onChanged() }
                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
            }
        }
        if (reviews.isNotEmpty()) {
            Text("Antrian Review", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            reviews.take(5).forEach { r ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KyoraCard).padding(10.dp)) {
                    Text("${if (r.kind == "name") "Nama" else "Tag"}: ${r.oldValue} → ${r.newValue}", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("${r.status} · ${r.costKyrstal} Kyrstal · ${waktuRelatifIso(r.createdAt)}", color = KyoraMutedForeground, fontSize = 10.5.sp)
                }
            }
        }
    }
}

@Composable
private fun KelolaBulletin(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var teks by remember(clan.id, clan.bulletinText) { mutableStateOf(clan.bulletinText) }
    var pinned by remember(clan.id, clan.bulletinPinned) { mutableStateOf(clan.bulletinPinned) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Satu teks pengumuman untuk seluruh clan. Officer ke atas bisa mengubahnya.", color = KyoraMutedForeground, fontSize = 11.5.sp)
        OutlinedTextField(value = teks, onValueChange = { if (it.length <= 1000) teks = it }, label = { Text("Isi papan pengumuman (maks 1000)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().kyoraClickable { pinned = !pinned }) {
            Checkbox(checked = pinned, onCheckedChange = { pinned = it })
            Text("Sematkan di Beranda", color = KyoraForeground, fontSize = 12.sp)
        }
        TombolKecil("Simpan Papan Pengumuman", KyoraAksiIsi, modifier = Modifier.fillMaxWidth()) {
            scope.launch {
                api.setBulletin(clan.id, teks.trim(), pinned)
                    .onSuccess { Toast.makeText(ctx, "Papan pengumuman disimpan", Toast.LENGTH_SHORT).show(); onChanged() }
                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
            }
        }
    }
}

@Composable
private fun KelolaKebijakan(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var pilihan by remember(clan.id) { mutableStateOf(clan.joinPolicy) }
    val opsi = listOf("open" to "Terbuka", "approval" to "Persetujuan", "invite" to "Undangan")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Pilih siapa yang bisa bergabung ke clan.", color = KyoraMutedForeground, fontSize = 12.sp)
        opsi.forEach { (k, label) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (pilihan == k) KyoraPrimary.copy(alpha = 0.18f) else KyoraCard).kyoraClickable { pilihan = k }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(if (pilihan == k) KyoraPrimary else KyoraSecondary))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(label, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        when (k) {
                            "open" -> "Siapa saja bisa langsung gabung"
                            "approval" -> "Harus disetujui pengurus"
                            else -> "Hanya lewat undangan"
                        },
                        color = KyoraMutedForeground, fontSize = 11.sp,
                    )
                }
            }
        }
        TombolKecil("Simpan Kebijakan", KyoraAksiIsi, modifier = Modifier.fillMaxWidth()) {
            val membership = when (pilihan) { "approval" -> "approval"; "invite" -> "invite_only"; else -> "public" }
            scope.launch {
                api.updateClan(clan.id, membershipType = membership)
                    .onSuccess { Toast.makeText(ctx, "Kebijakan join diperbarui", Toast.LENGTH_SHORT).show(); onChanged() }
                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
            }
        }
    }
}

@Composable
private fun KelolaMinLevel(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var nilai by remember(clan.id) { mutableIntStateOf(clan.minLevel) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Syarat level minimal akun untuk bergabung.", color = KyoraMutedForeground, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TombolKecil("-5", KyoraSecondary, KyoraForeground) { nilai = (nilai - 5).coerceAtLeast(1) }
            Text("Lv. $nilai", color = KyoraForeground, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            TombolKecil("+5", KyoraSecondary, KyoraForeground) { nilai = (nilai + 5).coerceAtMost(99995) }
        }
        TombolKecil("Simpan Level Minimal", KyoraAksiIsi, modifier = Modifier.fillMaxWidth()) {
            scope.launch {
                api.updateClan(clan.id, minLevel = nilai)
                    .onSuccess { Toast.makeText(ctx, "Level minimal disimpan", Toast.LENGTH_SHORT).show(); onChanged() }
                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
            }
        }
    }
}

@Composable
private fun KelolaTarget(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var pct by remember(clan.id) { mutableIntStateOf(clan.dailyTargetPct) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Target donasi harian tiap anggota dalam persen klaim harian.", color = KyoraMutedForeground, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TombolKecil("-10", KyoraSecondary, KyoraForeground) { pct = (pct - 10).coerceIn(0, 100) }
            Text("$pct%", color = KyoraForeground, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            TombolKecil("+10", KyoraSecondary, KyoraForeground) { pct = (pct + 10).coerceIn(0, 100) }
        }
        Text("0% berarti target dimatikan.", color = KyoraMutedForeground, fontSize = 11.sp)
        TombolKecil("Simpan Target", KyoraAksiIsi, modifier = Modifier.fillMaxWidth()) {
            scope.launch {
                api.setDailyTarget(clan.id, pct)
                    .onSuccess { Toast.makeText(ctx, "Target harian disimpan", Toast.LENGTH_SHORT).show(); onChanged() }
                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
            }
        }
    }
}

@Composable
private fun KelolaPermintaan(api: ClanApi, clanId: String, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var items by remember { mutableStateOf<List<ClanJoinRequestItem>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(clanId, reload) {
        loading = true
        api.getRequests(clanId).onSuccess { items = it }
        loading = false
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            loading -> Text("Memuat permintaan...", color = KyoraMutedForeground, fontSize = 12.sp)
            items.isEmpty() -> Text("Tidak ada permintaan bergabung yang menunggu.", color = KyoraMutedForeground, fontSize = 12.sp)
            else -> items.forEach { r ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = r.name, avatarUrl = r.avatarUrl, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        if (r.message.isNotBlank()) Text(r.message, color = KyoraMutedForeground, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(waktuRelatifIso(r.createdAt), color = KyoraMutedForeground, fontSize = 10.sp)
                    }
                    Text("Terima", color = KyoraSuccess, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.kyoraClickable {
                        scope.launch {
                            api.decideRequest(clanId, r.id, true).onSuccess { reload++; onChanged() }
                                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                        }
                    }.padding(horizontal = 6.dp, vertical = 4.dp))
                    Text("Tolak", color = KyoraDestructive, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.kyoraClickable {
                        scope.launch {
                            api.decideRequest(clanId, r.id, false).onSuccess { reload++; onChanged() }
                                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                        }
                    }.padding(horizontal = 6.dp, vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun KelolaRole(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var members by remember { mutableStateOf<List<ClanMemberItem>>(emptyList()) }
    var level by remember { mutableIntStateOf(1) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(clan.id, reload) {
        api.getMembers(clan.id).onSuccess { members = it.items }
        api.getClanProfile(clan.id).onSuccess { level = it.progression.level }
    }
    val kuota = mapOf(
        "vice" to 1,
        "admiral" to 1 + level / 10,
        "officer" to 2 + level / 5,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Kuota role untuk Level $level: Vice ${kuota["vice"]}, Admiral ${kuota["admiral"]}, Officer ${kuota["officer"]}.", color = KyoraMutedForeground, fontSize = 11.5.sp)
        members.filter { it.role != "leader" && peringkatJabatan(myData.role) > peringkatJabatan(it.role) }.forEach { m ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(m.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    RoleBadgeChip(m.role)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("member", "officer", "admiral", "vice").forEach { target ->
                        if (peringkatJabatan(myData.role) > peringkatJabatan(target)) {
                            ChipPilih(target.replaceFirstChar { it.uppercase() }, m.role == target) {
                                if (m.role != target) scope.launch {
                                    api.changeRole(clan.id, m.userId, target)
                                        .onSuccess { reload++; onChanged() }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KelolaUndang(api: ClanApi, clanId: String, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var kandidat by remember { mutableStateOf<List<ClanInviteCandidate>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(clanId, reload) {
        loading = true
        api.getInviteCandidates().onSuccess { kandidat = it }
        loading = false
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Hanya teman yang belum punya clan yang bisa diundang.", color = KyoraMutedForeground, fontSize = 11.5.sp)
        when {
            loading -> Text("Memuat daftar teman...", color = KyoraMutedForeground, fontSize = 12.sp)
            kandidat.isEmpty() -> Text("Belum ada teman yang bisa diundang.", color = KyoraMutedForeground, fontSize = 12.sp)
            else -> kandidat.forEach { c ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = c.name, avatarUrl = c.avatarUrl, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        c.username?.let { Text("@$it", color = KyoraMutedForeground, fontSize = 11.sp) }
                    }
                    TombolKecil("Undang", KyoraAksiIsi) {
                        scope.launch {
                            api.inviteMember(clanId, c.userId)
                                .onSuccess { Toast.makeText(ctx, "Undangan terkirim ke ${c.name}", Toast.LENGTH_SHORT).show(); reload++; onChanged() }
                                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KelolaTransfer(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    val myId = KyoraApplication.repo.currentUser?.id
    var members by remember { mutableStateOf<List<ClanMemberItem>>(emptyList()) }
    var kandidat by remember { mutableStateOf<ClanMemberItem?>(null) }
    var paham by remember { mutableStateOf(false) }
    LaunchedEffect(clan.id) {
        api.getMembers(clan.id).onSuccess { members = it.items.filter { m -> m.userId != myId } }
    }
    val calon = kandidat
    if (calon == null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Cari anggota yang akan menjadi Leader baru.", color = KyoraMutedForeground, fontSize = 12.sp)
            if (members.isEmpty()) Text("Belum ada anggota lain.", color = KyoraMutedForeground, fontSize = 12.sp)
            members.forEach { m ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard).kyoraClickable { kandidat = m; paham = false }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        RoleBadgeChip(m.role)
                    }
                    Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(18.dp))
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Konfirmasi Pindah Leader", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(name = calon.name, avatarUrl = calon.avatarUrl, size = 44.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(calon.name, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Text("Akan menjadi Leader clan ${clan.name}.", color = KyoraMutedForeground, fontSize = 11.5.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().kyoraClickable { paham = !paham }) {
                Checkbox(checked = paham, onCheckedChange = { paham = it })
                Text("Saya paham kepemimpinan akan berpindah dan saya turun menjadi Vice.", color = KyoraForeground, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TombolKecil("Batal", KyoraSecondary, KyoraForeground, Modifier.weight(1f)) { kandidat = null; paham = false }
                TombolKecil("Pindahkan Leader", if (paham) KyoraDestructive else KyoraSecondary, Color.White, Modifier.weight(1f)) {
                    if (!paham) return@TombolKecil
                    scope.launch {
                        api.transferLeader(clan.id, calon.userId)
                            .onSuccess { Toast.makeText(ctx, "Kepemimpinan dipindahkan ke ${calon.name}", Toast.LENGTH_SHORT).show(); kandidat = null; onChanged() }
                            .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClanDonasiTab(
    api: ClanApi,
    clanId: String,
    donations: List<ClanDonationRow>,
    donationLoading: Boolean,
    targetPct: Int,
    donationFilter: String,
    onFilter: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 4.dp)) {
            listOf("" to "Semua", "belum_donasi" to "Belum donasi", "belum_target" to "Belum target").forEach { (k, label) ->
                ChipPilih(label, donationFilter == k) { onFilter(k) }
            }
        }
        if (targetPct > 0) Text("Target harian: $targetPct% dari klaim harian", color = KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp))
        when {
            donationLoading -> ClanSkeletonList(3)
            donations.isEmpty() -> ClanStateCard(icon = ClanIcons.DailyArc, title = "Belum Ada Data Donasi", subtitle = "Belum ada anggota yang cocok dengan filter ini.")
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(donations, key = { it.userId }) { d ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(name = d.name, avatarUrl = d.avatarUrl, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.name, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Grade ${if (d.grade > 0) angkaRomawi(d.grade) else "—"} · ${d.role}", color = KyoraMutedForeground, fontSize = 11.sp)
                            }
                            if (targetPct > 0) {
                                Text(if (d.targetMet) "Tercapai" else "Belum target", color = if (d.targetMet) KyoraSuccess else KyoraGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text("Hari ini ${d.todayDonated} · Minggu ${d.weekDonated} · Total ${d.totalDonated} Kyrstal" + if (targetPct > 0) " · Target ${d.targetKyrstal}" else "", color = KyoraMutedForeground, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

/** Tab Anggota di hub: cari, urutkan, dan sheet aksi anggota. */
@Composable
internal fun ClanAnggotaTab(
    api: ClanApi,
    clanId: String,
    myData: ClanMeData?,
    onOpenProfile: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var members by remember { mutableStateOf<List<ClanMemberItem>>(emptyList()) }
    var kontribusi by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var cari by remember { mutableStateOf("") }
    var urut by remember { mutableStateOf("role") }
    var aksiMember by remember { mutableStateOf<ClanMemberItem?>(null) }
    var konfirmasi by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var subTab by remember { mutableStateOf("anggota") }
    var donationFilter by remember { mutableStateOf("") }
    var donations by remember { mutableStateOf<List<ClanDonationRow>>(emptyList()) }
    var targetPct by remember { mutableIntStateOf(0) }
    var donationLoading by remember { mutableStateOf(true) }
    val myId = KyoraApplication.repo.currentUser?.id
    val myRole = myData?.role
    val perms = myData?.permissions ?: emptySet()

    LaunchedEffect(clanId, reload) {
        loading = true
        error = null
        api.getMembers(clanId).onSuccess { members = it.items; loading = false }
            .onFailure { error = it.message ?: "Gagal memuat anggota."; loading = false }
        api.getContributions(clanId).onSuccess { kontribusi = it }
        donationLoading = true
        api.getDonations(clanId, donationFilter).onSuccess {
            donations = it.items
            targetPct = it.dailyTargetPct
            donationLoading = false
        }.onFailure { donationLoading = false }
    }

    val tampil = members.filter { it.name.contains(cari.trim(), ignoreCase = true) || (it.username ?: "").contains(cari.trim(), ignoreCase = true) }
        .let { list ->
            when (urut) {
                "donasi" -> list.sortedByDescending { kontribusi[it.userId] ?: 0L }
                "gabung" -> list.sortedBy { it.joinedAt }
                "level" -> list.sortedByDescending { it.level }
                else -> list.sortedByDescending { peringkatJabatan(it.role) }
            }
        }

    if (subTab == "donasi") {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)) {
                ChipPilih("Anggota", false) { subTab = "anggota" }
                ChipPilih("Donasi", true) { subTab = "donasi" }
            }
            ClanDonasiTab(api, clanId, donations, donationLoading, targetPct, donationFilter, onFilter = { donationFilter = it; reload++ })
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)) {
            ChipPilih("Anggota", true) { subTab = "anggota" }
            ChipPilih("Donasi", false) { subTab = "donasi" }
        }
        OutlinedTextField(
            value = cari,
            onValueChange = { cari = it },
            placeholder = { Text("Cari anggota...", color = KyoraMutedForeground, fontSize = 13.sp) },
            singleLine = true,
            colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("role" to "Role", "donasi" to "Donasi", "gabung" to "Gabung", "level" to "Level").forEach { (k, label) ->
                ChipPilih(label, urut == k) { urut = k }
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            loading -> ClanSkeletonList(4)
            error != null -> ClanStateCard(icon = ClanIcons.ClanCrest, title = "Anggota Gagal Dimuat", subtitle = error ?: "Terjadi kesalahan.", actionLabel = "Coba Lagi", onAction = { reload++ })
            tampil.isEmpty() -> ClanStateCard(icon = ClanIcons.RoleMember, title = "Tidak Ada Anggota", subtitle = if (cari.isBlank()) "Clan ini belum punya anggota." else "Tidak ada anggota yang cocok dengan pencarian.")
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tampil, key = { it.userId }) { m ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard).kyoraClickable { aksiMember = m }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(m.name, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                if (m.online) { Spacer(Modifier.width(6.dp)); Box(Modifier.size(7.dp).clip(CircleShape).background(KyoraSuccess)) }
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RoleBadgeChip(m.role)
                                Spacer(Modifier.width(8.dp))
                                Text("Lv.${m.level} · ${kontribusi[m.userId] ?: 0L} XP", color = KyoraMutedForeground, fontSize = 11.sp)
                            }
                        }
                        Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    aksiMember?.let { m ->
        val bisaKelola = perms.contains("kick_member") && peringkatJabatan(myRole) > peringkatJabatan(m.role)
        val bisaUbahRole = perms.contains("change_role") && peringkatJabatan(myRole) > peringkatJabatan(m.role)
        val teman = m.userId != myId
        KyoraSheet(onDismiss = { aksiMember = null }, permukaanKaca = true) {
            SheetHeader(m.name, "Lv.${m.level} · ${kontribusi[m.userId] ?: 0L} XP", ClanIcons.RoleMember)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 48.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        m.username?.let { Text("@$it", color = KyoraMutedForeground, fontSize = 11.5.sp) }
                        Text("Bergabung ${waktuRelatifIso(m.joinedAt)}", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    }
                    RoleBadgeChip(m.role)
                }
                MenuKelola("Lihat Profil", ClanIcons.RoleMember, "Buka profil publik") {
                    aksiMember = null; onOpenProfile(m.userId)
                }
                if (bisaUbahRole) {
                    Text("Ganti Role", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("member", "officer", "admiral", "vice").forEach { target ->
                            if (peringkatJabatan(myRole) > peringkatJabatan(target)) {
                                ChipPilih(target.replaceFirstChar { it.uppercase() }, m.role == target) {
                                    if (m.role != target) {
                                        aksiMember = null
                                        scope.launch {
                                            api.changeRole(clanId, m.userId, target)
                                                .onSuccess { Toast.makeText(ctx, "Role diperbarui", Toast.LENGTH_SHORT).show(); reload++; onChanged() }
                                                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (teman) {
                    MenuKelola("Tambah Teman", ClanIcons.JoinGate, "Kirim permintaan pertemanan") {
                        aksiMember = null
                        scope.launch {
                            KyoraApplication.repo.cloud.requestFriend(m.userId)
                                .onSuccess { Toast.makeText(ctx, "Permintaan teman dikirim", Toast.LENGTH_SHORT).show() }
                                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                        }
                    }
                }
                if (bisaKelola) {
                    MenuKelola("Keluarkan dari Clan", ClanIcons.InviteLock, "Butuh konfirmasi", bahaya = true) {
                        aksiMember = null
                        konfirmasi = "Keluarkan ${m.name} dari clan?" to {
                            scope.launch {
                                api.kickMember(clanId, m.userId)
                                    .onSuccess { Toast.makeText(ctx, "Anggota dikeluarkan", Toast.LENGTH_SHORT).show(); reload++; onChanged() }
                                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                            }
                        }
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
}


@Composable
internal fun ActivityLogPanel(api: ClanApi, clanId: String) {
    var category by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<ClanActivityItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(clanId, category, query, reload) {
        loading = true
        error = null
        api.getActivity(clanId, "", category, query.trim())
            .onSuccess { items = it; loading = false }
            .onFailure { error = it.message ?: "Gagal memuat log."; loading = false }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("" to "Semua", "ekonomi" to "Ekonomi", "member" to "Member", "pengaturan" to "Pengaturan").forEach { (k, label) ->
                ChipPilih(label, category == k) { category = k }
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari pelaku atau target...", color = KyoraMutedForeground, fontSize = 12.sp) },
            singleLine = true,
            colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            loading -> Text("Memuat log...", color = KyoraMutedForeground, fontSize = 12.sp)
            error != null -> Text(error ?: "Gagal", color = KyoraDestructive, fontSize = 12.sp)
            items.isEmpty() -> Text("Belum ada aktivitas yang cocok.", color = KyoraMutedForeground, fontSize = 12.sp)
            else -> items.forEach { a ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KyoraCard).padding(10.dp)) {
                    Text("${labelAktivitas(a.actionType)} · ${a.summary}", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${a.actorName ?: "Sistem"} · ${waktuRelatifIso(a.createdAt)}", color = KyoraMutedForeground, fontSize = 10.5.sp)
                }
            }
        }
    }
}
