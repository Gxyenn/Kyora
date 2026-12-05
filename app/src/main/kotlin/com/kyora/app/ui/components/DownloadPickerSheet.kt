package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.AnimeDetail
import com.kyora.app.data.Episode
import com.kyora.app.data.KyoraDownloads
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSuccess
import com.kyora.app.ui.theme.KyoraViolet

/**
 * Sheet pemilihan unduhan.
 *
 * Ringkas: pilih episode (tap/hold-drag untuk pilih cepat) → pilih kualitas → unduh.
 */
@Composable
fun DownloadPickerSheet(
    detail: AnimeDetail,
    /** Episode yang sedang dibuka pemutar — dipilih lebih dulu supaya satu ketukan sudah cukup. */
    episodeAwal: Episode? = null,
    /** Episode yang berkasnya sudah lengkap; tidak bisa dipilih lagi. */
    sudahTerunduh: Set<String> = emptySet(),
    onConfirm: (episodes: List<Episode>, kualitas: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tersedia = remember(detail.episodes, sudahTerunduh) {
        detail.episodes.filterNot { it.slug in sudahTerunduh }
    }
    var terpilih by remember {
        mutableStateOf(
            setOfNotNull(episodeAwal?.slug?.takeIf { slug -> tersedia.any { it.slug == slug } })
        )
    }
    // Pilihan kualitas = kualitas yang benar-benar tersedia menurut data unduhan API.
    val repo = com.kyora.app.KyoraApplication.repo
    var pilihanReal by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(episodeAwal?.slug) {
        val slug = episodeAwal?.slug
        if (slug.isNullOrBlank()) return@LaunchedEffect
        val hasil = runCatching { repo.api.episode(slug) }.getOrNull()
        pilihanReal = hasil?.downloads
            ?.mapNotNull { d ->
                val angka = d.quality.filter { it.isDigit() }.toIntOrNull()
                if (angka != null && angka > 0 && d.links.isNotEmpty()) angka to d.quality else null
            }
            ?.sortedByDescending { it.first }
            ?.map { it.second }
            ?.distinct()
            ?: emptyList()
    }
    val kualitasAwal: String = pilihanReal.firstOrNull()
        ?: detail.quality?.filter { it.isDigit() }?.toIntOrNull()?.let { "${it}p" }
        ?: "720p"
    var kualitas by remember { mutableStateOf(kualitasAwal) }

    KyoraSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = "Download",
            subtitle = detail.title,
            icon = KyoraIcons.Download,
        )

        if (tersedia.isEmpty()) {
            Text(
                if (detail.episodes.isEmpty()) "Episode belum tersedia."
                else "Semua episode sudah tersimpan di perangkat.",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
            )
            return@KyoraSheet
        }

        // ── Episode (tap / hold lalu geser untuk pilih cepat) ───────────────────────
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Episode",
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            val semua = terpilih.size == tersedia.size
            Text(
                if (semua) "Batal" else "Pilih semua",
                color = KyoraPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        terpilih = if (semua) emptySet() else tersedia.map { it.slug }.toSet()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Tahan lalu geser ke atas/bawah untuk pilih atau batal pilih.",
            color = KyoraMutedForeground,
            fontSize = 10.sp,
        )
        Spacer(Modifier.height(10.dp))

        // Daftar ringkas bergaya kartu episode di halaman Detail (poster + EP + judul), versi kecil.
        val tinggiBaris = 54.dp
        val jarak = 6.dp
        val density = androidx.compose.ui.platform.LocalDensity.current
        val barisPx = with(density) { (tinggiBaris + jarak).toPx() }
        val tepiGulirPx = with(density) { 36.dp.toPx() }
        val gulir = rememberScrollState()
        var tinggiViewport by remember { mutableStateOf(0) }

        // Hold lalu geser: SETIAP episode yang dilewati dibalik statusnya (terpilih → batal,
        // belum → terpilih), masing-masing sekali per gerakan supaya tidak berkedip bolak-balik.
        val terpilihTerbaru by androidx.compose.runtime.rememberUpdatedState(terpilih)
        val tersediaTerbaru by androidx.compose.runtime.rememberUpdatedState(tersedia)
        val dilewati = remember { mutableSetOf<Int>() }

        fun indexDi(y: Float): Int =
            (y / barisPx).toInt().takeIf { y >= 0f && it in tersediaTerbaru.indices } ?: -1

        fun balik(idx: Int) {
            if (idx < 0 || !dilewati.add(idx)) return
            val slug = tersediaTerbaru[idx].slug
            terpilih = if (slug in terpilihTerbaru) terpilihTerbaru - slug else terpilihTerbaru + slug
        }

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .onSizeChanged { tinggiViewport = it.height }
                .verticalScroll(gulir)
                .pointerInput(tersedia) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            dilewati.clear()
                            balik(indexDi(offset.y))
                        },
                        onDrag = { change, _ ->
                            val y = change.position.y
                            balik(indexDi(y))
                            // Gulir otomatis saat jari mendekati tepi atas/bawah daftar.
                            val diLayar = y - gulir.value
                            if (diLayar > tinggiViewport - tepiGulirPx) gulir.dispatchRawDelta(18f)
                            else if (diLayar < tepiGulirPx) gulir.dispatchRawDelta(-18f)
                        },
                        onDragEnd = { dilewati.clear() },
                        onDragCancel = { dilewati.clear() },
                    )
                },
            verticalArrangement = Arrangement.spacedBy(jarak),
        ) {
            tersedia.forEach { ep ->
                val nomor = ep.number?.ifBlank { null }
                    ?: ep.slug.filter { it.isDigit() }.ifBlank { "?" }
                val aktif = ep.slug in terpilih
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(tinggiBaris)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (aktif) KyoraPrimary.copy(alpha = 0.20f)
                            else com.kyora.app.ui.theme.KyoraCard
                        )
                        .clickable {
                            terpilih = if (aktif) terpilih - ep.slug else terpilih + ep.slug
                        }
                        .padding(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(com.kyora.app.ui.theme.KyoraSecondary),
                    ) {
                        if (!detail.poster.isNullOrBlank()) {
                            coil.compose.AsyncImage(
                                model = detail.poster,
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                alignment = androidx.compose.ui.BiasAlignment(0f, -0.4f),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                                    )
                                ),
                        )
                        Text(
                            "EP $nomor",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 6.dp, bottom = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        ep.title.ifBlank { "Episode $nomor" },
                        color = KyoraForeground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .padding(end = 6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (aktif) KyoraPrimary else com.kyora.app.ui.theme.KyoraBorder),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (aktif) {
                            Icon(
                                KyoraIcons.CheckCircle,
                                contentDescription = "Terpilih",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Kualitas ────────────────────────────────────────────────────────────────
        Text("Kualitas", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (pilihanReal.isEmpty()) {
            Text(
                "Kualitas belum tersedia dari sumber.",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pilihanReal.forEach { q ->
                    PillTab(label = q, selected = q == kualitas, onClick = { kualitas = q })
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(com.kyora.app.ui.theme.KacaBrush)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (terpilih.isEmpty()) "Pilih episode dulu" else "${terpilih.size} episode · $kualitas",
                color = KyoraForeground,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(10.dp))

        val aktif = terpilih.isNotEmpty()
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (aktif) KyoraPrimary else KyoraBorder)
                .clickable(enabled = aktif) {
                    onConfirm(tersedia.filter { it.slug in terpilih }, kualitas)
                }
                .padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                KyoraIcons.Download,
                contentDescription = null,
                tint = if (aktif) Color.White else KyoraMutedForeground,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                if (aktif) "Unduh ${terpilih.size} episode" else "Pilih episode dulu",
                color = if (aktif) Color.White else KyoraMutedForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Perkiraan ukuran unduhan.
 *
 * Ini **perkiraan kasar** berdasarkan bitrate rata-rata anime ±24 menit, bukan angka pasti dari
 * server (server tidak mengirim ukuran berkas di katalog). Dipakai hanya untuk memberi gambaran
 * sebelum pengguna memutuskan, jadi kekurangtepatannya tidak merugikan.
 */
private fun perkiraanUkuran(jumlah: Int, kualitas: String): String {
    val perEpisodeMb = when {
        kualitas.startsWith("1080") -> 250.0
        kualitas.startsWith("720") -> 140.0
        kualitas.startsWith("480") -> 80.0
        else -> 120.0
    }
    val totalMb = perEpisodeMb * jumlah
    return if (totalMb >= 1024) "%.1f GB".format(totalMb / 1024.0) else "%.0f MB".format(totalMb)
}

/** Dipakai kartu unduhan di halaman Unduhan untuk menampilkan ukuran yang terbaca manusia. */
internal fun ukuranRingkas(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> "%.1f GB".format(gb)
        mb >= 1.0 -> "%.0f MB".format(mb)
        else -> "%.0f KB".format(kb)
    }
}

/** Warna status episode di halaman Unduhan — satu bahasa warna untuk seluruh aplikasi. */
internal fun warnaStatus(status: com.kyora.app.data.DownloadStatus): Color = when (status) {
    com.kyora.app.data.DownloadStatus.SELESAI -> KyoraSuccess
    com.kyora.app.data.DownloadStatus.MENGUNDUH -> KyoraPrimary
    com.kyora.app.data.DownloadStatus.DIJEDA -> KyoraPrimary
    com.kyora.app.data.DownloadStatus.GAGAL -> com.kyora.app.ui.theme.KyoraRose
    com.kyora.app.data.DownloadStatus.MENUNGGU -> KyoraMutedForeground
}

