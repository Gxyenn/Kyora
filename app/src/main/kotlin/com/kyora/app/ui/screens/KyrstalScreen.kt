package com.kyora.app.ui.screens

import androidx.activity.compose.BackHandler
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
import com.kyora.app.data.KyrstalInfo
import com.kyora.app.data.RaritasBorder
import com.kyora.app.ui.components.BannerGacha
import com.kyora.app.ui.components.GayaBingkaiAvatar
import com.kyora.app.ui.components.IkonKyrstal
import com.kyora.app.ui.components.KapsulKyrstal
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.SuaraGacha
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.formatAngka
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.theme.KyoraAksiIsi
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
    val context = LocalContext.current
    val suara = remember { SuaraGacha(context) }
    var senyap by remember { mutableStateOf(suara.senyap) }
    DisposableEffect(Unit) { onDispose { suara.lepas() } }

    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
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
                    meledak = true
                    suara.ledakan()
                    delay(600)
                    hasil = r
                    info = info?.copy(saldo = r.saldo, pitySisa = r.pitySisa)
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
                title = "Toko Kyrstal",
                ringkas = true,
                onBack = onBack,
                actions = { if (data != null) KapsulKyrstal(data.saldo, takTerbatas = data.takTerbatas) },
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
                BannerGacha(mengisi = mengisi, meledak = meledak, onPukul = suara::pukul)
                Spacer(Modifier.height(14.dp))
                val bebas = data.takTerbatas
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TombolTarik("Tarik x1", data.hargaTarik, bebas, (bebas || data.saldo >= data.hargaTarik) && !sibuk, Modifier.weight(1f)) { tarik(1) }
                    TombolTarik("Tarik x10", data.hargaTarik10, bebas, (bebas || data.saldo >= data.hargaTarik10) && !sibuk, Modifier.weight(1f)) { tarik(10) }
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
    }

    if (bukaInfo && data != null) {
        KyoraSheet(onDismiss = { bukaInfo = false }, permukaanKaca = true) {
            SheetHeader(title = "Info peluang", subtitle = "Epik atau lebih dijamin tiap ${data.pityMaks} tarikan (sisa ${data.pitySisa})")
            data.peluang.sortedBy { it.raritas.ordinal }.forEach { p ->
                Row(Modifier.padding(top = 8.dp)) {
                    Text(p.raritas.label, color = warnaRaritas(p.raritas), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Text("${persen(p.persen)}%", color = KyoraMutedForeground, fontSize = 12.sp)
                }
            }
            Text(
                "Border kembar diganti +${data.peluang.firstOrNull()?.kembali ?: 50} Kyrstal (x1) atau " +
                    "+${data.peluang.firstOrNull()?.kembali10 ?: 150} per border (x10).\n" +
                    "Kyrstal didapat ${data.perLevel} tiap naik level, dan ${data.premiumPerHari} per hari paket Premium.",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            TautanKecil("Lihat Premium") { bukaInfo = false; onOpenPremium() }
        }
    }

    hasil?.let { r ->
        KyoraSheet(onDismiss = { hasil = null }, permukaanKaca = true, tinggiMaks = 0.7f) {
            SheetHeader(title = "Hasil Tambang", subtitle = "Border baru otomatis masuk ke Pengaturan profil")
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
                val muncul = remember(r) { Animatable(0f) }
                LaunchedEffect(r) { muncul.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = 0.7f + 0.3f * muncul.value
                            scaleY = scaleX
                            translationX = (1f - muncul.value) * 160f
                        }
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PratinjauBorder(h.id, 44.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(namaBorder(h.id), color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(h.raritas.label, color = warnaRaritas(h.raritas), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        if (h.baru) "BARU" else if (h.kembali > 0) "+${h.kembali}" else "Kembar",
                        color = if (h.baru) KyoraPrimary else KyoraMutedForeground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (!h.baru && h.kembali > 0) {
                        Spacer(Modifier.width(4.dp))
                        IkonKyrstal(14.dp)
                    }
                }
            }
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
private fun TombolTarik(label: String, harga: Int, bebas: Boolean, aktif: Boolean, modifier: Modifier, onClick: () -> Unit) {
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
            Text(if (bebas) "Gratis" else formatAngka(harga.toLong()), color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Foto profil sendiri dengan border [id] terpasang — dipakai sebagai pratinjau. */
@Composable
internal fun PratinjauBorder(id: String, ukuran: Dp) {
    val user = KyoraApplication.repo.currentUser
    UserAvatar(user?.avatarUrl, user?.displayName ?: "Kamu", ukuran, Modifier, id, "")
}

