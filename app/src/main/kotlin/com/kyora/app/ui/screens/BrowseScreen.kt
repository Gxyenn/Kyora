package com.kyora.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.data.Genre
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.AnimeListSkeleton
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraSkeleton
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.PagedAnimeList
import com.kyora.app.ui.components.StateMessage
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraMutedForeground
import kotlinx.coroutines.launch

/** Satu pintu masuk di layar Jelajah. `key` = nama endpoint katalog (atau "genre"). */
private data class BrowseEntry(val key: String, val label: String, val hint: String)

private val ENTRIES = listOf(
    BrowseEntry("genre", "Genre", "Pilih genre, lalu lihat judulnya"),
    BrowseEntry("ongoing", "Ongoing", "Sedang tayang"),
    BrowseEntry("completed", "Selesai", "Sudah tamat"),
    BrowseEntry("popular", "Populer", "Paling banyak dilihat"),
    BrowseEntry("recommended", "Rekomendasi", "Pilihan dari katalog"),
)

/**
 * Layar Jelajah.
 *
 * Halaman ini **tidak langsung menampilkan kartu anime**. Yang pertama terlihat hanya daftar
 * pintu masuk (Genre, Ongoing, Selesai, …). Daftar judul baru muncul setelah salah satunya dipilih,
 * dan tombol kembali (atau gestur kembali) membawa pengguna ke daftar ini lagi.
 *
 * @param aktif `true` bila tab Jelajah sedang tampil. Tombol kembali sistem hanya dicegat saat
 *   tab ini aktif, supaya tidak mengganggu tab lain yang ikut terpasang di pager.
 */
@Composable
fun BrowseScreen(
    onOpen: (Anime) -> Unit,
    aktif: Boolean = true,
) {
    var section by rememberSaveable { mutableStateOf<String?>(null) }
    var genreSlug by rememberSaveable { mutableStateOf<String?>(null) }
    var genreName by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = aktif && section != null) {
        if (section == "genre" && genreSlug != null) {
            genreSlug = null
            genreName = null
        } else {
            section = null
        }
    }

    // Kunci animasi = layar yang sedang tampil, jadi berpindah antar-layar memudar halus.
    Crossfade(
        targetState = Triple(section, genreSlug, genreName),
        animationSpec = tween(160),
        modifier = Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
        label = "jelajah",
    ) { (bagian, slug, nama) ->
        when {
            bagian == null -> BrowseMenu(onPick = { section = it })

            bagian == "genre" && slug == null -> GenreList(
                onBack = { section = null },
                onPick = { genre ->
                    genreSlug = genre.slug
                    genreName = genre.name
                },
            )

            bagian == "genre" -> TitleList(
                title = nama.orEmpty(),
                subtitle = "Genre",
                onBack = {
                    genreSlug = null
                    genreName = null
                },
                numbered = false,
                onOpen = onOpen,
                loader = { page -> KyoraApplication.repo.api.byGenre(slug!!, page) },
                loaderKey = "genre:$slug",
            )

            else -> {
                val entry = ENTRIES.firstOrNull { it.key == bagian }
                TitleList(
                    title = entry?.label ?: "Jelajah",
                    subtitle = entry?.hint,
                    onBack = { section = null },
                    // Nomor urut hanya bermakna untuk peringkat.
                    numbered = bagian == "popular",
                    onOpen = onOpen,
                    loader = { page -> KyoraApplication.repo.api.list(bagian, page) },
                    loaderKey = bagian,
                )
            }
        }
    }
}

/* ------------------------------------------------------------------------- menu utama ---- */

@Composable
private fun BrowseMenu(onPick: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp)) {
            Text(
                "Jelajah",
                color = KyoraForeground,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
            )
            Spacer(Modifier.height(2.dp))
            Text("Pilih kategori untuk melihat judulnya", color = KyoraMutedForeground, fontSize = 12.sp)
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(ENTRIES, key = { it.key }) { entry ->
                MenuRow(
                    label = entry.label,
                    hint = entry.hint,
                    onClick = { onPick(entry.key) },
                )
            }
        }
    }
}

/** Satu kartu menu: gaya kartu yang sama dengan daftar anime (latar kaca tipis + bingkai). */
@Composable
private fun MenuRow(label: String, hint: String?, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(Color.White.copy(alpha = 0.035f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), bentuk)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                color = KyoraForeground,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (hint != null) {
                Spacer(Modifier.height(3.dp))
                Text(hint, color = KyoraMutedForeground, fontSize = 11.5.sp)
            }
        }
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(50))
                .background(KyoraPrimary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/* ------------------------------------------------------------------------- daftar genre ---- */

@Composable
private fun GenreList(
    onBack: () -> Unit,
    onPick: (Genre) -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var genres by remember { mutableStateOf<List<Genre>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun muat() {
        loading = true
        error = null
        runCatching { repo.api.genres() }
            .onSuccess { genres = it }
            .onFailure { error = it.message ?: "Gagal memuat genre" }
        loading = false
    }
    LaunchedEffect(Unit) { muat() }

    Column(Modifier.fillMaxSize()) {
        KyoraTopBar(title = "Genre", subtitle = "Pilih satu genre", onBack = onBack)
        when {
            loading -> Column(
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(10) { KyoraSkeleton(Modifier.fillMaxWidth().height(48.dp), radius = 14.dp) }
            }

            error != null -> ErrorState(message = error!!, onRetry = { scope.launch { muat() } })

            genres.isEmpty() -> StateMessage(title = "Belum ada genre")

            else -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(genres, key = { it.slug }) { genre ->
                    MenuRow(label = genre.name, hint = null, onClick = { onPick(genre) })
                }
            }
        }
    }
}

/* ------------------------------------------------------------------------- daftar judul ---- */

/** Daftar judul dengan bilah atas berisi tombol kembali. Kartu anime baru muncul di sini. */
@Composable
private fun TitleList(
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    numbered: Boolean,
    onOpen: (Anime) -> Unit,
    loaderKey: String,
    loader: suspend (Int) -> com.kyora.app.data.Page<Anime>,
) {
    val scope = rememberCoroutineScope()
    val pager = remember(loaderKey) { Pager<Anime> { page -> loader(page) } }
    LaunchedEffect(loaderKey) { pager.refresh() }

    Column(Modifier.fillMaxSize()) {
        KyoraTopBar(title = title, subtitle = subtitle, onBack = onBack)
        when {
            pager.loading -> AnimeListSkeleton(
                count = 8,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            pager.error != null -> ErrorState(
                message = pager.error!!,
                onRetry = { scope.launch { pager.refresh() } },
            )

            pager.items.isEmpty() -> StateMessage(title = "Belum ada judul di sini")

            else -> PagedAnimeList(
                pager = pager,
                onOpen = onOpen,
                modifier = Modifier.padding(horizontal = 20.dp),
                numbered = numbered,
                onEndReached = { pager.loadMore() },
            )
        }
    }
}
