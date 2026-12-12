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
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.focusRequester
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


    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("kyora_search", android.content.Context.MODE_PRIVATE) }
    var terakhir by remember {
        mutableStateOf(prefs.getString("recent", "")!!.split('\n').filter { it.isNotBlank() })
    }
    fun simpanTerakhir(kata: String) {
        if (kata.length < 2) return
        terakhir = (listOf(kata) + terakhir.filterNot { it.equals(kata, ignoreCase = true) }).take(8)
        prefs.edit().putString("recent", terakhir.joinToString("\n")).apply()
    }

    // SATU pager per kata kunci. Dulu satu pager dipakai ulang untuk semua kata kunci dan hasil
    // lama tidak dikosongkan saat memuat kata baru — akibatnya setelah mencari "A" lalu "B",
    // layar tetap menampilkan hasil "A" (bug "balik ke situ lagi"). Sekarang tiap kata kunci
    // punya state sendiri; pemuatan kata lama yang telat selesai jatuh ke objek yang sudah dibuang.
    val pager = remember(submitted) {
        val kata = submitted
        Pager<Anime> { page -> repo.api.search(kata, page) }
    }

    LaunchedEffect(pager) {
        if (submitted.isNotBlank()) pager.refresh()
    }

    // Cari otomatis saat mengetik (tanpa Enter), dengan jeda singkat supaya tidak memanggil API
    // di setiap huruf. Mengetik lagi sebelum jeda habis membatalkan hitungan sebelumnya.
    LaunchedEffect(query) {
        val kata = query.trim()
        if (kata.isBlank()) {
            submitted = ""
            return@LaunchedEffect
        }
        if (kata.length < 2 || kata == submitted) return@LaunchedEffect
        delay(450)
        submitted = kata
    }
    // Simpan ke riwayat hanya bila hasilnya sempat tampil (bukan setiap ketikan antara).
    LaunchedEffect(submitted, pager.items.isNotEmpty()) {
        if (submitted.isNotBlank() && pager.items.isNotEmpty()) {
            delay(1200)
            simpanTerakhir(submitted)
        }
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
        com.kyora.app.ui.components.KyoraCompactHeader(onBack = onBack) {
            SearchField(
                value = query,
                memuat = pager.loading,
                onValueChange = { query = it },
                onClear = { query = "" },
                onSubmit = {
                    val kata = query.trim()
                    if (kata.isNotBlank()) {
                        submitted = kata
                        simpanTerakhir(kata)
                    }
                },
            )
        }

        Box(Modifier.fillMaxSize()) {
            when {
                query.isBlank() && terakhir.isNotEmpty() -> RecentSearches(
                    items = terakhir,
                    onPick = { query = it; submitted = it },
                    onClear = {
                        terakhir = emptyList()
                        prefs.edit().remove("recent").apply()
                    },
                )

                query.isBlank() -> StateMessage(
                    title = "Cari anime favoritmu",
                    subtitle = "Ketik judulnya — hasil langsung muncul.",
                    icon = KyoraIcons.Search,
                )

                // Masih mengetik (belum lewat jeda / kurang dari 2 huruf): jangan tampilkan
                // hasil kata kunci lama.
                query.trim().length < 2 ->
                    StateMessage(
                        title = "Mencari…",
                        subtitle = "Ketik minimal 2 huruf.",
                        icon = KyoraIcons.Search,
                    )

                // Memuat: skeleton daftar hasil — kartu-kartu berbentuk sama dengan hasil asli
                // (poster kecil + judul + tag). Judul "Hasil untuk …" sudah pasti, jadi tampil asli.
                // Kata kunci baru sedang menunggu jeda / dimuat: kerangka, BUKAN hasil kata lama.
                query.trim() != submitted || (pager.loading && pager.items.isEmpty()) -> Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Hasil untuk \"${query.trim()}\"",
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
                    com.kyora.app.ui.components.AnimeListSkeleton(count = 6)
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
                else -> androidx.compose.runtime.key(submitted) { PagedAnimeList(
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
                ) }
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    memuat: Boolean,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
) {
    val fokus = remember { androidx.compose.ui.focus.FocusRequester() }
    // Fokus otomatis: layar cari dibuka = langsung siap mengetik.
    LaunchedEffect(Unit) { runCatching { fokus.requestFocus() } }
    Row(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(KyoraCard)
            .padding(start = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (memuat) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = KyoraPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Icon(KyoraIcons.Search, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        val inputStyle = com.kyora.app.ui.theme.kyoraFieldStyle(KyoraForeground, 14.5.sp, 20.sp)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text("Cari judul anime…", maxLines = 1, color = KyoraMutedForeground, style = inputStyle)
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
                modifier = Modifier.fillMaxWidth().focusRequester(fokus),
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(com.kyora.app.ui.theme.KyoraSecondary)
                    .clickable { onClear() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(KyoraIcons.Close, contentDescription = "Hapus", tint = KyoraForeground, modifier = Modifier.size(15.dp))
            }
        }
    }
}

/** Pencarian terakhir — chip yang bisa diketuk untuk mencari ulang. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun RecentSearches(items: List<String>, onPick: (String) -> Unit, onClear: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Pencarian terakhir",
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Hapus",
                color = KyoraPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onClear() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { kata ->
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KyoraCard)
                        .clickable { onPick(kata) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.Search,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(kata, color = KyoraForeground, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}
