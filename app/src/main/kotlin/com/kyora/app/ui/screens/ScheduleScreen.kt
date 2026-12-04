package com.kyora.app.ui.screens

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import com.kyora.app.ui.components.rememberHeaderLipat
import com.kyora.app.ui.components.KerangkaHeaderLipat
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import com.kyora.app.ui.components.lebarkan
import java.util.Calendar
import com.kyora.app.ui.components.kyoraClickable
import androidx.compose.ui.graphics.Color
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
    // Geser kiri/kanan untuk pindah hari, sama seperti tab di Jelajah.
    val tabs = rememberPagerState(initialPage = 0) { days.size }
    val selected = tabs.currentPage

    suspend fun load() {
        loading = true
        error = null
        runCatching { repo.api.schedule() }
            .onSuccess { days = it }
            .onFailure { error = it.message }
        loading = false
    }

    LaunchedEffect(Unit) { load() }

    val lipat = rememberHeaderLipat()
    LaunchedEffect(selected, loading) { lipat.tampilkan() }
    val hariIni = indeksHariIni(days)
    val current = days.getOrNull(selected)
    val siap = !loading && error == null && days.isNotEmpty()
    // Begitu data siap, langsung buka hari ini.
    LaunchedEffect(siap) {
        if (siap) tabs.scrollToPage(indeksHariIni(days).coerceAtLeast(0))
    }

    KerangkaHeaderLipat(
        keadaan = lipat,
        modifier = Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
        header = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                ScheduleHeader(onBack = onBack)
                if (siap) {
                    DayStrip(
                        days = days,
                        selected = selected,
                        today = hariIni,
                        onSelect = { scope.launch { tabs.animateScrollToPage(it) } },
                    )
                    if (current != null) {
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (selected == hariIni) "${current.day} · Hari ini" else current.day,
                                color = KyoraForeground,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${current.items.size} judul",
                                color = KyoraPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(KyoraPrimary.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        },
    ) {
        when {
            // Skeleton jadwal: deret tab hari + daftar baris, sama dengan hasil aslinya.
            loading -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                com.kyora.app.ui.components.KyoraSkeleton(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp).height(96.dp),
                    radius = 24.dp,
                )
                com.kyora.app.ui.components.AnimeListSkeleton(count = 8)
            }
            error != null -> ErrorState(message = error!!, onRetry = { scope.launch { load() } })
            days.isEmpty() -> com.kyora.app.ui.components.StateMessage(
                title = "Jadwal kosong",
                subtitle = "Belum ada anime yang dijadwalkan.",
                icon = KyoraIcons.CalendarMonth,
            )
            else -> HorizontalPager(
                state = tabs,
                modifier = Modifier.fillMaxSize(),
            ) { halaman ->
                val hari = days.getOrNull(halaman)
                // Jarak antar kartu sama dengan daftar di Browse/Cari (10dp, tanpa garis pemisah).
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (hari == null || hari.items.isEmpty()) {
                        item {
                            com.kyora.app.ui.components.StateMessage(
                                title = "Tidak ada anime yang rilis di hari ${hari?.day ?: ""}",
                                icon = KyoraIcons.CalendarMonth,
                            )
                        }
                    } else {
                        // Kartu poster gaya Home: tiga per baris.
                        items(
                            hari.items.chunked(3),
                            key = { baris -> baris.joinToString("|") { it.slug + it.title } },
                        ) { baris ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                baris.forEach { anime ->
                                    com.kyora.app.ui.components.AnimeCard(
                                        anime = anime,
                                        onClick = { onOpen(anime) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(3 - baris.size) { Spacer(Modifier.weight(1f)) }
                            }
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

/**
 * Pemilih hari: kartu besar yang bisa digeser, hari terpilih otomatis berada di tengah.
 * Angka jumlah judul duduk di dalam lingkaran; hari ini diberi label tersendiri.
 */
@Composable
private fun DayStrip(
    days: List<ScheduleDay>,
    selected: Int,
    today: Int,
    onSelect: (Int) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().lebarkan(16.dp).padding(bottom = 10.dp)) {
        val lebar = 62.dp
        val jarak = 8.dp
        val gulir = rememberScrollState()
        val kepadatan = LocalDensity.current
        val langkahPx = with(kepadatan) { (lebar + jarak).toPx() }
        val tengahPx = with(kepadatan) { (maxWidth / 2 - lebar / 2 - 16.dp).toPx() }
        LaunchedEffect(selected, langkahPx) {
            gulir.animateScrollTo((langkahPx * selected - tengahPx).toInt().coerceAtLeast(0))
        }
        Row(
            Modifier.horizontalScroll(gulir).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(jarak),
        ) {
            days.forEachIndexed { index, day ->
                DayCapsule(
                    day = day,
                    selected = index == selected,
                    today = index == today,
                    onClick = { onSelect(index) },
                    modifier = Modifier.width(lebar),
                )
            }
        }
    }
}

@Composable
private fun DayCapsule(
    day: ScheduleDay,
    selected: Boolean,
    today: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .clip(shape)
            .then(
                if (selected) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                else Modifier.background(KyoraCard)
            )
            .border(
                1.dp,
                when {
                    selected -> Color.White.copy(alpha = 0.35f)
                    today -> KyoraPrimary
                    else -> KyoraPrimary.copy(alpha = 0.20f)
                },
                shape,
            )
            .kyoraClickable(onClick = onClick)
            .semantics {
                this.selected = selected
                if (today) contentDescription = "Hari ini"
            }
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            day.day.take(3),
            color = if (selected) Color.White else KyoraForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) Color.White else KyoraPrimary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${day.count}",
                color = if (selected) com.kyora.app.ui.theme.KyoraVioletDeep else KyoraForeground,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(5.dp))
        // Titik penanda hari ini.
        Box(
            Modifier
                .size(5.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    if (!today) Color.Transparent else if (selected) Color.White else KyoraPrimary
                )
        )
    }
}

@Composable
private fun ScheduleHeader(onBack: (() -> Unit)?) {
    com.kyora.app.ui.components.KyoraPageTitle(
        title = "Jadwal Rilis",
        onBack = onBack,
        ringkas = true,
    )
}
