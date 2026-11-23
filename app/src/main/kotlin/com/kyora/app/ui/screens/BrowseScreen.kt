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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.EpisodeBadge
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.PagedAnimeList
import com.kyora.app.ui.components.PillTab
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraChatTo
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.aksiGradien
import com.kyora.app.ui.theme.KyoraVioletDeep
import com.kyora.app.ui.theme.KyoraVioletSoft
import kotlinx.coroutines.launch

/** Satu kategori di layar Browse. `action` adalah nama endpoint katalog. */
private data class BrowseCategory(val action: String, val label: String)

private val CATEGORIES = listOf(
    BrowseCategory("popular", "Populer"),
    BrowseCategory("ongoing", "Ongoing"),
    BrowseCategory("completed", "Selesai"),
    BrowseCategory("recommended", "Rekomendasi"),
)

/**
 * Layar Browse.
 *
 * Alih-alih grid yang datar, halaman ini punya tiga lapis yang membuatnya terasa hidup:
 *  1. tab kategori berbentuk pil bergradien (terpilih menyala, lainnya kartu berbingkai);
 *  2. **kartu unggulan** besar dari judul teratas kategori — poster penuh dengan info di atasnya;
 *  3. sisanya sebagai daftar bernomor, seragam dengan Jadwal dan Cari.
 */
@Composable
fun BrowseScreen(
    onOpen: (Anime) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val tabs = rememberPagerState(initialPage = 0) { CATEGORIES.size }
    val selectedAction = CATEGORIES[tabs.currentPage].action

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
    ) {
        BrowseHeader(
            selectedIndex = tabs.currentPage,
            selectedAction = selectedAction,
            onSelect = { action ->
                val i = CATEGORIES.indexOfFirst { it.action == action }.coerceAtLeast(0)
                scope.launch { tabs.animateScrollToPage(i) }
            },
        )

        // Tiap kategori punya HorizontalPager sendiri sehingga bisa digeser ke kiri/kanan.
        // Pager kategori (tabs) dan pager item hidup berdampingan: yang luar menggeser tab,
        // yang dalam menggulir daftar judul.
        HorizontalPager(
            state = tabs,
            modifier = Modifier.fillMaxSize(),
            key = { CATEGORIES[it].action },
        ) { index ->
            BrowseCategoryList(
                action = CATEGORIES[index].action,
                onOpen = onOpen,
            )
        }
    }
}

/** Satu halaman kategori: kartu unggulan dari judul teratas + sisanya sebagai daftar bernomor. */
@Composable
private fun BrowseCategoryList(
    action: String,
    onOpen: (Anime) -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val pager = remember(action) {
        Pager<Anime> { page -> repo.api.list(action, page) }
    }
    LaunchedEffect(action) { pager.refresh() }

    when {
        // Skeleton = kartu unggulan + daftar baris, persis susunan hasil aslinya.
        pager.loading -> Column(Modifier.padding(horizontal = 20.dp)) {
            FeaturedBrowseSkeleton()
            Spacer(Modifier.height(16.dp))
            com.kyora.app.ui.components.AnimeListSkeleton(count = 6)
        }

        pager.error != null -> ErrorState(
            message = pager.error!!,
            onRetry = { scope.launch { pager.refresh() } },
        )

        else -> PagedAnimeList(
            pager = pager,
            onOpen = onOpen,
            modifier = Modifier.padding(horizontal = 20.dp),
            numbered = true,
            skipFirst = true,
            header = {
                pager.items.firstOrNull()?.let { featured ->
                    Column {
                        FeaturedBrowseCard(featured) { onOpen(featured) }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            },
            onEndReached = { pager.loadMore() },
        )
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
            .padding(top = 14.dp, bottom = 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(
                    "Jelajah",
                    color = KyoraForeground,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Telusuri katalog anime & donghua",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(com.kyora.app.ui.theme.KacaBrush)
                    .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    "%02d / %02d".format(selectedIndex + 1, CATEGORIES.size),
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Spacer(Modifier.height(13.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            items(CATEGORIES, key = { it.action }) { category ->
                PillTab(
                    label = category.label,
                    selected = category.action == selectedAction,
                    onClick = { onSelect(category.action) },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

/** Kartu unggulan Jelajah: poster di kiri, informasi & aksi di kanan. */
@Composable
private fun FeaturedBrowseCard(anime: Anime, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            // Kartu transparan, tanpa gradasi — sama seperti kartu riwayat & list lain.
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(10.dp),
    ) {
        Box(
            Modifier
                .size(width = 104.dp, height = 150.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(KyoraBorder.copy(alpha = 0.25f)),
        ) {
            anime.poster?.let {
                AsyncImage(
                    model = it,
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "UNGGULAN",
                color = KyoraPrimary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                anime.title,
                color = KyoraForeground,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(7.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                anime.type?.takeIf { it.isNotBlank() }?.let { BrowseTag(it) }
                anime.status?.takeIf { it.isNotBlank() }?.let { BrowseTag(it) }
                anime.episode?.takeIf { it.isNotBlank() }?.let { BrowseTag("Ep $it") }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                anime.score?.let { s ->
                    Icon(
                        KyoraIcons.Star,
                        contentDescription = null,
                        tint = KyoraGold,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        com.kyora.app.ui.components.formatScore(s),
                        color = KyoraForeground,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Tonton",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/** Tag kecil netral untuk kartu unggulan. */
@Composable
private fun BrowseTag(text: String) {
    Text(
        text,
        color = KyoraMutedForeground,
        fontSize = 8.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/** Chip kaca kecil untuk tipe/kualitas di atas poster. */
@Composable
private fun MiniGlassChip(label: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.5.dp)
    ) {
        Text(
            label,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Skeleton kartu unggulan — ukuran sama dengan [FeaturedBrowseCard]: poster 104×150, label
 * "UNGGULAN" (asli), judul dua baris, tag, dan baris skor/aksi di bawah.
 */
@Composable
private fun FeaturedBrowseSkeleton() {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(16.dp))
            .padding(10.dp),
    ) {
        com.kyora.app.ui.components.KyoraSkeleton(
            Modifier.size(width = 104.dp, height = 150.dp),
            radius = 12.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).height(150.dp)) {
            Text(
                "UNGGULAN",
                color = KyoraPrimary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.height(5.dp))
            com.kyora.app.ui.components.KyoraSkeleton(
                Modifier.fillMaxWidth(0.95f).height(16.dp),
                radius = 6.dp,
            )
            Spacer(Modifier.height(4.dp))
            com.kyora.app.ui.components.KyoraSkeleton(
                Modifier.fillMaxWidth(0.6f).height(16.dp),
                radius = 6.dp,
            )
            Spacer(Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(38, 50, 40).forEach { w ->
                    com.kyora.app.ui.components.KyoraSkeleton(
                        Modifier.size(width = w.dp, height = 16.dp),
                        radius = 50.dp,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.kyora.app.ui.components.KyoraSkeleton(
                    Modifier.size(width = 34.dp, height = 14.dp),
                    radius = 5.dp,
                )
                Spacer(Modifier.weight(1f))
                com.kyora.app.ui.components.KyoraSkeleton(
                    Modifier.size(width = 70.dp, height = 24.dp),
                    radius = 50.dp,
                )
            }
        }
    }
}
