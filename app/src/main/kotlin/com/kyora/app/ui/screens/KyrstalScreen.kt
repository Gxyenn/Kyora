package com.kyora.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.window.Dialog
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.HasilGacha
import com.kyora.app.data.HasilTarik
import com.kyora.app.data.KyrstalInfo
import com.kyora.app.data.RaritasBorder
import com.kyora.app.ui.components.BannerGacha
import com.kyora.app.ui.components.GayaBingkaiAvatar
import com.kyora.app.ui.components.IkonKyrstal
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.SuaraGacha
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.formatAngka
import com.kyora.app.ui.components.kyoraAmbientGlow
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
 * **Toko Kyrstal** — saldo Kyrstal dan gacha Border (koleksi ada di Pengaturan profil).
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
    var mengisi by remember { mutableStateOf(false) }
    var meledak by remember { mutableStateOf(false) }
    var bukaInfo by remember { mutableStateOf(false) }
    var muatUlang by remember { mutableStateOf(0) }
    var warnaLedak by remember { mutableStateOf(Color(0xFFDAD6FF)) }
    val context = LocalContext.current
    val suara = remember { SuaraGacha(context) }
    var senyap by remember { mutableStateOf(suara.senyap) }
    DisposableEffect(Unit) { onDispose { suara.lepas() } }

    BackHandler(onBack = onBack)

    LaunchedEffect(muatUlang) {
        repo.cloud.kyrstalInfo()
            .onSuccess { info = it; galat = null }
            .onFailure { galat = it.message ?: "Tidak bisa memuat Kyrstal" }
    }

    fun tarik(jumlah: Int) {
        if (sibuk) return
        sibuk = true
        pesan = null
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
                    warnaLedak = warnaRaritas(r.hasil.maxByOrNull { it.raritas.ordinal }?.raritas ?: RaritasBorder.BASIC)
                    meledak = true
                    suara.ledakan()
                    delay(600)
                    hasil = r
                    info = info?.copy(saldo = r.saldo, pitySisa = r.pitySisa)
                    muatUlang++
                }
                .onFailure { pesan = it.message ?: "Gagal menarik gacha" }
            mengisi = false
            meledak = false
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
                title = "Gacha Border",
                ringkas = true,
                onBack = onBack,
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

        // ── Saldo ───────────────────────────────────────────────────────────────────────────
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xFF24164F), Color(0xFF130F2C))), RoundedCornerShape(22.dp))
                    .border(1.5.dp, Brush.horizontalGradient(listOf(Color(0xFF67E8F9), Color(0xFF8B5CF6), Color(0xFFE879F9))), RoundedCornerShape(22.dp))
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IkonKyrstal(38.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (data.takTerbatas) "∞" else formatAngka(data.saldo),
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                Text("Kyrstal by Kyora", color = Color(0xFFB9B2E8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // ── Banner gacha ────────────────────────────────────────────────────────────────────
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BannerGacha(mengisi = mengisi, meledak = meledak, onPukul = suara::pukul, warnaLedak = warnaLedak)
                Spacer(Modifier.height(14.dp))
                val bebas = data.takTerbatas
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TombolTarik("Summon 1x", false, data.hargaTarik, bebas, (bebas || data.saldo >= data.hargaTarik) && !sibuk, Modifier.weight(1f)) { tarik(1) }
                    TombolTarik("Summon 10x", true, data.hargaTarik10, bebas, (bebas || data.saldo >= data.hargaTarik10) && !sibuk, Modifier.weight(1f)) { tarik(10) }
                }
                if (!bebas && data.saldo < data.hargaTarik) {
                    Text(
                        "⚡ Kyrstal tidak cukup (butuh minimal ${data.hargaTarik}).",
                        color = Color(0xFFFFD98A),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .background(Color(0xFF3A2A0E), RoundedCornerShape(50))
                            .border(1.dp, Color(0xFFB7832F), RoundedCornerShape(50))
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
                Row(Modifier.padding(top = 6.dp)) {
                    TautanKecil("Info peluang") { bukaInfo = true }
                    TautanKecil(if (senyap) "Suara: mati" else "Suara: nyala") { senyap = !senyap; suara.senyap = senyap }
                }
                pesan?.let {
                    Text(it, color = KyoraPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // ── Koleksi ─────────────────────────────────────────────────────────────────────────
        item {
            val jumlah = data.kolam.count { it.dimiliki }
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Koleksi Border", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "$jumlah",
                        color = Color(0xFF67E8F9),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.background(Color(0x3367E8F9), RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    TautanKecil("Refresh") { muatUlang++ }
                }
                IsiKoleksiBorder(muatUlang) { info = info?.copy(terpasang = it) }
            }
        }
    }

    if (bukaInfo && data != null) {
        PopupKristal(judul = "Info Peluang", onTutup = { bukaInfo = false }) {
            data.peluang.sortedByDescending { it.raritas.ordinal }.forEach { p ->
                val warna = warnaRaritas(p.raritas)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .background(Brush.horizontalGradient(listOf(warna.copy(alpha = 0.32f), warna.copy(alpha = 0.06f))), RoundedCornerShape(14.dp))
                        .border(1.dp, warna.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(p.raritas.label, color = warna, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Text("${persen(p.persen)}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }
            Text(
                "Epik atau lebih dijamin tiap ${data.pityMaks} tarikan (sisa ${data.pitySisa}).\n" +
                    "Border kembar diganti +${data.peluang.firstOrNull()?.kembali ?: 50} Kyrstal; " +
                    "sekali summon 10x maksimal +${data.peluang.firstOrNull()?.kembali10 ?: 150}.\n" +
                    "Kyrstal didapat ${data.perLevel} tiap naik level, dan ${data.premiumPerHari} per hari paket Premium.",
                color = Color(0xFFC9C4F0),
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            TombolPopup("Lihat Premium") { bukaInfo = false; onOpenPremium() }
        }
    }

    hasil?.let { r ->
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
        PopupKristal(judul = "Hasil Tambang", onTutup = { hasil = null }) {
            val kolom = if (r.hasil.size == 1) 1 else 3
            r.hasil.take(terbuka).chunked(kolom).forEach { baris ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    baris.forEach { h -> KartuHasil(h, besar = kolom == 1, Modifier.weight(1f)) }
                    repeat(kolom - baris.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Text(
                "Border baru otomatis masuk ke Pengaturan profil",
                color = Color(0xFFC9C4F0),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            TombolPopup("Oke") { hasil = null }
        }
    }
}

/** Popup bergaya kristal: bingkai gradasi, judul emas, isi bisa digulir. */
@Composable
private fun PopupKristal(judul: String, onTutup: () -> Unit, isi: @Composable () -> Unit) {
    Dialog(onDismissRequest = onTutup) {
        val muncul = remember { Animatable(0.8f) }
        LaunchedEffect(Unit) { muncul.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 350f)) }
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = muncul.value; scaleY = muncul.value }
                .background(Brush.verticalGradient(listOf(Color(0xFF35176B), Color(0xFF17113A), Color(0xFF0B0920))), RoundedCornerShape(28.dp))
                .border(2.dp, Brush.linearGradient(listOf(Color(0xFFFFD166), Color(0xFF8B5CF6), Color(0xFF67E8F9))), RoundedCornerShape(28.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IkonKyrstal(46.dp)
            Text(
                judul.uppercase(),
                style = TextStyle(
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFFD166))),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                ),
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            Column(
                Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { isi() }
        }
    }
}

@Composable
private fun TombolPopup(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFFDB2777))), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold) }
}

/** Kartu satu hasil tambang, berwarna sesuai tingkatnya. */
@Composable
private fun KartuHasil(h: HasilTarik, besar: Boolean, modifier: Modifier) {
    val warna = warnaRaritas(h.raritas)
    val muncul = remember { Animatable(0f) }
    LaunchedEffect(Unit) { muncul.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
    Column(
        modifier
            .graphicsLayer { scaleX = muncul.value; scaleY = muncul.value; rotationY = (1f - muncul.value) * 90f }
            .background(Brush.verticalGradient(listOf(warna.copy(alpha = 0.45f), Color(0xFF120E2E))), RoundedCornerShape(16.dp))
            .border(1.5.dp, warna, RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(if (besar) 150.dp else 62.dp), contentAlignment = Alignment.Center) {
            PratinjauBorder(h.id, if (besar) 92.dp else 38.dp)
        }
        Text(namaBorder(h.id), color = Color.White, fontSize = if (besar) 18.sp else 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(h.raritas.label, color = warna, fontSize = if (besar) 12.sp else 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (h.baru) "BARU" else if (h.kembali > 0) "+${h.kembali}" else "Kembar",
                color = if (h.baru) Color(0xFFFFD166) else Color(0xFFC9C4F0),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
            )
            if (!h.baru && h.kembali > 0) IkonKyrstal(14.dp)
        }
    }
}

@Composable
private fun TautanKecil(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = KyoraPrimary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun TombolTarik(label: String, emas: Boolean, harga: Int, bebas: Boolean, aktif: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val kilap by rememberInfiniteTransition(label = "tombol").animateFloat(
        -1f, 2f, infiniteRepeatable(tween(2_600, easing = LinearEasing)), label = "kilap",
    )
    val warna = if (emas) listOf(Color(0xFFFFE08A), Color(0xFFF59E0B), Color(0xFFD9480F))
    else listOf(Color(0xFF8B7CFF), Color(0xFF6D28D9), Color(0xFF3B1583))
    val teks = if (emas) Color(0xFF3A1600) else Color.White
    Column(
        modifier
            .alpha(if (aktif) 1f else 0.45f)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(warna))
            .drawWithContent {
                drawContent()
                val x = size.width * kilap
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
                        Offset(x, 0f), Offset(x + size.width * 0.35f, size.height),
                    ),
                )
            }
            .border(1.5.dp, if (emas) Color(0xFFFFF1C2) else Color(0xFFB9ADFF), RoundedCornerShape(18.dp))
            .clickable(enabled = aktif, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label.uppercase(), color = teks, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Spacer(Modifier.height(5.dp))
        Row(
            Modifier.background(Color(0x66000000), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IkonKyrstal(16.dp)
            Spacer(Modifier.width(4.dp))
            Text(if (bebas) "Gratis" else if (harga >= 1000 && harga % 1000 == 0) "${harga / 1000}K" else formatAngka(harga.toLong()), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Foto profil sendiri dengan border [id] terpasang — dipakai sebagai pratinjau. */
@Composable
internal fun PratinjauBorder(id: String, ukuran: Dp) {
    val user = KyoraApplication.repo.currentUser
    UserAvatar(user?.avatarUrl, user?.displayName ?: "Kamu", ukuran, Modifier, id, "")
}

