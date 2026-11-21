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
import com.kyora.app.ui.components.AnimeListRow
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
                com.kyora.app.ui.components.AnimeListSkeleton(count = 8, denganNomor = true)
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
                        EditorialTab(
                            label = day.day,
                            supporting = "${day.count} anime",
                            selected = index == selected,
                            onClick = { selected = index },
                        )
                    }
                }

                val current = days.getOrNull(selected)
                // Gaya tabel: header kolom di atas, lalu baris rata dengan kolom nomor tetap.
                // Pemisah antarbaris adalah garis tipis di tiap baris (lihat AnimeListRow).
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 0.dp, bottom = 108.dp),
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
                            AnimeListRow(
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

/** Baris judul kolom tabel jadwal: nama hari di kiri, jumlah judul di kanan. */
@Composable
private fun ScheduleTableHeader(day: String, count: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "NO",
            color = KyoraMutedForeground,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.width(26.dp),
        )
        Text(
            "JUDUL · ${day.uppercase()}",
            color = KyoraMutedForeground,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.weight(1f).padding(start = 68.dp),
        )
        Text(
            "$count JUDUL",
            color = KyoraMutedForeground,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
        )
    }
    Hairline()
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
            if (dayCount > 0) "$dayCount hari dalam seminggu" else "Rilis mingguan",
            color = KyoraMutedForeground,
            fontSize = 12.sp,
        )
    }
}
