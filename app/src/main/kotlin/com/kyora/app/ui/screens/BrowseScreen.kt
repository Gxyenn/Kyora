package com.kyora.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.AnimeCard
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.GenreChip
import com.kyora.app.ui.components.LoadingDots
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import kotlinx.coroutines.launch

/** Satu kategori di layar Browse. `action` adalah nama endpoint katalog. */
private data class BrowseCategory(val action: String, val label: String)

private val CATEGORIES = listOf(
    BrowseCategory("popular", "Populer"),
    BrowseCategory("ongoing", "Ongoing"),
    BrowseCategory("completed", "Selesai"),
    BrowseCategory("recent-updates", "Terbaru"),
    BrowseCategory("recommended", "Rekomendasi"),
    BrowseCategory("hype", "Hype"),
    BrowseCategory("anime-list", "Semua"),
)

/**
 * Layar Browse.
 *
 * Menggantikan tab "Ongoing" dan "Populer" yang dulu terpisah di navbar: keduanya — plus
 * kategori lain — sekarang jadi pilihan di dalam satu layar. Navbar bawah tetap tampil,
 * jadi perpindahan antar tab utama tidak hilang.
 */
@Composable
fun BrowseScreen(
    onOpen: (Anime) -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(CATEGORIES.first().action) }

    val pager = remember(selected) {
        Pager<Anime> { page -> repo.api.list(selected, page) }
    }

    LaunchedEffect(selected) { pager.refresh() }

    Box(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
    ) {
        when {
            pager.loading -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                BrowseHeader(selected, onSelect = { selected = it })
                SkeletonGrid(count = 15)
            }
            pager.error != null -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                BrowseHeader(selected, onSelect = { selected = it })
                ErrorState(
                    message = pager.error!!,
                    onRetry = { scope.launch { pager.refresh() } },
                )
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    BrowseHeader(selected, onSelect = { selected = it })
                }

                itemsIndexed(
                    items = pager.items,
                    key = { index, a -> "${a.slug}-$index" },
                ) { _, anime ->
                    AnimeCard(anime = anime, onClick = { onOpen(anime) })
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            pager.loadingMore -> LoadingDots()
                            !pager.hasMore && pager.items.isNotEmpty() -> Text(
                                "— akhir daftar —",
                                color = KyoraMutedForeground,
                                fontSize = 10.5.sp,
                            )
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    // Memicu pemuatan halaman berikutnya begitu bagian bawah grid terlihat.
                    LaunchedEffect(pager.items.size) { pager.loadMore() }
                    Spacer(Modifier.height(1.dp))
                }
            }
        }
    }
}

@Composable
private fun BrowseHeader(selected: String, onSelect: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, bottom = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Browse",
                color = KyoraForeground,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.4).sp,
            )
            Spacer(Modifier.weight(1f))
            val label = CATEGORIES.firstOrNull { it.action == selected }?.label.orEmpty()
            Text(
                label,
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(13.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CATEGORIES, key = { it.action }) { category ->
                GenreChip(
                    label = category.label,
                    selected = category.action == selected,
                    onClick = { onSelect(category.action) },
                )
            }
        }
    }
}
