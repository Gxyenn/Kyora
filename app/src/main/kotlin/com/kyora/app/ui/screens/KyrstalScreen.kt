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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
        scope.launch {
            repo.cloud.kyrstalGacha(jumlah)
                .onSuccess { r ->
                    hasil = r
                    info = info?.copy(saldo = r.saldo, pitySisa = r.pitySisa)
                    muatUlang++ // segarkan koleksi
                }
                .onFailure { pesan = it.message ?: "Gagal menarik gacha" }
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

        // ── Gacha ───────────────────────────────────────────────────────────────────────────
        item {
            KartuKyrstal {
                Text("Gacha Border", color = KyoraForeground, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Tarik border untuk bingkai foto profilmu. Epik atau lebih dijamin tiap ${data.pityMaks} tarikan " +
                        "(sisa ${data.pitySisa}). Border kembar dikembalikan sebagian jadi Kyrstal.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TombolTarik("Tarik x1", data.hargaTarik, data.saldo >= data.hargaTarik && !sibuk, Modifier.weight(1f)) { tarik(1) }
                    TombolTarik("Tarik x10", data.hargaTarik10, data.saldo >= data.hargaTarik10 && !sibuk, Modifier.weight(1f)) { tarik(10) }
                }
                pesan?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = KyoraPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // ── Tingkat & peluang (bisa dipratinjau) ─────────────────────────────────────────────
        item {
            KartuKyrstal {
                Text("Tingkat & Peluang", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text("Ketuk border mana pun untuk melihat pratinjaunya.", color = KyoraMutedForeground, fontSize = 11.5.sp)
                data.peluang.sortedByDescending { it.raritas.ordinal }.forEach { p ->
                    val isi = data.kolam.filter { it.raritas == p.raritas }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(p.raritas.label, color = warnaRaritas(p.raritas), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        Text("${persen(p.persen)}% · ${isi.size} border", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp)) {
                        isi.forEach { b ->
                            Box(
                                Modifier.width(60.dp).height(66.dp).clickable { previewId = b.id },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.alpha(if (b.dimiliki) 1f else 0.45f)) { PratinjauBorder(b.id, 32.dp) }
                            }
                        }
                    }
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
                        previewId = b.id
                    }
                }
                repeat(3 - baris.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

    previewId?.let { id ->
        val b = data?.kolam?.firstOrNull { it.id == id }
        val p = data?.peluang?.firstOrNull { it.raritas == b?.raritas }
        if (data != null && b != null && p != null) {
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
                        if (b.dimiliki) "Kamu punya x${b.jumlah}. Kembar jadi +${p.kembali} Kyrstal"
                        else "Belum dimiliki. Kembar nanti jadi +${p.kembali} Kyrstal",
                        color = KyoraMutedForeground, fontSize = 12.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .alpha(if (sibuk) 0.5f else 1f)
                            .background(KyoraAksiIsi, RoundedCornerShape(14.dp))
                            .clickable(enabled = !sibuk) {
                                if (b.dimiliki) pasang(if (dipakai) "" else id) else previewId = null
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            when {
                                !b.dimiliki -> "Tarik di Gacha"
                                dipakai -> "Lepas Border"
                                else -> "Pasang Border"
                            },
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
            r.hasil.forEach { h ->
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
        Box(Modifier.height(72.dp).fillMaxWidth().alpha(if (b.dimiliki) 1f else 0.3f), contentAlignment = Alignment.Center) {
            PratinjauBorder(b.id, 46.dp)
        }
        Text(namaBorder(b.id), color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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
