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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.kyora.app.data.ThemeStore
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KATALOG_TEMA
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.TemaChat
import com.kyora.app.ui.theme.TemaPratinjau
import com.kyora.app.ui.theme.temaPerKategori

/**
 * **Pilih Tema** — katalog tampilan latar & warna obrolan.
 *
 * Tema tersimpan **per akun** di perangkat ([ThemeStore]); dipakai bersama oleh chat pribadi dan
 * Chat Global. Semua tema gratis — tidak ada yang terkunci.
 */
@Composable
fun ThemePickerScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repo = com.kyora.app.KyoraApplication.repo
    var terpilih by remember { mutableStateOf(ThemeStore.aktif.value) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding(),
    ) {
        // Bilah atas sederhana: tombol kembali + judul.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground)
            }
            Column {
                Text(
                    "Pilih Tema Obrolan",
                    color = KyoraForeground,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "Dipakai di chat pribadi & Chat Global",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            temaPerKategori().forEach { (kategori, daftar) ->
                item(key = "head-$kategori") {
                    Text(
                        kategori,
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                items(
                    items = daftar,
                    key = { tema -> tema.id },
                ) { tema ->
                    KartuTema(
                        tema = tema,
                        dipilih = tema.id == terpilih.id,
                        onClick = {
                            terpilih = tema
                            ThemeStore.simpan(context, repo.currentUser?.id, tema)
                        },
                    )
                }
            }
        }
    }
}

/** Satu kartu tema: pratinjau animasi + nama + deskripsi + penanda terpilih. */
@Composable
private fun KartuTema(tema: TemaChat, dipilih: Boolean, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(Color(0xFF14121B))
            .border(
                width = 1.dp,
                color = if (dipilih) tema.ke.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.07f),
                shape = bentuk,
            )
            .clickable(onClick = onClick),
    ) {
        // Pratinjau animasi hidup — memakai efek yang sama persis dengan layar obrolan.
        //
        // Nisbah 1.9 (bukan 2.6) dipilih supaya kotaknya tidak terlihat "gepeng": pada lebar
        // layar ponsel, 2.6 menghasilkan pita yang terlalu pipih sehingga tema sulit dinilai.
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.9f),
        ) {
            TemaPratinjau(tema = tema, modifier = Modifier.fillMaxSize())
            Text(
                tema.nama,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
            )
            if (dipilih) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(tema.ke),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.CheckCircle,
                        contentDescription = "Terpilih",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        Text(
            tema.deskripsi,
            color = KyoraMutedForeground,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}
