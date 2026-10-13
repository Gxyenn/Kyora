package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.AKSEN_BAWAAN
import com.kyora.app.ui.theme.Aksen
import com.kyora.app.ui.theme.EfekLatar
import com.kyora.app.ui.theme.GayaAktif
import com.kyora.app.ui.theme.GayaLatar
import com.kyora.app.ui.theme.KATALOG_AKSEN
import com.kyora.app.ui.theme.temaChat
import com.kyora.app.ui.theme.latarTema
import com.kyora.app.ui.theme.beranimasi
import com.kyora.app.ui.theme.TemaChat
import com.kyora.app.ui.theme.KATALOG_TEMA
import com.kyora.app.ui.theme.KATALOG_EFEK
import com.kyora.app.ui.theme.KATALOG_LATAR
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraHairline
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.StyleStore
import com.kyora.app.ui.theme.warnaAksen
import com.kyora.app.ui.theme.aksiGradien

/**
 * **Pengaturan Gaya** — pilih aksen, gaya latar, dan efek animasi untuk **seluruh aplikasi**.
 *
 * Semua pilihan langsung diterapkan saat disentuh (tersimpan per akun), dan pratinjau di bagian
 * atas memakai warna yang sedang dipilih sehingga pengguna melihat hasilnya sebelum kembali.
 */
@Composable
fun StylePickerScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    val context = androidx.compose.ui.platform.LocalContext.current
    var gaya by remember { mutableStateOf(StyleStore.aktif.value) }

    fun terapkan(baru: GayaAktif) {
        gaya = baru
        StyleStore.simpan(context, repo.currentUser?.id, baru)
    }

    // Pratinjau OTOMATIS: seluruh layar ini langsung memakai gaya yang SEDANG dipilih —
    // ketuk aksen/tema mana pun, latar & efek seluruh layar langsung berubah tanpa scroll.
    val temaLive = remember(gaya.idTemaLatar) { temaChat(gaya.idTemaLatar) }
    // Latar & efek dipasang di Box LUAR (tidak ikut scroll); kontennya yang discroll di dalam.
    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (gaya.idTemaLatar != "kyora") {
                    Modifier.latarTema(temaLive, aktif = temaLive.beranimasi())
                } else Modifier
            ),
    ) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 40.dp),
    ) {
        // ------------------------------------------------------------------ bilah atas
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground)
            }
            Text(
                "Gaya Aplikasi",
                color = KyoraForeground,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        // ------------------------------------------------------------------ pratinjau hidup
        PratinjauGaya(gaya)

        Spacer(Modifier.height(22.dp))

        // ------------------------------------------------------------------ aksen
        JudulBagian("Aksen", "Warna identitas aplikasi — tombol, cahaya, banner, dan chat ikut berubah.")
        Box(Modifier.padding(horizontal = 16.dp)) {
            // Grid 5 kolom bulatan warna.
            // Hanya warna yang cocok dengan identitas Kyora (ungu/biru/toska/hijau/pink lembut).
            KATALOG_AKSEN.filter { it.id !in setOf("merah", "amber", "oranye", "rose") }
                .chunked(5).forEach { baris ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    baris.forEach { aksen ->
                        PilAksen(
                            aksen = aksen,
                            terpilih = aksen.id == gaya.aksen.id,
                            onClick = { terapkan(gaya.copy(aksen = aksen)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(5 - baris.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ------------------------------------------------------- latar belakang (tema)
        JudulBagian(
            "Latar Belakang",
            "Katalog tema yang sama dengan tema obrolan — efek animasinya ikut hidup di seluruh halaman.",
        )
        // Hanya tema yang cocok dengan identitas Kyora: gelap, ungu/biru/toska/hijau/netral.
        // Tema merah-dominan (inferno, volcano, merdeka, natal) tidak masuk daftar.
        val temaKyora = KATALOG_TEMA.filter { it.id in ID_TEMA_LATAR_KYORA }
        temaKyora.chunked(2).forEach { baris ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                baris.forEach { tema ->
                    KartuTemaLatar(
                        tema = tema,
                        terpilih = tema.id == gaya.idTemaLatar,
                        onClick = { terapkan(gaya.copy(idTemaLatar = tema.id)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(2 - baris.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Semua pilihan tersimpan per akun dan gratis.",
            color = KyoraMutedForeground,
            fontSize = 10.5.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}
}

/**
 * Tema latar yang cocok dengan identitas Kyora (gelap, ungu/biru/toska/hijau/netral).
 * Tema warna panas dominan (merah/oranye menyala) sengaja tidak ditawarkan di sini.
 */
private val ID_TEMA_LATAR_KYORA = setOf(
    "kyora", "aurora", "galaxy", "sakura", "snow", "crystal", "ocean",
    "cyberpunk", "neon", "matrix", "plasma", "vortex", "reactor",
    "lofi", "chrome", "magical", "fairy", "komet", "campur",
)

/** Kartu satu tema latar: gradien warna tema + nama. */
@Composable
private fun KartuTemaLatar(
    tema: TemaChat,
    terpilih: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (terpilih) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.035f))
            .border(
                1.dp,
                if (terpilih) warnaAksen().copy(alpha = 0.55f) else KyoraHairline,
                RoundedCornerShape(14.dp),
            )
            .clickable { onClick() }
            .padding(10.dp),
    ) {
        // Mini-scene: latar gelap + pendar aurora (radial dari warna tema) — bukan sekadar dua warna.
        //
        // Tinggi 64dp (dulu 46dp) supaya gradasinya punya ruang untuk terbaca. Pada 46dp kotaknya
        // terlihat gepeng dan tema yang berbeda nyaris tampak sama satu sama lain.
        Box(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0B0913)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            colors = listOf(tema.dari.copy(alpha = 0.9f), Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(0.25f, 1.1f),
                            radius = 500f,
                        ),
                    ),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            colors = listOf(tema.aksen.copy(alpha = 0.75f), Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(0.8f, 0.1f),
                            radius = 420f,
                        ),
                    ),
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            tema.nama,
            color = if (terpilih) KyoraForeground else KyoraMutedForeground,
            fontSize = 11.sp,
            fontWeight = if (terpilih) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
        Text(
            tema.kategori,
            color = KyoraMutedForeground,
            fontSize = 8.5.sp,
        )
    }
}

/** Kartu pratinjau: memakai aksen & efek yang SEDANG dipilih, bukan yang tersimpan lama. */
@Composable
private fun PratinjauGaya(gaya: GayaAktif) {
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0B0913))
            .border(1.dp, KyoraHairline, RoundedCornerShape(20.dp)),
    ) {
        // Efek tema latar ikut berjalan di pratinjau (mesin animasi yang sama dengan chat).
        val temaLatarSekarang = remember(gaya.idTemaLatar) { temaChat(gaya.idTemaLatar) }
        Box(Modifier.fillMaxSize().latarTema(temaLatarSekarang, aktif = temaLatarSekarang.beranimasi()))
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            temaLatarSekarang.dari.copy(alpha = 0.28f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        // Semburat cahaya aksen di pojok.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(
                            Color(gaya.aksen.glowTop).copy(alpha = 0.30f),
                            Color.Transparent,
                        ),
                        center = androidx.compose.ui.geometry.Offset(1.0f, 0.0f),
                    ),
                ),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(aksiGradien())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Tonton Sekarang", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Pratinjau — ${gaya.aksen.nama}",
                color = KyoraForeground,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun JudulBagian(judul: String, keterangan: String) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        Text(judul, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Text(keterangan, color = KyoraMutedForeground, fontSize = 10.5.sp, lineHeight = 15.sp)
    }
    Spacer(Modifier.height(12.dp))
}

/** Satu bulatan aksen: lingkaran warna + cincin saat terpilih. */
@Composable
private fun PilAksen(
    aksen: Aksen,
    terpilih: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(Color(aksen.actionFrom), Color(aksen.actionTo)),
                    ),
                )
                .border(
                    2.dp,
                    if (terpilih) Color.White.copy(alpha = 0.85f) else Color.Transparent,
                    CircleShape,
                )
                .clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            if (terpilih) {
                Icon(KyoraIcons.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            aksen.nama,
            color = if (terpilih) KyoraForeground else KyoraMutedForeground,
            fontSize = 9.sp,
            fontWeight = if (terpilih) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** Baris pilihan dengan radio bulatan aksen di kanan. */
@Composable
private fun BarisPilihan(
    judul: String,
    keterangan: String,
    terpilih: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (terpilih) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.035f))
            .border(
                1.dp,
                if (terpilih) warnaAksen().copy(alpha = 0.55f) else KyoraHairline,
                RoundedCornerShape(14.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(judul, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(keterangan, color = KyoraMutedForeground, fontSize = 10.sp, lineHeight = 14.sp)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(18.dp)
                .clip(CircleShape)
                .border(
                    2.dp,
                    if (terpilih) warnaAksen() else KyoraMutedForeground.copy(alpha = 0.5f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (terpilih) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(warnaAksen()))
            }
        }
    }
}
