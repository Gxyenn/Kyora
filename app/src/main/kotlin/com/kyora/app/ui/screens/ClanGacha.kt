package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanConfig
import com.kyora.app.data.ClanGachaInfo
import com.kyora.app.data.ClanGachaItem
import com.kyora.app.data.ClanGachaPullResult
import com.kyora.app.data.ClanGachaResultItem
import com.kyora.app.data.ClanMeData
import com.kyora.app.data.LencanaClan
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.IkonKyrstal
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.SuaraGacha
import com.kyora.app.ui.components.formatAngka
import com.kyora.app.ui.components.kilapAnime
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.components.permukaanPopup
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.theme.KacaIsi
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TAU_CLAN = (PI * 2.0).toFloat()

internal fun warnaRarity(rarity: String): Color = when (rarity) {
    "R" -> Color(0xFF4ADE80)
    "E" -> Color(0xFFB06BFF)
    "L" -> Color(0xFFFFC53D)
    "M" -> Color(0xFFFF4D6D)
    "I" -> Color(0xFF7DF9FF)
    else -> Color(0xFF9CA3C7)
}

internal fun labelRarity(rarity: String): String = when (rarity) {
    "C" -> "Basic"
    "R" -> "Langka"
    "E" -> "Epik"
    "L" -> "Legendaris"
    "M" -> "Mythic"
    "I" -> "Imortal"
    else -> rarity
}

private fun urutanRarity(rarity: String): Int = when (rarity) {
    "I" -> 6
    "M" -> 5
    "L" -> 4
    "E" -> 3
    "R" -> 2
    else -> 1
}

internal fun labelTier(tier: String): String = when (tier) {
    "perisai" -> "Perisai"
    "bintang" -> "Bintang"
    "kristal" -> "Kristal"
    "mahkota" -> "Mahkota"
    else -> "Bulat"
}

/** Bentuk emblem badge clan sesuai tier level atau emblem gacha. */
@Composable
internal fun BentukBadgeClan(tier: String, warna: Color, ukuran: Dp = 56.dp) {
    Box(
        Modifier
            .size(ukuran)
            .clip(RoundedCornerShape(ukuran * 0.28f))
            .background(warna.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        GambarEmblemMedali(
            emblem = tier,
            warna = warna,
            ukuran = ukuran * 0.72f,
        )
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
                        Text("Terbuka otomatis di Clan Level $lvl", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    }
                    if (aktif) Text("Aktif", color = KyoraPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    else if (level >= lvl) Text("Terbuka", color = KyoraSuccess, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Tab **Gacha Clan** di atas Beranda Clan — alur & kemewahan setara Gacha Explore,
 * namun bergaya **Altar Segi Enam & Perisai Mahkota Clan** dengan logika Kas Clan (khusus Leader & Vice untuk tarik/pasang).
 */
@Composable
internal fun ClanGachaTab(
    api: ClanApi,
    myData: ClanMeData,
    refreshKey: Int,
    onChanged: () -> Unit,
) {
    val clan = myData.clan ?: return
    val clanId = clan.id
    val canManage = myData.role == "leader" || myData.role == "vice"

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val suara = remember { SuaraGacha(ctx) }
    DisposableEffect(Unit) { onDispose { suara.lepas() } }

    var loading by remember(clanId) { mutableStateOf(true) }
    var error by remember(clanId) { mutableStateOf<String?>(null) }
    var info by remember(clanId) { mutableStateOf<ClanGachaInfo?>(null) }
    var saldoKas by remember(clanId) { mutableLongStateOf(0L) }
    var config by remember { mutableStateOf(ClanConfig()) }

    var sibuk by remember { mutableStateOf(false) }
    var mengisi by remember { mutableStateOf(false) }
    var meledak by remember { mutableStateOf(false) }
    var warnaLedak by remember { mutableStateOf(KyoraGold) }
    var pesanGalat by remember { mutableStateOf<String?>(null) }
    var hasilPull by remember { mutableStateOf<ClanGachaPullResult?>(null) }

    var bukaPeluang by remember { mutableStateOf(false) }
    var bukaHadiah by remember { mutableStateOf(false) }
    var bukaRiwayat by remember { mutableStateOf(false) }
    var filterKoleksi by remember { mutableStateOf("semua") }
    var memasangId by remember { mutableStateOf<String?>(null) }
    var muatUlang by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) { api.getConfig().onSuccess { config = it } }

    LaunchedEffect(clanId, refreshKey, muatUlang) {
        if (info == null) loading = true
        error = null
        coroutineScope {
            val dGacha = async { api.getGacha(clanId) }
            val dWal = async { api.getWallet(clanId) }
            dGacha.await()
                .onSuccess { info = it; loading = false }
                .onFailure { error = it.message ?: "Gagal memuat gacha clan."; loading = false }
            dWal.await().onSuccess { saldoKas = it.first.balance }
        }
    }

    fun tarik(jumlah: Int) {
        if (sibuk || !canManage) return
        sibuk = true
        pesanGalat = null
        mengisi = true
        suara.mulaiIsi()
        scope.launch {
            val req = async { api.pullGacha(clanId, jumlah) }
            delay(1_650)
            val res = req.await()
            suara.hentikanIsi()
            res.onSuccess { r ->
                val topRarity = r.results.maxByOrNull { urutanRarity(it.rarity) }?.rarity ?: "C"
                warnaLedak = warnaRarity(topRarity)
                meledak = true
                suara.ledakan()
                delay(580)
                saldoKas = r.balanceAfter
                hasilPull = r
                muatUlang++
                onChanged()
            }.onFailure {
                pesanGalat = it.message ?: "Gagal menarik gacha clan."
            }
            mengisi = false
            meledak = false
            sibuk = false
        }
    }

    fun pasangItem(item: ClanGachaItem) {
        if (!canManage || memasangId != null) return
        memasangId = item.id
        scope.launch {
            api.equipGachaItem(clanId, item.id)
                .onSuccess {
                    Toast.makeText(ctx, "${item.name} dipasang untuk seluruh anggota clan!", Toast.LENGTH_SHORT).show()
                    muatUlang++
                    onChanged()
                }
                .onFailure {
                    Toast.makeText(ctx, it.message ?: "Gagal memasang item", Toast.LENGTH_LONG).show()
                }
            memasangId = null
        }
    }

    val g = info
    if (loading && g == null) {
        Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) { ClanSkeletonList(3) }
        return
    }
    if (g == null) {
        Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            ClanStateCard(
                icon = ClanIcons.CosmeticBadge,
                title = "Gacha Clan Gagal Dimuat",
                subtitle = error ?: "Terjadi kesalahan.",
                actionLabel = "Coba Lagi",
                onAction = { muatUlang++ },
            )
        }
        return
    }

    val warnaTerpasang = g.items.firstOrNull { it.kind == "warna" && it.equipped }
    val emblemTerpasang = g.items.firstOrNull { it.kind == "emblem" && it.equipped }
    val hexAktif = warnaTerpasang?.colorHex?.ifBlank { clan.equippedColorHex } ?: clan.equippedColorHex
    val warnaAktif = parseWarnaHex(hexAktif, warnaClan(clan.id))
    val bentukAktif = (emblemTerpasang?.icon?.ifBlank { emblemTerpasang.symbol } ?: clan.equippedEmblemIcon)
        .ifBlank { tierDariLevel(clan.level) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ── Kartu Kas Clan & Preview Badge Clan Aktif ───────────────────────────────────────
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                warnaAktif.copy(alpha = 0.24f),
                                KacaIsi,
                            ),
                        ),
                    )
                    .kilapAnime(22.dp, warnaAktif)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "KAS CLAN",
                        color = KyoraMutedForeground,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IkonKyrstal(32.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            formatAngka(saldoKas),
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "BADGE SERAGAM",
                        color = KyoraMutedForeground,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    LencanaClanChip(
                        LencanaClan(
                            tag = clan.tag,
                            tier = tierDariLevel(clan.level),
                            warnaHex = hexAktif,
                            emblem = emblemTerpasang?.icon?.ifBlank { emblemTerpasang.symbol } ?: clan.equippedEmblemIcon,
                        ),
                        fontSize = 11f,
                    )
                }
            }
        }

        // ── Banner Altar Segi Enam & Tombol Summon Clan ─────────────────────────────────────
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BannerAltarClan(
                    mengisi = mengisi,
                    meledak = meledak,
                    warnaLedak = warnaLedak,
                    warnaAksen = warnaAktif,
                    pityLeg = g.pity.pullsSinceLegendary,
                    maxLeg = config.pityLegendary,
                    pityMyth = g.pity.pullsSinceMythic,
                    maxMyth = config.pityMythic,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TombolSummonClan(
                        label = "Tempa 1x",
                        emas = false,
                        harga = g.costSingle,
                        aktif = canManage && !sibuk && saldoKas >= g.costSingle,
                        warnaAksen = warnaAktif,
                        modifier = Modifier.weight(1f),
                    ) { tarik(1) }
                    TombolSummonClan(
                        label = "Tempa 10x",
                        emas = true,
                        harga = g.costTen,
                        aktif = canManage && !sibuk && saldoKas >= g.costTen,
                        warnaAksen = warnaAktif,
                        modifier = Modifier.weight(1f),
                    ) { tarik(10) }
                }

                if (!canManage) {
                    Text(
                        "Hanya Leader & Vice yang bisa Summon dari Kas Clan · Anggota dapat donasi Kyrstal di Beranda",
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(KacaIsi)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                } else if (saldoKas < g.costSingle) {
                    Text(
                        "Kas Clan belum cukup (minimal ${formatAngka(g.costSingle)} Kyrstal) · Donasi di Beranda untuk mengisi kas",
                        color = Color(0xFFFFD98A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x553A2A0E))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }

                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KartuAksiGacha(
                        judul = "Info Peluang",
                        sub = g.items.map { it.rarity }.distinct().sortedByDescending { urutanRarity(it) }.joinToString(" · ") { "${labelRarity(it)} ${g.rates[it] ?: 0}%" },
                        aksen = KyoraPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { bukaPeluang = true },
                    )
                    KartuAksiGacha(
                        judul = "Lihat Hadiah",
                        sub = "${g.items.size} item ›",
                        aksen = KyoraGold,
                        modifier = Modifier.weight(1f),
                        onClick = { bukaHadiah = true },
                    )
                    KartuAksiGacha(
                        judul = "Riwayat",
                        sub = "${g.history.size} tarik",
                        aksen = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f),
                        onClick = { bukaRiwayat = true },
                    )
                }

                pesanGalat?.let {
                    Text(
                        it,
                        color = Color(0xFFF87171),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        // ── Koleksi Emblem, Warna & Tier Level Clan ─────────────────────────────────────────
        item {
            val dimilikiSemua = g.items.filter { it.owned }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Koleksi Clan", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "${dimilikiSemua.size}/${g.items.size}",
                        color = warnaAktif,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(warnaAktif.copy(alpha = 0.20f))
                            .padding(horizontal = 11.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    TautanGachaClan("Refresh") { muatUlang++ }
                }

                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "semua" to "Semua (${dimilikiSemua.size})",
                        "emblem" to "Emblem (${dimilikiSemua.count { it.kind == "emblem" }})",
                        "warna" to "Warna (${dimilikiSemua.count { it.kind == "warna" }})",
                    ).forEach { (kode, label) ->
                        ChipPilih(label, filterKoleksi == kode) { filterKoleksi = kode }
                    }
                }

                if (filterKoleksi == "tier") {
                    Text(
                        "Bentuk dasar badge naik otomatis mengikuti Level Clan (tanpa gacha). Jika Leader memasang Emblem hasil gacha, bentuk emblem gacha yang tampil.",
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                    val daftarTier = listOf(
                        Triple("bulat", 1, "Bulat"),
                        Triple("perisai", 10, "Perisai"),
                        Triple("bintang", 20, "Bintang"),
                        Triple("kristal", 35, "Kristal"),
                        Triple("mahkota", 50, "Mahkota"),
                    )
                    val tierLevelSekarang = tierDariLevel(clan.level)
                    daftarTier.forEach { (kode, minLv, nama) ->
                        val terbuka = clan.level >= minLv
                        val sedangAktif = emblemTerpasang == null && tierLevelSekarang == kode
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (sedangAktif) warnaAktif.copy(alpha = 0.18f) else KacaIsi)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BentukBadgeClan(kode, if (terbuka) warnaAktif else KyoraMutedForeground, 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("$nama · Lv.$minLv", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (terbuka) "Sudah terbuka di level clan saat ini (Lv.${clan.level})"
                                    else "Terbuka otomatis saat clan mencapai Level $minLv",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.sp,
                                )
                            }
                            Text(
                                when {
                                    sedangAktif -> "Aktif"
                                    terbuka -> "Terbuka"
                                    else -> "Lv.$minLv"
                                },
                                color = when {
                                    sedangAktif -> KyoraSuccess
                                    terbuka -> warnaAktif
                                    else -> KyoraMutedForeground
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                } else {
                    val tampil = dimilikiSemua
                        .filter { filterKoleksi == "semua" || it.kind == filterKoleksi }
                        .sortedWith(compareByDescending<ClanGachaItem> { it.equipped }.thenByDescending { urutanRarity(it.rarity) })

                    if (tampil.isEmpty()) {
                        Text(
                            "Belum ada item gacha yang dimiliki pada kategori ini.",
                            color = KyoraMutedForeground,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(KacaIsi)
                                .padding(vertical = 24.dp, horizontal = 16.dp),
                        )
                    } else {
                        tampil.chunked(3).forEach { baris ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                baris.forEach { item ->
                                    KartuKoleksiClan(
                                        item = item,
                                        tagClan = clan.tag,
                                        tierLevel = tierDariLevel(clan.level),
                                        hexAktif = hexAktif,
                                        bentukAktif = bentukAktif,
                                        canManage = canManage,
                                        memasang = memasangId == item.id,
                                        modifier = Modifier.weight(1f),
                                        onPasang = { pasangItem(item) },
                                    )
                                }
                                repeat(3 - baris.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Dialog Katalog Hadiah Penuh (ala DaftarHadiahBorder Explore) ────────────────────────
    if (bukaHadiah) {
        DaftarHadiahClanDialog(
            info = g,
            tagClan = clan.tag,
            tierLevel = tierDariLevel(clan.level),
            hexAktif = hexAktif,
            bentukAktif = bentukAktif,
            onTutup = { bukaHadiah = false },
        )
    }

    // ── Popup Info Peluang & Pity ───────────────────────────────────────────────────────────
    if (bukaPeluang) {
        PopupAltarClan(judul = "Info Peluang", warnaAksen = warnaAktif, onTutup = { bukaPeluang = false }) {
            // Tingkat diambil dari katalog server (tertinggi dulu); tingkat tanpa item tidak ditampilkan.
            val tingkatAda = g.items.map { it.rarity }.distinct().sortedByDescending { urutanRarity(it) }
            tingkatAda.forEach { kode ->
                val warna = warnaRarity(kode)
                val persen = g.rates[kode] ?: 0
                val refund = g.refunds[kode] ?: 20L
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .background(
                            Brush.horizontalGradient(listOf(warna.copy(alpha = 0.32f), warna.copy(alpha = 0.06f))),
                            RoundedCornerShape(14.dp),
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(labelRarity(kode), color = warna, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Duplikat kembali +${formatAngka(refund)} Kyrstal ke Kas Clan", color = KyoraMutedForeground, fontSize = 10.5.sp)
                    }
                    Text("$persen%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }
            Text(
                buildString {
                    append("• Tingkat hadiah: ")
                    append(tingkatAda.joinToString(" · ") { labelRarity(it) })
                    append(".\n")
                    append("• Tempa 10x dijamin minimal 1 item Epik atau lebih tinggi.\n")
                    if ("L" in tingkatAda) append("• Legendaris dijamin paling lambat pada tarikan ke-${config.pityLegendary}.\n")
                    if ("M" in tingkatAda) append("• Mythic dijamin paling lambat pada tarikan ke-${config.pityMythic}.\n")
                    append("• Item duplikat otomatis diganti Kyrstal ke Kas Clan sesuai tingkatnya.\n")
                    append("• Logo & Warna yang dipasang Leader/Vice otomatis berlaku seragam pada badge seluruh anggota clan.")
                },
                color = Color(0xFFD6D2F2),
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            TombolPopupClan("Mengerti", warnaAktif) { bukaPeluang = false }
        }
    }

    // ── Popup Riwayat Summon Clan ───────────────────────────────────────────────────────────
    if (bukaRiwayat) {
        PopupAltarClan(judul = "Riwayat Tempa", warnaAksen = warnaAktif, onTutup = { bukaRiwayat = false }) {
            if (g.history.isEmpty()) {
                Text(
                    "Belum ada riwayat tempa di clan ini.",
                    color = KyoraMutedForeground,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                g.history.forEach { h ->
                    val warnaR = warnaRarity(h.rarity)
                    val warnaVisual = if (h.kind == "warna") parseWarnaHex(h.colorHex, warnaR) else warnaR
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 7.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(KacaIsi)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VisualItemGachaClan(
                            kind = h.kind,
                            hex = h.colorHex,
                            icon = h.icon,
                            warnaItem = warnaVisual,
                            ukuran = 34.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                h.itemName.ifBlank { h.itemId },
                                color = KyoraForeground,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val penarik = h.actorName.takeIf { it.isNotBlank() }?.let { "$it · " }.orEmpty()
                            Text(
                                "$penarik${waktuRelatifIso(h.createdAt)}" +
                                    if (h.isDuplicate) " · Kembar +${h.refundKyrstal}" else " · BARU",
                                color = KyoraMutedForeground,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(labelRarity(h.rarity), color = warnaR, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            TombolPopupClan("Tutup", warnaAktif) { bukaRiwayat = false }
        }
    }

    // ── Popup Animasi Hasil Summon ──────────────────────────────────────────────────────────
    hasilPull?.let { r ->
        var terbuka by remember(r) { mutableIntStateOf(0) }
        LaunchedEffect(r) {
            r.results.forEachIndexed { idx, item ->
                terbuka = idx + 1
                when (item.rarity) {
                    "I" -> { suara.mulaiAngin(); suara.kartuLegendaris(); delay(2_000) }
                    "M" -> { suara.mulaiAngin(); suara.kartuLegendaris(); delay(1_600) }
                    "L" -> { suara.kartuLegendaris(); delay(1_100) }
                    "E" -> { suara.kartuEpik(); delay(680) }
                    else -> { suara.kartu(); delay(260) }
                }
            }
        }
        PopupAltarClan(
            judul = "Hasil Tempa",
            warnaAksen = warnaAktif,
            onTutup = { suara.hentikanAngin(); hasilPull = null },
        ) {
            val kolom = if (r.results.size == 1) 1 else 3
            r.results.take(terbuka).chunked(kolom).forEach { baris ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    baris.forEach { h ->
                        KartuHasilTempaClan(
                            h = h,
                            besar = kolom == 1,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(kolom - baris.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            val teksBawah = if (r.refundTotal > 0L) {
                "Item kembar dikembalikan +${formatAngka(r.refundTotal)} Kyrstal ke Kas Clan"
            } else {
                "Tersimpan di Koleksi Clan · Pasang untuk dipakai seluruh anggota"
            }
            Text(
                teksBawah,
                color = Color(0xFFD6D2F2),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            TombolPopupClan("Oke", warnaAktif) { suara.hentikanAngin(); hasilPull = null }
        }
    }
}

/**
 * **Banner Altar Clan** — gaya visual gacha khusus Clan (berbeda dari kristal bulat Explore):
 * Segel segi enam (hexagon) ganda berputar berlawanan arah, pancaran mahkota emas, dan perisai
 * crest 3D berlapis di tengah dengan gelombang kejut segi enam saat meledak.
 */
@Composable
private fun BannerAltarClan(
    mengisi: Boolean,
    meledak: Boolean,
    warnaLedak: Color,
    warnaAksen: Color,
    pityLeg: Int,
    maxLeg: Int,
    pityMyth: Int,
    maxMyth: Int,
    modifier: Modifier = Modifier,
) {
    val transisi = rememberInfiniteTransition(label = "altarClan")
    val t by transisi.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    val daya = remember { Animatable(0f) }
    val ledak = remember { Animatable(0f) }

    LaunchedEffect(mengisi) {
        if (mengisi) daya.animateTo(1f, tween(1_600, easing = LinearEasing)) else daya.snapTo(0f)
    }
    LaunchedEffect(meledak) {
        if (meledak) ledak.animateTo(1f, tween(600, easing = LinearEasing)) else ledak.snapTo(0f)
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(320.dp)
            .kilapAnime(26.dp, warnaAksen)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF17132A), Color(0xFF0E0C1A)))),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val d = daya.value
            val l = ledak.value
            val pusat = Offset(w / 2f, h * 0.54f)

            // Aura radial emas & warna identitas clan.
            drawRect(
                Brush.radialGradient(
                    listOf(
                        warnaAksen.copy(alpha = 0.42f + 0.28f * d),
                        KyoraGold.copy(alpha = 0.16f + 0.16f * d),
                        Color.Transparent,
                    ),
                    center = pusat,
                    radius = w * 0.78f,
                ),
            )

            // Pilar/panji siluet kerajaan di sisi bawah altar.
            for (i in 0 until 5) {
                val x = w * (0.14f + i * 0.18f)
                val lebar = w * 0.055f
                val puncak = h * (if (i == 2) 0.72f else if (i % 2 == 1) 0.78f else 0.84f)
                val panji = Path().apply {
                    moveTo(x - lebar, h)
                    lineTo(x - lebar, puncak + lebar * 0.7f)
                    lineTo(x, puncak)
                    lineTo(x + lebar, puncak + lebar * 0.7f)
                    lineTo(x + lebar, h)
                    close()
                }
                drawPath(panji, warnaAksen.copy(alpha = 0.10f))
            }

            // 12 berkas sinar mahkota berputar pelan.
            for (i in 0 until 12) {
                val sudut = i * TAU_CLAN / 12f - t * TAU_CLAN / 4f - d * d * TAU_CLAN / 2f
                val p1 = pusat + Offset(cos(sudut) * w, sin(sudut) * w)
                val p2 = pusat + Offset(cos(sudut + 0.08f) * w, sin(sudut + 0.08f) * w)
                val sinar = Path().apply {
                    moveTo(pusat.x, pusat.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    close()
                }
                drawPath(sinar, (if (i % 2 == 0) KyoraGold else warnaAksen).copy(alpha = 0.08f + 0.09f * d))
            }

            // Dua segel segi enam (hexagon) konsentris berputar berlawanan arah.
            for (lapis in 0..1) {
                val jari = h * (0.28f + lapis * 0.075f) * (1f - 0.16f * d)
                val arahPutar = if (lapis == 0) 1f else -1f
                val putar = arahPutar * (t * TAU_CLAN + d * d * TAU_CLAN * 2.5f)
                val warnaSegel = if (lapis == 0) KyoraGold else warnaAksen
                val hex = pathSegiEnam(pusat, jari, putar)
                drawPath(hex, warnaSegel.copy(alpha = 0.36f + 0.25f * d), style = Stroke(width = h * 0.0055f))
                for (k in 0 until 6) {
                    val a = putar + k * TAU_CLAN / 6f
                    val titik = pusat + Offset(cos(a) * jari, sin(a) * jari)
                    gambarBerlianKecil(titik, h * (if (lapis == 0) 0.022f else 0.016f), warnaSegel)
                }
            }

            // Garis energi dari 6 penjuru tersedot masuk ke perisai saat menempa.
            if (d > 0f) {
                for (i in 0 until 24) {
                    val maju = (d * 3.5f + i * 0.17f) % 1f
                    val sudut = (i % 6) * TAU_CLAN / 6f + (i / 6) * 0.26f + d * 1.8f
                    val jarakLuar = h * 0.56f * (1f - maju)
                    val mulai = pusat + Offset(cos(sudut) * jarakLuar, sin(sudut) * jarakLuar)
                    val akhir = pusat + Offset(cos(sudut) * (jarakLuar + h * 0.055f), sin(sudut) * (jarakLuar + h * 0.055f))
                    val warnaPercik = if (i % 2 == 0) KyoraGold else warnaAksen
                    drawLine(warnaPercik.copy(alpha = maju * d), mulai, akhir, strokeWidth = h * 0.0065f)
                }
            }

            // Bayangan di bawah perisai.
            val lebarBayang = h * (0.14f + 0.025f * d)
            drawOval(
                color = Color(0x77000000),
                topLeft = Offset(pusat.x - lebarBayang, pusat.y + h * 0.23f),
                size = androidx.compose.ui.geometry.Size(lebarBayang * 2f, h * 0.042f),
            )

            // Perisai Crest 3D & Mahkota melayang di pusat altar.
            val ayunY = sin(t * TAU_CLAN * 3f) * h * 0.016f * (1f - d)
            val pusatCrest = pusat + Offset(0f, ayunY)
            val ukuranCrest = h * 0.18f * (1f + 0.14f * d)
            gambarPerisaiAltar(pusatCrest, ukuranCrest, warnaAksen, KyoraGold, t, d)

            // Gelombang kejut segi enam & semburan permata saat meledak.
            if (l > 0f && l < 1f) {
                for (k in 0..2) {
                    val maju = (l * 1.45f - k * 0.16f).coerceIn(0f, 1f)
                    val hexLedak = pathSegiEnam(pusat, w * 0.85f * maju, maju * 0.6f)
                    drawPath(
                        hexLedak,
                        warnaLedak.copy(alpha = (1f - maju)),
                        style = Stroke(width = h * 0.042f * (1f - maju)),
                    )
                }
                for (i in 0 until 24) {
                    val a = i * TAU_CLAN / 24f
                    val jarak = w * 0.68f * l * (0.45f + (i % 4) * 0.16f)
                    gambarBerlianKecil(
                        pusat + Offset(cos(a) * jarak, sin(a) * jarak),
                        h * 0.036f * (1f - l),
                        if (i % 3 == 0) Color.White else warnaLedak,
                    )
                }
                drawRect(Color.White.copy(alpha = (1f - l * 2.3f).coerceAtLeast(0f)))
            }
        }

        // Bar info pity ringkas di bagian atas altar.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "ALTAR IDENTITAS CLAN",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChipPityKecil("L $pityLeg/$maxLeg", KyoraGold)
                ChipPityKecil("M $pityMyth/$maxMyth", Color(0xFFF43F5E))
            }
        }

        Text(
            "Tempa Emblem & Warna Seragam Clan",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun ChipPityKecil(teks: String, warna: Color) {
    Text(
        teks,
        color = warna,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x880B0914))
            .background(warna.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

private fun pathSegiEnam(pusat: Offset, jari: Float, putar: Float): Path = Path().apply {
    for (i in 0 until 6) {
        val a = putar + i * TAU_CLAN / 6f - (PI / 2.0).toFloat()
        val x = pusat.x + cos(a) * jari
        val y = pusat.y + sin(a) * jari
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun DrawScope.gambarBerlianKecil(pusat: Offset, jari: Float, warna: Color) {
    if (jari <= 0f) return
    val p = Path().apply {
        moveTo(pusat.x, pusat.y - jari)
        lineTo(pusat.x + jari * 0.68f, pusat.y)
        lineTo(pusat.x, pusat.y + jari)
        lineTo(pusat.x - jari * 0.68f, pusat.y)
        close()
    }
    drawPath(p, warna)
}

private fun DrawScope.gambarPerisaiAltar(
    c: Offset,
    r: Float,
    warnaUtama: Color,
    emas: Color,
    t: Float,
    daya: Float,
) {
    fun perisaiPath(skala: Float): Path = Path().apply {
        val s = r * skala
        moveTo(c.x, c.y - s * 0.95f)
        lineTo(c.x + s * 0.82f, c.y - s * 0.58f)
        lineTo(c.x + s * 0.72f, c.y + s * 0.22f)
        lineTo(c.x, c.y + s * 1.02f)
        lineTo(c.x - s * 0.72f, c.y + s * 0.22f)
        lineTo(c.x - s * 0.82f, c.y - s * 0.58f)
        close()
    }

    // Bingkai perisai emas luar + isi perisai faset warna identitas clan.
    val luar = perisaiPath(1.06f)
    drawPath(
        luar,
        Brush.verticalGradient(
            listOf(Color.White, emas, Color(0xFF8A5A10)),
            startY = c.y - r,
            endY = c.y + r,
        ),
    )
    val dalam = perisaiPath(0.88f)
    drawPath(
        dalam,
        Brush.verticalGradient(
            listOf(warnaUtama, warnaUtama.copy(alpha = 0.55f), Color(0xFF161229)),
            startY = c.y - r * 0.85f,
            endY = c.y + r * 0.95f,
        ),
    )
    // Belahan faset kiri terang untuk kesan 3D.
    val fasetKiri = Path().apply {
        val s = r * 0.88f
        moveTo(c.x, c.y - s * 0.95f)
        lineTo(c.x, c.y + s * 1.02f)
        lineTo(c.x - s * 0.72f, c.y + s * 0.22f)
        lineTo(c.x - s * 0.82f, c.y - s * 0.58f)
        close()
    }
    drawPath(fasetKiri, Color.White.copy(alpha = 0.16f + 0.18f * daya))

    // Permata inti di tengah perisai.
    val denyut = 1f + 0.12f * sin(t * TAU_CLAN * 4f) + 0.22f * daya
    gambarBerlianKecil(c, r * 0.36f * denyut, Color.White.copy(alpha = 0.9f))
    gambarBerlianKecil(c, r * 0.23f * denyut, emas)

    // Mahkota kecil melayang di atas perisai.
    val yMahkota = c.y - r * (1.22f + 0.06f * daya)
    val lebarM = r * 0.52f
    val tinggiM = r * 0.30f
    val mahkota = Path().apply {
        moveTo(c.x - lebarM, yMahkota + tinggiM)
        lineTo(c.x - lebarM * 0.85f, yMahkota - tinggiM * 0.2f)
        lineTo(c.x - lebarM * 0.35f, yMahkota + tinggiM * 0.38f)
        lineTo(c.x, yMahkota - tinggiM * 0.65f)
        lineTo(c.x + lebarM * 0.35f, yMahkota + tinggiM * 0.38f)
        lineTo(c.x + lebarM * 0.85f, yMahkota - tinggiM * 0.2f)
        lineTo(c.x + lebarM, yMahkota + tinggiM)
        close()
    }
    drawPath(mahkota, Brush.verticalGradient(listOf(Color.White, emas), startY = yMahkota - tinggiM, endY = yMahkota + tinggiM))
}

@Composable
private fun TombolSummonClan(
    label: String,
    emas: Boolean,
    harga: Long,
    aktif: Boolean,
    warnaAksen: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val kilap by rememberInfiniteTransition(label = "kilapSummonClan").animateFloat(
        -1f,
        2f,
        infiniteRepeatable(tween(2_700, easing = LinearEasing)),
        label = "kilap",
    )
    val gradasi = if (emas) {
        listOf(Color(0xFFE6AD32), Color(0xFF9F5B12))
    } else {
        listOf(warnaAksen.copy(alpha = 0.62f), Color(0xFF231E3D))
    }
    Column(
        modifier
            .alpha(if (aktif) 1f else 0.45f)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(gradasi))
            .drawWithContent {
                drawContent()
                val x = size.width * kilap
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.26f), Color.Transparent),
                        Offset(x, 0f),
                        Offset(x + size.width * 0.35f, size.height),
                    ),
                )
            }
            .clickable(enabled = aktif, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label.uppercase(), color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Spacer(Modifier.height(5.dp))
        Row(
            Modifier
                .background(Color(0x66000000), RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IkonKyrstal(15.dp)
            Spacer(Modifier.width(4.dp))
            Text(formatAngka(harga), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun KartuAksiGacha(
    judul: String,
    sub: String,
    aksen: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(aksen.copy(alpha = 0.20f), KacaIsi),
                ),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(judul, color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(sub, color = aksen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TautanGachaClan(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = KyoraPrimary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
    )
}

/**
 * Visual satu item gacha clan: emblem berbentuk (animasi sesuai tingkat), atau bola warna.
 * Warna Epik/Legendaris/Mythic tampil beranimasi (gradasi mengalir, kilau, denyut) agar terlihat.
 */
@Composable
private fun VisualItemGachaClan(
    kind: String,
    hex: String = "",
    icon: String,
    warnaItem: Color,
    ukuran: Dp,
) {
    if (kind == "warna") {
        OrbWarnaClan(warna = warnaItem, hex = hex, ukuran = ukuran)
    } else {
        BentukBadgeClan(icon.ifBlank { "perisai" }, warnaItem, ukuran)
    }
}

@Composable
private fun KartuKoleksiClan(
    item: ClanGachaItem,
    tagClan: String,
    tierLevel: String,
    hexAktif: String,
    bentukAktif: String,
    canManage: Boolean,
    memasang: Boolean,
    modifier: Modifier = Modifier,
    onPasang: () -> Unit,
) {
    val warnaR = warnaRarity(item.rarity)
    val warnaItem = parseWarnaHex(item.colorHex, warnaR)
    val hexPreview = if (item.kind == "warna") item.colorHex.ifBlank { hexAktif } else hexAktif
    val emblemPreview = if (item.kind == "emblem") item.icon.ifBlank { item.symbol }.ifBlank { bentukAktif } else bentukAktif

    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        warnaR.copy(alpha = if (item.equipped) 0.28f else 0.16f),
                        KacaIsi,
                    ),
                ),
            )
            .then(if (canManage && !item.equipped && !memasang) Modifier.kyoraClickable(onClick = onPasang) else Modifier)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VisualItemGachaClan(
            kind = item.kind,
            hex = item.colorHex,
            icon = item.icon.ifBlank { item.symbol },
            warnaItem = warnaItem,
            ukuran = 44.dp,
        )
        Spacer(Modifier.height(6.dp))
        LencanaClanChip(
            LencanaClan(
                tag = tagClan,
                tier = tierLevel,
                warnaHex = hexPreview,
                emblem = emblemPreview,
            ),
            fontSize = 8.5f,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            item.name,
            color = KyoraForeground,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            "${labelRarity(item.rarity)} · ${if (item.kind == "warna") "Warna" else "Emblem"}",
            color = warnaR,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        when {
            item.equipped -> Text(
                "Dipakai",
                color = KyoraSuccess,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KyoraSuccess.copy(alpha = 0.16f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
            canManage -> Text(
                if (memasang) "..." else "Pasang",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ClanUnguPenuh)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
            else -> Text(
                "Dimiliki",
                color = KyoraMutedForeground,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun KartuHasilTempaClan(
    h: ClanGachaResultItem,
    besar: Boolean,
    modifier: Modifier = Modifier,
) {
    val warnaR = warnaRarity(h.rarity)
    val warnaItem = parseWarnaHex(h.colorHex, warnaR)
    val muncul = remember { Animatable(0f) }
    LaunchedEffect(Unit) { muncul.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 300f)) }

    Column(
        modifier
            .graphicsLayer {
                scaleX = muncul.value
                scaleY = muncul.value
                rotationY = (1f - muncul.value) * 90f
            }
            .background(
                Brush.verticalGradient(listOf(warnaR.copy(alpha = 0.42f), Color(0xFF141028))),
                RoundedCornerShape(16.dp),
            )
            .kilapAnime(16.dp, warnaR)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(if (besar) 120.dp else 58.dp), contentAlignment = Alignment.Center) {
            VisualItemGachaClan(
                kind = h.kind,
                hex = h.colorHex,
                icon = h.icon,
                warnaItem = warnaItem,
                ukuran = if (besar) 78.dp else 40.dp,
            )
        }
        Text(
            h.name,
            color = Color.White,
            fontSize = if (besar) 16.sp else 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            "${labelRarity(h.rarity)} · ${if (h.kind == "warna") "Warna" else "Emblem"}",
            color = warnaR,
            fontSize = if (besar) 12.sp else 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (!h.isDuplicate) "BARU" else "+${h.refundKyrstal}",
                color = if (!h.isDuplicate) KyoraGold else Color(0xFFC9C4F0),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
            )
            if (h.isDuplicate && h.refundKyrstal > 0) {
                Spacer(Modifier.width(3.dp))
                IkonKyrstal(13.dp)
            }
        }
    }
}

@Composable
private fun PopupAltarClan(
    judul: String,
    warnaAksen: Color,
    onTutup: () -> Unit,
    isi: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onTutup) {
        val muncul = remember { Animatable(0.84f) }
        LaunchedEffect(Unit) { muncul.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 350f)) }
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = muncul.value; scaleY = muncul.value }
                .permukaanPopup()
                .kilapAnime(28.dp, warnaAksen)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BentukBadgeClan("mahkota", KyoraGold, 44.dp)
            Text(
                judul.uppercase(),
                style = TextStyle(
                    brush = Brush.verticalGradient(listOf(Color.White, KyoraGold)),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.8.sp,
                ),
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                isi()
            }
        }
    }
}

@Composable
private fun TombolPopupClan(label: String, warnaAksen: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(warnaAksen, ClanUnguPenuh)))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** Dialog katalog penuh hadiah gacha clan per tingkat rarity (serupa DaftarHadiahBorder di Explore). */
@Composable
private fun DaftarHadiahClanDialog(
    info: ClanGachaInfo,
    tagClan: String,
    tierLevel: String,
    hexAktif: String,
    bentukAktif: String,
    onTutup: () -> Unit,
) {
    // Hanya tingkat yang benar-benar punya item di katalog server yang ditampilkan (tertinggi dulu).
    // Tingkat tanpa item (mis. Imortal) tidak diadakan, jadi tidak ada tab kosong "0 item".
    val tingkatUrut = remember(info.items) {
        info.items.map { it.rarity }.distinct().sortedByDescending { urutanRarity(it) }
    }
    var tingkat by remember(tingkatUrut) { mutableStateOf(tingkatUrut.firstOrNull() ?: "C") }
    var lihat by remember { mutableStateOf<ClanGachaItem?>(null) }
    val daftar = remember(info.items, tingkat) { info.items.filter { it.rarity == tingkat } }
    val peluangTingkat = info.rates[tingkat] ?: 0

    Dialog(onDismissRequest = onTutup, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF100E1A))
                .statusBarsPadding(),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Hadiah Gacha Clan",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Tutup",
                    color = KyoraPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onTutup).padding(8.dp),
                )
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tingkatUrut.forEach { kode ->
                    val pilih = kode == tingkat
                    val w = warnaRarity(kode)
                    Text(
                        labelRarity(kode),
                        color = if (pilih) Color.White else w,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(w.copy(alpha = if (pilih) 0.45f else 0.14f))
                            .clickable { tingkat = kode }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Text(
                "${daftar.size} item · peluang tingkat $peluangTingkat% per tarikan · ketuk untuk pratinjau badge",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
            key(tingkat) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(daftar, key = { it.id }) { item ->
                        val w = warnaRarity(item.rarity)
                        val warnaVisual = parseWarnaHex(item.colorHex, w)
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(w.copy(alpha = 0.12f))
                                .then(
                                    if (item.rarity == "E" || item.rarity == "L" || item.rarity == "M") {
                                        Modifier.kilapAnime(16.dp, w)
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { lihat = item }
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            VisualItemGachaClan(
                                kind = item.kind,
                                hex = item.colorHex,
                                icon = item.icon.ifBlank { item.symbol },
                                warnaItem = warnaVisual,
                                ukuran = 48.dp,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                item.name,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (item.kind == "warna") "Warna" else "Emblem",
                                color = KyoraMutedForeground,
                                fontSize = 9.5.sp,
                            )
                            if (item.owned) {
                                Text(
                                    if (item.equipped) "Dipakai" else "Dimiliki",
                                    color = if (item.equipped) KyoraSuccess else w,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    lihat?.let { item ->
        val w = warnaRarity(item.rarity)
        val warnaVisual = parseWarnaHex(item.colorHex, w)
        val hexPreview = if (item.kind == "warna") item.colorHex.ifBlank { hexAktif } else hexAktif
        val emblemPreview = if (item.kind == "emblem") item.icon.ifBlank { item.symbol }.ifBlank { bentukAktif } else bentukAktif

        Dialog(onDismissRequest = { lihat = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .permukaanPopup()
                    .kilapAnime(26.dp, w)
                    .clickable { lihat = null }
                    .padding(vertical = 24.dp, horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VisualItemGachaClan(
                    kind = item.kind,
                    hex = item.colorHex,
                    icon = item.icon.ifBlank { item.symbol },
                    warnaItem = warnaVisual,
                    ukuran = 92.dp,
                )
                Spacer(Modifier.height(14.dp))
                Text("Pratinjau Badge Anggota:", color = KyoraMutedForeground, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                LencanaClanChip(
                    LencanaClan(
                        tag = tagClan,
                        tier = tierLevel,
                        warnaHex = hexPreview,
                        emblem = emblemPreview,
                    ),
                    fontSize = 13f,
                )
                Spacer(Modifier.height(14.dp))
                Text(item.name, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Text(
                    "${labelRarity(item.rarity)} · ${if (item.kind == "warna") "Warna Badge" else "Emblem Badge"}",
                    color = w,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (item.description.isNotBlank()) {
                    Text(
                        item.description,
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                Text(
                    "Ketuk untuk menutup",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
        }
    }
}
