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
import androidx.compose.foundation.horizontalScroll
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
    // Dari Detail tidak ada episode aktif: pakai episode pertama yang tersedia sebagai acuan
    // kualitas. Dulu ini kosong sehingga dari Detail selalu "Kualitas belum tersedia".
    val slugAcuan = episodeAwal?.slug ?: tersedia.firstOrNull()?.slug
    LaunchedEffect(slugAcuan) {
        val slug = slugAcuan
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
    // Kualitas default ikut data asli begitu termuat (bukan tetap "720p" yang belum tentu ada).
    LaunchedEffect(pilihanReal) {
        if (pilihanReal.isNotEmpty() && kualitas !in pilihanReal) kualitas = pilihanReal.first()
    }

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

        // Tinggi sheet dibatasi; daftar episode yang mengalah (weight) dan bisa digulir, sehingga
        // tombol Unduh SELALU utuh di bawah — tidak lagi gepeng/terpotong pada daftar panjang.
        val tinggiLayar = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
        Column(Modifier.fillMaxWidth().heightIn(max = (tinggiLayar * 0.80f).dp)) {

        // ── Kualitas (di atas, supaya area pilih episode lebih lega) ───────────────────
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Kualitas",
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(12.dp))
            if (pilihanReal.isEmpty()) {
                Text(
                    "Belum tersedia dari sumber.",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
            } else {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pilihanReal.forEach { q ->
                        PillTab(label = q, selected = q == kualitas, onClick = { kualitas = q })
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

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
            "Tahan lalu geser ke atas/bawah untuk pilih atau batal pilih. Geser balik untuk mengurungkan.",
            color = KyoraMutedForeground,
            fontSize = 10.sp,
        )
        Spacer(Modifier.height(10.dp))

        val tinggiBaris = 66.dp
        val jarak = 8.dp
        val density = androidx.compose.ui.platform.LocalDensity.current
        val haptik = androidx.compose.ui.platform.LocalHapticFeedback.current
        val barisPx = with(density) { (tinggiBaris + jarak).toPx() }
        val tepiGulirPx = with(density) { 56.dp.toPx() }
        val gulir = rememberScrollState()
        var tinggiViewport by remember { mutableStateOf(0) }

        val terpilihTerbaru by androidx.compose.runtime.rememberUpdatedState(terpilih)
        val tersediaTerbaru by androidx.compose.runtime.rememberUpdatedState(tersedia)

        /*
         * Seleksi rentang ala galeri:
         *  - Episode tempat jari mulai menahan jadi JANGKAR; modenya = kebalikan status jangkar
         *    (belum terpilih → mode pilih, sudah terpilih → mode batal pilih).
         *  - Semua episode antara jangkar dan jari ikut mode itu. Geser balik → episode yang
         *    keluar rentang kembali ke status awalnya. Jadi pilih DAN batal pilih bisa dalam satu
         *    tahanan, tanpa perlu lepas lalu tahan lagi.
         *  - "Berat tapi halus": jari harus masuk ~35% ke baris berikutnya sebelum pindah, dan
         *    tiap perpindahan diberi getar ringan.
         */
        var jangkar by remember { mutableStateOf(-1) }
        var posisi by remember { mutableStateOf(-1) }
        var awal by remember { mutableStateOf<Set<String>>(emptySet()) }
        var modePilih by remember { mutableStateOf(true) }

        fun terapkanRentang() {
            val list = tersediaTerbaru
            if (jangkar !in list.indices || posisi !in list.indices) return
            val rentang = (minOf(jangkar, posisi)..maxOf(jangkar, posisi)).map { list[it].slug }.toSet()
            terpilih = if (modePilih) awal + rentang else awal - rentang
        }

        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .onSizeChanged { tinggiViewport = it.height }
                .verticalScroll(gulir)
                .pointerInput(tersedia) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            val list = tersediaTerbaru
                            val idx = (offset.y / barisPx).toInt()
                            if (idx in list.indices) {
                                jangkar = idx
                                posisi = idx
                                awal = terpilihTerbaru
                                modePilih = list[idx].slug !in awal
                                haptik.performHapticFeedback(
                                    androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
                                )
                                terapkanRentang()
                            }
                        },
                        onDrag = { change, _ ->
                            if (jangkar < 0) return@detectDragGesturesAfterLongPress
                            val y = change.position.y
                            val ambang = barisPx * 0.35f
                            var baru = posisi
                            while (baru < tersediaTerbaru.lastIndex && y > (baru + 1) * barisPx + ambang) baru++
                            while (baru > 0 && y < baru * barisPx - ambang) baru--
                            if (baru != posisi) {
                                posisi = baru
                                haptik.performHapticFeedback(
                                    androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                )
                                terapkanRentang()
                            }
                            // Gulir otomatis pelan, makin cepat makin dekat ke tepi (maks ~10px/frame).
                            val diLayar = y - gulir.value
                            val bawah = diLayar - (tinggiViewport - tepiGulirPx)
                            val atas = tepiGulirPx - diLayar
                            when {
                                bawah > 0f -> gulir.dispatchRawDelta((bawah / tepiGulirPx).coerceIn(0f, 1f) * 10f)
                                atas > 0f -> gulir.dispatchRawDelta(-(atas / tepiGulirPx).coerceIn(0f, 1f) * 10f)
                            }
                        },
                        onDragEnd = { jangkar = -1; posisi = -1 },
                        onDragCancel = { jangkar = -1; posisi = -1 },
                    )
                },
            verticalArrangement = Arrangement.spacedBy(jarak),
        ) {
            tersedia.forEach { ep ->
                val nomor = ep.number?.ifBlank { null }
                    ?: ep.slug.filter { it.isDigit() }.ifBlank { "?" }
                val aktif = ep.slug in terpilih
                val latar by androidx.compose.animation.animateColorAsState(
                    if (aktif) KyoraPrimary.copy(alpha = 0.18f) else com.kyora.app.ui.theme.KyoraCard,
                    animationSpec = androidx.compose.animation.core.tween(140),
                    label = "pilihEp",
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(tinggiBaris)
                        .clip(RoundedCornerShape(16.dp))
                        .background(latar)
                        .clickable {
                            terpilih = if (aktif) terpilih - ep.slug else terpilih + ep.slug
                        }
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(11.dp))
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
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 7.dp, bottom = 5.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        ep.title.ifBlank { "Episode $nomor" },
                        color = KyoraForeground,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .padding(end = 8.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (aktif) KyoraPrimary else com.kyora.app.ui.theme.KyoraBorder),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (aktif) {
                            Icon(
                                KyoraIcons.CheckCircle,
                                contentDescription = "Terpilih",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Footer tetap: satu tombol berisi jumlah, kualitas, dan perkiraan ukuran.
        val aktif = terpilih.isNotEmpty()
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(50))
                .background(if (aktif) KyoraPrimary else KyoraBorder)
                .clickable(enabled = aktif) {
                    onConfirm(tersedia.filter { it.slug in terpilih }, kualitas)
                }
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                KyoraIcons.Download,
                contentDescription = null,
                tint = if (aktif) Color.White else KyoraMutedForeground,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (aktif) "Unduh ${terpilih.size} episode" else "Pilih episode dulu",
                    color = if (aktif) Color.White else KyoraMutedForeground,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                if (aktif) {
                    Text(
                        "$kualitas · ±${perkiraanUkuran(terpilih.size, kualitas)}",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                    )
                }
            }
        }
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

