package com.kyora.app.ui.screens

import kotlin.math.roundToInt
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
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

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
    ) {
        BrowseHeader(
            selectedIndex = tabs.currentPage,
            selectedAction = selectedAction,
            // Dibaca saat tata letak, jadi penanda mengikuti geseran tanpa menyusun ulang layar.
            posisi = { tabs.currentPage + tabs.currentPageOffsetFraction },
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
    selectedIndex: Int,
    selectedAction: String,
    posisi: () -> Float,
    onSelect: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        com.kyora.app.ui.components.KyoraPageTitle(
            title = "Jelajah",
            subtitle = "Telusuri katalog anime & donghua",
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        CategoryBar(selectedAction = selectedAction, posisi = posisi, onSelect = onSelect)
        Spacer(Modifier.height(14.dp))
    }
}

/**
 * Bar kategori selebar layar: penanda bergradien **meluncur mengikuti geseran** halaman,
 * ikon kategori aktif naik di atas lingkaran terang.
 */
@Composable
private fun CategoryBar(selectedAction: String, posisi: () -> Float, onSelect: (String) -> Unit) {
    val bar = RoundedCornerShape(26.dp)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(bar)
            .background(KyoraCard)
            .border(1.dp, KyoraPrimary.copy(alpha = 0.22f), bar)
            .padding(5.dp),
    ) {
        val lebar = maxWidth / CATEGORIES.size
        val lebarPx = with(LocalDensity.current) { lebar.toPx() }
        Box(
            Modifier
                .offset { IntOffset((lebarPx * posisi()).roundToInt(), 0) }
                .size(width = lebar, height = 66.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
        )
        Row(Modifier.fillMaxWidth()) {
            CATEGORIES.forEach { category ->
                val aktif = category.action == selectedAction
                val warna = if (aktif) Color.White else KyoraMutedForeground
                Column(
                    Modifier
                        .weight(1f)
                        .height(66.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .kyoraClickable { onSelect(category.action) }
                        .semantics { selected = aktif },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (aktif) Color.White.copy(alpha = 0.20f) else Color.Transparent),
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
                            tint = warna,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        category.label,
                        color = warna,
                        fontSize = 10.5.sp,
                        fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
