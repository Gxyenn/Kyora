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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.PagedAnimeGrid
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

/**
 * Pencarian anime.
 *
 * Saat pengguna mengetik, muncul **saran pintar** — hasil pencarian yang cocok dengan apa yang
 * diketik (mis. "bouto" → "Boruto") — dan bisa langsung dibuka. Hasil pencarian penuh
 * ditampilkan sebagai grid kartu yang sama dengan beranda.
 */
@Composable
fun SearchScreen(
    onOpen: (Anime) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<Anime>>(emptyList()) }

    val pager = remember {
        Pager<Anime> { page -> repo.api.search(submitted, page) }
    }

    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect
        pager.refresh()
    }

    // Saran pintar: debounce 280 ms supaya tidak memanggil API tiap ketukan huruf.
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.isBlank() || q.equals(submitted, ignoreCase = true)) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(280)
        runCatching { repo.api.search(q, 1) }
            .onSuccess { suggestions = it.items.take(8) }
            .onFailure { suggestions = emptyList() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
            // imePadding: daftar saran/hasil ikut naik saat keyboard muncul, jadi bagian bawah
            // (footer) tidak tertutup keyboard.
            .imePadding()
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
                suggestions = emptyList()
            },
        )

        Spacer(Modifier.height(16.dp))

        Box(Modifier.fillMaxSize()) {
            when {
                submitted.isBlank() && query.isNotBlank() -> SuggestionList(
                    suggestions = suggestions,
                    onOpen = onOpen,
                )

                submitted.isBlank() -> StateMessage(
                    title = "Cari anime favoritmu",
                    subtitle = "Mulai ketik judulnya — saran akan muncul otomatis.",
                    icon = KyoraIcons.Search,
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

                else -> PagedAnimeGrid(
                    pager = pager,
                    onOpen = onOpen,
                    onEndReached = { pager.loadMore() },
                )
            }
        }
    }
}

/** Daftar saran pintar saat mengetik. */
@Composable
private fun SuggestionList(
    suggestions: List<Anime>,
    onOpen: (Anime) -> Unit,
) {
    if (suggestions.isEmpty()) {
        StateMessage(
            title = "Mencari…",
            subtitle = "Hasil yang cocok akan muncul di sini.",
            icon = KyoraIcons.Search,
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Text(
                "Rekomendasi cerdas",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
            )
        }
        items(suggestions, key = { it.slug }) { anime ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(KyoraCard)
                    .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable { onOpen(anime) }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(width = 42.dp, height = 58.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(KyoraBorder)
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
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        anime.title,
                        color = KyoraForeground,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    anime.type?.let {
                        Spacer(Modifier.height(2.dp))
                        Text(it, color = KyoraMutedForeground, fontSize = 10.sp)
                    }
                }
                Icon(
                    KyoraIcons.ChevronRight,
                    contentDescription = null,
                    tint = KyoraMutedForeground,
                    modifier = Modifier.size(16.dp),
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
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            KyoraIcons.Search,
            contentDescription = null,
            tint = KyoraMutedForeground,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(10.dp))
        // Gaya teks dipakai bersama oleh placeholder dan input, sehingga kursor (blink) duduk
        // rapi di garis yang sama dan tidak melewati batas bawah kolom pencarian.
        val inputStyle = TextStyle(
            color = KyoraForeground,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = 18.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "Cari judul anime…",
                    color = KyoraMutedForeground,
                    style = inputStyle,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = inputStyle,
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
