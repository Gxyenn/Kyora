package com.kyora.app.ui.screens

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
import com.kyora.app.ui.components.EditorialTab
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.Hairline
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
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
    var selected by remember { mutableStateOf(0) }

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
            .background(kyoraBackdropBrush())
            .padding(horizontal = 20.dp)
    ) {
        ScheduleHeader(
            dayCount = days.size,
            currentCount = days.getOrNull(selected)?.items?.size ?: 0,
            onBack = onBack,
        )

        when {
            loading -> SkeletonGrid(count = 8)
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
                        EditorialTab(
                            label = day.day,
                            supporting = "${day.count} anime",
                            selected = index == selected,
                            onClick = { selected = index },
                        )
                    }
                }
                Hairline()

                val current = days.getOrNull(selected)
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 108.dp),
                ) {
                    if (current == null || current.items.isEmpty()) {
                        item {
                            com.kyora.app.ui.components.StateMessage(
                                title = "Tidak ada anime yang rilis di hari ${days.getOrNull(selected)?.day ?: ""}",
                                icon = KyoraIcons.CalendarMonth,
                            )
                        }
                    } else {
                        itemsIndexed(
                            current.items,
                            key = { _, a -> a.slug + a.title },
                        ) { index, anime ->
                            ScheduleRow(anime = anime, index = index) { onOpen(anime) }
                            if (index < current.items.lastIndex) Hairline()
                        }
                    }
                }
            }
        }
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
            .padding(top = 14.dp, bottom = 14.dp)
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
        Row(verticalAlignment = Alignment.Bottom) {
            Column {
                Text(
                    "Jadwal",
                    color = KyoraForeground,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1.2).sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Rilis mingguan",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    letterSpacing = 0.4.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                if (currentCount > 0) "$currentCount judul" else "$dayCount hari",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }
        Spacer(Modifier.height(16.dp))
        Hairline()
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ScheduleRow(anime: Anime, index: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "%02d".format(index + 1),
            color = KyoraMutedForeground.copy(alpha = 0.75f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(24.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(width = 54.dp, height = 74.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(KyoraCard)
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
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                anime.title,
                color = KyoraForeground,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                anime.type?.let {
                    Text(it.uppercase(), color = KyoraMutedForeground, fontSize = 9.5.sp, letterSpacing = 0.6.sp)
                }
                anime.quality?.let {
                    Text("  ·  ", color = KyoraMutedForeground.copy(alpha = 0.5f), fontSize = 10.sp)
                    Text(it.uppercase(), color = KyoraMutedForeground, fontSize = 9.5.sp, letterSpacing = 0.6.sp)
                }
                anime.episode?.let {
                    Text("  ·  ", color = KyoraMutedForeground.copy(alpha = 0.5f), fontSize = 10.sp)
                    Text(
                        "EP $it",
                        color = KyoraPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
