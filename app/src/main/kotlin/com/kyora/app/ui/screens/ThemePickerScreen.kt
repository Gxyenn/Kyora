package com.kyora.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.Aksen
import com.kyora.app.ui.theme.EfekLatar
import com.kyora.app.ui.theme.GayaAktif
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
import kotlin.math.sin
import kotlin.random.Random

/**
 * **Tema** — satu layar untuk seluruh tampilan aplikasi.
 *
 * Dulu tampilan diatur di dua tempat terpisah ("Gaya Aplikasi" dan "Tema Obrolan"). Tema obrolan
 * sudah dihapus; sekarang warna, latar, dan animasi ada di satu daftar.
 *
 * Dua aturan yang dipegang layar ini:
 *  1. **Pratinjau memperlihatkan animasi yang sebenarnya.** Latar dan partikelnya digambar dengan
 *     rumus yang sama seperti latar aplikasi, jadi yang dilihat di sini memang yang akan dipakai.
 *  2. **Perubahan baru berlaku setelah ditekan Simpan.** Semua pilihan ditulis ke salinan
 *     sementara ([draft]); [StyleStore] baru diubah saat tombol Simpan ditekan. Kalau keluar tanpa
 *     menyimpan, tampilan kembali seperti semula.
 */
@Composable
fun ThemePickerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val akunId = KyoraApplication.repo.currentUser?.id
    val tersimpan = StyleStore.aktif.value

    var draft by remember { mutableStateOf(tersimpan) }
    val adaPerubahan = draft != tersimpan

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
                .padding(start = 6.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    // Keluar tanpa menyimpan: draft dibuang, tampilan tetap seperti semula.
                    onBack()
                },
            ) {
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
                    "Warna, latar, dan animasi",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
            }
        }

        // Pratinjau **dipatok di atas**, bukan di dalam daftar. Sebelumnya ia ikut tergulir,
        // jadi untuk melihat hasil pilihan pengguna harus menggulir balik ke atas.
        Pratinjau(draft)

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Judul("Warna") }
            items(KATALOG_AKSEN, key = { "w-" + it.id }) { aksen ->
                BarisWarna(
                    aksen = aksen,
                    aktif = aksen.id == draft.aksen.id,
                    onClick = { draft = draft.copy(aksen = aksen) },
                )
            }

            // Kunci tiap kelompok diberi awalan. Id "kyora", "hutan", "laut", dan "kabut"
            // dipakai di katalog Warna MAUPUN Latar; tanpa awalan, LazyColumn menerima dua
            // key kembar dan melempar "Key was already used" begitu bagian Latar tergulir.
            item { Judul("Latar") }
            items(KATALOG_LATAR, key = { "l-" + it.id }) { latar ->
                Pilihan(
                    teks = latar.nama,
                    keterangan = latar.deskripsi,
                    aktif = latar.id == draft.latar.id,
                    onClick = { draft = draft.copy(latar = latar) },
                )
            }

            item { Judul("Animasi latar") }
            items(KATALOG_EFEK,  key = { "e-" + it.id }) { efek ->
                Pilihan(
                    teks = efek.nama,
                    keterangan = when (efek.id) {
                        "mati" -> "Tanpa partikel"
                        "nebula" -> "Gumpalan cahaya mengalun lembut"
                        "grid" -> "Garis sinematik bergerak perlahan"
                        "berlian" -> "Kilau wajik berkelip"
                        else -> "Partikel bergerak pelan"
                    },
                    aktif = efek.id == draft.efek.id,
                    onClick = { draft = draft.copy(efek = efek) },
                )
            }
        }

        // ── bar simpan ────────────────────────────────────────────────────────────────
        Column(
            Modifier
                .fillMaxWidth()
                .background(KyoraCard.copy(alpha = 0.6f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                if (adaPerubahan) "Ada perubahan yang belum disimpan." else "Tema sudah tersimpan.",
                color = if (adaPerubahan) KyoraPrimary else KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { StyleStore.simpan(context, akunId, draft) },
                enabled = adaPerubahan,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KyoraPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = KyoraBorder.copy(alpha = 0.35f),
                    disabledContentColor = KyoraMutedForeground,
                ),
            ) {
                Text(
                    if (adaPerubahan) "Simpan tema" else "Tersimpan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

/* ------------------------------------------------------------------------- pratinjau ---- */

/**
 * Pratinjau hidup: latar, warna aksen, tombol, **dan animasi partikel** yang benar-benar bergerak.
 *
 * Sebelumnya pratinjau hanya bidang diam, jadi pengguna tidak tahu "Hujan Digital" atau
 * "Bintang Kelap-Kelip" itu seperti apa sampai tema disimpan dan dipakai di seluruh aplikasi.
 */
@Composable
private fun Pratinjau(draft: GayaAktif) {
    val aksen = draft.aksen
    val latar = draft.latar
    val efek = draft.efek
    val shape = RoundedCornerShape(20.dp)

    // Satu waktu bersama untuk semua partikel.
    val waktu by rememberInfiniteTransition(label = "pratinjauTema").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "waktuPratinjau",
    )

    // Posisi partikel diundi sekali per jenis animasi, lalu dipakai ulang setiap bingkai.
    val partikel = remember(efek.id) {
        val acak = Random(efek.id.hashCode())
        List(24) {
            floatArrayOf(
                acak.nextFloat(),             // x 0..1
                acak.nextFloat(),             // y 0..1
                0.8f + acak.nextFloat() * 1.9f, // kecepatan
                1.2f + acak.nextFloat() * 2.4f, // radius
                acak.nextFloat() * 6.28f,     // fase
            )
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(148.dp)
            .clip(shape)
            // Latar pratinjau memakai brush yang sama persis dengan aplikasi, dihitung dari
            // pilihan sementara (draft) — jadi yang terlihat di sini memang yang akan dipakai.
            .background(kyoraBackdropBrush(draft))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (efek.id == "mati") return@Canvas
            val w = size.width
            val h = size.height
            val warna = Color(aksen.primary)

            // Dua efek ini bentuknya bukan partikel, jadi digambar khusus di sini — sama
            // persis dengan yang dipakai kyoraAmbientGlow(). Tanpa ini pratinjaunya akan
            // menampilkan titik-titik biasa untuk efek yang sebenarnya bergaris/pita.
            if (efek.id == "kilau") {
                val x = (waktu * 1.35f - 0.2f) * w
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, warna.copy(alpha = 0.10f), Color.Transparent),
                        start = Offset(x - w * 0.45f, 0f),
                        end = Offset(x + w * 0.25f, h),
                    ),
                )
                return@Canvas
            }
            if (efek.id == "ombak") {
                for (i in 0 until 5) {
                    val y = h * (0.18f + i * 0.16f) + sin(waktu * 6.283f + i * 1.3f) * 10f
                    drawLine(
                        color = warna.copy(alpha = 0.09f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.5f,
                    )
                }
                return@Canvas
            }
            if (efek.id == "nebula") {
                val besar = size.minDimension * 0.85f
                for (i in 0 until 3) {
                    val fase = i * 2.094f
                    val cx = w * (0.5f + 0.34f * sin(waktu * 0.55f + fase))
                    val cy = h * (0.42f + 0.30f * kotlin.math.cos(waktu * 0.40f + fase))
                    val warnaGumpal = if (i == 1) Color(aksen.glowBottom) else warna
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(warnaGumpal.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = besar * (0.75f + 0.15f * i),
                        ),
                        radius = besar * (0.75f + 0.15f * i),
                        center = Offset(cx, cy),
                    )
                }
                return@Canvas
            }
            if (efek.id == "grid") {
                val langkah = h / 10f
                val geser = (waktu * langkah * 1.6f) % langkah
                var gy = -langkah + geser
                while (gy < h + langkah) {
                    drawLine(warna.copy(alpha = 0.07f), Offset(0f, gy), Offset(w, gy), 1f)
                    gy += langkah
                }
                val kolom = w / 8f
                for (i in 0..8) {
                    drawLine(warna.copy(alpha = 0.045f), Offset(kolom * i, 0f), Offset(kolom * i, h), 1f)
                }
                return@Canvas
            }

            partikel.forEach { p ->
                val kecepatan = p[2]
                val naik = efek.id == "gelembung" || efek.id == "debu"
                val dasar = if (naik) p[1] - waktu * kecepatan * 0.5f else p[1] + waktu * kecepatan * 0.5f
                val y = ((dasar % 1f) + 1f) % 1f
                val ayun = if (efek.id == "salju" || efek.id == "gelembung") {
                    sin(waktu * 6.28f + p[4]) * 0.02f
                } else {
                    0f
                }
                val x = (((p[0] + ayun) % 1f) + 1f) % 1f

                val kelip = if (efek.id == "bintang") {
                    0.35f + 0.65f * (0.5f + 0.5f * sin(waktu * 12.56f + p[4] * 3f))
                } else {
                    1f
                }
                val alfa = 0.42f * kelip

                if (efek.id == "hujan") {
                    drawLine(
                        color = warna.copy(alpha = alfa),
                        start = Offset(x * w, y * h),
                        end = Offset(x * w, y * h + h * 0.06f),
                        strokeWidth = p[3],
                    )
                } else if (efek.id == "berlian") {
                    val cx = x * w
                    val cy = y * h
                    val panjang = p[3] * 3.4f
                    drawLine(warna.copy(alpha = alfa * 1.9f), Offset(cx - panjang, cy), Offset(cx + panjang, cy), 0.9f)
                    drawLine(warna.copy(alpha = alfa * 1.9f), Offset(cx, cy - panjang), Offset(cx, cy + panjang), 0.9f)
                    drawCircle(Color.White.copy(alpha = (alfa * 2.2f).coerceAtMost(0.85f)), p[3] * 0.55f, Offset(cx, cy))
                } else {
                    drawCircle(
                        color = warna.copy(alpha = alfa),
                        radius = p[3] * (if (efek.id == "gelembung") 2.2f else 1f),
                        center = Offset(x * w, y * h),
                    )
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        ) {
            Text(
                aksen.nama,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "${latar.nama} · ${efek.nama}",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 10.sp,
            )
            Spacer(Modifier.height(8.dp))
            // Tombol contoh: bentuk pil penuh, latar tembus pandang yang masih terbaca.
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.20f))
                    .border(1.dp, Color(aksen.primary).copy(alpha = 0.85f), RoundedCornerShape(50))
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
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

/* --------------------------------------------------------------------------- pilihan ---- */

@Composable
private fun BarisWarna(aksen: Aksen, aktif: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (aktif) {
                    Brush.horizontalGradient(
                        listOf(KyoraPrimary.copy(alpha = 0.22f), KyoraCard),
                    )
                } else {
                    Brush.horizontalGradient(listOf(KyoraCard, KyoraCard))
                },
            )
            .border(
                1.dp,
                if (aktif) KyoraPrimary.copy(alpha = 0.65f) else KyoraBorder.copy(alpha = 0.6f),
                shape,
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(aksen.actionFrom), Color(aksen.primary))))
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
        )
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                aksen.nama,
                color = if (aktif) KyoraPrimary else KyoraForeground,
                fontSize = 12.sp,
                fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                if (aksen.id == "kyora") "Violet khas Kyora" else "Aksen warna aplikasi",
                color = KyoraMutedForeground,
                fontSize = 9.5.sp,
            )
        }
        if (aktif) {
            Icon(
                KyoraIcons.CheckCircle,
                contentDescription = "Dipakai",
                tint = KyoraPrimary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun Pilihan(teks: String, keterangan: String, aktif: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (aktif) {
                    Brush.horizontalGradient(listOf(KyoraPrimary.copy(alpha = 0.18f), KyoraCard))
                } else {
                    Brush.horizontalGradient(listOf(KyoraCard, KyoraCard))
                },
            )
            .border(
                1.dp,
                if (aktif) KyoraPrimary.copy(alpha = 0.55f) else KyoraBorder.copy(alpha = 0.55f),
                shape,
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                teks,
                color = if (aktif) KyoraPrimary else KyoraForeground,
                fontSize = 12.sp,
                fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(keterangan, color = KyoraMutedForeground, fontSize = 9.5.sp)
        }
        if (aktif) {
            Icon(
                KyoraIcons.CheckCircle,
                contentDescription = "Dipakai",
                tint = KyoraPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun Judul(teks: String) {
    Text(
        teks,
        color = KyoraForeground,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp),
    )
}
