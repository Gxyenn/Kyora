package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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

/** Border hasil gacha milik sendiri; ketuk untuk memasang, ketuk lagi untuk melepas. */
@Composable
internal fun IsiKoleksiBorder(muatUlang: Int = 0, onDipasang: (String) -> Unit) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<KyrstalInfo?>(null) }
    var terpasang by remember { mutableStateOf("") }
    var pesan by remember { mutableStateOf<String?>("Memuat…") }
    var sibuk by remember { mutableStateOf(false) }

    LaunchedEffect(muatUlang) {
        repo.cloud.kyrstalInfo()
            .onSuccess { info = it; terpasang = it.terpasang; pesan = null }
            .onFailure { pesan = it.message ?: "Tidak bisa memuat border" }
    }

    // Paling langka di atas. Pratinjau digambar diam dan ditampilkan bertahap supaya koleksi
    // yang besar (ratusan border) tetap ringan.
    val punya = info?.kolam?.filter { it.dimiliki }?.sortedByDescending { it.raritas.ordinal }.orEmpty()
    var tampil by remember { mutableStateOf(30) }
    if (info != null && punya.isEmpty()) {
        Text("Belum ada border. Summon untuk mengoleksi border.", color = KyoraMutedForeground, fontSize = 12.sp)
    }
    Column(Modifier.fillMaxWidth()) {
        punya.take(tampil).chunked(3).forEach { baris ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                baris.forEach { b ->
                    val dipakai = terpasang == b.id
                    Column(
                        Modifier
                            .weight(1f)
                            .then(if (dipakai) Modifier.kilapAnime(16.dp) else Modifier)
                            .background(if (dipakai) KyoraPrimary.copy(alpha = 0.22f) else KyoraSecondary, RoundedCornerShape(16.dp))
                            .clickable(enabled = !sibuk) {
                                sibuk = true
                                val tujuan = if (dipakai) "" else b.id
                                scope.launch {
                                    repo.pasangBorder(tujuan)
                                        .onSuccess { terpasang = tujuan; pesan = null; onDipasang(tujuan) }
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

private fun warnaTingkat(r: com.kyora.app.data.RaritasBorder): androidx.compose.ui.graphics.Color = when (r) {
    com.kyora.app.data.RaritasBorder.BASIC -> androidx.compose.ui.graphics.Color(0xFF9CA3C7)
    com.kyora.app.data.RaritasBorder.LANGKA -> androidx.compose.ui.graphics.Color(0xFF4ADE80)
    com.kyora.app.data.RaritasBorder.SUPER_LANGKA -> androidx.compose.ui.graphics.Color(0xFF5EA8FF)
    com.kyora.app.data.RaritasBorder.EPIK -> androidx.compose.ui.graphics.Color(0xFFB06BFF)
    com.kyora.app.data.RaritasBorder.LEGENDARIS -> androidx.compose.ui.graphics.Color(0xFFFFC53D)
    com.kyora.app.data.RaritasBorder.MYTHIC -> androidx.compose.ui.graphics.Color(0xFFFF4D6D)
    com.kyora.app.data.RaritasBorder.IMORTAL -> androidx.compose.ui.graphics.Color(0xFF7DF9FF)
}
