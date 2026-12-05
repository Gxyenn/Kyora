package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.launch

/**
 * **Panel Filter Kata Chat Global** — komponen bersama untuk Panel Admin dan Panel Developer.
 *
 * Keduanya bisa mengatur hal yang sama (admin lewat Panel Admin, Developer lewat Panel
 * Developer) karena server menerima perubahan `chat_filter` dari Developer DAN admin.
 * Panel ini:
 *   • saklar nyala/matikan saringan,
 *   • daftar **kata bawaan server** — tiap kata bisa dimatikan dengan mengetuknya,
 *   • daftar **kata tambahan** — bisa ditambah dan dihapus bebas,
 *   • tombol simpan yang menulis pengaturan `chat_filter` ke backend.
 *
 * Semua beban (memuat, menyimpan, catatan) ada di sini, jadi layar pemanggil cukup
 * menaruh `FilterKataPanel()` tanpa mengurus statusnya.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterKataPanel() {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()

    var dimuat by remember { mutableStateOf(false) }
    var aktif by remember { mutableStateOf(true) }
    val tambahan = remember { mutableStateListOf<String>() }
    val matiBawaan = remember { mutableStateListOf<String>() }
    var bawaan by remember { mutableStateOf<List<String>>(emptyList()) }
    var kataBaru by remember { mutableStateOf("") }
    var sibuk by remember { mutableStateOf(false) }
    var catatan by remember { mutableStateOf<Pair<String, String>?>(null) } // (tipe, teks)

    // Muat sekali saat panel pertama kali tampil.
    LaunchedEffect(Unit) {
        val cfg = repo.refreshRemoteConfig()
        aktif = cfg.chatFilter.enabled
        tambahan.clear()
        tambahan.addAll(cfg.chatFilter.extraWords)
        matiBawaan.clear()
        matiBawaan.addAll(cfg.chatFilter.removedBase)
        bawaan = cfg.chatFilter.baseWords + cfg.chatFilter.baseWordsShort
        dimuat = true
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(KyoraCard)
            .border(1.dp, com.kyora.app.ui.theme.KyoraHairline, RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Text(
            "Saringan kata kasar",
            color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Pesan di Chat Global yang memuat kata terlarang ditolak sebelum terkirim. Ketuk kata " +
                "bawaan untuk mematikannya, tambahkan kata baru di bawah, lalu simpan.",
            color = KyoraMutedForeground, fontSize = 10.5.sp, lineHeight = 15.sp,
        )
        Spacer(Modifier.height(13.dp))

        // ── Saklar nyala/matikan ─────────────────────────────────────────────────────────
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (aktif) KyoraPrimary.copy(alpha = 0.10f)
                    else KyoraMutedForeground.copy(alpha = 0.08f),
                )
                .clickable(enabled = !sibuk) { aktif = !aktif }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                KyoraIcons.DeleteSweep, null,
                tint = if (aktif) KyoraPrimary else KyoraMutedForeground,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Filter " + if (aktif) "aktif" else "mati",
                    color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (aktif) "Kata terlarang ditolak saat dikirim."
                    else "Saringan tambahan dilewati — hati-hati.",
                    color = KyoraMutedForeground, fontSize = 9.5.sp,
                )
            }
            Text(
                if (aktif) "AKTIF" else "MATI",
                color = if (aktif) KyoraPrimary else KyoraMutedForeground,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        (if (aktif) KyoraPrimary else KyoraMutedForeground).copy(alpha = 0.16f),
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        Spacer(Modifier.height(13.dp))

        // ── Tambah kata baru ────────────────────────────────────────────────────────────
        Text(
            "Kata tambahan",
            color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(15.dp))
                    .background(KyoraPrimary.copy(alpha = 0.07f))
                    .border(1.dp, com.kyora.app.ui.theme.KyoraHairline, RoundedCornerShape(15.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                BasicTextField(
                    value = kataBaru,
                    onValueChange = { if (it.length <= 40) kataBaru = it },
                    singleLine = true,
                    textStyle = TextStyle(color = KyoraForeground, fontSize = 12.sp),
                    cursorBrush = SolidColor(KyoraPrimary),
                    decorationBox = { dalam ->
                        Box {
                            if (kataBaru.isBlank()) {
                                Text(
                                    "tulis kata, lalu tekan Tambah",
                                    color = KyoraMutedForeground, fontSize = 12.sp,
                                )
                            }
                            dalam()
                        }
                    },
                )
            }
            Spacer(Modifier.width(9.dp))
            Text(
                "Tambah",
                color = if (kataBaru.isNotBlank()) KyoraPrimary else KyoraMutedForeground,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(KyoraPrimary.copy(alpha = if (kataBaru.isNotBlank()) 0.14f else 0.06f))
                    .clickable(enabled = kataBaru.isNotBlank()) {
                        val kata = kataBaru.trim().lowercase()
                        if (kata.isNotBlank() && !tambahan.any { it.equals(kata, true) }) {
                            tambahan.add(kata)
                        }
                        kataBaru = ""
                    }
                    .padding(horizontal = 13.dp, vertical = 12.dp),
            )
        }

        if (tambahan.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tambahan.forEachIndexed { i, kata ->
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KyoraPrimary.copy(alpha = 0.14f))
                            .padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            kata,
                            color = KyoraForeground, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "✕",
                            color = KyoraRose, fontSize = 11.sp, fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clickable { tambahan.removeAt(i) }
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        // ── Kata bawaan server ──────────────────────────────────────────────────────────
        if (bawaan.isNotEmpty()) {
            Spacer(Modifier.height(13.dp))
            val nyala = bawaan.count { it !in matiBawaan }
            Text(
                "Kata bawaan — $nyala/${bawaan.size} aktif",
                color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "Dari server; ketuk untuk nyalakan/matikan. Kata yang mati tidak ikut menolak pesan.",
                color = KyoraMutedForeground, fontSize = 9.5.sp, lineHeight = 13.sp,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                bawaan.forEach { kata ->
                    val nyalaKata = kata !in matiBawaan
                    Text(
                        kata,
                        color = if (nyalaKata) KyoraPrimary else KyoraMutedForeground,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (nyalaKata) KyoraPrimary.copy(alpha = 0.13f)
                                else Color.Transparent,
                            )
                            .border(
                                1.dp,
                                (if (nyalaKata) KyoraPrimary else KyoraMutedForeground).copy(alpha = 0.35f),
                                RoundedCornerShape(50),
                            )
                            .clickable {
                                if (nyalaKata) matiBawaan.add(kata) else matiBawaan.remove(kata)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ── Simpan ──────────────────────────────────────────────────────────────────────
        catatan?.let { (tipe, teks) ->
            Text(
                teks,
                color = when (tipe) {
                    "sukses" -> Color(0xFF5BC26A)
                    "galat" -> KyoraRose
                    else -> KyoraMutedForeground
                },
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
        }
        Text(
            when {
                sibuk -> "Menyimpan…"
                !dimuat -> "Memuat pengaturan…"
                else -> "Simpan Pengaturan"
            },
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .background(
                    when {
                        sibuk || !dimuat -> KyoraPrimary.copy(alpha = 0.45f)
                        else -> KyoraPrimary
                    },
                )
                .clickable(enabled = !sibuk && dimuat) {
                    scope.launch {
                        sibuk = true
                        catatan = null
                        val isi = org.json.JSONObject()
                            .put("enabled", aktif)
                            .put("extra_words", org.json.JSONArray(tambahan.toList()))
                            .put("disabled_base", org.json.JSONArray(matiBawaan.toList()))
                        repo.saveSetting("chat_filter", isi)
                            .onSuccess {
                                catatan = "sukses" to (
                                    if (aktif) {
                                        "Tersimpan. Filter aktif — ${bawaan.count { it !in matiBawaan }} kata bawaan + " +
                                            "${tambahan.size} kata tambahan berlaku seketika."
                                    } else {
                                        "Tersimpan. Saringan tambahan dimatikan; kata bawaan yang tidak " +
                                            "dimatikan tetap berlaku."
                                    }
                                    )
                            }
                            .onFailure {
                                catatan = "galat" to (it.message ?: "Gagal menyimpan pengaturan")
                            }
                        sibuk = false
                    }
                }
                .padding(horizontal = 16.dp, vertical = 13.dp),
        )
        Spacer(Modifier.height(9.dp))
        Text(
            "Berlaku untuk semua room Chat Global seketika setelah disimpan. Pengaturan ini bisa " +
                "diubah admin dan Developer.",
            color = KyoraMutedForeground, fontSize = 9.5.sp, lineHeight = 13.sp,
        )
    }
}
