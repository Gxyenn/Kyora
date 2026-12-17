package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanConfig
import com.kyora.app.data.ClanGachaHistoryItem
import com.kyora.app.data.ClanGachaInfo
import com.kyora.app.data.ClanGachaItem
import com.kyora.app.data.ClanGachaResultItem
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraAlertDialog
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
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
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (aktif) KyoraPrimary.copy(alpha = 0.16f) else ClanKaca).padding(12.dp),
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

/**
 * Layar penuh Gacha Clan sesuai referensi (Treasury, tab Emblem | Warna, panggung visual gacha,
 * tabel peluang & jaminan pity, tombol Pull 1× / Pull 10× PASTI RARE+, info kunci role, dan Riwayat Pull).
 */
@Composable
internal fun ClanGachaScreen(
    api: ClanApi,
    clanId: String,
    clanTag: String,
    canManage: Boolean,
    walletBalance: Long,
    modifier: Modifier = Modifier.fillMaxSize(),
    onChanged: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<ClanGachaInfo?>(null) }
    var config by remember { mutableStateOf(ClanConfig()) }
    var liveBalance by remember(clanId, walletBalance) { mutableLongStateOf(walletBalance) }
    var jenisTab by remember { mutableStateOf("emblem") }
    var hasil by remember { mutableStateOf<List<ClanGachaResultItem>?>(null) }
    var bukaKoleksi by remember { mutableStateOf(false) }
    var bukaSemuaRiwayat by remember { mutableStateOf(false) }
    var sibuk by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(clanId, reload) {
        if (info == null) loading = true
        error = null
        api.getGacha(clanId).onSuccess {
            info = it
            loading = false
        }.onFailure {
            error = it.message ?: "Gagal memuat gacha clan."
            loading = false
        }
        api.getClanProfile(clanId).onSuccess { liveBalance = it.wallet.balance }
    }
    LaunchedEffect(Unit) { api.getConfig().onSuccess { config = it } }

    fun tarik(count: Int) {
        if (sibuk || !canManage) return
        sibuk = true
        scope.launch {
            api.pullGacha(clanId, count)
                .onSuccess { res ->
                    liveBalance = res.balanceAfter
                    hasil = res.results
                    Toast.makeText(
                        ctx,
                        if (res.refundTotal > 0L) "Gacha selesai · refund +${formatRupiah(res.refundTotal)} Kyrstal" else "Gacha selesai!",
                        Toast.LENGTH_SHORT,
                    ).show()
                    reload++
                    onChanged()
                }
                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal menarik gacha", Toast.LENGTH_LONG).show() }
            sibuk = false
        }
    }

    fun pasang(item: ClanGachaItem) {
        if (!canManage || item.equipped) return
        scope.launch {
            api.equipGachaItem(clanId, item.id)
                .onSuccess {
                    Toast.makeText(ctx, "${item.name} dipasang", Toast.LENGTH_SHORT).show()
                    reload++
                    onChanged()
                }
                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal memasang item", Toast.LENGTH_LONG).show() }
        }
    }

    val g = info
    if (loading) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) { ClanSkeletonList(4) }
        return
    }
    if (g == null || error != null) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            ClanStateCard(
                icon = ClanIcons.CosmeticBadge,
                title = "Gacha Gagal Dimuat",
                subtitle = error ?: "Terjadi kesalahan.",
                actionLabel = "Coba Lagi",
                onAction = { reload++ },
            )
        }
        return
    }

    val itemJenis = remember(g.items, jenisTab) { g.items.filter { it.kind == jenisTab } }
    val dimilikiJenis = remember(itemJenis) { itemJenis.filter { it.owned } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Kartu Treasury Clan
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ClanKaca)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Treasury clan", color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Text("Dipakai untuk pull gacha", color = KyoraMutedForeground, fontSize = 11.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                    Text(
                        formatRupiah(liveBalance),
                        color = KyoraForeground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }

        // 2. Switch 2 Tab: Emblem | Warna
        item {
            SegmentedTabClan(
                items = listOf("emblem" to "Emblem", "warna" to "Warna"),
                selected = jenisTab,
                onSelect = { jenisTab = it },
            )
        }

        // 3. Panggung Visual Gacha (Showcase Emblem / Warna + Kartu Gacha)
        item {
            GachaShowcaseStage(
                jenisTab = jenisTab,
                previewItems = itemJenis.take(6),
                ownedCount = dimilikiJenis.size,
                totalCount = itemJenis.size,
                onOpenKoleksi = { bukaKoleksi = true },
            )
        }

        // 3B. Strip Koleksi Dimiliki (supaya Leader/Vice bisa langsung pasang)
        if (dimilikiJenis.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Dimiliki (${dimilikiJenis.size}/${itemJenis.size})",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "Lihat semua ›",
                            color = ClanUngu,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.kyoraClickable { bukaKoleksi = true },
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(dimilikiJenis, key = { it.id }) { item ->
                            val warna = parseWarnaHex(item.colorHex, warnaRarity(item.rarity))
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (item.equipped) ClanUnguPenuh.copy(alpha = 0.42f) else ClanKaca)
                                    .kyoraClickable { pasang(item) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IkonItemGacha(item.kind, item.icon.ifBlank { item.symbol }, warna, Modifier.size(28.dp))
                                Column {
                                    Text(item.name, color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(
                                        if (item.equipped) "Dipakai" else if (canManage) "Ketuk pasang" else labelRarity(item.rarity),
                                        color = if (item.equipped) KyoraSuccess else warnaRarity(item.rarity),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Kartu Tabel Peluang & Jaminan Pity
        item {
            val barisRate = listOf(
                Triple("Common", g.rates["C"] ?: 60, warnaRarity("C")),
                Triple("Rare", g.rates["R"] ?: 25, warnaRarity("R")),
                Triple("Epic", g.rates["E"] ?: 10, warnaRarity("E")),
                Triple("Legendary", g.rates["L"] ?: 4, warnaRarity("L")),
                Triple("Mythic", g.rates["M"] ?: 1, warnaRarity("M")),
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ClanKaca)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.22f)),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Kelangkaan", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("Peluang", color = KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    barisRate.forEach { (nama, persen, warna) ->
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(nama, color = warna, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("$persen%", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                val pityLegMax = config.pityLegendary.coerceAtLeast(1)
                val pityMytMax = config.pityMythic.coerceAtLeast(1)
                BarisPity(
                    label = "Jaminan legendary",
                    nilai = g.pity.pullsSinceLegendary,
                    maks = pityLegMax,
                    warna = KyoraGold,
                )
                BarisPity(
                    label = "Jaminan mythic",
                    nilai = g.pity.pullsSinceMythic,
                    maks = pityMytMax,
                    warna = Color(0xFFF43F5E),
                )
            }
        }

        // 5. Tombol Pull 1× dan Pull 10× (PASTI RARE+)
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    Modifier
                        .weight(0.9f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (canManage && !sibuk) ClanKaca else ClanKaca.copy(alpha = 0.45f))
                        .then(if (canManage && !sibuk) Modifier.kyoraClickable { tarik(1) } else Modifier)
                        .padding(vertical = 12.dp, horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        if (sibuk) "Memproses…" else "Pull 1×",
                        color = if (canManage) KyoraForeground else KyoraMutedForeground,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                        Text(
                            formatRupiah(g.costSingle),
                            color = if (canManage) KyoraForeground else KyoraMutedForeground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Column(
                    Modifier
                        .weight(1.35f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (canManage && !sibuk) ClanUnguPenuh else ClanUnguPenuh.copy(alpha = 0.35f))
                        .then(if (canManage && !sibuk) Modifier.kyoraClickable { tarik(10) } else Modifier)
                        .padding(vertical = 12.dp, horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (sibuk) "Memproses…" else "Pull 10×",
                            color = if (canManage) Color.White else Color.White.copy(alpha = 0.55f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.20f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                "PASTI RARE+",
                                color = Color.White,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.4.sp,
                            )
                        }
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.22f))
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                        Text(
                            formatRupiah(g.costTen),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // 6. Info Kunci Role (bila bukan Leader / Vice)
        if (!canManage) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ClanKaca)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(KyoraIcons.Lock, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(16.dp))
                    Text(
                        "Hanya Leader dan Vice Leader yang bisa pull gacha.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        // 7. Section RIWAYAT PULL
        item {
            SectionHeaderAksen("RIWAYAT PULL", Color(0xFFF43F5E))
        }

        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ClanKaca)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (g.history.isEmpty()) {
                    Text(
                        "Belum ada riwayat pull gacha.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    g.history.take(5).forEach { h ->
                        BarisRiwayatGacha(h = h, clanTag = clanTag)
                    }
                }
            }
        }

        if (g.history.size > 5) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        "Lihat semua riwayat ›",
                        color = ClanUngu,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.kyoraClickable { bukaSemuaRiwayat = true }.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }

    // Sheet Koleksi & Katalog (Emblem / Warna)
    if (bukaKoleksi) {
        KyoraSheet(onDismiss = { bukaKoleksi = false }, permukaanKaca = true, tinggiMaks = 0.82f) {
            SheetHeader(
                if (jenisTab == "emblem") "Koleksi Emblem" else "Koleksi Warna",
                "${dimilikiJenis.size} dimiliki dari ${itemJenis.size} item",
                ClanIcons.CosmeticBadge,
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(itemJenis.sortedWith(compareByDescending<ClanGachaItem> { it.equipped }.thenByDescending { it.owned }), key = { it.id }) { item ->
                    val warna = parseWarnaHex(item.colorHex, warnaRarity(item.rarity))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (item.equipped) ClanUnguPenuh.copy(alpha = 0.30f) else ClanKaca)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IkonItemGacha(item.kind, item.icon.ifBlank { item.symbol }, warna, Modifier.size(36.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${labelRarity(item.rarity)} · ${"%.2f".format(java.util.Locale("id", "ID"), item.chancePercent)}%",
                                color = warnaRarity(item.rarity),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        when {
                            item.equipped -> Text("Dipakai", color = KyoraSuccess, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            item.owned && canManage -> TombolKecil("Pasang", ClanUnguPenuh) { pasang(item) }
                            item.owned -> Text("Dimiliki", color = ClanUngu, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            else -> Text("Terkunci", color = KyoraMutedForeground, fontSize = 10.5.sp)
                        }
                    }
                }
            }
        }
    }

    // Sheet Semua Riwayat Pull
    if (bukaSemuaRiwayat) {
        KyoraSheet(onDismiss = { bukaSemuaRiwayat = false }, permukaanKaca = true, tinggiMaks = 0.82f) {
            SheetHeader("Semua Riwayat Pull", "${g.history.size} catatan terbaru", ClanIcons.CosmeticBadge)
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(g.history, key = { it.id }) { h ->
                    BarisRiwayatGacha(h = h, clanTag = clanTag)
                }
            }
        }
    }

    // Dialog Hasil Pull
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
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ClanKaca)
                                .background(warna.copy(alpha = 0.12f)).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IkonItemGacha(r.kind, r.icon, parseWarnaHex(r.colorHex, warna), Modifier.size(34.dp))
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

@Composable
private fun GachaShowcaseStage(
    jenisTab: String,
    previewItems: List<ClanGachaItem>,
    ownedCount: Int,
    totalCount: Int,
    onOpenKoleksi: () -> Unit,
) {
    val bentuk = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(210.dp)
            .bannerKacaClan(bentuk, ClanUngu)
            .kyoraClickable(onClick = onOpenKoleksi)
            .padding(14.dp),
    ) {
        // Deretan ikon/swatch mengambang di bagian atas
        Row(
            Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val contoh = if (previewItems.isNotEmpty()) previewItems.take(5) else emptyList()
            contoh.forEachIndexed { idx, item ->
                val warna = parseWarnaHex(item.colorHex, warnaRarity(item.rarity))
                Box(
                    Modifier
                        .padding(top = if (idx % 2 == 0) 0.dp else 18.dp)
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(warna.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    IkonItemGacha(item.kind, item.icon.ifBlank { item.symbol }, warna, Modifier.size(34.dp))
                }
            }
        }

        // Kipas 3 kartu gacha di bagian bawah panggung
        Row(
            Modifier.align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.spacedBy((-14).dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            KartuPanggungGacha(sudut = -10f, tinggi = 72.dp, lebar = 54.dp, aksen = ClanUngu)
            KartuPanggungGacha(sudut = 0f, tinggi = 88.dp, lebar = 66.dp, aksen = KyoraGold)
            KartuPanggungGacha(sudut = 10f, tinggi = 72.dp, lebar = 54.dp, aksen = ClanUngu)
        }

        // Lencana ringkas koleksi di pojok kanan bawah
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.48f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                "${if (jenisTab == "emblem") "Emblem" else "Warna"} · $ownedCount/$totalCount",
                color = KyoraForeground,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun KartuPanggungGacha(sudut: Float, tinggi: Dp, lebar: Dp, aksen: Color) {
    Box(
        Modifier
            .rotate(sudut)
            .size(width = lebar, height = tinggi)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF282048), Color(0xFF17132B)),
                ),
            )
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = aksen, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun BarisPity(label: String, nilai: Int, maks: Int, warna: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "${formatRupiah(nilai.toLong())} / ${formatRupiah(maks.toLong())}",
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.08f)),
        ) {
            val frac = (nilai.toFloat() / maks.coerceAtLeast(1).toFloat()).coerceIn(0.03f, 1f)
            Box(
                Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(warna),
            )
        }
    }
}

@Composable
private fun BarisRiwayatGacha(h: ClanGachaHistoryItem, clanTag: String) {
    val warnaItem = parseWarnaHex(h.colorHex, warnaRarity(h.rarity))
    val jenisLabel = if (h.kind == "warna") "warna" else "emblem"
    val judul = if (h.actorName.isNotBlank()) {
        "${h.actorName} · ${h.batchSize}× $jenisLabel"
    } else {
        h.itemName.ifBlank { h.itemId }
    }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (h.actorName.isNotBlank()) {
            UserAvatar(name = h.actorName, avatarUrl = h.actorAvatar, size = 40.dp, animasi = false)
        } else {
            IkonItemGacha(h.kind, h.icon, warnaItem, Modifier.size(40.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                judul,
                color = KyoraForeground,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (h.actorRole.isNotBlank() || h.actorPublicId.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (h.actorRole.isNotBlank()) PilRoleRingkas(h.actorRole)
                    if (h.actorPublicId.isNotBlank()) {
                        Text("#${h.actorPublicId}", color = KyoraMutedForeground, fontSize = 10.5.sp)
                    }
                }
            }
            Text(
                "${waktuRelatifIso(h.createdAt)} · ${labelRarity(h.rarity)}, ${if (h.isDuplicate) "duplikat" else "baru"}",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (clanTag.isNotBlank()) {
            ClanTagRibbon(
                tag = clanTag,
                warna = warnaItem,
                emblemTier = if (h.kind == "emblem") h.icon else "bulat",
                compact = true,
            )
        } else {
            IkonItemGacha(h.kind, h.icon, warnaItem, Modifier.size(32.dp))
        }
    }
}

/** Kompatibilitas bila dipanggil di dalam sheet (mis. dari ClanDetailView). */
@Composable
internal fun GachaClanContent(
    api: ClanApi,
    clanId: String,
    canManage: Boolean,
    walletBalance: Long,
    onChanged: () -> Unit,
) {
    ClanGachaScreen(
        api = api,
        clanId = clanId,
        clanTag = "",
        canManage = canManage,
        walletBalance = walletBalance,
        modifier = Modifier.fillMaxWidth().height(540.dp),
        onChanged = onChanged,
    )
}
