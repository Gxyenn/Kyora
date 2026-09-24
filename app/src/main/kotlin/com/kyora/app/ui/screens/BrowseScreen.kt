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
import com.kyora.app.ui.components.EditorialTab
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.Hairline
import com.kyora.app.ui.components.PagedAnimeList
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
 * Kategori sebagai tab ber-garis bawah, lalu daftar anime memakai [PagedAnimeList] — baris yang
 * sama dengan layar Jadwal, lengkap dengan badge EP yang mencolok. Jadi Browse dan Jadwal
 * terasa satu keluarga, dan nomor episode langsung terlihat.
 */
@Composable
fun BrowseScreen(
    onOpen: (Anime) -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(CATEGORIES.first().action) }

    val selectedIndex = CATEGORIES.indexOfFirst { it.action == selected }.coerceAtLeast(0)

    val pager = remember(selected) {
        Pager<Anime> { page -> repo.api.list(selected, page) }
    }

    LaunchedEffect(selected) { pager.refresh() }

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
    ) {
        BrowseHeader(
            selectedIndex = selectedIndex,
            selectedAction = selected,
            onSelect = { selected = it },
        )

        when {
            pager.loading -> Box(Modifier.padding(horizontal = 20.dp)) {
                SkeletonGrid(count = 8)
            }

            pager.error != null -> ErrorState(
                message = pager.error!!,
                onRetry = { scope.launch { pager.refresh() } },
            )

            else -> PagedAnimeList(
                pager = pager,
                onOpen = onOpen,
                modifier = Modifier.padding(horizontal = 20.dp),
                onEndReached = { pager.loadMore() },
            )
        }
    }
}

@Composable
private fun BrowseHeader(
    selectedIndex: Int,
    selectedAction: String,
    onSelect: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 14.dp, bottom = 12.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(
                    "Browse",
                    color = KyoraForeground,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Katalog anime",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                "%02d / %02d".format(selectedIndex + 1, CATEGORIES.size),
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.height(14.dp))
        Hairline(Modifier.padding(horizontal = 20.dp))

        Spacer(Modifier.height(10.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            items(CATEGORIES, key = { it.action }) { category ->
                EditorialTab(
                    label = category.label,
                    selected = category.action == selectedAction,
                    onClick = { onSelect(category.action) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
