package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.PagedAnimeList
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.StateMessage
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Pencarian judul anime dengan debounce, memakai endpoint `search`. */
@Composable
fun SearchScreen(
    onOpen: (Anime) -> Unit,
    onBrowseGenre: () -> Unit,
    onBrowseType: () -> Unit,
    onBrowseAz: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    // rememberSaveable: kueri dan hasil pencarian bertahan saat pengguna membuka detail lalu
    // menekan kembali — sebelumnya layar kembali kosong karena state ini hilang.
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }

    val pager = remember {
        Pager<Anime> { page -> repo.api.search(submitted, page) }
    }

    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect
        pager.refresh()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
            .padding(horizontal = 16.dp)
    ) {
        KyoraTopBar(title = "Cari Anime", onBack = onBack)

        SearchField(
            value = query,
            onValueChange = { query = it },
            onSubmit = { submitted = query.trim() },
            onClear = {
                query = ""
                submitted = ""
            },
        )

        Spacer(Modifier.height(16.dp))

        Box(Modifier.fillMaxSize()) {
            when {
                submitted.isBlank() -> BrowseShortcuts(
                    onGenre = onBrowseGenre,
                    onType = onBrowseType,
                    onAz = onBrowseAz,
                )
                pager.loading -> SkeletonGrid(count = 12)
                pager.error != null -> ErrorState(
                    message = pager.error!!,
                    onRetry = { scope.launch { pager.refresh() } },
                )
                pager.items.isEmpty() -> StateMessage(
                    title = "Anime tidak ditemukan",
                    subtitle = "Coba kata kunci lain, misalnya \"naruto\".",
                    icon = KyoraIcons.SearchOff,
                )
                else -> PagedAnimeList(
                    pager = pager,
                    onOpen = onOpen,
                    onEndReached = { pager.loadMore() },
                )
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            KyoraIcons.Search,
            contentDescription = null,
            tint = KyoraMutedForeground,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    "Cari judul anime…",
                    color = KyoraMutedForeground,
                    fontSize = 12.5.sp,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = KyoraForeground,
                    fontSize = 12.5.sp,
                ),
                cursorBrush = SolidColor(KyoraPrimary),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSearch = { onSubmit() },
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(KyoraBorder.copy(alpha = 0.6f))
                    .clickable { onClear() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.Close,
                    contentDescription = "Hapus",
                    tint = KyoraForeground,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun BrowseShortcuts(
    onGenre: () -> Unit,
    onType: () -> Unit,
    onAz: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Text(
            "Jelajahi Katalog",
            color = KyoraForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
        BrowseCard("Genre", "40+ kategori genre populer", onGenre)
        BrowseCard("Tipe", "TV Series, Movie, OVA, ONA, Special", onType)
        BrowseCard("A — Z", "Telusuri seluruh katalog secara alfabetis", onAz)
    }
}

@Composable
private fun BrowseCard(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 14.dp)
    ) {
        Text(
            title,
            color = KyoraForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            subtitle,
            color = KyoraMutedForeground,
            fontSize = 10.5.sp,
        )
    }
}
