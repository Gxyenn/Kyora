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
import com.kyora.app.ui.components.GayaBingkaiAvatar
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

    val punya = info?.kolam?.filter { it.dimiliki }.orEmpty()
    if (info != null && punya.isEmpty()) {
        Text("Belum ada border. Summon untuk mengoleksi border.", color = KyoraMutedForeground, fontSize = 12.sp)
    }
    Column(Modifier.fillMaxWidth()) {
        punya.chunked(3).forEach { baris ->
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
                        Box(Modifier.height(64.dp), contentAlignment = Alignment.Center) { PratinjauBorder(b.id, 40.dp) }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            GayaBingkaiAvatar.entries.firstOrNull { it.id == b.id }?.nama ?: b.id,
                            color = KyoraForeground,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
                repeat(3 - baris.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    pesan?.let { Text(it, color = KyoraMutedForeground, fontSize = 12.sp) }
}
