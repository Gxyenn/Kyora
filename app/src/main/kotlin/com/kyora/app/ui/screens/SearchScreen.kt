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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.PagedAnimeGrid
import com.kyora.app.ui.components.PagedAnimeList
import com.kyora.app.ui.components.KyoraFaceLoadingRing
import com.kyora.app.ui.components.PagedAnimeList
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.StateMessage
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassSurface
import com.kyora.app.ui.theme.GlassBorder
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kyora.app.ui.theme.kacaCair

/**
 * Pencarian anime.
 *
 * Saat pengguna mengetik, muncul **saran pintar** — hasil pencarian yang cocok dengan apa yang
 * diketik (mis. "bouto" → "Boruto") — dan bisa langsung dibuka. Hasil pencarian penuh
 * ditampilkan sebagai grid kartu yang sama dengan beranda.
 */
@Composable
fun SearchScreen(
    onOpen: (Anime) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }


    val pager = remember {
        Pager<Anime> { page -> repo.api.search(submitted, page) }
    }

    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect
        pager.refresh()
    }

    // Pencarian **tidak lagi berjalan sendiri** saat mengetik. Pengguna harus menekan tombol
    // cari di keyboard (atau ikon cari). Efek sampingnya ikut hilang: daftar tidak lagi
    // "nyangkut" pada kata kunci lama ketika pengguna kembali dari halaman detail.
    //
    // Di sini hanya ada satu tugas: kalau kolom dikosongkan, hasil lama ikut dibersihkan.
    LaunchedEffect(query) {
        if (query.isBlank() && submitted.isNotBlank()) submitted = ""
    }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
            // imePadding: daftar saran/hasil ikut naik saat keyboard muncul, jadi bagian bawah
            // (footer) tidak tertutup keyboard.
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        KyoraPageTitle(
            title = "Cari Anime",
            subtitle = "Temukan judul, genre, atau tipe anime",
            onBack = onBack,
        )

        SearchField(
            value = query,
            onValueChange = { query = it },
            onClear = { query = "" },
            onSubmit = { submitted = query.trim() },
        )

        Spacer(Modifier.height(16.dp))

        Box(Modifier.fillMaxSize()) {
            when {
                query.isBlank() -> StateMessage(
                    title = "Cari anime favoritmu",
                    subtitle = "Tulis judulnya, lalu tekan tombol cari di keyboard.",
                    icon = KyoraIcons.Search,
                )

                // Memuat: skeleton daftar hasil — kartu-kartu berbentuk sama dengan hasil asli
                // (poster kecil + judul + tag). Judul "Hasil untuk …" sudah pasti, jadi tampil asli.
                pager.loading && pager.items.isEmpty() -> Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Hasil untuk \"$submitted\"",
                            color = KyoraForeground,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        com.kyora.app.ui.components.KyoraSkeleton(
                            Modifier.size(width = 44.dp, height = 11.dp),
                            radius = 5.dp,
                        )
                    }
                    com.kyora.app.ui.components.AnimeListSkeleton(count = 8)
                }

                pager.error != null -> ErrorState(
                    message = pager.error!!,
                    onRetry = { scope.launch { pager.refresh() } },
                )

                pager.items.isEmpty() -> StateMessage(
                    title = "Anime tidak ditemukan",
                    subtitle = "Coba kata kunci lain, misalnya \"naruto\".",
                    icon = KyoraIcons.SearchOff,
                )

                // Hasil ditampilkan sebagai daftar satu baris: judul utuh dan keterangan
                // (Episode, status) muat, berbeda dengan kisi tiga kolom yang memotong judul.
                else -> PagedAnimeList(
                    pager = pager,
                    onOpen = onOpen,
                    // Layar ini sudah punya padding 16dp sendiri, jadi sisi kiri/kanan kisi
                    // dikosongkan supaya tidak berjarak dua kali.
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 108.dp),
                    header = {
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Hasil untuk \"$submitted\"",
                                color = KyoraForeground,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${pager.items.size} judul",
                                color = KyoraMutedForeground,
                                fontSize = 10.5.sp,
                            )
                        }
                    },
                    onEndReached = { pager.loadMore() },
                )
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .kacaCair(RoundedCornerShape(26.dp), elevasi = 14.dp)
            .padding(start = 10.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(com.kyora.app.ui.theme.kilapBrush(com.kyora.app.ui.theme.PaletGradien[1])),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KyoraIcons.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        // Gaya teks dipakai bersama oleh placeholder dan input, sehingga kursor (blink) duduk
        // rapi di garis yang sama dan tidak melewati batas bawah kolom pencarian.
        val inputStyle = TextStyle(
            color = KyoraForeground,
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
        )
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = 20.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "Cari judul anime, genre, atau tipe…",
                    color = KyoraMutedForeground,
                    style = inputStyle,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = inputStyle,
                cursorBrush = SolidColor(KyoraPrimary),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSearch = { onSubmit() },
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(KyoraBorder.copy(alpha = 0.6f))
                    .clickable { onClear() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.Close,
                    contentDescription = "Hapus",
                    tint = KyoraForeground,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}
