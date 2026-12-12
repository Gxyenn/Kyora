package com.kyora.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.data.AnimeUnduhan
import com.kyora.app.data.DownloadStatus
import com.kyora.app.data.DownloadTask
import com.kyora.app.data.KyoraDownloads
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.GlassPanel
import com.kyora.app.ui.components.SectionHeader
import com.kyora.app.ui.components.StateMessage
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.components.ukuranRingkas
import com.kyora.app.ui.components.warnaStatus
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.KyoraSuccess
import com.kyora.app.ui.theme.KyoraViolet
import com.kyora.app.ui.theme.KyoraVioletSoft
import com.kyora.app.ui.theme.kacaCair
import com.kyora.app.ui.theme.kacaCairTipis

/**
 * Halaman **Unduhan**.
 *
 * Satu tempat untuk semua episode yang ada di perangkat: judul demi judul, lengkap dengan
 * statusnya. Halaman ini juga yang menjadi **tujuan otomatis saat aplikasi dibuka tanpa
 * internet** — karena inilah satu-satunya isi yang tetap benar-benar bisa dipakai di keadaan itu.
 *
 * Dibuat memakai bahan yang sudah ada di Kyora (kaca, tepi tipis, sudut 14–16 dp, ungu sebagai
 * penanda) supaya tidak terasa seperti layar tambahan yang ditempelkan belakangan.
 */
@Composable
fun DownloadsScreen(
    onPlay: (episodeSlug: String) -> Unit,
    onBack: () -> Unit,
    /** Benar bila perangkat sedang tanpa internet — mengubah keterangan di atas halaman. */
    offline: Boolean = false,
    /**
     * Benar bila halaman ini sedang **terkunci**: tanpa internet, halaman Unduhan sengaja
     * diisolasi supaya pengguna tidak berpindah ke halaman yang tidak bisa memuat apa pun.
     * Efeknya: tombol kembali disembunyikan, dan keterangan kuncinya ditampilkan.
     */
    terkunci: Boolean = false,
) {
    // Ikuti perubahan antrean: `grup()` dihitung ulang setiap kali catatan unduhan berubah, jadi
    // angka progres dan status di layar ini selalu sama dengan yang di notifikasi.
    val semua = if (KyoraDownloads.siap) KyoraDownloads.store.tasks else emptyList()
    val grup = remember(semua) { if (KyoraDownloads.siap) KyoraDownloads.store.grup() else emptyList() }
    val (selesai, total) = remember(semua) {
        if (KyoraDownloads.siap) KyoraDownloads.store.ringkasan() else 0 to 0
    }
    val adaGagal = remember(semua) { semua.any { it.status == DownloadStatus.GAGAL } }

    // Judul yang dibuka; `null` berarti semua terlipat.
    var dibuka by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
    ) {
        // Judul halaman besar bergaya Profil; tombol kembali disembunyikan saat terkunci.
        com.kyora.app.ui.components.KyoraPageTitle(
                title = "Unduhan",
                // Saat terkunci tidak ada tujuan yang boleh dibuka, jadi tombol kembalinya pun
                // tidak ditampilkan \u2014 bukan hanya tidak berfungsi.
                onBack = if (terkunci) null else onBack,
                subtitle = if (terkunci) "Terunci selama tanpa internet" else "Episode tersimpan di perangkat",
                modifier = Modifier.padding(horizontal = 16.dp),
                actions = {
                    if (adaGagal) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .kacaCairTipis(RoundedCornerShape(12.dp))
                                .clickable { KyoraDownloads.cobaLagiSemua() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                KyoraIcons.Refresh,
                                contentDescription = "Coba lagi semua",
                                tint = KyoraPrimary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                },
        )

        if (grup.isEmpty()) {
            StateMessage(
                title = "Belum ada unduhan",
                subtitle = "Buka sebuah anime, tekan tombol unduh di samping \"Tonton Sekarang\", " +
                    "lalu pilih episode dan kualitasnya. Episode itu akan bisa ditonton tanpa internet.",
                icon = KyoraIcons.CloudOff,
            )
            return@Column
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                RingkasanUnduhan(selesai = selesai, total = total, offline = offline, terkunci = terkunci)
            }

            items(grup, key = { it.animeSlug }) { judul ->
                KartuUnduhan(
                    judul = judul,
                    terbuka = dibuka == judul.animeSlug,
                    onToggle = {
                        dibuka = if (dibuka == judul.animeSlug) null else judul.animeSlug
                    },
                    onPlay = onPlay,
                )
            }
        }
    }
}

/**
 * Keterangan di atas daftar: berapa episode siap diputar, berapa yang sedang jalan, dan — kalau
 * perangkat sedang offline — penegasan bahwa yang tampil di sini tetap bisa ditonton.
 */
@Composable
private fun RingkasanUnduhan(selesai: Int, total: Int, offline: Boolean, terkunci: Boolean = false) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        // `GlassPanel` is a `Box`, so its children would stack on top of each other. The summary
        // row and the lock notice must sit one below the other, hence the explicit `Column`.
        Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (offline) KyoraRose.copy(alpha = 0.16f) else KyoraViolet.copy(alpha = 0.16f)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (offline) KyoraIcons.CloudOff else KyoraIcons.Download,
                    contentDescription = null,
                    tint = if (offline) KyoraRose else KyoraViolet,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (offline) "Mode offline" else "Siap ditonton tanpa internet",
                    color = KyoraForeground,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    if (offline)
                        "$selesai episode bisa diputar sekarang. Kamu sedang tanpa internet."
                    else
                        "$selesai dari $total episode selesai diunduh.",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
            }
        }

        // Baris keterangan kunci \u2014 hanya saat halaman memang terisolasi. Diberi latar tipis
        // dan ikon gembok supaya jelas ini keadaan sengaja, bukan aplikasi yang rusak.
        AnimatedVisibility(
            visible = terkunci,
            enter = expandVertically(animationSpec = tween(240, easing = EaseOutCubic)) + fadeIn(tween(200)),
            exit = shrinkVertically(animationSpec = tween(200, easing = EaseOutCubic)) + fadeOut(tween(160)),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(com.kyora.app.ui.theme.KyoraTagIsi)
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    KyoraIcons.Lock,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Halaman ini terunci selama tanpa internet. Navigasi terbuka lagi " +
                        "begitu koneksi kembali.",
                    color = KyoraForeground,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                )
            }
        }
        }
    }
}

/**
 * Satu judul anime beserta episode yang tersimpan.
 *
 * Tertutup secara bawaan dan baru membuka daftar episodenya saat diketuk — sama seperti rail
 * "Anime Terkait" di halaman detail, jadi halaman ini tetap ringkas walau isinya banyak.
 */
@Composable
private fun KartuUnduhan(
    judul: AnimeUnduhan,
    terbuka: Boolean,
    onToggle: () -> Unit,
    onPlay: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .kacaCair(RoundedCornerShape(16.dp), elevasi = 14.dp)
            .padding(13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(KyoraBorder.copy(alpha = 0.35f)),
            ) {
                if (!judul.poster.isNullOrBlank()) {
                    AsyncImage(
                        model = judul.poster,
                        contentDescription = judul.animeTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        KyoraIcons.MovieCreation,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(20.dp),
                    )
                }
                // Cincin progres di atas poster: sekilas terbaca berapa yang sudah lengkap,
                // tanpa perlu membaca angka.
                CincinProgres(
                    progres = judul.progres,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    judul.animeTitle,
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "${judul.selesai}/${judul.total} episode · ${judul.ukuranTeks}",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(KyoraBorder.copy(alpha = 0.3f))
                    .clickable { onToggle() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.ChevronRight,
                    contentDescription = if (terbuka) "Tutup" else "Buka",
                    tint = KyoraMutedForeground,
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(if (terbuka) 90f else 0f),
                )
            }
        }

        AnimatedVisibility(
            visible = terbuka,
            enter = expandVertically(animationSpec = tween(240, easing = EaseOutCubic)) + fadeIn(tween(200)),
            exit = shrinkVertically(animationSpec = tween(200, easing = EaseOutCubic)) + fadeOut(tween(160)),
        ) {
            Column(Modifier.padding(top = 12.dp)) {
                BarisEpisode(judul = judul, onPlay = onPlay)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(KyoraRose.copy(alpha = 0.12f))
                        .clickable { KyoraDownloads.store.hapusAnime(judul.animeSlug) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.DeleteSweep,
                        contentDescription = null,
                        tint = KyoraRose,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Hapus semua episode judul ini",
                        color = KyoraRose,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/** Daftar episode satu judul, satu baris per episode, dengan aksi sesuai statusnya. */
@Composable
private fun BarisEpisode(judul: AnimeUnduhan, onPlay: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        judul.episodes.forEach { tugas ->
            BarisSatuEpisode(tugas = tugas, onPlay = onPlay)
        }
    }
}

@Composable
private fun BarisSatuEpisode(tugas: DownloadTask, onPlay: (String) -> Unit) {
    val warna = warnaStatus(tugas.status)
    val bisaDiputar = tugas.tersedia()

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraBorder.copy(alpha = 0.2f))
            .clickable(enabled = bisaDiputar) { onPlay(tugas.episodeSlug) }
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(warna.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            when (tugas.status) {
                DownloadStatus.SELESAI -> Icon(
                    KyoraIcons.CheckCircle,
                    contentDescription = null,
                    tint = warna,
                    modifier = Modifier.size(15.dp),
                )
                DownloadStatus.GAGAL -> Icon(
                    KyoraIcons.CloudOff,
                    contentDescription = null,
                    tint = warna,
                    modifier = Modifier.size(15.dp),
                )
                DownloadStatus.DIJEDA -> Icon(
                    KyoraIcons.Pause,
                    contentDescription = null,
                    tint = warna,
                    modifier = Modifier.size(15.dp),
                )
                else -> Text(
                    "${(tugas.progress * 100).toInt()}%",
                    color = warna,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tugas.label,
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                when (tugas.status) {
                    DownloadStatus.SELESAI -> "${tugas.quality} · ${ukuranRingkas(tugas.ukuran)}" +
                        if (bisaDiputar) "" else " · berkas hilang"
                    DownloadStatus.MENGUNDUH -> "Mengunduh · ${tugas.quality}"
                    DownloadStatus.MENUNGGU -> "Menunggu giliran · ${tugas.quality}"
                    DownloadStatus.DIJEDA -> "Dijeda · ${tugas.quality} · ketuk lanjutkan"
                    DownloadStatus.GAGAL -> tugas.error ?: "Unduhan gagal"
                },
                color = if (tugas.status == DownloadStatus.GAGAL) KyoraRose else KyoraMutedForeground,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // Kemajuan episode yang sedang jalan, sebagai garis tipis — cukup memberi tahu
            // "bergerak", tanpa menambah baris penuh. Episode yang dijeda tetap menampilkan
            // posisinya, jadi jelas unduhannya tidak hilang.
            if (tugas.status == DownloadStatus.MENGUNDUH || tugas.status == DownloadStatus.DIJEDA) {
                Spacer(Modifier.height(5.dp))
                GarisProgres(progres = tugas.progress)
            }
        }
        Spacer(Modifier.width(8.dp))

        when (tugas.status) {
            DownloadStatus.SELESAI -> if (bisaDiputar) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(com.kyora.app.ui.theme.KyoraTagIsi),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.PlayArrow,
                        contentDescription = "Putar offline",
                        tint = KyoraPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                Icon(
                    KyoraIcons.BrokenImage,
                    contentDescription = "Berkas hilang",
                    tint = KyoraMutedForeground,
                    modifier = Modifier.size(16.dp),
                )
            }

            DownloadStatus.GAGAL -> Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(com.kyora.app.ui.theme.KyoraTagIsi)
                        .clickable { KyoraDownloads.cobaLagi(tugas.episodeSlug) }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        "Coba lagi",
                        color = KyoraPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    KyoraIcons.Close,
                    contentDescription = "Hapus",
                    tint = KyoraMutedForeground,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { KyoraDownloads.store.hapus(tugas.episodeSlug) },
                )
            }

            // Sedang berjalan / menunggu: tombol jeda + batalkan.
            DownloadStatus.MENGUNDUH, DownloadStatus.MENUNGGU -> Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(com.kyora.app.ui.theme.KyoraTagIsi)
                        .clickable { KyoraDownloads.jeda(tugas.episodeSlug) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Pause,
                        contentDescription = "Jeda",
                        tint = KyoraPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    KyoraIcons.Close,
                    contentDescription = "Batalkan",
                    tint = KyoraMutedForeground,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { KyoraDownloads.batalkan(tugas.episodeSlug) },
                )
            }

            // Dijeda: tombol lanjutkan + hapus.
            DownloadStatus.DIJEDA -> Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(com.kyora.app.ui.theme.KyoraTagIsi)
                        .clickable { KyoraDownloads.lanjutkan(tugas.episodeSlug) }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        "Lanjutkan",
                        color = KyoraPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    KyoraIcons.Close,
                    contentDescription = "Hapus",
                    tint = KyoraMutedForeground,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { KyoraDownloads.store.hapus(tugas.episodeSlug) },
                )
            }

            else -> Icon(
                KyoraIcons.Close,
                contentDescription = "Batalkan",
                tint = KyoraMutedForeground,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { KyoraDownloads.batalkan(tugas.episodeSlug) },
            )
        }
    }
}

/** Cincin progres kecil di sudut poster — terbaca sebagai "berapa yang sudah lengkap". */
@Composable
private fun CincinProgres(progres: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(KyoraCard),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(2.dp)) {
            val tebal = 2.dp.toPx()
            val geser = tebal / 2f
            val busur = Size(size.width - tebal, size.height - tebal)
            drawArc(
                color = KyoraViolet.copy(alpha = 0.2f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(geser, geser),
                size = busur,
                style = Stroke(width = tebal, cap = StrokeCap.Round),
            )
            drawArc(
                color = if (progres >= 1f) KyoraSuccess else KyoraViolet,
                startAngle = -90f,
                sweepAngle = 360f * progres.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(geser, geser),
                size = busur,
                style = Stroke(width = tebal, cap = StrokeCap.Round),
            )
        }
    }
}

/** Garis kemajuan tipis untuk episode yang sedang diunduh. */
@Composable
private fun GarisProgres(progres: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(KyoraBorder.copy(alpha = 0.6f))
    ) {
        Box(
            Modifier
                .fillMaxWidth(progres.coerceIn(0.02f, 1f))
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
        )
    }
}
