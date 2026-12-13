package com.kyora.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.BorderKoleksi
import com.kyora.app.data.HasilGacha
import com.kyora.app.data.KyrstalInfo
import com.kyora.app.data.RaritasBorder
import com.kyora.app.ui.components.BANNER_GACHA
import com.kyora.app.ui.components.BannerGacha
import com.kyora.app.ui.components.SuaraGacha
import com.kyora.app.ui.components.IkonKyrstal
import com.kyora.app.ui.components.KapsulKyrstal
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.GayaBingkaiAvatar
import com.kyora.app.ui.components.formatAngka
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun warnaRaritas(r: RaritasBorder): Color = when (r) {
    RaritasBorder.BASIC -> Color(0xFF9CA3C7)
    RaritasBorder.LANGKA -> Color(0xFF4ADE80)
    RaritasBorder.SUPER_LANGKA -> Color(0xFF5EA8FF)
    RaritasBorder.EPIK -> Color(0xFFB06BFF)
    RaritasBorder.LEGENDARIS -> Color(0xFFFFC53D)
}

private fun persen(x: Double): String =
    String.format(java.util.Locale("id", "ID"), "%.2f", x).trimEnd('0').trimEnd(',')

private fun namaBorder(id: String): String =
    GayaBingkaiAvatar.entries.firstOrNull { it.id == id }?.nama ?: id

/**
 * **Toko Kyrstal** — saldo Kyrstal, gacha Border, dan koleksi border.
 *
 * Kyrstal didapat dari menonton (100 per level) dan dari Premium. Border hasil gacha bisa
 * dipasang sebagai bingkai foto profil oleh siapa pun (bukan hanya admin/Developer).
 */
@Composable
fun KyrstalScreen(onBack: () -> Unit, onOpenPremium: () -> Unit = {}) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<KyrstalInfo?>(null) }
    var galat by remember { mutableStateOf<String?>(null) }
    var sibuk by remember { mutableStateOf(false) }
    var hasil by remember { mutableStateOf<HasilGacha?>(null) }
    var pesan by remember { mutableStateOf<String?>(null) }
    var muatUlang by remember { mutableStateOf(0) }
    var previewId by remember { mutableStateOf<String?>(null) }

    var mengisi by remember { mutableStateOf(false) }
    var meledak by remember { mutableStateOf(false) }
    var halamanTarik by remember { mutableStateOf(0) }
    val context = LocalContext.current
    val suara = remember { SuaraGacha(context) }
    var senyap by remember { mutableStateOf(suara.senyap) }
    val pager = rememberPagerState { BANNER_GACHA.size }
    DisposableEffect(Unit) { onDispose { suara.lepas() } }

    BackHandler(onBack = onBack)

    LaunchedEffect(muatUlang) {
        repo.cloud.kyrstalInfo()
            .onSuccess { info = it; galat = null }
            .onFailure { if (info == null) galat = it.message ?: "Tidak bisa memuat Kyrstal" }
    }

    fun tarik(jumlah: Int) {
        if (sibuk) return
        sibuk = true
        pesan = null
        halamanTarik = pager.currentPage
        mengisi = true
        suara.mulaiIsi()
        scope.launch {
            // Server dipanggil bersamaan dengan animasi; ledakan menunggu keduanya selesai.
            val permintaan = async { repo.cloud.kyrstalGacha(jumlah) }
            delay(1_750)
            val jawaban = permintaan.await()
            suara.hentikanIsi()
            jawaban
                .onSuccess { r ->
                    meledak = true
                    suara.ledakan()
                    delay(600)
                    hasil = r
                    info = info?.copy(saldo = r.saldo, pitySisa = r.pitySisa)
                    muatUlang++ // segarkan koleksi
                }
                .onFailure { pesan = it.message ?: "Gagal menarik gacha" }
            mengisi = false
            meledak = false
            sibuk = false
        }
    }

    fun pasang(id: String) {
        if (sibuk) return
        sibuk = true
        pesan = null
        scope.launch {
            repo.pasangBorder(id)
                .onSuccess { info = info?.copy(terpasang = id); pesan = if (id.isEmpty()) "Border dilepas" else "Border dipasang" }
                .onFailure { pesan = it.message ?: "Gagal memasang border" }
            sibuk = false
        }
    }

    val data = info
    LazyColumn(
        modifier = Modifier.fillMaxSize().kyoraAmbientGlow(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KyoraPageTitle(
                title = "Toko Kyrstal",
                ringkas = true,
                onBack = onBack,
                actions = { if (data != null) KapsulKyrstal(data.saldo) },
            )
        }

        if (data == null) {
            item {
                Text(
                    galat ?: "Memuat…",
                    color = KyoraMutedForeground,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                )
            }
            return@LazyColumn
        }

        // ── Banner gacha ────────────────────────────────────────────────────────────────────
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalPager(state = pager, pageSpacing = 12.dp, userScrollEnabled = !sibuk) { hal ->
                    BannerGacha(
                        tema = BANNER_GACHA[hal],
                        mengisi = mengisi && hal == halamanTarik,
                        meledak = meledak && hal == halamanTarik,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BANNER_GACHA.forEachIndexed { i, tema ->
                        Box(
                            Modifier
                                .size(width = if (i == pager.currentPage) 18.dp else 6.dp, height = 6.dp)
                                .background(if (i == pager.currentPage) tema.utama else Color.White.copy(alpha = 0.2f), RoundedCornerShape(50)),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TombolTarik("Tarik x1", data.hargaTarik, data.saldo >= data.hargaTarik && !sibuk, Modifier.weight(1f)) { tarik(1) }
                    TombolTarik("Tarik x10", data.hargaTarik10, data.saldo >= data.hargaTarik10 && !sibuk, Modifier.weight(1f)) { tarik(10) }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Peluang sama di semua banner. Epik atau lebih dijamin tiap ${data.pityMaks} tarikan (sisa ${data.pitySisa}).",
                    color = KyoraMutedForeground,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    if (senyap) "Suara: mati" else "Suara: nyala",
                    color = KyoraPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { senyap = !senyap; suara.senyap = senyap }
                        .padding(8.dp),
                )
                pesan?.let {
                    Text(it, color = KyoraPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // ── Tingkat & peluang (tanpa pratinjau) ─────────────────────────────────────────────
        item {
            KartuKyrstal {
                Text("Tingkat & Peluang", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                data.peluang.sortedBy { it.raritas.ordinal }.forEach { p ->
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(p.raritas.label, color = warnaRaritas(p.raritas), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        Text("${persen(p.persen)}%", color = KyoraMutedForeground, fontSize = 12.sp)
                    }
                }
                data.peluang.firstOrNull()?.let {
                    Text(
                        "Dapat border kembar diganti +${it.kembali} Kyrstal (x1) atau +${it.kembali10} Kyrstal per border (x10).",
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }

        // ── Cara dapat Kyrstal ──────────────────────────────────────────────────────────────
        item {
            KartuKyrstal {
                Text("Cara dapat Kyrstal", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                BarisCara("Nonton", "${data.perLevel} Kyrstal tiap naik 1 level dari tontonan")
                BarisCara("Premium", "Beli paket: +${data.premiumPerHari} Kyrstal per hari paket. Nonton jadi 3x XP, jadi 3x Kyrstal")
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .background(KyoraAksiIsi, RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenPremium)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text("Lihat Premium", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ── Koleksi ──────────────────────────────────────────────────────────────────────
        item {
            Text(
                "Koleksi ${data.kolam.count { it.dimiliki }}/${data.kolam.size}",
                color = KyoraForeground,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        items(data.kolam.chunked(3)) { baris ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                baris.forEach { b ->
                    SelBorder(b, dipakai = data.terpasang == b.id, modifier = Modifier.weight(1f)) {
                        if (b.dimiliki) previewId = b.id
                    }
                }
                repeat(3 - baris.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

    previewId?.let { id ->
        val b = data?.kolam?.firstOrNull { it.id == id }
        val p = data?.peluang?.firstOrNull { it.raritas == b?.raritas }
        if (data != null && b != null && b.dimiliki && p != null) {
            val dipakai = data.terpasang == id
            val isiTingkat = data.kolam.count { it.raritas == b.raritas }.coerceAtLeast(1)
            KyoraSheet(onDismiss = { previewId = null }, permukaanKaca = true) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                        PratinjauBorder(id, 96.dp)
                    }
                    Text(namaBorder(id), color = KyoraForeground, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text(b.raritas.label, color = warnaRaritas(b.raritas), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Peluang ${persen(p.persen / isiTingkat)}% per tarikan (tingkat ${persen(p.persen)}% dibagi $isiTingkat border)",
                        color = KyoraMutedForeground, fontSize = 12.sp, textAlign = TextAlign.Center,
                    )
                    Text(
                        "Kamu punya x${b.jumlah}",
                        color = KyoraMutedForeground, fontSize = 12.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .alpha(if (sibuk) 0.5f else 1f)
                            .background(KyoraAksiIsi, RoundedCornerShape(14.dp))
                            .clickable(enabled = !sibuk) { pasang(if (dipakai) "" else id) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (dipakai) "Lepas Border" else "Pasang Border",
                            color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }

    hasil?.let { r ->
        KyoraSheet(onDismiss = { hasil = null }, permukaanKaca = true, tinggiMaks = 0.7f) {
            SheetHeader(title = "Hasil Tarik", subtitle = "Sisa ${formatAngka(r.saldo)} Kyrstal")
            Spacer(Modifier.height(10.dp))
            var terbuka by remember(r) { mutableStateOf(0) }
            LaunchedEffect(r) {
                r.hasil.forEachIndexed { i, h ->
                    terbuka = i + 1
                    when (h.raritas) {
                        RaritasBorder.LEGENDARIS -> { suara.kartuLegendaris(); delay(1_100) }
                        RaritasBorder.EPIK -> { suara.kartuEpik(); delay(700) }
                        else -> { suara.kartu(); delay(260) }
                    }
                }
            }
            r.hasil.take(terbuka).forEach { h ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    PratinjauBorder(h.id, 44.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(namaBorder(h.id), color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(h.raritas.label, color = warnaRaritas(h.raritas), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        if (h.baru) "BARU" else "+${h.kembali}",
                        color = if (h.baru) KyoraPrimary else KyoraMutedForeground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (!h.baru) {
                        Spacer(Modifier.width(4.dp))
                        IkonKyrstal(14.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun KartuKyrstal(isi: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KyoraCard, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) { isi() }
}

@Composable
private fun BarisCara(judul: String, isi: String) {
    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(judul, color = KyoraPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(60.dp))
        Text(isi, color = KyoraMutedForeground, fontSize = 12.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TombolTarik(label: String, harga: Int, aktif: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .alpha(if (aktif) 1f else 0.45f)
            .background(KyoraAksiIsi, RoundedCornerShape(14.dp))
            .clickable(enabled = aktif, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IkonKyrstal(13.dp)
            Spacer(Modifier.width(4.dp))
            Text(formatAngka(harga.toLong()), color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Foto profil sendiri dengan border [id] terpasang — dipakai sebagai pratinjau. */
@Composable
private fun PratinjauBorder(id: String, ukuran: Dp) {
    val user = KyoraApplication.repo.currentUser
    UserAvatar(user?.avatarUrl, user?.displayName ?: "Kamu", ukuran, Modifier, id, "")
}

@Composable
private fun SelBorder(b: BorderKoleksi, dipakai: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val warna = warnaRaritas(b.raritas)
    // Tanpa .clip(): ornamen bingkai sengaja melebihi kotaknya (lihat aturan di BingkaiAvatar).
    Column(
        modifier
            .background(KyoraCard, RoundedCornerShape(16.dp))
            .border(if (dipakai) 1.5.dp else 0.dp, if (dipakai) KyoraPrimary else Color.Transparent, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(72.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (b.dimiliki) {
                PratinjauBorder(b.id, 46.dp)
            } else {
                Box(
                    Modifier.size(52.dp).background(warna.copy(alpha = 0.14f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("?", color = warna, fontSize = 24.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        Text(if (b.dimiliki) namaBorder(b.id) else "???", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(b.raritas.label, color = warna, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(
            when {
                dipakai -> "Dipakai"
                b.dimiliki -> if (b.jumlah > 1) "Dimiliki · x${b.jumlah}" else "Dimiliki"
                else -> "Belum punya"
            },
            color = if (dipakai) KyoraPrimary else KyoraMutedForeground,
            fontSize = 10.sp,
        )
    }
}
