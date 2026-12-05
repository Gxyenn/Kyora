package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.PagedAnimeList
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.kyoraBackdropBrush
import kotlinx.coroutines.launch

/** Judul manusiawi untuk setiap aksi katalog VelyDocs. */
fun actionTitle(action: String): String = when (action) {
    "ongoing" -> "Update Terbaru"
    // Alias lama: tautan/notifikasi versi sebelumnya masih bisa membawa action ini.
    "recent-updates" -> "Update Terbaru"
    "popular" -> "Populer"
    "recommended" -> "Rekomendasi"
    "completed" -> "Selesai"
    "hype" -> "Hype"
    "anime-list" -> "Daftar Anime"
    else -> action.replaceFirstChar { it.uppercase() }
}

/** Layar daftar katalog dengan paging tak terbatas. */
@Composable
fun ListScreen(
    action: String,
    onOpen: (Anime) -> Unit,
    onBack: (() -> Unit)? = null,
    title: String = actionTitle(action),
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val pager = remember(action) {
        Pager<Anime> { page -> repo.api.list(action, page) }
    }

    LaunchedEffect(action) { pager.refresh() }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
            .padding(horizontal = 16.dp)
    ) {
        com.kyora.app.ui.components.KyoraCompactHeader(onBack = onBack) {
            com.kyora.app.ui.components.KyoraCompactTitle(title)
        }
        Box(Modifier.fillMaxSize()) {
            when {
                pager.loading -> com.kyora.app.ui.components.AnimeListSkeleton(count = 8)
                pager.error != null -> ErrorState(
                    message = pager.error!!,
                    onRetry = { scope.launch { pager.refresh() } },
                )
                else -> PagedAnimeList(
                    pager = pager,
                    onOpen = onOpen,
                    numbered = false,
                    onEndReached = { pager.loadMore() },
                )
            }
        }
    }
}
