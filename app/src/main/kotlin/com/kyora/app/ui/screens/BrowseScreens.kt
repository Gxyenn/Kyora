package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.data.Genre
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.EditorialAnimeCard
import com.kyora.app.ui.components.EditorialTab
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.Hairline
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.LoadingDots
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.theme.KyoraMutedForeground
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
 * Layar jelajah generik bergaya editorial: baris tab ber-garis bawah di atas, hasil paging
 * dua kolom di bawah. Dipakai untuk Genre, Tipe, dan A–Z.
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
            .background(kyoraBackdropBrush())
            .padding(horizontal = 20.dp)
    ) {
        KyoraTopBar(title = title, subtitle = subtitle, onBack = onBack)
        Box(Modifier.padding(bottom = 12.dp)) { chips() }
        Hairline()
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxSize()) {
            when {
                pager.loading -> SkeletonGrid(count = 8)
                pager.error != null -> ErrorState(pager.error!!, onRetry)
                pager.items.isEmpty() -> com.kyora.app.ui.components.StateMessage(title = emptyText)
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 108.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    itemsIndexed(
                        items = pager.items,
                        key = { index, a -> "${a.slug}-$index" },
                    ) { index, anime ->
                        EditorialAnimeCard(
                            anime = anime,
                            index = index,
                            onClick = { onOpen(anime) },
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (pager.loadingMore) LoadingDots()
                            else if (!pager.hasMore && pager.items.isNotEmpty())
                                androidx.compose.material3.Text(
                                    "— akhir daftar —",
                                    color = KyoraMutedForeground,
                                    fontSize = 10.5.sp,
                                )
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LaunchedEffect(pager.items.size) { pager.loadMore() }
                        Spacer(Modifier.height(1.dp))
                    }
                }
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
    var selected by remember { mutableStateOf(initialSlug) }

    LaunchedEffect(Unit) {
        runCatching { repo.api.genres() }.onSuccess { genres = it }
    }

    val pager = remember(selected) {
        Pager<Anime> { page ->
            val slug = selected ?: genres.firstOrNull()?.slug ?: "action"
            repo.api.byGenre(slug, page)
        }
    }

    LaunchedEffect(selected, genres) {
        if (selected == null && genres.isNotEmpty()) selected = genres.first().slug
        else if (selected != null) pager.refresh()
    }

    BrowseScaffold(
        title = "Genre",
        subtitle = genres.firstOrNull { it.slug == selected }?.name,
        chips = {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                items(genres, key = { it.slug }) { g ->
                    EditorialTab(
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
    var selected by remember { mutableStateOf(TYPE_OPTIONS.first().first) }

    val pager = remember(selected) {
        Pager<Anime> { page -> repo.api.byType(selected, page) }
    }
    LaunchedEffect(selected) { pager.refresh() }

    BrowseScaffold(
        title = "Tipe",
        subtitle = TYPE_OPTIONS.firstOrNull { it.first == selected }?.second,
        chips = {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                items(TYPE_OPTIONS) { (slug, label) ->
                    EditorialTab(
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
    var selected by remember { mutableStateOf("A") }

    val pager = remember(selected) {
        Pager<Anime> { page -> repo.api.byLetter(selected, page) }
    }
    LaunchedEffect(selected) { pager.refresh() }

    BrowseScaffold(
        title = "A — Z",
        subtitle = "Awalan \"$selected\"",
        chips = {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                items(LETTERS) { letter ->
                    EditorialTab(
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
