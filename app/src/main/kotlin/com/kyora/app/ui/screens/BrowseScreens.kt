package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.data.Genre
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.kyoraAmbientGlow
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.Hairline
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.PagedAnimeList
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.kyoraBackdropBrush
import kotlinx.coroutines.launch

private val TYPE_OPTIONS = listOf(
    "tv" to "TV Series",
    "movie" to "Movie",
    "ova" to "OVA",
    "ona" to "ONA",
    "special" to "Special",
)

private val LETTERS = (('A'..'Z').map { it.toString() } + listOf("0-9"))

/**
 * Layar jelajah generik: baris tab di atas, daftar anime (gaya Jadwal) di bawah.
 * Dipakai untuk Genre, Tipe, dan A–Z.
 */
@Composable
private fun BrowseScaffold(
    title: String,
    subtitle: String? = null,
    chips: @Composable () -> Unit,
    pager: Pager<Anime>,
    onOpen: (Anime) -> Unit,
    onBack: (() -> Unit)?,
    onRetry: () -> Unit,
    emptyText: String,
) {
    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
            .padding(horizontal = 16.dp)
    ) {
        com.kyora.app.ui.components.KyoraCompactHeader(onBack = onBack) {
            com.kyora.app.ui.components.KyoraCompactTitle(title, subtitle)
        }
        Box(Modifier.padding(bottom = 10.dp)) { chips() }
        Box(Modifier.weight(1f)) {
            when {
                pager.loading -> com.kyora.app.ui.components.SkeletonGrid(count = 9)
                pager.error != null -> ErrorState(pager.error!!, onRetry)
                pager.items.isEmpty() -> com.kyora.app.ui.components.StateMessage(title = emptyText)
                else -> com.kyora.app.ui.components.PagedAnimeGrid(
                    pager = pager,
                    onOpen = onOpen,
                    // Padding 16 dp sudah dipasang oleh kolom induk.
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 108.dp),
                    onEndReached = { pager.loadMore() },
                )
            }
        }
    }
}

/** Jelajah berdasarkan genre. */
@Composable
fun GenreBrowseScreen(
    initialSlug: String?,
    onOpen: (Anime) -> Unit,
    onBack: (() -> Unit)?,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var genres by remember { mutableStateOf<List<Genre>>(emptyList()) }
    var selected by rememberSaveable { mutableStateOf(initialSlug) }

    val pager = remember(selected) {
        Pager<Anime> { page ->
            val slug = selected ?: genres.firstOrNull()?.slug ?: "action"
            repo.api.byGenre(slug, page)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { repo.api.genres() }.onSuccess {
            genres = it
            if (selected == null && it.isNotEmpty()) selected = it.first().slug
        }
    }

    // Refresh HANYA saat genre terpilih berubah. Sebelumnya effect ini juga berkunci pada
    // `genres`, sehingga begitu daftar genre selesai dimuat permintaan pertama dibatalkan dan
    // tampil sebagai error — pengguna harus menekan "Coba Lagi" dulu.
    LaunchedEffect(selected) {
        if (selected != null) pager.refresh()
    }

    BrowseScaffold(
        title = "Genre",
        subtitle = genres.firstOrNull { it.slug == selected }?.name,
        chips = {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(genres, key = { it.slug }) { g ->
                    ChipJelajah(
                        label = g.name,
                        selected = g.slug == selected,
                        onClick = { selected = g.slug },
                    )
                }
            }
        },
        pager = pager,
        onOpen = onOpen,
        onBack = onBack,
        onRetry = { scope.launch { pager.refresh() } },
        emptyText = "Belum ada anime di genre ini",
    )
}

/** Jelajah berdasarkan tipe (TV / Movie / OVA / ONA / Special). */
@Composable
fun TypeBrowseScreen(
    onOpen: (Anime) -> Unit,
    onBack: (() -> Unit)?,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableStateOf(TYPE_OPTIONS.first().first) }

    val pager = remember(selected) {
        Pager<Anime> { page -> repo.api.byType(selected, page) }
    }
    LaunchedEffect(selected) { pager.refresh() }

    BrowseScaffold(
        title = "Tipe",
        subtitle = TYPE_OPTIONS.firstOrNull { it.first == selected }?.second,
        chips = {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TYPE_OPTIONS) { (slug, label) ->
                    ChipJelajah(
                        label = label,
                        selected = slug == selected,
                        onClick = { selected = slug },
                    )
                }
            }
        },
        pager = pager,
        onOpen = onOpen,
        onBack = onBack,
        onRetry = { scope.launch { pager.refresh() } },
        emptyText = "Belum ada anime untuk tipe ini",
    )
}

/** Jelajah alfabetis A–Z. */
@Composable
fun AzBrowseScreen(
    onOpen: (Anime) -> Unit,
    onBack: (() -> Unit)?,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableStateOf("A") }

    val pager = remember(selected) {
        Pager<Anime> { page -> repo.api.byLetter(selected, page) }
    }
    LaunchedEffect(selected) { pager.refresh() }

    BrowseScaffold(
        title = "A — Z",
        subtitle = "Awalan \"$selected\"",
        chips = {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LETTERS) { letter ->
                    ChipJelajah(
                        label = letter,
                        selected = letter == selected,
                        onClick = { selected = letter },
                    )
                }
            }
        },
        pager = pager,
        onOpen = onOpen,
        onBack = onBack,
        onRetry = { scope.launch { pager.refresh() } },
        emptyText = "Belum ada anime dengan awalan ini",
    )
}


/**
 * Chip pilihan Jelajah (genre / tipe / A–Z): ringkas 36 dp, solid.
 * Terpilih = aksen solid; tidak terpilih = permukaan kartu dengan hairline netral — tanpa garis
 * ungu di setiap chip seperti PillTab lama.
 */
@Composable
private fun ChipJelajah(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
    androidx.compose.material3.Text(
        label,
        color = if (selected) androidx.compose.ui.graphics.Color.White else com.kyora.app.ui.theme.KyoraMutedForeground,
        fontSize = 13.sp,
        fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
        maxLines = 1,
        modifier = modifier
            .clip(shape)
            .background(if (selected) com.kyora.app.ui.theme.KyoraPrimary else androidx.compose.ui.graphics.Color(0xFF121A2B))
            .border(
                1.dp,
                if (selected) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f) else com.kyora.app.ui.theme.KyoraHairline,
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
