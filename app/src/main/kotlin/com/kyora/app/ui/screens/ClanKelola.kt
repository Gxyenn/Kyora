package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.kyora.app.data.ImageUpload
import com.kyora.app.ui.components.warnaKolomPopup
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
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraAlertDialog
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.icons.RoleBadgeChip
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
    walletBalance: Long = 0L,
    onDismiss: () -> Unit,
    onOpenGacha: () -> Unit = {},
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
    val aksenClan = warnaIdentitasClan(clan)
    val emblemClan = emblemIdentitasClan(clan, tierDariLevel(clan.level))

    KyoraSheet(onDismiss = onDismiss, permukaanKaca = true, tinggiMaks = 0.86f) {
        if (sub == null) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Menu Clan", color = KyoraForeground, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("Tutorial dan pilihan lain untuk clan ini.", color = KyoraMutedForeground, fontSize = 12.sp)
                }

                // Kartu Ringkasan Clan
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ClanKaca)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ClanTagRibbon(
                        tag = clan.tag,
                        warna = aksenClan,
                        emblemTier = emblemClan,
                        compact = true,
                        showCrown = clan.level >= 50,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(clan.name, color = KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Lv ${clan.level} · ${clan.memberCount} anggota", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    }
                }

                // Section TAMPILAN
                SectionHeaderAksen("TAMPILAN", Color(0xFFF43F5E))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca),
                ) {
                    BarisMenuClan(
                        label = "Gacha emblem dan warna",
                        ikon = ClanIcons.CosmeticBadge,
                        tintIkon = KyoraGold,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                                Text(formatRupiah(walletBalance), color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                            }
                        },
                        onClick = { onDismiss(); onOpenGacha() },
                    )
                    if (perms.contains("edit_clan")) {
                        PemisahMenu()
                        BarisMenuClan("Banner & Deskripsi", ClanIcons.CosmeticBadge, ClanUngu) { sub = SubKelola.TAMPILAN }
                        PemisahMenu()
                        BarisMenuClan("Ganti Nama & Tag", ClanIcons.RoleMember, ClanUngu) { sub = SubKelola.IDENTITAS }
                    }
                    if (perms.contains("post_announcement")) {
                        PemisahMenu()
                        BarisMenuClan("Papan Pengumuman", ClanIcons.AnnouncementMegaphone, KyoraGold) { sub = SubKelola.BULLETIN }
                    }
                }

                // Section KEANGGOTAAN
                SectionHeaderAksen("KEANGGOTAAN", Color(0xFFF43F5E))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca),
                ) {
                    BarisMenuClan("Peran dan kuota", ClanIcons.ClanCrestActive, ClanUngu) { sub = SubKelola.ROLE }
                    if (perms.contains("edit_clan")) {
                        PemisahMenu()
                        BarisMenuClan("Kebijakan Join", ClanIcons.JoinGate, ClanUngu) { sub = SubKelola.KEBIJAKAN }
                        PemisahMenu()
                        BarisMenuClan("Level Minimal", ClanIcons.LevelOrbit, ClanUngu) { sub = SubKelola.MIN_LEVEL }
                    }
                    if (role == "leader") {
                        PemisahMenu()
                        BarisMenuClan("Target Donasi Harian", ClanIcons.DailyArc, KyoraGold) { sub = SubKelola.TARGET }
                    }
                    if (perms.contains("review_requests")) {
                        PemisahMenu()
                        BarisMenuClan(
                            label = "Permintaan Bergabung",
                            ikon = ClanIcons.RoleAdmiral,
                            tintIkon = KyoraGold,
                            trailing = if (myData.pendingRequestsCount > 0) {
                                {
                                    Text(
                                        "${myData.pendingRequestsCount}",
                                        color = KyoraGold,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            } else null,
                        ) { sub = SubKelola.PERMINTAAN }
                    }
                    if (role == "leader") {
                        PemisahMenu()
                        BarisMenuClan("Pindah Leader", ClanIcons.RoleLeader, KyoraGold) { sub = SubKelola.TRANSFER }
                    }
                }

                // Section LAINNYA
                SectionHeaderAksen("LAINNYA", Color(0xFFF43F5E))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca),
                ) {
                    if (perms.contains("invite_member")) {
                        BarisMenuClan("Undang teman", ClanIcons.JoinGate, KyoraSuccess) { sub = SubKelola.UNDANG }
                        PemisahMenu()
                    }
                    BarisMenuClan("Tutorial clan", KyoraIcons.Info, KyoraMutedForeground) { sub = SubKelola.TUTORIAL }
                    PemisahMenu()
                    if (role == "leader") {
                        BarisMenuClan("Bubarkan clan", KyoraIcons.Logout, KyoraDestructive, bahaya = true, tampilPanah = false) {
                            konfirmasi = "Bubarkan clan ${clan.name}? Tidak bisa dibatalkan." to {
                                scope.launch {
                                    api.disbandClan(clan.id).onSuccess { onLeftOrDisbanded() }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                                }
                            }
                        }
                    } else {
                        BarisMenuClan("Keluar dari clan", KyoraIcons.Logout, KyoraDestructive, bahaya = true, tampilPanah = false) {
                            konfirmasi = "Keluar dari clan ${clan.name}?" to {
                                scope.launch {
                                    api.leaveClan(clan.id).onSuccess { onLeftOrDisbanded() }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                                }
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
                        SubKelola.TAMPILAN -> "Banner & Deskripsi"
                        SubKelola.IDENTITAS -> "Ganti Nama & Tag"
                        SubKelola.BULLETIN -> "Papan Pengumuman"
                        SubKelola.KEBIJAKAN -> "Kebijakan Join"
                        SubKelola.MIN_LEVEL -> "Level Minimal"
                        SubKelola.TARGET -> "Target Donasi Harian"
                        SubKelola.PERMINTAAN -> "Permintaan Bergabung"
                        SubKelola.ROLE -> "Peran dan Kuota"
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
                    Text("1. Donasi Kyrstal tiap hari untuk menaikkan Grade, XP clan, dan saldo Treasury.", color = KyoraForeground, fontSize = 12.5.sp)
                    Text("2. Klaim hadiah harian clan untuk bonus Kyrstal sesuai Grade dan role kamu.", color = KyoraForeground, fontSize = 12.5.sp)
                    Text("3. Leader & Vice dapat memakai Treasury clan untuk Gacha emblem dan warna.", color = KyoraForeground, fontSize = 12.5.sp)
                    Text("4. Gunakan pintasan Chat, Hall, Gacha, dan Peringkat langsung dari Beranda clan.", color = KyoraForeground, fontSize = 12.5.sp)
                    Spacer(Modifier.height(4.dp))
                    TombolKecil("Buka Panduan Ikon Clan", ClanUnguPenuh) { onOpenTutorial() }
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
private fun PemisahMenu() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(Color.White.copy(alpha = 0.06f)))
}

@Composable
private fun BarisMenuClan(
    label: String,
    ikon: androidx.compose.ui.graphics.vector.ImageVector,
    tintIkon: Color,
    bahaya: Boolean = false,
    tampilPanah: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tintIkon.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ikon, contentDescription = null, tint = tintIkon, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            color = if (bahaya) KyoraDestructive else KyoraForeground,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
        if (tampilPanah) {
            Spacer(Modifier.width(6.dp))
            Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MenuKelola(label: String, ikon: androidx.compose.ui.graphics.vector.ImageVector, sub: String, bahaya: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca).kyoraClickable(onClick = onClick).padding(12.dp),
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
    var desc by remember(clan.id, clan.description) { mutableStateOf(clan.description) }
    var mengunggah by remember { mutableStateOf(false) }
    var menyimpan by remember { mutableStateOf(false) }
    val pilihBanner = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            mengunggah = true
            ImageUpload.uploadMedia(ctx, uri, "image")
                .mapCatching { url -> api.updateClan(clan.id, bannerUrl = url).getOrThrow() }
                .onSuccess {
                    Toast.makeText(ctx, "Banner clan diperbarui", Toast.LENGTH_SHORT).show()
                    onChanged()
                }
                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal mengunggah banner", Toast.LENGTH_LONG).show() }
            mengunggah = false
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmblemClan(
                logoUrl = clan.logoUrl,
                tag = clan.tag,
                warna = warnaIdentitasClan(clan),
                ukuran = 60.dp,
                tier = emblemIdentitasClan(clan, tierDariLevel(clan.level)),
                level = clan.level,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Identitas Visual Clan", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Emblem mengikuti tier level atau kosmetik Gacha yang dipasang.", color = KyoraMutedForeground, fontSize = 11.sp)
            }
        }
        TombolKecil(
            label = if (mengunggah) "Mengunggah Banner..." else if (clan.bannerUrl.isBlank()) "Unggah Banner Clan" else "Ganti Banner Clan",
            latar = KyoraSecondary,
            teks = KyoraForeground,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (!mengunggah) pilihBanner.launch("image/*")
        }
        OutlinedTextField(
            value = desc,
            onValueChange = { desc = it.take(300) },
            label = { Text("Deskripsi Clan (maks 300)") },
            colors = warnaKolomPopup(),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        TombolKecil(
            label = if (menyimpan) "Menyimpan..." else "Simpan Deskripsi",
            latar = ClanUnguPenuh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (menyimpan) return@TombolKecil
            menyimpan = true
            scope.launch {
                api.updateClan(clan.id, description = desc.trim())
                    .onSuccess {
                        Toast.makeText(ctx, "Deskripsi clan diperbarui", Toast.LENGTH_SHORT).show()
                        onChanged()
                    }
                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal menyimpan", Toast.LENGTH_LONG).show() }
                menyimpan = false
            }
        }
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
        TombolKecil("Simpan Identitas", ClanUnguPenuh, modifier = Modifier.fillMaxWidth()) {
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
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ClanKaca).padding(10.dp)) {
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
        TombolKecil("Simpan Papan Pengumuman", ClanUnguPenuh, modifier = Modifier.fillMaxWidth()) {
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
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (pilihan == k) KyoraPrimary.copy(alpha = 0.18f) else ClanKaca).kyoraClickable { pilihan = k }.padding(12.dp),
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
        TombolKecil("Simpan Kebijakan", ClanUnguPenuh, modifier = Modifier.fillMaxWidth()) {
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
        TombolKecil("Simpan Level Minimal", ClanUnguPenuh, modifier = Modifier.fillMaxWidth()) {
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
        TombolKecil("Simpan Target", ClanUnguPenuh, modifier = Modifier.fillMaxWidth()) {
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
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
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
        val semua = mutableListOf<ClanMemberItem>()
        var kursor: String? = null
        do {
            val hal = api.getMembers(clan.id, kursor).getOrNull() ?: break
            semua += hal.items
            kursor = hal.nextCursor
        } while (kursor != null)
        members = semua.distinctBy { it.userId }
        api.getClanProfile(clan.id).onSuccess { level = it.progression.level }
    }
    val kuota = mapOf(
        "vice" to 1,
        "admiral" to 1 + level / 10,
        "officer" to 2 + level / 5,
    )
    val bisaUbah = myData.permissions.contains("change_role")
    val dapatDiatur = if (bisaUbah) members.filter { it.role != "leader" && peringkatJabatan(myData.role) > peringkatJabatan(it.role) } else emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Kuota role untuk Level $level: Vice ${kuota["vice"]}, Admiral ${kuota["admiral"]}, Officer ${kuota["officer"]}.", color = KyoraMutedForeground, fontSize = 11.5.sp)
        if (dapatDiatur.isEmpty()) {
            Text(if (bisaUbah) "Belum ada anggota dengan jabatan di bawahmu untuk diatur." else "Hanya pengurus dengan izin yang dapat mengubah peran anggota.", color = KyoraMutedForeground, fontSize = 12.sp)
        }
        dapatDiatur.forEach { m ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = c.name, avatarUrl = c.avatarUrl, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        c.username?.let { Text("@$it", color = KyoraMutedForeground, fontSize = 11.sp) }
                    }
                    TombolKecil("Undang", ClanUnguPenuh) {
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
        val semua = mutableListOf<ClanMemberItem>()
        var kursor: String? = null
        do {
            val hal = api.getMembers(clan.id, kursor).getOrNull() ?: break
            semua += hal.items
            kursor = hal.nextCursor
        } while (kursor != null)
        members = semua.distinctBy { it.userId }.filter { m -> m.userId != myId }
    }
    val calon = kandidat
    if (calon == null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Cari anggota yang akan menjadi Leader baru.", color = KyoraMutedForeground, fontSize = 12.sp)
            if (members.isEmpty()) Text("Belum ada anggota lain.", color = KyoraMutedForeground, fontSize = 12.sp)
            members.forEach { m ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).kyoraClickable { kandidat = m; paham = false }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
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

/** Sheet aksi satu anggota: profil, ganti role, tambah teman, keluarkan. */
@Composable
internal fun SheetAksiAnggota(
    api: ClanApi,
    clanId: String,
    myData: ClanMeData,
    m: ClanMemberItem,
    kontribusiDonasi: Long,
    onDismiss: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val ctx = LocalContext.current
    // Scope aplikasi layar tetap hidup setelah sheet ditutup, jadi permintaan tidak batal.
    val scope = remember { kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main) }
    var konfirmasi by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val myId = KyoraApplication.repo.currentUser?.id
    val myRole = myData.role
    val perms = myData.permissions
    val bisaKelola = perms.contains("kick_member") && peringkatJabatan(myRole) > peringkatJabatan(m.role)
    val bisaUbahRole = perms.contains("change_role") && peringkatJabatan(myRole) > peringkatJabatan(m.role)
    val teman = m.userId != myId
    KyoraSheet(onDismiss = { if (konfirmasi == null) onDismiss() }, permukaanKaca = true) {
        SheetHeader(m.name, "Kontribusi ${kontribusiDonasi} Kyrstal", ClanIcons.RoleMember)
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
                onDismiss(); onOpenProfile(m.userId)
            }
            if (bisaUbahRole) {
                Text("Ganti Role", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("member", "officer", "admiral", "vice").forEach { target ->
                        if (peringkatJabatan(myRole) > peringkatJabatan(target)) {
                            ChipPilih(target.replaceFirstChar { it.uppercase() }, m.role == target) {
                                if (m.role != target) {
                                    onDismiss()
                                    scope.launch {
                                        api.changeRole(clanId, m.userId, target)
                                            .onSuccess { Toast.makeText(ctx, "Role diperbarui", Toast.LENGTH_SHORT).show(); onChanged() }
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
                    onDismiss()
                    scope.launch {
                        KyoraApplication.repo.cloud.requestFriend(m.userId)
                            .onSuccess { Toast.makeText(ctx, "Permintaan teman dikirim", Toast.LENGTH_SHORT).show() }
                            .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                    }
                }
            }
            if (bisaKelola) {
                MenuKelola("Keluarkan dari Clan", ClanIcons.InviteLock, "Butuh konfirmasi", bahaya = true) {
                    konfirmasi = "Keluarkan ${m.name} dari clan?" to {
                        scope.launch {
                            api.kickMember(clanId, m.userId)
                                .onSuccess { Toast.makeText(ctx, "Anggota dikeluarkan", Toast.LENGTH_SHORT).show(); onChanged(); onDismiss() }
                                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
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
            colors = warnaKolomPopup(),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            loading -> Text("Memuat log...", color = KyoraMutedForeground, fontSize = 12.sp)
            error != null -> Text(error ?: "Gagal", color = KyoraDestructive, fontSize = 12.sp)
            items.isEmpty() -> Text("Belum ada aktivitas yang cocok.", color = KyoraMutedForeground, fontSize = 12.sp)
            else -> items.forEach { a ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ClanKaca).padding(10.dp)) {
                    Text("${labelAktivitas(a.actionType)} · ${a.summary}", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${a.actorName ?: "Sistem"} · ${waktuRelatifIso(a.createdAt)}", color = KyoraMutedForeground, fontSize = 10.5.sp)
                }
            }
        }
    }
}
