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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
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
import com.kyora.app.data.ScheduleDay
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.launch

/** Jadwal rilis mingguan — dipisah per hari seperti endpoint `schedule`. */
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
            .padding(horizontal = 16.dp)
    ) {
        KyoraTopBar(title = "Jadwal Rilis", subtitle = "Senin — Minggu", onBack = onBack)

        when {
            loading -> SkeletonGrid(count = 9)
            error != null -> ErrorState(message = error!!, onRetry = { scope.launch { load() } })
            days.isEmpty() -> com.kyora.app.ui.components.StateMessage(
                title = "Jadwal kosong",
                subtitle = "Belum ada anime yang dijadwalkan.",
                icon = KyoraIcons.CalendarMonth,
            )
            else -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp),
                ) {
                    itemsIndexed(days) { index, day ->
                        DayChip(
                            label = day.day,
                            count = day.count,
                            selected = index == selected,
                            onClick = { selected = index },
                        )
                    }
                }
                val current = days.getOrNull(selected)
                LazyColumn(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 108.dp),
                ) {
                    if (current == null || current.items.isEmpty()) {
                        item {
                            com.kyora.app.ui.components.StateMessage(
                                title = "Tidak ada anime yang rilis di hari ${days.getOrNull(selected)?.day ?: ""}",
                                icon = KyoraIcons.CalendarMonth,
                            )
                        }
                    } else {
                        items(current.items, key = { it.slug + it.title }) { anime ->
                            ScheduleRow(anime) { onOpen(anime) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayChip(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) KyoraPrimary.copy(alpha = 0.15f) else KyoraCard)
            .border(
                1.dp,
                if (selected) KyoraPrimary.copy(alpha = 0.45f) else KyoraBorder,
                RoundedCornerShape(14.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            color = if (selected) KyoraPrimary else KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "$count anime",
            color = KyoraMutedForeground,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun ScheduleRow(anime: Anime, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 54.dp, height = 72.dp)
                .clip(RoundedCornerShape(10.dp))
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
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                anime.type?.let {
                    Text(it, color = KyoraMutedForeground, fontSize = 10.sp)
                }
                anime.quality?.let {
                    Text("  •  ", color = KyoraMutedForeground.copy(alpha = 0.5f), fontSize = 10.sp)
                    Text(it, color = KyoraMutedForeground, fontSize = 10.sp)
                }
                anime.episode?.let {
                    Text("  •  ", color = KyoraMutedForeground.copy(alpha = 0.5f), fontSize = 10.sp)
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
