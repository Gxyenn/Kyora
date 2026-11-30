package com.kyora.app.ui.screens

import com.kyora.app.ui.components.rememberHeaderLipat
import com.kyora.app.ui.components.KerangkaHeaderLipat
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.kyora.app.ui.theme.kacaCair
import com.kyora.app.ui.theme.kacaCairDatar
import com.kyora.app.ui.components.kyoraClickable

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

    val lipat = rememberHeaderLipat()
    // Ganti kategori = header tampil lagi.
    LaunchedEffect(tabs.currentPage) { lipat.tampilkan() }

    KerangkaHeaderLipat(
        keadaan = lipat,
        modifier = Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
        header = {
            BrowseHeader(
                selectedAction = selectedAction,
                onSelect = { action ->
                    val i = CATEGORIES.indexOfFirst { it.action == action }.coerceAtLeast(0)
                    scope.launch { tabs.animateScrollToPage(i) }
                },
            )
        },
    ) {
        // Tiap kategori punya halaman sendiri sehingga bisa digeser ke kiri/kanan.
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
        pager.loading -> Column(Modifier.padding(horizontal = 16.dp)) {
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
            modifier = Modifier.padding(horizontal = 16.dp),
            numbered = true,
            skipFirst = true,
            header = {
                pager.items.firstOrNull()?.let { featured ->
                    Column {
                        FeaturedBrowseCard(featured, onClick = { onOpen(featured) })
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
    selectedAction: String,
    onSelect: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        com.kyora.app.ui.components.KyoraPageTitle(
            title = "Jelajah",
            modifier = Modifier.padding(horizontal = 16.dp),
            ringkas = true,
        )
        CategoryBar(selectedAction = selectedAction, onSelect = onSelect)
    }
}

/** Tab kategori: deret kapsul berikon yang bisa digeser; kapsul aktif terisi gradien aksen. */
@Composable
private fun CategoryBar(selectedAction: String, onSelect: (String) -> Unit) {
    val daftar = rememberLazyListState()
    val terpilih = CATEGORIES.indexOfFirst { it.action == selectedAction }.coerceAtLeast(0)
    LaunchedEffect(terpilih) { daftar.animateScrollToItem((terpilih - 1).coerceAtLeast(0)) }
    LazyRow(
        state = daftar,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(CATEGORIES, key = { it.action }) { category ->
            val aktif = category.action == selectedAction
            val bentuk = RoundedCornerShape(50)
            Row(
                Modifier
                    .height(48.dp)
                    .clip(bentuk)
                    .then(
                        if (aktif) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        else Modifier.background(KyoraCard)
                    )
                    .border(
                        1.dp,
                        if (aktif) Color.White.copy(alpha = 0.30f) else KyoraPrimary.copy(alpha = 0.20f),
                        bentuk,
                    )
                    .kyoraClickable { onSelect(category.action) }
                    .semantics { selected = aktif }
                    .padding(start = 7.dp, end = 17.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (aktif) Color.White else KyoraPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        when (category.action) {
                            "popular" -> KyoraIcons.Whatshot
                            "ongoing" -> KyoraIcons.LiveTv
                            "completed" -> KyoraIcons.CheckCircle
                            else -> KyoraIcons.Star
                        },
                        contentDescription = null,
                        tint = if (aktif) Color(0xFF1D4ED8) else KyoraPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    category.label,
                    color = if (aktif) Color.White else KyoraMutedForeground,
                    fontSize = 13.sp,
                    fontWeight = if (aktif) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

private val FEATURED_H = 212.dp

/** Kartu unggulan Jelajah: spanduk berlatar poster, dengan poster tajam dan tombol tonton. */
@Composable
internal fun FeaturedBrowseCard(
    anime: Anime,
    onClick: () -> Unit,
    label: String = "#1 UNGGULAN",
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(FEATURED_H)
            .kyoraClickable(onClick = onClick)
            .clip(shape)
            .background(KyoraCard)
            .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), shape),
    ) {
        anime.poster?.let {
            AsyncImage(
                model = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.40f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(KyoraCard.copy(alpha = 0.35f), KyoraCard.copy(alpha = 0.92f)),
                    )
                )
        )
        Row(Modifier.fillMaxSize().padding(14.dp)) {
            Box(
                Modifier
                    .size(width = 126.dp, height = 184.dp)
                    .clip(RoundedCornerShape(16.dp))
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
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).height(184.dp)) {
                Text(
                    label,
                    color = KyoraGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(KyoraGold.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    anime.title,
                    color = KyoraForeground,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.weight(1f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    anime.score?.takeIf { it.isNotBlank() }?.let {
                        BrowseTag("★ ${com.kyora.app.ui.components.formatScore(it)}")
                    }
                    anime.type?.takeIf { it.isNotBlank() }?.let { BrowseTag(it) }
                    com.kyora.app.ui.components.EpisodeBadgeText(anime.episode)
                        ?.let { BrowseTag("Ep $it") }
                }
                Spacer(Modifier.height(9.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "Tonton",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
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
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .kacaCairDatar(RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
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

/** Skeleton kartu unggulan, setinggi [FeaturedBrowseCard]. */
@Composable
private fun FeaturedBrowseSkeleton() {
    com.kyora.app.ui.components.KyoraSkeleton(
        Modifier.fillMaxWidth().height(FEATURED_H),
        radius = 24.dp,
    )
}
