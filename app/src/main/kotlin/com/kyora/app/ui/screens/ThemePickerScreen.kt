package com.kyora.app.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.Aksen
import com.kyora.app.ui.theme.EfekLatar
import com.kyora.app.ui.theme.GayaLatar
import com.kyora.app.ui.theme.KATALOG_AKSEN
import com.kyora.app.ui.theme.KATALOG_EFEK
import com.kyora.app.ui.theme.KATALOG_LATAR
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.StyleStore

/**
 * **Tema** — satu layar untuk seluruh tampilan aplikasi.
 *
 * Dulu pengaturan tampilan terpisah jadi dua tempat: "Gaya Aplikasi" (warna, latar, animasi) dan
 * "Gaya Obrolan" (tema latar percakapan). Pengguna harus menebak mana yang mengubah apa, dan dua
 * layar itu bisa saling menimpa. Sekarang semuanya di sini: pratinjau langsung di atas, lalu
 * warna, latar, dan animasi — satu daftar, satu tempat.
 *
 * Setiap ketukan langsung disimpan lewat [StyleStore.simpan], jadi tidak ada tombol "Simpan" yang
 * harus dicari, dan pratinjau di atas ikut berubah seketika.
 */
@Composable
fun ThemePickerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val akunId = KyoraApplication.repo.currentUser?.id
    val gaya = StyleStore.aktif.value

    fun ubah(baru: com.kyora.app.ui.theme.GayaAktif) = StyleStore.simpan(context, akunId, baru)

    Column(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground)
            .statusBarsPadding(),
    ) {
        // ── kepala ────────────────────────────────────────────────────────────────────
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    KyoraIcons.Close,
                    contentDescription = "Kembali",
                    tint = KyoraForeground,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Tema",
                    color = KyoraForeground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Warna, latar, dan animasi — satu tempat",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ── pratinjau hidup ───────────────────────────────────────────────────────
            item { Pratinjau(gaya.aksen, gaya.latar) }

            item {
                Judul("Warna")
            }
            items(KATALOG_AKSEN, key = { it.id }) { aksen ->
                BarisWarna(
                    aksen = aksen,
                    aktif = aksen.id == gaya.aksen.id,
                    onClick = { ubah(gaya.copy(aksen = aksen)) },
                )
            }

            item {
                Judul("Latar")
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KATALOG_LATAR.forEach { latar ->
                        PilihanKecil(
                            teks = latar.nama,
                            aktif = latar.id == gaya.latar.id,
                            onClick = { ubah(gaya.copy(latar = latar)) },
                        )
                    }
                }
            }

            item {
                Judul("Animasi latar")
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KATALOG_EFEK.chunked(2).forEach { baris ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            baris.forEach { efek ->
                                PilihanKecil(
                                    teks = efek.nama,
                                    aktif = efek.id == gaya.efek.id,
                                    onClick = { ubah(gaya.copy(efek = efek)) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Perubahan langsung tersimpan dan berlaku di seluruh aplikasi.",
                    color = KyoraMutedForeground.copy(alpha = 0.75f),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/* ---------------------------------------------------------------------------- bagian ---- */

/** Kartu pratinjau: memperlihatkan latar + warna aksen yang sedang aktif. */
@Composable
private fun Pratinjau(aksen: Aksen, latar: GayaLatar) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(aksen.glowTop).copy(alpha = 0.55f),
                        Color(0xFF0A0811),
                        Color(aksen.glowBottom).copy(alpha = 0.22f),
                    )
                )
            )
            .border(1.dp, KyoraBorder.copy(alpha = 0.5f), shape),
    ) {
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
        ) {
            Text(
                aksen.nama,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                latar.nama,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 10.5.sp,
            )
            Spacer(Modifier.height(9.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color(aksen.primary).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 13.dp, vertical = 7.dp),
            ) {
                Text(
                    "Tonton Sekarang",
                    color = Color(aksen.primary),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

/** Satu pilihan warna: bulatan gradasi + nama. */
@Composable
private fun BarisWarna(aksen: Aksen, aktif: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (aktif) KyoraPrimary.copy(alpha = 0.12f) else KyoraCard)
            .border(
                1.dp,
                if (aktif) KyoraPrimary.copy(alpha = 0.55f) else KyoraBorder.copy(alpha = 0.6f),
                shape,
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(aksen.actionFrom), Color(aksen.primary)),
                    )
                ),
        )
        Spacer(Modifier.width(11.dp))
        Text(
            aksen.nama,
            color = if (aktif) KyoraPrimary else KyoraForeground,
            fontSize = 12.sp,
            fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (aktif) {
            Text(
                "dipakai",
                color = KyoraPrimary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** Pilihan ringkas untuk latar & animasi. */
@Composable
private fun PilihanKecil(teks: String, aktif: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (aktif) KyoraPrimary.copy(alpha = 0.16f) else KyoraCard)
            .border(
                1.dp,
                if (aktif) KyoraPrimary.copy(alpha = 0.6f) else KyoraBorder.copy(alpha = 0.6f),
                RoundedCornerShape(10.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            teks,
            color = if (aktif) KyoraPrimary else KyoraMutedForeground,
            fontSize = 11.sp,
            fontWeight = if (aktif) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

@Composable
private fun Judul(teks: String) {
    Text(
        teks,
        color = KyoraForeground,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 6.dp),
    )
}
