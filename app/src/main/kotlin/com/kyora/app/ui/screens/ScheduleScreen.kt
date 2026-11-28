package com.kyora.app.ui.screens

import com.kyora.app.ui.components.lebarkan
import java.util.Calendar
import com.kyora.app.ui.components.kyoraClickable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.border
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
import com.kyora.app.ui.components.ErrorState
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
 * Sekarang: judul besar, hari sebagai kartu yang bisa digeser (otomatis memilih hari ini),
 * lalu daftar kartu anime.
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
            .onSuccess { days = it; selected = indeksHariIni(it).coerceAtLeast(0) }
            .onFailure { error = it.message }
        loading = false
    }

    LaunchedEffect(Unit) { load() }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
            .padding(horizontal = 16.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 16.dp),
                ) {
                    repeat(5) {
                        com.kyora.app.ui.components.KyoraSkeleton(
                            Modifier.size(width = 62.dp, height = 84.dp),
                            radius = 18.dp,
                        )
                    }
                }
                com.kyora.app.ui.components.AnimeListSkeleton(count = 8)
            }
            error != null -> ErrorState(message = error!!, onRetry = { scope.launch { load() } })
            days.isEmpty() -> com.kyora.app.ui.components.StateMessage(
                title = "Jadwal kosong",
                subtitle = "Belum ada anime yang dijadwalkan.",
                icon = KyoraIcons.CalendarMonth,
            )
            else -> {
                val hariIni = indeksHariIni(days)
                val daftarHari = rememberLazyListState(
                    initialFirstVisibleItemIndex = (selected - 2).coerceAtLeast(0),
                )
                LazyRow(
                    state = daftarHari,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 16.dp),
                ) {
                    itemsIndexed(days) { index, day ->
                        DayCard(
                            day = day,
                            selected = index == selected,
                            today = index == hariIni,
                            onClick = { selected = index },
                        )
                    }
                }

                val current = days.getOrNull(selected)
                if (current != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(width = 4.dp, height = 20.dp)
                                .clip(RoundedCornerShape(50))
                                .background(KyoraPrimary)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            if (selected == hariIni) "${current.day} · Hari ini" else current.day,
                            color = KyoraForeground,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${current.items.size} judul",
                            color = KyoraMutedForeground,
                            fontSize = 12.sp,
                        )
                    }
                }

                // Jarak antar kartu sama dengan daftar di Browse/Cari (10dp, tanpa garis pemisah).
                // Dulu baris-barisnya dempet + garis rambut di sela-selanya, sehingga tepi membulat
                // dua kartu bertabrakan dan daftarnya terlihat berantakan.
                LazyColumn(
                    Modifier.fillMaxSize().lebarkan(16.dp),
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
                        itemsIndexed(
                            current.items,
                            key = { _, a -> a.slug + a.title },
                        ) { index, anime ->
                            AnimeListRow(
                                anime = anime,
                                onClick = { onOpen(anime) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Posisi hari ini di daftar jadwal, atau -1 bila namanya tidak dikenali. */
private fun indeksHariIni(days: List<ScheduleDay>): Int {
    val nama = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> listOf("senin", "monday")
        Calendar.TUESDAY -> listOf("selasa", "tuesday")
        Calendar.WEDNESDAY -> listOf("rabu", "wednesday")
        Calendar.THURSDAY -> listOf("kamis", "thursday")
        Calendar.FRIDAY -> listOf("jumat", "friday")
        Calendar.SATURDAY -> listOf("sabtu", "saturday")
        else -> listOf("minggu", "ahad", "sunday")
    }
    fun rapikan(t: String) = t.lowercase().filter { it.isLetter() }
    return days.indexOfFirst { rapikan(it.day) in nama || rapikan(it.slug) in nama }
}

/** Kartu pemilih hari: singkatan hari, jumlah judul, dan titik penanda hari ini. */
@Composable
private fun DayCard(
    day: ScheduleDay,
    selected: Boolean,
    today: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .width(62.dp)
            .clip(shape)
            .then(
                if (selected) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                else Modifier.background(KyoraCard)
            )
            .border(
                1.dp,
                KyoraPrimary.copy(alpha = if (selected || today) 0.60f else 0.16f),
                shape,
            )
            .kyoraClickable(onClick = onClick)
            .padding(vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            day.day.take(3),
            color = if (selected) Color.White else KyoraMutedForeground,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "${day.count}",
            color = if (selected) Color.White else KyoraForeground,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    when {
                        !today -> Color.Transparent
                        selected -> Color.White
                        else -> KyoraPrimary
                    }
                )
        )
    }
}

@Composable
private fun ScheduleHeader(
    dayCount: Int,
    currentCount: Int,
    onBack: (() -> Unit)?,
) {
    com.kyora.app.ui.components.KyoraPageTitle(
        title = "Jadwal Rilis",
        subtitle = if (currentCount > 0) "Rilis mingguan · $currentCount judul"
        else "Rilis mingguan · $dayCount hari",
        onBack = onBack,
    )
}
