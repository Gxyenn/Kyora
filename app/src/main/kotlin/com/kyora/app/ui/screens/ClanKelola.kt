package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanConfig
import com.kyora.app.data.ClanActivityItem
import com.kyora.app.data.ClanIdentityCheck
import com.kyora.app.data.ClanIdentityReview
import com.kyora.app.data.ClanInviteCandidate
import com.kyora.app.data.ClanJoinRequestItem
import com.kyora.app.data.ClanMeData
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ClanUserSearchItem
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraAlertDialog
import com.kyora.app.ui.components.RuangBawah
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

private enum class TabKelola { BADGE, AKTIVITAS, PROFIL, JOIN, PERSETUJUAN, ROLE, SLOT, TINJAUAN, UNDANG, BLACKLIST, LAINNYA }

/**
 * Halaman Kelola Clan sebagai tab (bukan popup). Tab yang tampil mengikuti izin peran:
 * Badge (semua), Profil & Join (edit_clan), Persetujuan (review_requests), Role (change_role),
 * Undang (invite_member), Blacklist (kick_member), Lainnya (semua).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun KelolaClanTab(
    api: ClanApi,
    myData: ClanMeData,
    onChanged: () -> Unit,
    onLeftOrDisbanded: () -> Unit,
    onOpenGacha: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    val role = myData.role ?: "member"
    val perms = myData.permissions
    var konfirmasi by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var infoRole by remember { mutableStateOf(false) }

    val daftarTab = buildList {
        add(TabKelola.BADGE to "Badge")
        add(TabKelola.AKTIVITAS to "Aktivitas")
        if (perms.contains("edit_clan")) add(TabKelola.PROFIL to "Profil")
        if (perms.contains("edit_clan") || perms.contains("edit_settings")) add(TabKelola.JOIN to "Join")
        if (perms.contains("review_requests")) add(TabKelola.PERSETUJUAN to "Persetujuan")
        if (perms.contains("change_role")) add(TabKelola.ROLE to "Role")
        if (perms.contains("manage_wallet")) add(TabKelola.SLOT to "Slot")
        if (role == "leader") add(TabKelola.TINJAUAN to "Tinjauan")
        if (perms.contains("invite_member")) add(TabKelola.UNDANG to "Undang")
        if (perms.contains("kick_member")) add(TabKelola.BLACKLIST to "Blacklist")
        add(TabKelola.LAINNYA to "Lainnya")
    }
    var tab by remember { mutableStateOf(TabKelola.BADGE) }
    if (daftarTab.none { it.first == tab }) tab = TabKelola.BADGE

    Column(Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            daftarTab.forEach { (kode, label) ->
                val aktif = tab == kode
                Text(
                    label,
                    color = if (aktif) Color.White else KyoraMutedForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (aktif) ClanUnguPenuh else ClanKaca)
                        .kyoraClickable { tab = kode }
                        .padding(horizontal = 20.dp, vertical = 11.dp),
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp + RuangBawah.mini),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (tab) {
                TabKelola.BADGE -> KelolaBadge(myData, onOpenGacha)
                TabKelola.AKTIVITAS -> ActivityLogPanel(api, clan.id)
                TabKelola.PROFIL -> {
                    KelolaProfil(api, myData, onChanged)
                }
                TabKelola.JOIN -> {
                    if (perms.contains("edit_settings")) KelolaKebijakan(api, myData, onChanged)
                    if (perms.contains("edit_clan")) KelolaMinLevel(api, myData, onChanged)
                }
                TabKelola.PERSETUJUAN -> KelolaPersetujuan(api, clan.id, onChanged)
                TabKelola.ROLE -> KelolaRole(api, myData, onChanged)
                TabKelola.SLOT -> KelolaSlot(api, myData, onChanged)
                TabKelola.TINJAUAN -> KelolaTinjauanKick(api, clan.id, onChanged)
                TabKelola.UNDANG -> KelolaUndang(api, clan.id, onChanged)
                TabKelola.BLACKLIST -> KelolaBlacklist(api, clan.id)
                TabKelola.LAINNYA -> {
                    MenuKelola("Info Role", ClanIcons.RoleLeader, "Tugas & kemampuan tiap role clan") { infoRole = true }
                    if (myData.isOwner) {
                        Text("Pindah Pemilik Clan", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        KelolaTransfer(api, myData, onChanged)
                        Spacer(Modifier.height(6.dp))
                        Text("Hapus Clan", color = KyoraDestructive, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Menghapus clan secara permanen beserta seluruh keanggotaannya. Tindakan ini tidak bisa dibatalkan.",
                            color = KyoraMutedForeground,
                            fontSize = 13.sp,
                        )
                        TombolKecil("Hapus clan ${clan.name}", KyoraDestructive, Color.White, Modifier.fillMaxWidth()) {
                            konfirmasi = "Hapus clan ${clan.name} secara permanen? Tindakan ini tidak bisa dibatalkan." to {
                                scope.launch {
                                    api.disbandClan(clan.id)
                                        .onSuccess {
                                            Toast.makeText(ctx, "Clan berhasil dihapus", Toast.LENGTH_SHORT).show()
                                            onLeftOrDisbanded()
                                        }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                                }
                            }
                        }
                    } else {
                        Text("Jeda 24 jam khusus untuk kembali ke clan ini setelah keluar.", color = KyoraMutedForeground, fontSize = 13.5.sp)
                        TombolKecil("Keluar dari ${clan.name}", KyoraDestructive, Color.White, Modifier.fillMaxWidth()) {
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
        }
    }

    if (infoRole) ClanRoleInfoSheet(roleSaya = role, onDismiss = { infoRole = false })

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
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca).kyoraClickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(if (bahaya) KyoraDestructive.copy(alpha = 0.16f) else KyoraPrimary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(ikon, contentDescription = null, tint = if (bahaya) KyoraDestructive else KyoraPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = if (bahaya) KyoraDestructive else KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = KyoraMutedForeground, fontSize = 12.5.sp)
        }
        Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(18.dp))
    }
}

private fun sisaHari(iso: String?): Int {
    if (iso.isNullOrBlank()) return 0
    val ms = runCatching { java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli() }.getOrNull() ?: return 0
    val diff = ms - System.currentTimeMillis()
    return if (diff <= 0) 0 else Math.ceil(diff / 86400000.0).toInt()
}

/** Satu form untuk nama, tag, dan deskripsi. Ganti nama/tag = 10.000 Kyr dari kas clan; deskripsi gratis. */
@Composable
private fun KelolaProfil(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var name by remember(clan.id, clan.name) { mutableStateOf(clan.name) }
    var tag by remember(clan.id, clan.tag) { mutableStateOf(clan.tag) }
    var desc by remember(clan.id, clan.description) { mutableStateOf(clan.description) }
    var cek by remember { mutableStateOf<ClanIdentityCheck?>(null) }
    var menyimpan by remember { mutableStateOf(false) }
    var konfirmasi by remember { mutableStateOf(false) }
    var reviews by remember { mutableStateOf<List<ClanIdentityReview>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }

    val ubahNama = name.trim() != clan.name
    val ubahTag = tag.trim().uppercase() != clan.tag
    val ubahDesc = desc.trim() != clan.description.trim()
    val berbayar = ubahNama || ubahTag
    val cooldownNama = sisaHari(clan.nameCooldownUntil)
    val cooldownTag = sisaHari(clan.tagCooldownUntil)

    LaunchedEffect(clan.id, reload) {
        api.getIdentityReviews(clan.id).onSuccess { reviews = it }
    }
    LaunchedEffect(name, tag, clan.name, clan.tag) {
        val n = name.trim() != clan.name
        val t = tag.trim().uppercase() != clan.tag
        if (!n && !t) { cek = null; return@LaunchedEffect }
        delay(450)
        api.checkIdentity(clan.id, if (n) name.trim() else "", if (t) tag.trim() else "")
            .onSuccess { cek = it }
    }

    // Satu baris umpan balik saja: masalah (merah) kalau ada, kalau tidak, biaya (abu-abu) saat nama/tag diubah.
    val masalah: String? = when {
        ubahNama && cooldownNama > 0 -> "Nama bisa diganti lagi $cooldownNama hari lagi."
        ubahTag && cooldownTag > 0 -> "Tag bisa diganti lagi $cooldownTag hari lagi."
        ubahNama && cek?.nameAvailable == false -> cek?.nameReason ?: "Nama tidak tersedia."
        ubahTag && cek?.tagAvailable == false -> cek?.tagReason ?: "Tag tidak tersedia."
        else -> null
    }
    val adaPerubahan = berbayar || ubahDesc
    val bisaSimpan = adaPerubahan && masalah == null && !menyimpan

    val simpan: () -> Unit = {
        val namaBaru = name.trim().takeIf { ubahNama }
        val tagBaru = tag.trim().uppercase().takeIf { ubahTag }
        val descBaru = desc.trim().takeIf { ubahDesc }
        scope.launch {
            menyimpan = true
            var identitasBerubah = false
            var gagal = false
            if (namaBaru != null || tagBaru != null) {
                api.changeIdentity(clan.id, namaBaru, tagBaru)
                    .onSuccess { identitasBerubah = true }
                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show(); gagal = true }
            }
            if (!gagal && descBaru != null) {
                api.updateClan(clan.id, description = descBaru)
                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal menyimpan", Toast.LENGTH_LONG).show(); gagal = true }
            }
            if (!gagal) Toast.makeText(ctx, "Profil clan diperbarui", Toast.LENGTH_SHORT).show()
            if (!gagal || identitasBerubah) { reload++; onChanged() }
            menyimpan = false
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
            Text("Profil Clan", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(24) },
                label = { Text("Nama (3–24)") },
                colors = warnaKolomPopup(),
                shape = RoundedCornerShape(18.dp),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = tag,
                onValueChange = { tag = it.uppercase().take(5) },
                label = { Text("Tag") },
                colors = warnaKolomPopup(),
                shape = RoundedCornerShape(18.dp),
                singleLine = true,
                modifier = Modifier.width(104.dp),
            )
        }
        OutlinedTextField(
            value = desc,
            onValueChange = { desc = it.take(300) },
            label = { Text("Deskripsi (maks 300)") },
            colors = warnaKolomPopup(),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        if (masalah != null) {
            Text(masalah, color = KyoraDestructive, fontSize = 12.5.sp)
        } else if (berbayar) {
            Text("Ganti nama/tag: 10.000 Kyr dari kas clan.", color = KyoraMutedForeground, fontSize = 12.5.sp)
        }
        TombolKecil(
            label = when {
                menyimpan -> "Menyimpan..."
                berbayar -> "Simpan · 10.000 Kyr"
                else -> "Simpan"
            },
            latar = if (bisaSimpan) ClanUnguPenuh else ClanKaca,
            teks = if (bisaSimpan) Color.White else KyoraMutedForeground,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (!bisaSimpan) return@TombolKecil
            if (berbayar) konfirmasi = true else simpan()
        }
        if (reviews.isNotEmpty()) {
            Text("Riwayat Ganti Nama/Tag", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            reviews.take(5).forEach { r ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ClanKaca).padding(10.dp)) {
                    Text("${if (r.kind == "name") "Nama" else "Tag"}: ${r.oldValue} → ${r.newValue}", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${r.status} · ${r.costKyrstal} Kyr · ${waktuRelatifIso(r.createdAt)}", color = KyoraMutedForeground, fontSize = 12.sp)
                }
            }
        }
    }

    if (konfirmasi) {
        KyoraAlertDialog(
            onDismissRequest = { konfirmasi = false },
            title = { Text("Ganti ${if (ubahNama && ubahTag) "nama & tag" else if (ubahNama) "nama" else "tag"} clan?") },
            text = { Text("10.000 Kyr akan diambil dari kas clan.") },
            confirmButton = { TextButton(onClick = { konfirmasi = false; simpan() }) { Text("Bayar 10.000 Kyr") } },
            dismissButton = { TextButton(onClick = { konfirmasi = false }) { Text("Batal") } },
        )
    }
}

@Composable
private fun KelolaBadge(myData: ClanMeData, onOpenGacha: () -> Unit) {
    val clan = myData.clan ?: return
    val level = clan.level
    val indeksAktif = indeksTingkatClan(level)
    var dilihat by remember(clan.id) { mutableIntStateOf(indeksAktif) }
    val peringkatAktif = peringkatBadgeClan(level)
    val punyaGacha = clan.equippedEmblemIcon.isNotBlank() || clan.equippedColorHex.isNotBlank()

    // Kartu badge aktif
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(KyoraPrimary.copy(alpha = 0.12f)).padding(vertical = 16.dp, horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LencanaClanBadge(
            tag = clan.tag,
            tier = emblemIdentitasClan(clan, tierDariLevel(level)),
            warnaHex = warnaTingkatClan(indeksAktif).let { if (clan.equippedColorHex.isNotBlank()) clan.equippedColorHex else it },
            emblem = emblemIdentitasClan(clan, tierDariLevel(level)),
            tinggi = 62.dp,
            level = level,
        )
        Text("${namaBadgeLengkapClan(level)} · Clan Lv.$level/$LEVEL_MAKS_CLAN", color = KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            "Lv.$level: maks ${kapasitasAnggotaClan(level)} anggota · ${kuotaOfficerClan(level)} officer (+1 tiap 5 level, maks ${kapasitasAnggotaClan(LEVEL_MAKS_CLAN)} anggota & ${kuotaOfficerClan(LEVEL_MAKS_CLAN)} officer di Lv.$LEVEL_MAKS_CLAN)",
            color = KyoraGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        val berikut = levelStyleBerikutnyaClan(level)
        Text(
            if (berikut != null) "Style baru ${namaTingkatClan(indeksAktif + 1)} terbuka di Lv.$berikut (${berikut - level} level lagi)"
            else "Style tertinggi sudah terbuka",
            color = KyoraMutedForeground, fontSize = 12.5.sp, textAlign = TextAlign.Center,
        )
    }

    // Pilih style untuk dilihat
    Text("STYLE BADGE · BARU TIAP 50 LEVEL", color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (i in 0 until JUMLAH_TINGKAT_CLAN) {
            val terbuka = level >= levelAwalTingkatClan(i)
            Column(
                Modifier
                    .width(126.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (dilihat == i) KyoraPrimary.copy(alpha = 0.22f) else ClanKaca)
                    .kyoraClickable { dilihat = i }
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LencanaClanBadge(tag = clan.tag, tier = kodeTingkatClan(i), warnaHex = warnaTingkatClan(i), emblem = kodeTingkatClan(i), tinggi = 36.dp, level = levelAwalTingkatClan(i))
                Text(namaTingkatClan(i), color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    if (i == indeksAktif) "Aktif" else if (terbuka) "Terbuka" else "Lv.${levelAwalTingkatClan(i)}",
                    color = if (i == indeksAktif) KyoraSuccess else if (terbuka) KyoraPrimary else KyoraMutedForeground,
                    fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }

    // Peringkat I–V di dalam style yang dilihat
    val awal = levelAwalTingkatClan(dilihat).let { if (dilihat == 0) 0 else it }
    val akhirStyle = if (dilihat >= JUMLAH_TINGKAT_CLAN - 1) LEVEL_MAKS_CLAN else (dilihat + 1) * LEVEL_PER_STYLE_CLAN - 1
    Text(
        "PERINGKAT ${namaTingkatClan(dilihat).uppercase()} · LV ${levelAwalTingkatClan(dilihat)}–$akhirStyle",
        color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp,
    )
    for (r in 1..5) {
        val lvMulai = maxOf(levelAwalTingkatClan(dilihat), awal + (r - 1) * 10)
        val terbuka = level >= lvMulai
        val aktif = dilihat == indeksAktif && r == peringkatAktif
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (aktif) KyoraPrimary.copy(alpha = 0.18f) else ClanKaca).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LencanaClanBadge(tag = clan.tag, tier = kodeTingkatClan(dilihat), warnaHex = warnaTingkatClan(dilihat), emblem = kodeTingkatClan(dilihat), tinggi = 34.dp, level = lvMulai)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("${namaTingkatClan(dilihat)} ${romawiPeringkat(r)}", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Mulai Clan Lv.$lvMulai", color = KyoraMutedForeground, fontSize = 12.sp)
            }
            Text(
                if (aktif) "Aktif" else if (terbuka) "Terbuka" else "Terkunci",
                color = if (aktif) KyoraSuccess else if (terbuka) KyoraPrimary else KyoraMutedForeground,
                fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
            )
        }
    }

    // Pengaturan badge
    Text("PENGATURAN BADGE", color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Sumber tampilan", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(
            if (punyaGacha) "Memakai emblem/warna eksklusif dari Gacha. Bentuk dasar tetap mengikuti level."
            else "Memakai badge otomatis sesuai level clan.",
            color = KyoraMutedForeground, fontSize = 13.sp,
        )
        if (myData.permissions.contains("edit_clan") || myData.role == "leader" || myData.role == "vice") {
            TombolKecil("Atur Emblem & Warna di Gacha", ClanUnguPenuh, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) { onOpenGacha() }
        } else {
            Text("Emblem & warna hanya bisa dipasang Leader atau Vice Leader.", color = KyoraMutedForeground, fontSize = 12.5.sp)
        }
    }
}

@Composable
private fun KelolaKebijakan(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var pilihan by remember(clan.id) { mutableStateOf(clan.joinPolicy) }
    val opsi = listOf(
        Triple("open", "Terbuka", "Langsung gabung"),
        Triple("approval", "Persetujuan", "Pengurus menyetujui"),
        Triple("invite", "Undangan", "Hanya lewat undangan"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        opsi.forEach { (k, label, sub) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (pilihan == k) KyoraPrimary.copy(alpha = 0.18f) else ClanKaca).kyoraClickable { pilihan = k }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(if (pilihan == k) KyoraPrimary else KyoraSecondary))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(label, color = KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Text(sub, color = KyoraMutedForeground, fontSize = 12.5.sp)
                }
            }
        }
        TombolKecil("Simpan", ClanUnguPenuh, modifier = Modifier.fillMaxWidth()) {
            val membership = when (pilihan) {
                "invite" -> "invite_only"
                "approval" -> "approval"
                else -> "public"
            }
            scope.launch {
                api.updateClan(clan.id, membershipType = membership)
                    .onSuccess { Toast.makeText(ctx, "Tersimpan", Toast.LENGTH_SHORT).show(); onChanged() }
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
        Text("Syarat level minimal akun untuk bergabung.", color = KyoraMutedForeground, fontSize = 13.5.sp)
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
        Text("Target donasi harian tiap anggota dalam persen klaim harian.", color = KyoraMutedForeground, fontSize = 13.5.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TombolKecil("-10", KyoraSecondary, KyoraForeground) { pct = (pct - 10).coerceIn(0, 100) }
            Text("$pct%", color = KyoraForeground, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            TombolKecil("+10", KyoraSecondary, KyoraForeground) { pct = (pct + 10).coerceIn(0, 100) }
        }
        Text("0% berarti target dimatikan.", color = KyoraMutedForeground, fontSize = 12.5.sp)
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
    val kuotaOfficer = kuotaOfficerClan(level)
    val kuotaAdmiral = kuotaAdmiralClan(level)
    val kuotaVice = kuotaViceClan(level)
    val myId = KyoraApplication.repo.currentUser?.id
    val pemilik = myData.isOwner
    // Pemilik juga bisa mengatur Leader tambahan (peringkat setara); role lain wajib di bawah pelaku.
    val dapatDiatur = members.filter {
        it.userId != myId && (peringkatJabatan(myData.role) > peringkatJabatan(it.role) || (pemilik && it.role == "leader"))
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val jumlahLeader = members.count { it.role == "leader" }
        Text(
            "Kuota Level $level: $SLOT_LEADER_CLAN Leader ($jumlahLeader terisi) · $kuotaVice Vice Leader · $kuotaAdmiral Admiral · $kuotaOfficer Officer.",
            color = KyoraMutedForeground,
            fontSize = 13.sp,
        )
        if (pemilik) {
            Text("Sebagai Pemilik, kamu bisa mengangkat sampai ${SLOT_LEADER_CLAN - 1} Leader tambahan.", color = KyoraMutedForeground, fontSize = 13.sp)
        }
        if (dapatDiatur.isEmpty()) {
            Text("Belum ada anggota dengan jabatan di bawahmu untuk diatur.", color = KyoraMutedForeground, fontSize = 13.5.sp)
        }
        dapatDiatur.forEach { m ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(m.name, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    RoleBadgeChip(m.role)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    roleBisaDiberikan(myData.role, pemilik).forEach { target ->
                        run {
                            ChipPilih(labelRoleClan(target), m.role == target) {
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

/** Tab Slot: lihat kapasitas anggota dan beli slot tambahan (5.000 Kyrstal/slot dari kas clan). */
@Composable
private fun KelolaSlot(api: ClanApi, myData: ClanMeData, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clan = myData.clan ?: return
    var config by remember { mutableStateOf(ClanConfig()) }
    var saldo by remember { mutableStateOf<Long?>(null) }
    var jumlah by remember { mutableIntStateOf(1) }
    var memproses by remember { mutableStateOf(false) }
    var konfirmasi by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(clan.id, reload) {
        api.getConfig().onSuccess { config = it }
        api.getClanProfile(clan.id).onSuccess { saldo = it.wallet.balance }
    }
    val sisaBeli = (config.memberSlotMaxExtra - clan.extraMemberSlots).coerceAtLeast(0)
    val jumlahAman = jumlah.coerceIn(1, sisaBeli.coerceAtLeast(1))
    val biaya = config.memberSlotPrice * jumlahAman
    val kurang = saldo != null && saldo!! < biaya
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ClanKaca).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Slot Anggota", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            "Anggota ${clan.memberCount}/${clan.maxMembers} · slot dibeli ${clan.extraMemberSlots}/${config.memberSlotMaxExtra}",
            color = KyoraForeground,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "Kapasitas dasar naik tiap level clan. Slot yang dibeli menambah kapasitas dan tetap dipakai saat clan naik level.",
            color = KyoraMutedForeground,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Text(
            "Harga ${formatRupiah(config.memberSlotPrice)} Kyrstal per 1 slot, dipotong dari Kas Clan${saldo?.let { " (saldo ${formatRupiah(it)})" } ?: ""}.",
            color = KyoraMutedForeground,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        if (sisaBeli == 0) {
            Text("Batas slot tambahan sudah tercapai.", color = KyoraMutedForeground, fontSize = 13.5.sp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(1, 5, 10, 25).filter { it <= sisaBeli }.forEach { n ->
                    ChipPilih("$n", jumlahAman == n) { jumlah = n }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                TombolKecil("−", ClanKaca, KyoraForeground) { jumlah = (jumlahAman - 1).coerceAtLeast(1) }
                Text("$jumlahAman slot", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                TombolKecil("+", ClanKaca, KyoraForeground) { jumlah = (jumlahAman + 1).coerceAtMost(sisaBeli) }
            }
            if (kurang) {
                Text("Kas clan kurang. Butuh ${formatRupiah(biaya)} Kyrstal.", color = KyoraDestructive, fontSize = 13.sp)
            }
            TombolKecil(
                if (memproses) "Memproses…" else "Beli $jumlahAman slot · ${formatRupiah(biaya)} Kyrstal",
                ClanUnguPenuh,
                Color.White,
                Modifier.fillMaxWidth(),
            ) { if (!memproses && !kurang) konfirmasi = true }
        }
    }
    if (konfirmasi) {
        KyoraAlertDialog(
            onDismissRequest = { konfirmasi = false },
            title = { Text("Beli $jumlahAman slot anggota seharga ${formatRupiah(biaya)} Kyrstal dari kas clan?") },
            confirmButton = {
                TextButton(onClick = {
                    konfirmasi = false
                    memproses = true
                    scope.launch {
                        api.buyMemberSlots(clan.id, jumlahAman)
                            .onSuccess {
                                Toast.makeText(ctx, "Slot anggota bertambah ${it.qty}. Kapasitas ${it.maxMembers}", Toast.LENGTH_SHORT).show()
                                jumlah = 1
                                reload++
                                onChanged()
                            }
                            .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                        memproses = false
                    }
                }) { Text("Beli") }
            },
            dismissButton = { TextButton(onClick = { konfirmasi = false }) { Text("Batal") } },
            bahaya = false,
        )
    }
}

@Composable
private fun KelolaTinjauanKick(api: ClanApi, clanId: String, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var items by remember { mutableStateOf<List<com.kyora.app.data.ClanKickRequestItem>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(clanId, reload) {
        loading = true
        api.getKickRequests(clanId).onSuccess { items = it }
        loading = false
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            loading -> Text("Memuat daftar permintaan...", color = KyoraMutedForeground, fontSize = 13.5.sp)
            items.isEmpty() -> Text("Tidak ada permintaan kick.", color = KyoraMutedForeground, fontSize = 13.5.sp)
            else -> items.forEach { r ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(name = r.targetName, avatarUrl = r.targetAvatar, size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.targetName, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Diajukan oleh ${r.requesterName} · ${waktuRelatifIso(r.createdAt)}", color = KyoraMutedForeground, fontSize = 12.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TombolKecil("Setujui Kick", KyoraDestructive, Color.White, Modifier.weight(1f)) {
                            scope.launch {
                                api.reviewKickRequest(clanId, r.id, true)
                                    .onSuccess { Toast.makeText(ctx, "Anggota dikeluarkan", Toast.LENGTH_SHORT).show(); reload++; onChanged() }
                                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                            }
                        }
                        TombolKecil("Tolak", KyoraSecondary, KyoraForeground, Modifier.weight(1f)) {
                            scope.launch {
                                api.reviewKickRequest(clanId, r.id, false)
                                    .onSuccess { Toast.makeText(ctx, "Permintaan ditolak", Toast.LENGTH_SHORT).show(); reload++ }
                                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KelolaPersetujuan(api: ClanApi, clanId: String, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var items by remember { mutableStateOf<List<ClanJoinRequestItem>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    var sibuk by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(clanId, reload) {
        loading = true
        api.getRequests(clanId).onSuccess { items = it }
        loading = false
    }
    fun proses(r: ClanJoinRequestItem, setuju: Boolean) {
        if (sibuk != null) return
        sibuk = r.id
        scope.launch {
            api.decideRequest(clanId, r.id, setuju)
                .onSuccess {
                    Toast.makeText(ctx, if (setuju) "${r.name} diterima" else "Ditolak", Toast.LENGTH_SHORT).show()
                    reload++
                    if (setuju) onChanged()
                }
                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show(); reload++ }
            sibuk = null
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            loading && items.isEmpty() -> Text("Memuat...", color = KyoraMutedForeground, fontSize = 13.5.sp)
            items.isEmpty() -> Text("Tidak ada permintaan.", color = KyoraMutedForeground, fontSize = 13.5.sp)
            else -> items.forEach { r ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(name = r.name, avatarUrl = r.avatarUrl, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.name, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(r.username?.let { "@$it" }, waktuRelatifIso(r.createdAt)).joinToString(" · "),
                                color = KyoraMutedForeground,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (r.message.isNotBlank()) {
                        Text(r.message, color = KyoraForeground, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TombolKecil("Tolak", KyoraSecondary, KyoraForeground, Modifier.weight(1f)) { proses(r, false) }
                        TombolKecil("Setujui", ClanUnguPenuh, Color.White, Modifier.weight(1f)) { proses(r, true) }
                    }
                }
            }
        }
    }
}

@Composable
private fun KelolaBlacklist(api: ClanApi, clanId: String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var items by remember { mutableStateOf<List<com.kyora.app.data.ClanBlacklistItem>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    var kata by remember { mutableStateOf("") }
    var hasil by remember { mutableStateOf<List<ClanUserSearchItem>>(emptyList()) }
    var mencari by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf<ClanUserSearchItem?>(null) }
    val kataBersih = kata.trim().removePrefix("@")

    LaunchedEffect(clanId, reload) {
        loading = true
        api.getBlacklist(clanId).onSuccess { items = it }
        loading = false
    }
    // Cari otomatis setelah berhenti mengetik; hasil ikut disegarkan setelah blacklist berubah.
    LaunchedEffect(kataBersih, reload) {
        if (kataBersih.length < 2) { hasil = emptyList(); mencari = false; return@LaunchedEffect }
        mencari = true
        delay(350)
        api.searchUsersForBlacklist(clanId, kataBersih).onSuccess { hasil = it }.onFailure { hasil = emptyList() }
        mencari = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = kata,
            onValueChange = { kata = it.take(40) },
            label = { Text("Cari ID atau username") },
            colors = warnaKolomPopup(),
            shape = RoundedCornerShape(18.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (kataBersih.length >= 2) {
            when {
                mencari && hasil.isEmpty() -> Text("Mencari...", color = KyoraMutedForeground, fontSize = 13.5.sp)
                hasil.isEmpty() -> Text("Tidak ditemukan.", color = KyoraMutedForeground, fontSize = 13.5.sp)
                else -> hasil.forEach { u ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(name = u.name, avatarUrl = u.avatarUrl, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(u.name, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(u.username?.let { "@$it" }, u.role?.let { labelRoleClan(it) }).joinToString(" · ").ifBlank { u.userId },
                                color = KyoraMutedForeground,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        when {
                            u.blacklisted -> Text("Diblacklist", color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            u.canBlacklist -> TombolKecil("Blacklist", KyoraDestructive, Color.White) { target = u }
                            else -> Unit
                        }
                    }
                }
            }
        }
        if (items.isNotEmpty() || loading) {
            Text("BLACKLIST", color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp, modifier = Modifier.padding(top = 6.dp))
        }
        when {
            loading && items.isEmpty() -> Text("Memuat...", color = KyoraMutedForeground, fontSize = 13.5.sp)
            items.isEmpty() && kataBersih.length < 2 -> Text("Blacklist kosong.", color = KyoraMutedForeground, fontSize = 13.5.sp)
            items.isEmpty() -> Unit
            else -> items.forEach { b ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = b.name, avatarUrl = b.avatarUrl, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.name, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            (if (b.reason.isNotBlank()) b.reason + " · " else "") + waktuRelatifIso(b.createdAt),
                            color = KyoraMutedForeground,
                            fontSize = 12.sp,
                        )
                    }
                    TombolKecil("Cabut", KyoraSecondary, KyoraForeground) {
                        scope.launch {
                            api.unblacklistUser(clanId, b.userId)
                                .onSuccess { Toast.makeText(ctx, "Blacklist ${b.name} dicabut", Toast.LENGTH_SHORT).show(); reload++ }
                                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                        }
                    }
                }
            }
        }
    }

    target?.let { u ->
        KyoraAlertDialog(
            onDismissRequest = { target = null },
            title = { Text("Blacklist ${u.name}?") },
            text = { Text(if (u.role != null) "Dikeluarkan dari clan dan tidak bisa bergabung lagi." else "Tidak bisa bergabung ke clan ini.") },
            confirmButton = {
                TextButton(onClick = {
                    target = null
                    scope.launch {
                        api.blacklistUser(clanId, u.userId, "")
                            .onSuccess { Toast.makeText(ctx, "${u.name} diblacklist", Toast.LENGTH_SHORT).show(); reload++ }
                            .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                    }
                }) { Text("Blacklist") }
            },
            dismissButton = { TextButton(onClick = { target = null }) { Text("Batal") } },
            bahaya = true,
        )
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Hanya teman yang belum punya clan yang bisa diundang.", color = KyoraMutedForeground, fontSize = 13.sp)
        when {
            loading -> Text("Memuat daftar teman...", color = KyoraMutedForeground, fontSize = 13.5.sp)
            kandidat.isEmpty() -> Text("Belum ada teman yang bisa diundang.", color = KyoraMutedForeground, fontSize = 13.5.sp)
            else -> kandidat.forEach { c ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ClanKaca).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = c.name, avatarUrl = c.avatarUrl, size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        c.username?.let { Text("@$it", color = KyoraMutedForeground, fontSize = 12.5.sp) }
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
            Text("Cari anggota yang akan menjadi Leader baru.", color = KyoraMutedForeground, fontSize = 13.5.sp)
            if (members.isEmpty()) Text("Belum ada anggota lain.", color = KyoraMutedForeground, fontSize = 13.5.sp)
            members.forEach { m ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).kyoraClickable { kandidat = m; paham = false }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.name, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
                    Text(calon.name, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Akan menjadi Leader clan ${clan.name}.", color = KyoraMutedForeground, fontSize = 13.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().kyoraClickable { paham = !paham }) {
                Checkbox(checked = paham, onCheckedChange = { paham = it })
                Text("Saya paham kepemimpinan akan berpindah dan saya turun menjadi Officer.", color = KyoraForeground, fontSize = 13.5.sp)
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
    val bisaUbahRole = perms.contains("change_role") && m.userId != myId &&
        (peringkatJabatan(myRole) > peringkatJabatan(m.role) || (myData.isOwner && m.role == "leader"))
    val teman = m.userId != myId
    KyoraSheet(onDismiss = { if (konfirmasi == null) onDismiss() }, permukaanKaca = true) {
        SheetHeader(m.name, "Kontribusi ${kontribusiDonasi} Kyrstal", ClanIcons.RoleMember)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 48.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    m.username?.let { Text("@$it", color = KyoraMutedForeground, fontSize = 13.sp) }
                    Text("Bergabung ${waktuRelatifIso(m.joinedAt)}", color = KyoraMutedForeground, fontSize = 13.sp)
                }
                RoleBadgeChip(m.role)
            }
            MenuKelola("Lihat Profil", ClanIcons.RoleMember, "Buka profil publik") {
                onDismiss(); onOpenProfile(m.userId)
            }
            if (bisaUbahRole) {
                Text("Ganti Role", color = KyoraMutedForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    roleBisaDiberikan(myRole, myData.isOwner).forEach { target ->
                        run {
                            ChipPilih(labelRoleClan(target), m.role == target) {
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
                val judulKick = "Keluarkan dari Clan"
                val subKick = "Butuh konfirmasi"
                MenuKelola("Blacklist dari Clan", ClanIcons.InviteLock, "Dikeluarkan & tak bisa gabung sampai dicabut", bahaya = true) {
                    konfirmasi = "Blacklist ${m.name}? Dia dikeluarkan dan tidak bisa bergabung lagi sampai blacklist dicabut." to {
                        scope.launch {
                            api.blacklistUser(clanId, m.userId, "")
                                .onSuccess {
                                    Toast.makeText(ctx, "${m.name} diblacklist", Toast.LENGTH_SHORT).show()
                                    onChanged(); onDismiss()
                                }
                                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
                        }
                    }
                }
                MenuKelola(judulKick, ClanIcons.InviteLock, subKick, bahaya = true) {
                    val tanya = "Keluarkan ${m.name} dari clan?"
                    konfirmasi = tanya to {
                        scope.launch {
                            api.kickMember(clanId, m.userId)
                                .onSuccess { pending ->
                                    val msg = if (pending) "Permintaan kick dikirim untuk ditinjau Leader" else "Anggota dikeluarkan"
                                    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                                    onChanged(); onDismiss()
                                }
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
            placeholder = { Text("Cari pelaku atau target...", color = KyoraMutedForeground, fontSize = 13.5.sp) },
            singleLine = true,
            colors = warnaKolomPopup(),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            loading -> Text("Memuat log...", color = KyoraMutedForeground, fontSize = 13.5.sp)
            error != null -> Text(error ?: "Gagal", color = KyoraDestructive, fontSize = 13.5.sp)
            items.isEmpty() -> Text("Belum ada aktivitas yang cocok.", color = KyoraMutedForeground, fontSize = 13.5.sp)
            else -> items.forEach { a ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ClanKaca).padding(10.dp)) {
                    Text("${labelAktivitas(a.actionType)} · ${a.summary}", color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("${a.actorName ?: "Sistem"} · ${waktuRelatifIso(a.createdAt)}", color = KyoraMutedForeground, fontSize = 12.sp)
                }
            }
        }
    }
}
