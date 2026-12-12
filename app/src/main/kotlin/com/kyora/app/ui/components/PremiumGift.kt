package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.StatusGift
import com.kyora.app.data.hariBersih
import com.kyora.app.ui.theme.KacaDialog
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Tombol kecil pembuka gift/giveaway. Tampil hanya untuk akun yang punya sisa masa Premium. */
@Composable
fun TombolGift(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val sampai = KyoraApplication.repo.currentUser?.premiumUntil ?: 0L
    if (sampai <= System.currentTimeMillis()) return
    Text(
        label,
        color = KyoraPrimary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(KyoraPrimary.copy(alpha = 0.16f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

/** Kartu giveaway di chat global dan komentar. */
@Composable
fun KartuGiveaway(id: String, modifier: Modifier = Modifier) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var status by remember(id) { mutableStateOf<StatusGift?>(null) }
    var galat by remember(id) { mutableStateOf<String?>(null) }
    var mengklaim by remember(id) { mutableStateOf(false) }

    LaunchedEffect(id) {
        while (true) {
            repo.cloud.statusGift(id).onSuccess { status = it }
            val s = status
            if (s != null && (s.ended || s.claimed >= s.slots)) break
            delay(15_000)
        }
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KyoraCard)
            .padding(14.dp),
    ) {
        Text("Giveaway Premium", color = KyoraPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        val s = status
        if (s == null) {
            Text("Memuat…", color = KyoraMutedForeground, fontSize = 11.sp)
            return@Column
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "${hariBersih(s.days, s.taxHours)} hari untuk ${s.slots} orang",
            color = KyoraForeground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Text("${s.claimed}/${s.slots} sudah diklaim", color = KyoraMutedForeground, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        val keterangan = when {
            s.mine -> "Sudah kamu klaim"
            s.own -> "Giveaway milikmu"
            s.claimed >= s.slots -> "Kuota habis"
            s.ended -> "Sudah berakhir"
            else -> null
        }
        if (keterangan != null) {
            Text(keterangan, color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        } else {
            Text(
                if (mengklaim) "Mengklaim…" else "Klaim",
                color = KyoraForeground,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                    .clickable(enabled = !mengklaim) {
                        mengklaim = true
                        galat = null
                        scope.launch {
                            repo.cloud.klaimGift(id)
                                .onSuccess { repo.pastikanSesi(paksa = true) }
                                .onFailure { galat = it.message }
                            repo.cloud.statusGift(id).onSuccess { status = it }
                            mengklaim = false
                        }
                    }
                    .padding(horizontal = 22.dp, vertical = 8.dp),
            )
        }
        galat?.let { Text(it, color = KyoraRose, fontSize = 11.sp) }
    }
}

/**
 * Dialog gift. [keUserId] terisi = gift ke satu orang; kosong = giveaway di [room] atau komentar
 * [episodeSlug].
 */
@Composable
fun DialogGift(
    onTutup: () -> Unit,
    keUserId: String = "",
    keNama: String = "",
    room: String = "",
    episodeSlug: String = "",
    animeSlug: String = "",
    onTerkirim: () -> Unit = {},
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var hari by remember { mutableStateOf("10") }
    var orang by remember { mutableStateOf("5") }
    var mengirim by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    val langsung = keUserId.isNotBlank()
    val h = hari.toIntOrNull() ?: 0
    val n = if (langsung) 1 else orang.toIntOrNull() ?: 0
    val sisa = ((repo.currentUser?.premiumUntil ?: 0L) - System.currentTimeMillis())
        .coerceAtLeast(0L) / 86_400_000.0
    val sah = h in 1..365 && n in 1..50 && h.toLong() * n <= sisa

    AlertDialog(
        onDismissRequest = { if (!mengirim) onTutup() },
        containerColor = KacaDialog,
        title = {
            Text(
                if (langsung) "Gift Premium ke $keNama" else "Giveaway Premium",
                color = KyoraForeground,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column {
                IsianAngka("Hari per orang", hari, listOf(3, 7, 10, 15, 30)) { hari = it }
                if (!langsung) IsianAngka("Jumlah orang", orang, listOf(5, 10)) { orang = it }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (h > 0 && n > 0) {
                        "Dipotong ${h.toLong() * n} hari dari Premium-mu (sisa ${sisa.toInt()} hari). " +
                            "Tiap penerima dapat ${hariBersih(h)} hari (pajak 0,5 hari)."
                    } else "Isi jumlah hari dan orang.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                )
                if (!langsung) {
                    Text(
                        "Yang tidak diklaim dalam 7 hari kembali ke akunmu.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                    )
                }
                galat?.let { Text(it, color = KyoraRose, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = sah && !mengirim,
                onClick = {
                    mengirim = true
                    galat = null
                    scope.launch {
                        repo.cloud.kirimGift(h, n, keUserId, room, episodeSlug, animeSlug)
                            .onSuccess {
                                repo.pastikanSesi(paksa = true)
                                onTerkirim()
                                onTutup()
                            }
                            .onFailure { galat = it.message ?: "Gagal mengirim gift" }
                        mengirim = false
                    }
                },
            ) { Text(if (mengirim) "Mengirim…" else "Kirim") }
        },
        dismissButton = { TextButton(enabled = !mengirim, onClick = onTutup) { Text("Batal") } },
    )
}

@Composable
private fun IsianAngka(label: String, nilai: String, pilihan: List<Int>, onUbah: (String) -> Unit) {
    OutlinedTextField(
        value = nilai,
        onValueChange = { onUbah(it.filter(Char::isDigit).take(3)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        pilihan.forEach { p ->
            Text(
                "$p",
                color = KyoraForeground,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (nilai == "$p") KyoraPrimary.copy(alpha = 0.3f) else KyoraCard)
                    .clickable { onUbah("$p") }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}
