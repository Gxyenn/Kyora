package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.kyora.app.ui.components.hexWarna
import com.kyora.app.ui.components.kodeImortal
import com.kyora.app.ui.components.warnaKustomDari
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.KyrstalInfo
import com.kyora.app.ui.components.namaBingkai
import com.kyora.app.ui.components.kilapAnime
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import kotlinx.coroutines.launch

/**
 * Border hasil gacha milik sendiri. [bisaAtur] (Edit Profil): ketuk untuk memasang/melepas dan atur
 * warna Imortal. Tanpa itu (Toko Kyrstal) koleksi hanya ditampilkan.
 */
@Composable
internal fun IsiKoleksiBorder(
    muatUlang: Int = 0,
    bisaAtur: Boolean = false,
    /** Bingkai yang sedang terpasang menurut pemanggil; `null` = pakai jawaban server. */
    kodeAktif: String? = null,
    onDipasang: (String) -> Unit = {},
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<KyrstalInfo?>(null) }
    var terpasang by remember { mutableStateOf("") }
    var pesan by remember { mutableStateOf<String?>("Memuat…") }
    var sibuk by remember { mutableStateOf(false) }
    // Warna kustom Imortal (4 slot). Bawaan = warna katalog; terisi dari bingkai terpasang bila ada.
    val bawaanImortal = remember { com.kyora.app.ui.components.KatalogBorderGacha.cari(ID_IMORTAL)?.warna.orEmpty() }
    var warnaImortal by remember { mutableStateOf(bawaanImortal) }

    LaunchedEffect(muatUlang) {
        repo.cloud.kyrstalInfo()
            .onSuccess {
                info = it; terpasang = it.terpasang; pesan = null
                warnaKustomDari(it.terpasang)?.let { w -> warnaImortal = w }
            }
            .onFailure { pesan = it.message ?: "Tidak bisa memuat border" }
    }

    // Paling langka di atas. Pratinjau digambar diam dan ditampilkan bertahap supaya koleksi
    // yang besar (ratusan border) tetap ringan.
    val punya = info?.kolam?.filter { it.dimiliki }?.sortedByDescending { it.raritas.ordinal }.orEmpty()
    var tampil by remember { mutableStateOf(30) }
    if (info != null && punya.isEmpty()) {
        Text("Belum ada border. Summon untuk mengoleksi border.", color = KyoraMutedForeground, fontSize = 12.sp)
    }
    LaunchedEffect(kodeAktif) { kodeAktif?.let { terpasang = it } }
    if (!bisaAtur && punya.isNotEmpty()) {
        Text(
            "Pasang border dan atur warnanya lewat Edit Profil.",
            color = KyoraMutedForeground,
            fontSize = 11.5.sp,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
    // Editor warna di atas daftar supaya tidak tenggelam di bawah koleksi yang panjang.
    if (bisaAtur && punya.any { it.id == ID_IMORTAL }) {
        EditorWarnaImortal(
            warna = warnaImortal,
            bawaan = bawaanImortal,
            sibuk = sibuk,
            onUbah = { warnaImortal = it },
            onSimpan = { hex ->
                sibuk = true
                scope.launch {
                    repo.pasangBorder(ID_IMORTAL, hex)
                        .onSuccess {
                            val kode = if (hex != null) "$ID_IMORTAL,w=${hex.joinToString("-")}" else ID_IMORTAL
                            terpasang = kode; pesan = null; onDipasang(kode)
                        }
                        .onFailure { pesan = it.message ?: "Gagal menyimpan warna" }
                    sibuk = false
                }
            },
        )
        Spacer(Modifier.height(10.dp))
    }
    Column(Modifier.fillMaxWidth()) {
        punya.take(tampil).chunked(3).forEach { baris ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                baris.forEach { b ->
                    val dipakai = terpasang.substringBefore(',') == b.id
                    Column(
                        Modifier
                            .weight(1f)
                            .then(if (dipakai) Modifier.kilapAnime(16.dp) else Modifier)
                            .background(if (dipakai) KyoraPrimary.copy(alpha = 0.22f) else KyoraSecondary, RoundedCornerShape(16.dp))
                            .clickable(enabled = bisaAtur && !sibuk) {
                                sibuk = true
                                val tujuan = if (dipakai) "" else b.id
                                // Imortal dipasang bersama warna kustomnya (bila diubah dari bawaan).
                                val hex = if (tujuan == ID_IMORTAL && warnaImortal != bawaanImortal) warnaImortal.map { hexWarna(it) } else null
                                val kode = if (hex != null) "$tujuan,w=${hex.joinToString("-")}" else tujuan
                                scope.launch {
                                    repo.pasangBorder(tujuan, hex)
                                        .onSuccess { terpasang = kode; pesan = null; onDipasang(kode) }
                                        .onFailure { pesan = it.message ?: "Gagal memasang border" }
                                    sibuk = false
                                }
                            }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.height(64.dp), contentAlignment = Alignment.Center) { PratinjauBorder(b.id, 40.dp, animasi = false) }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            namaBingkai(b.id),
                            color = KyoraForeground,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                        Text(b.raritas.label, color = warnaTingkat(b.raritas), fontSize = 9.5.sp, maxLines = 1)
                    }
                }
                repeat(3 - baris.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    if (punya.size > tampil) {
        Text(
            "Tampilkan lebih banyak (${punya.size - tampil})",
            color = KyoraPrimary,
            fontSize = 12.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().clickable { tampil += 30 }.padding(vertical = 10.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
    pesan?.let { Text(it, color = KyoraMutedForeground, fontSize = 12.sp) }
}

private const val ID_IMORTAL = "gi001"

private val LABEL_WARNA = listOf("Inti cahaya", "Sayap tengah", "Sayap luar", "Kilau")
private val PALET_WARNA: List<Color> = listOf(
    0xFFFFFF, 0xFDE68A, 0xFBBF24, 0xFB923C, 0xF87171, 0xF472B6, 0xE879F9, 0xA78BFA,
    0x818CF8, 0x60A5FA, 0x7DD3FC, 0x22D3EE, 0x34D399, 0x86EFAC, 0xA3E635, 0x94A3B8,
).map { Color(0xFF000000L or it.toLong()) }

/** Atur warna border Imortal: empat slot (inti, sayap tengah, sayap luar, kilau) + pratinjau berbunyi. */
@Composable
private fun EditorWarnaImortal(
    warna: List<Color>,
    bawaan: List<Color>,
    sibuk: Boolean,
    onUbah: (List<Color>) -> Unit,
    onSimpan: (List<String>?) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .background(KyoraSecondary, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Warna Dewa Angin Abadi", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
            PratinjauBorder(kodeImortal(ID_IMORTAL, warna), 64.dp)
        }
        warna.forEachIndexed { slot, terpilih ->
            Text(LABEL_WARNA.getOrElse(slot) { "Warna ${slot + 1}" }, color = KyoraMutedForeground, fontSize = 11.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PALET_WARNA.forEach { c ->
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(c)
                            .then(if (c == terpilih) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
                            .clickable { onUbah(warna.toMutableList().also { it[slot] = c }) },
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Simpan & pasang",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .background(KyoraPrimary, RoundedCornerShape(12.dp))
                    .clickable(enabled = !sibuk) { onSimpan(if (warna == bawaan) null else warna.map { hexWarna(it) }) }
                    .padding(vertical = 10.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                "Setel ulang",
                color = KyoraForeground,
                fontSize = 12.sp,
                modifier = Modifier
                    .background(KyoraPrimary.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                    .clickable(enabled = !sibuk) { onUbah(bawaan) }
                    .padding(vertical = 10.dp, horizontal = 14.dp),
            )
        }
    }
}

private fun warnaTingkat(r: com.kyora.app.data.RaritasBorder): androidx.compose.ui.graphics.Color = when (r) {
    com.kyora.app.data.RaritasBorder.BASIC -> androidx.compose.ui.graphics.Color(0xFF9CA3C7)
    com.kyora.app.data.RaritasBorder.LANGKA -> androidx.compose.ui.graphics.Color(0xFF4ADE80)
    com.kyora.app.data.RaritasBorder.SUPER_LANGKA -> androidx.compose.ui.graphics.Color(0xFF5EA8FF)
    com.kyora.app.data.RaritasBorder.EPIK -> androidx.compose.ui.graphics.Color(0xFFB06BFF)
    com.kyora.app.data.RaritasBorder.LEGENDARIS -> androidx.compose.ui.graphics.Color(0xFFFFC53D)
    com.kyora.app.data.RaritasBorder.MYTHIC -> androidx.compose.ui.graphics.Color(0xFFFF4D6D)
    com.kyora.app.data.RaritasBorder.IMORTAL -> androidx.compose.ui.graphics.Color(0xFF7DF9FF)
}
