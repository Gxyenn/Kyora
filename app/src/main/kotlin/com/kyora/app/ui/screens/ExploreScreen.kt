package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import com.kyora.app.KyoraApplication
import com.kyora.app.data.DonationLeaderEntry
import com.kyora.app.data.LevelLeaderEntry
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.theme.KyoraPrimary
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground

/** Status sebuah fitur di Explore. */
private enum class StatusFitur(val label: String) {
    TERSEDIA("Tersedia"),
    PENGEMBANGAN("Dalam pengembangan"),
}

private class FiturExplore(
    val judul: String,
    val keterangan: String,
    val ikon: ImageVector,
    val warna: Color,
    val status: StatusFitur,
    /** Benar bila kartu sudah punya layar tujuan. */
    val siap: Boolean = false,
)

/**
 * Fitur komunitas di Explore. Kartu yang belum punya layar tujuan hanya memunculkan
 * pemberitahuan; yang sudah siap diarahkan lewat [ExploreScreen].
 */
private val FITUR = listOf(
    FiturExplore(
        judul = "Afinitas",
        keterangan = "Temukan pengguna dengan selera anime yang paling cocok denganmu",
        ikon = KyoraIcons.Favorite,
        warna = Color(0xFFFF6B9D),
        status = StatusFitur.PENGEMBANGAN,
    ),
)

/**
 * Tab **Explore**: pintu masuk ke fitur komunitas (Leaderboard, Afinitas). Menggantikan layar
 * Jelajah anime yang lama; katalog anime tetap bisa dibuka lewat Beranda, Cari, Genre, Tipe, dan A–Z.
 */
@Composable
fun ExploreScreen(onOpenLeaderboard: (Int) -> Unit = {}) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
        contentPadding = PaddingValues(bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KyoraPageTitle(
                title = "Explore",
                modifier = Modifier.padding(horizontal = 16.dp),
                ringkas = true,
            )
        }
        item { BannerLeaderboard(onOpenLeaderboard) }
        item {
            Text(
                "Fitur komunitas Kyora",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(FITUR) { fitur ->
            KartuFitur(fitur) {
                Toast.makeText(context, "${fitur.judul} sedang dalam pengembangan", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
private fun KartuFitur(fitur: FiturExplore, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .kyoraClickable(onClick = onClick)
            .clip(bentuk)
            .background(KyoraCard)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(fitur.warna.copy(alpha = 0.35f), fitur.warna.copy(alpha = 0.12f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(fitur.ikon, contentDescription = null, tint = fitur.warna, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(fitur.judul, color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(fitur.keterangan, color = KyoraMutedForeground, fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                fitur.status.label,
                color = KyoraGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KyoraGold.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
    }
}

/** Satu baris peringkat di banner, sudah diseragamkan untuk Donatur maupun Level. */
private class BarisPapan(
    val rank: Int,
    val nama: String,
    val avatar: String,
    val nilai: String,
    val keterangan: String,
    val aksen: Color,
)

private val EMAS = Color(0xFFFFC53D)

/**
 * Banner Leaderboard di Explore: langsung memperlihatkan peringkat, tanpa perlu membuka halaman.
 *
 * Dua halaman — **Donatur** lalu **Level** — berpindah sendiri tiap beberapa detik dengan
 * geseran halus (bisa juga digeser manual; hitungan mundur mulai ulang setelah itu). Warna
 * bingkai ikut berganti emas → ungu. Mengetuk banner membuka halaman Leaderboard langsung di
 * tab yang sedang terlihat.
 */
@Composable
private fun BannerLeaderboard(onBuka: (Int) -> Unit) {
    val repo = KyoraApplication.repo
    var donasi by remember { mutableStateOf<List<DonationLeaderEntry>?>(null) }
    var level by remember { mutableStateOf<List<LevelLeaderEntry>?>(null) }
    LaunchedEffect(Unit) {
        repo.leaderboardDonasi("all").onSuccess { donasi = it }.onFailure { donasi = emptyList() }
    }
    LaunchedEffect(Unit) {
        repo.leaderboardLevel(10).onSuccess { level = it }.onFailure { level = emptyList() }
    }

    val pager = rememberPagerState(pageCount = { 2 })
    // Berpindah otomatis; kunci `currentPage` membuat hitungan mulai ulang setelah geseran manual.
    LaunchedEffect(pager.currentPage) {
        delay(4500)
        if (!pager.isScrollInProgress) {
            pager.animateScrollToPage(
                (pager.currentPage + 1) % 2,
                animationSpec = tween(durationMillis = 650),
            )
        }
    }

    val aksen by animateColorAsState(
        if (pager.currentPage == 0) EMAS else KyoraPrimary,
        animationSpec = tween(500),
        label = "aksenBanner",
    )
    val bentuk = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(bentuk)
            .background(
                Brush.verticalGradient(
                    listOf(aksen.copy(alpha = 0.20f), KyoraCard),
                )
            )
            .border(1.dp, aksen.copy(alpha = 0.40f), bentuk)
            .kyoraClickable { onBuka(pager.currentPage) }
            .padding(vertical = 14.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(KyoraIcons.Star, contentDescription = null, tint = aksen, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "LEADERBOARD",
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.width(10.dp))
            Crossfade(targetState = pager.currentPage, animationSpec = tween(450), label = "labelBanner") { h ->
                Text(
                    if (h == 0) "DONATUR" else "LEVEL",
                    color = aksen,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(aksen.copy(alpha = 0.16f))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Text("Lihat semua ›", color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))

        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { halaman ->
            val baris: List<BarisPapan>? = if (halaman == 0) {
                donasi?.map {
                    BarisPapan(
                        it.rank, it.donorName, it.avatarUrl,
                        "Rp${com.kyora.app.ui.screens.formatRupiah(it.total)}", "${it.count}x donasi",
                        warnaPeringkat(it.rank),
                    )
                }
            } else {
                level?.map {
                    BarisPapan(
                        it.rank, it.username, it.avatarUrl,
                        "Lv.${it.level}", "${com.kyora.app.ui.screens.formatRupiah(it.xp)} XP",
                        warnaTier(it.tierIndex),
                    )
                }
            }
            IsiPapan(baris, kosong = if (halaman == 0) "Belum ada donasi" else "Belum ada peringkat level")
        }

        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(2) { i ->
                val aktif = pager.currentPage == i
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(if (aktif) 18.dp else 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (aktif) aksen else KyoraMutedForeground.copy(alpha = 0.35f)),
                )
            }
        }
    }
}

/** Isi satu halaman banner: podium top 3, lalu peringkat 4–5 sebagai baris. */
@Composable
private fun IsiPapan(baris: List<BarisPapan>?, kosong: String) {
    Box(Modifier.fillMaxWidth().height(196.dp)) {
        when {
            baris == null -> Text(
                "Memuat…",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Center),
            )
            baris.isEmpty() -> Text(
                kosong,
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Center),
            )
            else -> Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                val podium = baris.take(3)
                // Susunan podium: 2 – 1 – 3, juara satu di tengah dan lebih besar.
                val urutan = listOfNotNull(podium.getOrNull(1), podium.getOrNull(0), podium.getOrNull(2))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    urutan.forEach { b -> KolomPodium(b, Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(8.dp))
                baris.drop(3).take(2).forEach { b ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${b.rank}",
                            color = KyoraMutedForeground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(22.dp),
                        )
                        UserAvatar(avatarUrl = b.avatar.ifBlank { null }, name = b.nama, size = 24.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            b.nama,
                            color = KyoraForeground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(b.nilai, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun KolomPodium(b: BarisPapan, modifier: Modifier = Modifier) {
    val juara = b.rank == 1
    val warna = warnaPeringkat(b.rank)
    val bentuk = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(bentuk)
            .background(warna.copy(alpha = if (juara) 0.14f else 0.08f))
            .border(1.dp, warna.copy(alpha = if (juara) 0.55f else 0.30f), bentuk)
            .padding(horizontal = 6.dp, vertical = if (juara) 12.dp else 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            UserAvatar(
                avatarUrl = b.avatar.ifBlank { null },
                name = b.nama,
                size = if (juara) 54.dp else 42.dp,
            )
            Text(
                "${b.rank}",
                color = Color(0xFF14161C),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(50))
                    .background(warna)
                    .padding(top = 2.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            b.nama,
            color = KyoraForeground,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            b.nilai,
            color = warna,
            fontSize = if (juara) 14.sp else 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        Text(
            b.keterangan,
            color = KyoraMutedForeground,
            fontSize = 9.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
