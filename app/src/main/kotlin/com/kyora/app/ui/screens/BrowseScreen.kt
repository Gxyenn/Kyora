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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.AnimeCard
import com.kyora.app.ui.components.AnimeListSkeleton
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraSkeleton
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.StateMessage
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.launch
/** Kategori yang langsung dipetakan ke endpoint katalog. */
private data class BrowseEntry(val key: String, val label: String, val hint: String)

private val ENTRIES = listOf(
    BrowseEntry("recent-updates", "Terbaru", "Update anime dan episode terbaru"),
    BrowseEntry("completed", "Selesai", "Anime yang sudah tamat"),
    BrowseEntry("recommended", "Rekomendasi", "Pilihan dari katalog untuk ditonton"),
    BrowseEntry("popular", "Populer", "Judul yang paling banyak dilihat"),
)

@Composable
fun BrowseScreen(
    onOpen: (Anime) -> Unit,
    aktif: Boolean = true,
) {
    var section by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = aktif && section != null) {
        section = null
    }

    Crossfade(
        targetState = section,
        animationSpec = tween(180),
        modifier = Modifier.fillMaxSize().kyoraAmbientGlow(),
        label = "jelajah",
    ) { bagian ->
        if (bagian == null) {
            BrowseMenu(onPick = { section = it })
        } else {
            val entry = ENTRIES.firstOrNull { it.key == bagian }
            TitleList(
                title = entry?.label ?: "Jelajah",
                subtitle = entry?.hint,
                onBack = { section = null },
                numbered = bagian == "popular",
                onOpen = onOpen,
                loader = { page -> KyoraApplication.repo.api.list(bagian, page) },
                loaderKey = bagian,
            )
        }
    }
}

@Composable
private fun BrowseMenu(onPick: (String) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 18.dp)) {
            Text(
                "Jelajah",
                color = KyoraForeground,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Temukan anime dari kategori pilihan",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 108.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(ENTRIES, key = { it.key }) { entry ->
                BrowseCategoryCard(entry = entry, onClick = { onPick(entry.key) })
            }
        }
    }
}

@Composable
private fun BrowseCategoryCard(entry: BrowseEntry, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .height(156.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.085f), shape)
            .clickable(onClick = onClick)
            .padding(15.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraPrimary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.ChevronRight,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Column {
            Text(entry.label, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(entry.hint, color = KyoraMutedForeground, fontSize = 10.5.sp, lineHeight = 15.sp)
        }
    }
}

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
    val gridState = rememberLazyGridState()

    LaunchedEffect(loaderKey) { pager.refresh() }

    LaunchedEffect(gridState, pager.items.size) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisible ->
                if (lastVisible >= 0 && pager.items.isNotEmpty() && lastVisible >= pager.items.lastIndex - 4) {
                    pager.loadMore()
                }
            }
    }

    Column(Modifier.fillMaxSize()) {
        KyoraTopBar(title = title, subtitle = subtitle, onBack = onBack)
        when {
            pager.loading && pager.items.isEmpty() -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(8) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KyoraSkeleton(Modifier.fillMaxWidth().aspectRatio(2f / 3f), radius = 15.dp)
                        KyoraSkeleton(Modifier.fillMaxWidth(0.84f).height(12.dp), radius = 5.dp)
                        KyoraSkeleton(Modifier.fillMaxWidth(0.56f).height(9.dp), radius = 5.dp)
                    }
                }
            }

            pager.error != null && pager.items.isEmpty() -> ErrorState(
                message = pager.error!!,
                onRetry = { scope.launch { pager.refresh() } },
            )

            pager.items.isEmpty() -> StateMessage(title = "Belum ada judul di sini")

            else -> LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                itemsIndexed(pager.items, key = { _, anime -> anime.slug }) { _, anime ->
                    AnimeCard(anime = anime, onClick = { onOpen(anime) }, modifier = Modifier.fillMaxWidth())
                }
                if (pager.loadingMore) {
                    item {
                        KyoraSkeleton(Modifier.fillMaxWidth().aspectRatio(2f / 3f), radius = 15.dp)
                    }
                }
            }
        }
    }
}
