package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.warnaAksen

/**
 * **Sheet pemilih gaya badge admin** — khusus Developer.
 *
 * Pola sama dengan gaya tag Developer: pilih **warna**, **bentuk**, dan **ikon** secara terpisah,
 * lalu gabungannya disimpan sebagai satu kode (`warna.bentuk.ikon`). Pratinjau di bagian atas
 * selalu memperlihatkan hasil gabungan yang sedang dipilih.
 */
@Composable
fun KyoraBadgeStyleSheet(
    gayaAwal: String,
    onDismiss: () -> Unit,
    onSimpan: (String) -> Unit,
) {
    val awal = gayaTagAdmin(gayaAwal)
    var warna by remember { mutableStateOf(awal.warna) }
    var bentuk by remember { mutableStateOf(awal.bentuk) }
    var ikon by remember { mutableStateOf(awal.ikon) }
    var tema by remember { mutableStateOf(awal.tema) }
    val gaya = GayaTagDev(warna, bentuk, ikon, tema)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.kyora.app.ui.theme.KacaDialog,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Gaya Badge Admin", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Pratinjau hidup
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF000000))
                        .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(16.dp))
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TagDevBanner(style = gaya, teks = "ADMIN", fontSize = 10f)
                }

                Spacer(Modifier.height(14.dp))
                LabelKecil("Tema")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TEMA_TAG_DEV) { t ->
                        val pilihan = t.takeIf { it.warna.isNotEmpty() }
                        TagDevBanner(
                            style = gaya.copy(tema = pilihan),
                            teks = t.nama.uppercase(),
                            animasi = false,
                            modifier = Modifier
                                .alpha(if (pilihan == tema) 1f else 0.55f)
                                .clickable { tema = pilihan },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                LabelKecil("Warna")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WARNA_TAG_DEV) { w ->
                        val terpilih = w.id == warna.id
                        Box(
                            Modifier
                                .size_36()
                                .clip(RoundedCornerShape(50))
                                .background(w.warna)
                                .border(
                                    2.dp,
                                    if (terpilih) Color.White else Color.Transparent,
                                    RoundedCornerShape(50),
                                )
                                .clickable { warna = w; tema = null },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                LabelKecil("Bentuk")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BENTUK_TAG_DEV) { b ->
                        val terpilih = b.id == bentuk.id
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (terpilih) warnaAksen().copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.05f),
                                )
                                .border(
                                    1.dp,
                                    if (terpilih) warnaAksen() else Color.White.copy(alpha = 0.1f),
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { bentuk = b }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(b.nama, color = KyoraForeground, fontSize = 10.5.sp, fontWeight = if (terpilih) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                LabelKecil("Ikon")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IKON_TAG_DEV) { i ->
                        val terpilih = i.id == ikon.id
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (terpilih) warnaAksen().copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.05f),
                                )
                                .border(
                                    1.dp,
                                    if (terpilih) warnaAksen() else Color.White.copy(alpha = 0.1f),
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { ikon = i }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(i.nama, color = KyoraForeground, fontSize = 10.5.sp, fontWeight = if (terpilih) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSimpan(gaya.kode) }) {
                Text("Simpan", color = warnaAksen(), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = KyoraMutedForeground) }
        },
    )
}

@Composable
private fun LabelKecil(teks: String) {
    Text(teks, color = KyoraMutedForeground, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
}

/** Ukuran tetap 36.dp untuk bulatan warna. */
private fun Modifier.size_36(): Modifier =
    this.then(Modifier.padding(0.dp)).width(36.dp).height(36.dp)
