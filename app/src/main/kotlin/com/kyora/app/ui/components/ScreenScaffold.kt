package com.kyora.app.ui.components

import androidx.compose.ui.layout.layout
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.Anime
import com.kyora.app.ui.Pager
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraPrimary

/** Kepala ringkas: tombol kembali sejajar dengan isinya, supaya daftar mendapat ruang lega. */
@Composable
fun KyoraCompactHeader(
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(com.kyora.app.ui.theme.KacaBrush)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.ArrowBack,
                    contentDescription = "Kembali",
                    tint = KyoraForeground,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

/** Judul satu-dua baris untuk [KyoraCompactHeader]. */
@Composable
fun KyoraCompactTitle(title: String, subtitle: String? = null) {
    Column {
        Text(
            title,
            color = KyoraForeground,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                subtitle,
                color = com.kyora.app.ui.theme.KyoraMutedForeground,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Top bar ringkas dengan tombol kembali opsional. */
@Composable
fun KyoraTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            // Padding kiri-kanan diperbesar: tombol back & ikon sebelah kanan tidak lagi
            // menempel ke tepi layar / bertabrakan dengan gesture area HP.
            .padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            // Tombol kembali: visual 36 dp tetap, tetapi area sentuhnya diperluas ke segala arah
            // supaya tidak bentrok dengan gestur tepi sistem (swipe dari kiri/kanan layar).
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(com.kyora.app.ui.theme.KacaBrush)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.ArrowBack,
                    contentDescription = "Kembali",
                    tint = KyoraForeground,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(11.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = KyoraForeground,
                fontSize = 19.sp,
                letterSpacing = (-0.3).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = com.kyora.app.ui.theme.KyoraMutedForeground,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
    }
}

/**
 * Grid anime 3 kolom dengan paging otomatis saat scroll menyentuh bagian bawah,
 * plus header bebas (chip filter, dsb) yang ikut ter-scroll.
 */
/**
 * Versi **daftar satu baris** dari [PagedAnimeGrid].
 *
 * Dipakai layar yang lebih enak dibaca menurun (hasil pencarian, jadwal): poster kecil di kiri,
 * judul dan keterangan di kanan. Kisi tiga kolom memaksa judul terpotong dan membuat keterangan
 * seperti "Episode 12" tidak muat.
 */
@Composable
fun PagedAnimeList(
    pager: Pager<Anime>,
    onOpen: (Anime) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() },
    header: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 108.dp),
    onEndReached: suspend () -> Unit,
) {
    val shouldLoadMore by remember {
        derivedStateOf {
            val terakhir = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && terakhir >= total - 6
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { shouldLoadMore }.collect { if (it) onEndReached() }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().lebarkan(16.dp),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (header != null) item { Box(Modifier.padding(horizontal = 16.dp)) { header() } }

        itemsIndexed(
            items = pager.items,
            key = { index, a -> "${a.slug}-$index" },
        ) { index, anime ->
            AnimeListRow(anime = anime, index = index, onClick = { onOpen(anime) })
        }

        item {
            Box(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (pager.loadingMore) KyoraFaceLoadingRing(size = 46.dp)
            }
        }
    }
}

@Composable
fun PagedAnimeGrid(
    pager: Pager<Anime>,
    onOpen: (Anime) -> Unit,
    modifier: Modifier = Modifier,
    // rememberSaveable, bukan rememberLazyGridState: posisi gulir ikut tersimpan saat layar
    // ditinggalkan (mis. membuka detail), lalu dipulihkan persis saat kembali. Dengan
    // rememberLazyGridState, daftar selalu kembali ke paling atas.
    gridState: LazyGridState = rememberSaveable(saver = LazyGridState.Saver) { LazyGridState() },
    header: (@Composable () -> Unit)? = null,
    /** Jarak tepi kisi. Layar yang sudah punya padding sendiri bisa mengosongkan sisi kiri/kanan. */
    contentPadding: PaddingValues = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
    onEndReached: suspend () -> Unit,
) {
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 6
        }
    }

    LaunchedEffect(gridState) {
        snapshotFlow { shouldLoadMore }.collect { if (it) onEndReached() }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        state = gridState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (header != null) {
            item(span = { GridItemSpan(maxLineSpan) }) { header() }
        }

        gridItemsIndexed(
            items = pager.items,
            key = { index, a -> "${a.slug}-$index" },
        ) { _, anime ->
            AnimeCard(anime = anime, onClick = { onOpen(anime) })
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    // Halaman berikutnya sedang diambil: memakai penanda yang sama dengan
                    // halaman detail (potret + cincin), ukuran kecil karena hanya penanda tambahan.
                    pager.loadingMore -> KyoraFaceLoadingRing(size = 46.dp)
                    !pager.hasMore && pager.items.isNotEmpty() -> Text(
                        "— akhir daftar —",
                        color = com.kyora.app.ui.theme.KyoraMutedForeground,
                        fontSize = 10.5.sp,
                    )
                }
            }
        }
    }
}

/** Judul seksi sederhana di dalam konten grid. */
@Composable
fun GridSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = KyoraForeground,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(bottom = 4.dp),
    )
}

@Composable
fun IconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = KyoraForeground,
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(17.dp))
    }
}

/**
 * Daftar anime dengan paging otomatis, memakai [AnimeListRow] yang sama dengan layar Jadwal.
 * Dipakai di Browse, Genre/Tipe/A–Z, Search, dan katalog "Lihat Semua" supaya semuanya seragam.
 */
@Composable
fun PagedAnimeList(
    pager: Pager<Anime>,
    onOpen: (Anime) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    numbered: Boolean = false,
    header: (@Composable () -> Unit)? = null,
    skipFirst: Boolean = false,
    onEndReached: suspend () -> Unit,
) {
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 6
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { shouldLoadMore }.collect { if (it) onEndReached() }
    }

    // `skipFirst` dipakai Browse: item pertama tampil sebagai kartu unggulan di [header].
    val rows = if (skipFirst) pager.items.drop(1) else pager.items

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().lebarkan(16.dp),
        contentPadding = PaddingValues(bottom = 108.dp),
        // Jarak antar kartu; garis pemisah lama dihapus karena tiap baris kini punya kartunya
        // sendiri — daftar jadi terlihat rapi dan setiap judul mudah dibedakan.
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (header != null) {
            item { Box(Modifier.padding(horizontal = 16.dp)) { header() } }
        }

        itemsIndexed(
            items = rows,
            key = { index, a -> "${a.slug}-$index" },
        ) { index, anime ->
            AnimeListRow(
                anime = anime,
                index = if (numbered) (if (skipFirst) index + 1 else index) else null,
                onClick = { onOpen(anime) },
            )
        }

        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    // Halaman berikutnya sedang diambil: memakai penanda yang sama dengan
                    // halaman detail (potret + cincin), ukuran kecil karena hanya penanda tambahan.
                    pager.loadingMore -> KyoraFaceLoadingRing(size = 46.dp)
                    !pager.hasMore && pager.items.isNotEmpty() -> Text(
                        "— akhir daftar —",
                        color = com.kyora.app.ui.theme.KyoraMutedForeground,
                        fontSize = 10.5.sp,
                    )
                }
            }
        }

        item {
            LaunchedEffect(pager.items.size) { pager.loadMore() }
            Spacer(Modifier.height(1.dp))
        }
    }
}

/**
 * Melebarkan elemen sebesar [sisi] ke kiri dan kanan, menembus padding induknya — dipakai daftar
 * kartu supaya kartunya menyentuh tepi layar sementara judul di atasnya tetap berjarak.
 */
fun Modifier.lebarkan(sisi: androidx.compose.ui.unit.Dp): Modifier = layout { measurable, constraints ->
    val tambah = sisi.roundToPx()
    val lebar = constraints.maxWidth + tambah * 2
    val isi = measurable.measure(constraints.copy(minWidth = lebar, maxWidth = lebar))
    layout(constraints.maxWidth, isi.height) { isi.place(-tambah, 0) }
}
