package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanConfig
import com.kyora.app.data.ClanGachaInfo
import com.kyora.app.data.ClanGachaResultItem
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraAlertDialog
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraHairline
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.launch

internal fun warnaRarity(rarity: String): Color = when (rarity) {
    "R" -> Color(0xFF38BDF8)
    "E" -> Color(0xFFA855F7)
    "L" -> KyoraGold
    "M" -> Color(0xFFF43F5E)
    else -> Color(0xFF94A3B8)
}

internal fun labelRarity(rarity: String): String = when (rarity) {
    "C" -> "Common"
    "R" -> "Rare"
    "E" -> "Epic"
    "L" -> "Legendary"
    "M" -> "Mythic"
    else -> rarity
}

internal fun labelTier(tier: String): String = when (tier) {
    "perisai" -> "Perisai"
    "bintang" -> "Bintang"
    "kristal" -> "Kristal"
    "mahkota" -> "Mahkota"
    else -> "Bulat"
}

/** Bentuk emblem badge clan sesuai tier level. */
@Composable
internal fun BentukBadgeClan(tier: String, warna: Color, ukuran: Dp = 56.dp) {
    if (tier == "bulat") {
        Box(
            Modifier.size(ukuran).clip(CircleShape).background(warna.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(ukuran * 0.62f).clip(CircleShape).background(warna))
        }
    } else {
        val ikon = when (tier) {
            "perisai" -> ClanIcons.BadgePerisai
            "bintang" -> ClanIcons.BadgeBintang
            "kristal" -> ClanIcons.BadgeKristal
            else -> ClanIcons.BadgeMahkota
        }
        Box(
            Modifier.size(ukuran).clip(RoundedCornerShape(ukuran * 0.26f)).background(warna.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ikon, contentDescription = labelTier(tier), tint = warna, modifier = Modifier.size(ukuran * 0.62f))
        }
    }
}

@Composable
internal fun BentukBadgeSheet(level: Int, tier: String, onDismiss: () -> Unit) {
    val tiers = listOf(
        Triple("bulat", 1, "Bulat"),
        Triple("perisai", 10, "Perisai"),
        Triple("bintang", 20, "Bintang"),
        Triple("kristal", 35, "Kristal"),
        Triple("mahkota", 50, "Mahkota"),
    )
    KyoraSheet(onDismiss = onDismiss, permukaanKaca = true) {
        SheetHeader("Bentuk Badge Clan", "Level $level · ${labelTier(tier)}", ClanIcons.CosmeticBadge)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiers.forEach { (kode, lvl, label) ->
                val aktif = kode == tier
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (aktif) KyoraPrimary.copy(alpha = 0.16f) else KyoraCard).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BentukBadgeClan(kode, if (aktif) KyoraPrimary else KyoraMutedForeground, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(label, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text("Terbuka di Clan Level $lvl", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    }
                    if (aktif) Text("Dipakai", color = KyoraPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    else if (level >= lvl) Text("Terbuka", color = KyoraSuccess, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun GachaClanContent(
    api: ClanApi,
    clanId: String,
    canManage: Boolean,
    walletBalance: Long,
    onChanged: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<ClanGachaInfo?>(null) }
    var config by remember { mutableStateOf(ClanConfig()) }
    var tab by remember { mutableStateOf("gacha") }
    var rarityFilter by remember { mutableStateOf("") }
    var hasil by remember { mutableStateOf<List<ClanGachaResultItem>?>(null) }
    var sibuk by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(clanId, reload) {
        loading = true
        error = null
        api.getGacha(clanId).onSuccess { info = it; loading = false }
            .onFailure { error = it.message ?: "Gagal memuat gacha clan."; loading = false }
    }
    LaunchedEffect(Unit) { api.getConfig().onSuccess { config = it } }

    fun tarik(count: Int) {
        if (sibuk) return
        sibuk = true
        scope.launch {
            api.pullGacha(clanId, count)
                .onSuccess { res ->
                    hasil = res.results
                    Toast.makeText(ctx, "Gacha selesai · refund ${res.refundTotal} Kyrstal", Toast.LENGTH_SHORT).show()
                    reload++; onChanged()
                }
                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal gacha", Toast.LENGTH_LONG).show() }
            sibuk = false
        }
    }

    if (loading) {
        ClanSkeletonList(3)
        return
    }
    val g = info
    if (g == null || error != null) {
        ClanStateCard(icon = ClanIcons.CosmeticBadge, title = "Gacha Gagal Dimuat", subtitle = error ?: "Terjadi kesalahan.", actionLabel = "Coba Lagi", onAction = { reload++ })
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("gacha" to "Gacha", "katalog" to "Katalog", "emblem" to "Emblem", "warna" to "Warna", "riwayat" to "Riwayat").forEach { (k, label) ->
                ChipPilih(label, tab == k) { tab = k }
            }
        }
        when (tab) {
            "gacha" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard)
                        .border(1.dp, KyoraHairline, RoundedCornerShape(16.dp)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = KyoraGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Saldo kas clan: ${formatRupiah(walletBalance)} Kyrstal", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Rate: C ${g.rates["C"]}% · R ${g.rates["R"]}% · E ${g.rates["E"]}% · L ${g.rates["L"]}% · M ${g.rates["M"]}%. 10x dijamin minimal Rare+. Pity Legendary pull ke-${config.pityLegendary}, Mythic ke-${config.pityMythic}.",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
                Text(
                    "Pity sekarang: ${g.pity.pullsSinceLegendary}/${config.pityLegendary} menuju Legendary · ${g.pity.pullsSinceMythic}/${config.pityMythic} menuju Mythic",
                    color = KyoraGold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!canManage) {
                    Text("Hanya Leader atau Vice yang bisa menarik gacha.", color = KyoraMutedForeground, fontSize = 11.5.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        TombolPilLebar(
                            label = if (sibuk) "Memproses..." else "Pull 1x · ${g.costSingle}",
                            ikon = ClanIcons.CosmeticBadge,
                            aktif = canManage && !sibuk,
                            onClick = { tarik(1) },
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        TombolPilLebar(
                            label = if (sibuk) "Memproses..." else "Pull 10x · ${g.costTen}",
                            ikon = ClanIcons.BadgeMahkota,
                            aktif = canManage && !sibuk,
                            onClick = { tarik(10) },
                        )
                    }
                }
                Text(
                    "Duplikat di-refund ke kas: C ${g.refunds["C"]} · R ${g.refunds["R"]} · E ${g.refunds["E"]} · L ${g.refunds["L"]} · M ${g.refunds["M"]} Kyrstal.",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
                Text("Total pull: ${g.pity.totalPulls} · ${g.items.size} item di katalog", color = KyoraMutedForeground, fontSize = 10.5.sp)
            }
            "katalog" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("" to "Semua", "C" to "C", "R" to "R", "E" to "E", "L" to "L", "M" to "M").forEach { (k, label) ->
                        ChipPilih(label, rarityFilter == k) { rarityFilter = k }
                    }
                }
                Text("Katalog item aktif (${g.items.count { rarityFilter.isBlank() || it.rarity == rarityFilter }} item). Peluang tiap item = rate rarity dibagi jumlah item rarity.", color = KyoraMutedForeground, fontSize = 11.sp)
                val katalog = g.items.filter { rarityFilter.isBlank() || it.rarity == rarityFilter }
                katalog.forEach { item ->
                    val warna = warnaRarity(item.rarity)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard)
                            .border(1.dp, KyoraHairline, RoundedCornerShape(16.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IkonItemGacha(item.kind, item.icon.ifBlank { item.symbol }, warna, Modifier.size(36.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${labelRarity(item.rarity)} · ${if (item.kind == "warna") "Warna" else "Emblem"} · ${"%.2f".format(java.util.Locale("id", "ID"), item.chancePercent)}%", color = warna, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(item.description, color = KyoraMutedForeground, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (item.equipped) Text("Dipakai", color = KyoraSuccess, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        else if (item.owned) Text("Dimiliki", color = KyoraPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            "emblem", "warna" -> {
                val kind = tab
                val dimiliki = g.items.filter { it.kind == kind && it.owned && (rarityFilter.isBlank() || it.rarity == rarityFilter) }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("" to "Semua", "C" to "C", "R" to "R", "E" to "E", "L" to "L", "M" to "M").forEach { (k, label) ->
                        ChipPilih(label, rarityFilter == k) { rarityFilter = k }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Hanya item yang dimiliki clan.", color = KyoraMutedForeground, fontSize = 11.sp)
                    TombolKecil("Acak", KyoraSecondary, KyoraForeground) {
                        val semua = g.items.filter { it.kind == kind && it.owned }
                        if (semua.isNotEmpty() && canManage) {
                            val pilih = semua.random()
                            scope.launch {
                                api.equipGachaItem(clanId, pilih.id)
                                    .onSuccess { Toast.makeText(ctx, "Memasang ${pilih.name}", Toast.LENGTH_SHORT).show(); reload++; onChanged() }
                                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                            }
                        }
                    }
                }
                if (dimiliki.isEmpty()) {
                    Text("Belum ada item ${if (kind == "emblem") "Emblem" else "Warna"} yang dimiliki pada filter ini.", color = KyoraMutedForeground, fontSize = 12.sp, modifier = Modifier.padding(vertical = 16.dp))
                }
                dimiliki.forEach { item ->
                    val warna = warnaRarity(item.rarity)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KyoraCard)
                            .border(1.dp, KyoraHairline, RoundedCornerShape(16.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IkonItemGacha(item.kind, item.icon.ifBlank { item.symbol }, warna, Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${labelRarity(item.rarity)} · ${item.description}", color = KyoraMutedForeground, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (item.equipped) Text("Dipakai", color = KyoraSuccess, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        else if (canManage) TombolKecil("Pasang", KyoraAksiIsi) {
                            scope.launch {
                                api.equipGachaItem(clanId, item.id)
                                    .onSuccess { Toast.makeText(ctx, "Item dipasang", Toast.LENGTH_SHORT).show(); reload++; onChanged() }
                                    .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                            }
                        }
                    }
                }
            }
            else -> {
                if (g.history.isEmpty()) Text("Belum ada riwayat pull.", color = KyoraMutedForeground, fontSize = 12.sp)
                g.history.forEach { h ->
                    val warna = warnaRarity(h.rarity)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KyoraCard)
                            .border(1.dp, KyoraHairline, RoundedCornerShape(14.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IkonItemGacha(h.kind, h.icon, warna, Modifier.size(32.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                h.itemName.ifBlank { h.itemId },
                                color = KyoraForeground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${labelRarity(h.rarity)} · ${waktuRelatifIso(h.createdAt)}" + if (h.isDuplicate) " · duplikat +${h.refundKyrstal}" else " · baru",
                                color = KyoraMutedForeground,
                                fontSize = 10.5.sp,
                            )
                        }
                        Text(labelRarity(h.rarity), color = warna, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    hasil?.let { list ->
        KyoraAlertDialog(
            onDismissRequest = { hasil = null },
            title = { Text("Hasil Gacha") },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(list) { r ->
                        val warna = warnaRarity(r.rarity)
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KyoraCard)
                                .border(1.dp, warna.copy(alpha = 0.35f), RoundedCornerShape(14.dp)).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IkonItemGacha(r.kind, r.icon, warna, Modifier.size(34.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(labelRarity(r.rarity), color = warna, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            if (r.isDuplicate) Text("+${r.refundKyrstal}", color = KyoraSuccess, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { hasil = null }) { Text("Tutup") } },
        )
    }
}
