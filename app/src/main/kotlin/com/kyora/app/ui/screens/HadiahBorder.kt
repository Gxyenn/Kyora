package com.kyora.app.ui.screens

import com.kyora.app.ui.components.permukaanPopup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyora.app.data.KyrstalInfo
import com.kyora.app.data.RaritasBorder
import com.kyora.app.ui.components.BorderGacha
import com.kyora.app.ui.components.KatalogBorderGacha
import com.kyora.app.ui.components.SuaraGacha
import com.kyora.app.ui.theme.KyoraMutedForeground

/** Daftar semua Border yang bisa didapat dari gacha, per tingkat, lengkap dengan pratinjau. */
@Composable
internal fun DaftarHadiahBorder(info: KyrstalInfo, suara: SuaraGacha, onTutup: () -> Unit) {
    // Hanya tingkat yang benar-benar punya Border yang ditampilkan; tingkat kosong tidak diadakan.
    val tingkatAda = remember { RaritasBorder.entries.reversed().filter { KatalogBorderGacha.tingkat(it).isNotEmpty() } }
    var tingkat by remember { mutableStateOf(tingkatAda.firstOrNull() ?: RaritasBorder.IMORTAL) }
    var lihat by remember { mutableStateOf<BorderGacha?>(null) }
    val daftar = remember(tingkat) { KatalogBorderGacha.tingkat(tingkat) }
    val peluang = info.peluang.firstOrNull { it.raritas == tingkat }?.persen ?: 0.0
    val punya = remember(info) { info.kolam.filter { it.dimiliki }.map { it.id }.toSet() }

    Dialog(onDismissRequest = onTutup, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF100F18)).statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Hadiah Gacha", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                Text(
                    "Tutup",
                    color = Color(0xFFADA6FF),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onTutup).padding(8.dp),
                )
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tingkatAda.forEach { r ->
                    val pilih = r == tingkat
                    Text(
                        r.label,
                        color = if (pilih) Color.White else warnaRaritas(r),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .background(warnaRaritas(r).copy(alpha = if (pilih) 0.45f else 0.12f), RoundedCornerShape(50))
                            .clickable { tingkat = r }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Text(
                "${daftar.size} Border · peluang tingkat ${persen(peluang)}% per tarikan · ketuk untuk pratinjau",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                modifier = Modifier.padding(16.dp, 10.dp),
            )
            // key: posisi gulir kembali ke atas saat ganti tingkat.
            key(tingkat) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(daftar, key = { it.id }) { b ->
                        Column(
                            Modifier
                                .background(warnaRaritas(b.raritas).copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                .clickable { lihat = b }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.height(if (b.tingkatEfek > 0) 112.dp else 68.dp), contentAlignment = Alignment.Center) {
                                PratinjauBorder(b.id, 40.dp, animasi = false)
                            }
                            Text(b.nama, color = Color.White, fontSize = 11.sp, maxLines = 1)
                            if (b.id in punya) Text("Dimiliki", color = warnaRaritas(b.raritas), fontSize = 9.5.sp)
                        }
                    }
                }
            }
        }
    }

    lihat?.let { b ->
        // Pratinjau memakai bunyi kibasan yang SAMA dengan di chat/profil (lewat KoordinatorKepak);
        // tanpa desir angin tambahan agar suaranya persis seperti aslinya.
        Dialog(onDismissRequest = { lihat = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .permukaanPopup()
                    .clickable { lihat = null }
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                    PratinjauBorder(b.id, 110.dp)
                }
                Text(b.nama, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Text(b.raritas.label, color = warnaRaritas(b.raritas), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Ketuk untuk menutup", color = KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}
