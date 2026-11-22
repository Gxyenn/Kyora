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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.data.ScheduleDay
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.Hairline
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.launch

/**
 * Jadwal rilis mingguan — direnovasi dengan gaya **editorial**.
 *
 * Sebelumnya hari dipilih lewat chip kartu dan tiap anime duduk di kartu berbingkai sendiri.
 * Sekarang: judul besar, hari sebagai tab bergaris bawah, dan baris-baris anime dipisah garis
 * rambut dengan nomor urut — lebih tenang, lebih lapang, dan lebih mudah dipindai mata.
 */
@Composable
fun ScheduleScreen(
    onOpen: (Anime) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var days by remember { mutableStateOf<List<ScheduleDay>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by rememberSaveable { mutableStateOf(0) }

    suspend fun load() {
        loading = true
        error = null
        runCatching { repo.api.schedule() }
            .onSuccess { days = it; selected = 0 }
            .onFailure { error = it.message }
        loading = false
    }

    LaunchedEffect(Unit) { load() }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
            .padding(horizontal = 20.dp)
    ) {
        ScheduleHeader(
            dayCount = days.size,
            currentCount = days.getOrNull(selected)?.items?.size ?: 0,
            onBack = onBack,
        )

        when {
            // Skeleton jadwal: deret tab hari + garis + daftar baris, sama dengan hasil aslinya.
            loading -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.padding(bottom = 12.dp),
                ) {
                    repeat(4) {
                        Column(Modifier.padding(top = 2.dp, bottom = 7.dp)) {
                            com.kyora.app.ui.components.KyoraSkeleton(
                                Modifier.size(width = 46.dp, height = 15.dp),
                                radius = 5.dp,
                            )
                            Spacer(Modifier.height(2.dp))
                            com.kyora.app.ui.components.KyoraSkeleton(
                                Modifier.size(width = 38.dp, height = 11.dp),
                                radius = 4.dp,
                            )
                        }
                    }
                }
                Hairline()
                Spacer(Modifier.height(4.dp))
                com.kyora.app.ui.components.AnimeListSkeleton(count = 8)
            }
            error != null -> ErrorState(message = error!!, onRetry = { scope.launch { load() } })
            days.isEmpty() -> com.kyora.app.ui.components.StateMessage(
                title = "Jadwal kosong",
                subtitle = "Belum ada anime yang dijadwalkan.",
                icon = KyoraIcons.CalendarMonth,
            )
            else -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.padding(bottom = 12.dp),
                ) {
                    itemsIndexed(days) { index, day ->
                        ScheduleDayCard(
                            label = day.day,
                            count = day.count,
                            selected = index == selected,
                            onClick = { selected = index },
                        )
                    }
                }

                val current = days.getOrNull(selected)
                // Kartu anime tetap langsung tampil di bawah tab hari, dengan jarak antarkartu 10dp.
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (current == null || current.items.isEmpty()) {
                        item {
                            com.kyora.app.ui.components.StateMessage(
                                title = "Tidak ada anime yang rilis di hari ${days.getOrNull(selected)?.day ?: ""}",
                                icon = KyoraIcons.CalendarMonth,
                            )
                        }
                    } else {
                        item { ScheduleTableHeader(current.day, current.items.size) }
                        itemsIndexed(
                            current.items,
                            key = { _, a -> a.slug + a.title },
                        ) { index, anime ->
                            ScheduleAnimeCard(
                                anime = anime,
                                index = index,
                                onClick = { onOpen(anime) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Judul bagian di atas kartu: nama hari di kiri, jumlah judul di kanan. */
@Composable
private fun ScheduleDayCard(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(94.dp)
            .clip(shape)
            .background(if (selected) KyoraPrimary.copy(alpha = 0.17f) else KyoraCard)
            .border(
                1.dp,
                if (selected) KyoraPrimary.copy(alpha = 0.75f) else KyoraBorder.copy(alpha = 0.65f),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            label,
            color = if (selected) KyoraPrimary else KyoraForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "$count anime",
            color = KyoraMutedForeground,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ScheduleAnimeCard(
    anime: Anime,
    index: Int,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.65f), shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Box(
            Modifier
                .size(width = 78.dp, height = 112.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(KyoraBorder.copy(alpha = 0.25f)),
        ) {
            if (!anime.poster.isNullOrBlank()) {
                AsyncImage(
                    model = anime.poster,
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(KyoraPrimary.copy(alpha = 0.9f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(
                    "#${index + 1}",
                    color = KyoraForeground,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                anime.title,
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 18.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "EP ${anime.episode ?: "-"}",
                color = KyoraPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Jadwal tayang mingguan",
                color = KyoraMutedForeground,
                fontSize = 10.sp,
            )
        }
        androidx.compose.material3.Icon(
            KyoraIcons.ChevronRight,
            contentDescription = "Buka anime",
            tint = KyoraMutedForeground,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ScheduleTableHeader(day: String, count: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            day,
            color = KyoraForeground,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Text(
            "$count judul",
            color = KyoraMutedForeground,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ScheduleHeader(
    dayCount: Int,
    currentCount: Int,
    onBack: (() -> Unit)?,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 14.dp, bottom = 12.dp)
    ) {
        if (onBack != null) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(KyoraCard)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    KyoraIcons.ArrowBack,
                    contentDescription = "Kembali",
                    tint = KyoraForeground,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        Text(
            "Jadwal Rilis",
            color = KyoraForeground,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.4).sp,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            if (dayCount > 0) "$dayCount hari tersedia · $currentCount anime hari ini" else "Rilis mingguan",
            color = KyoraMutedForeground,
            fontSize = 12.sp,
        )
    }
}
