package com.kyora.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.AnimeDetail
import com.kyora.app.data.DownloadQuality
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSheetSurface

/**
 * Kerangka bottom sheet bersama.
 *
 * Semua sheet (download, informasi anime, informasi aplikasi) memakai rangka yang sama supaya
 * pegangannya, jarak tepinya, dan warnanya konsisten — tidak ada sheet yang "beda sendiri".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KyoraSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = KyoraSheetSurface,
        scrimColor = Color.Black.copy(alpha = 0.66f),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                // Tanpa ini, kolom yang diketuk di dalam sheet (mis. pencarian akun) tertutup
                // keyboard: yang terlihat hanya keyboard, teks yang sedang diketik tidak.
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 30.dp),
        ) {
            content()
        }
    }
}

/** Judul standar di dalam sheet: ikon aksen + judul + subjudul opsional. */
@Composable
fun SheetHeader(
    title: String,
    subtitle: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector = KyoraIcons.Info,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(KyoraPrimary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column {
            Text(title, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            if (subtitle != null) {
                Spacer(Modifier.height(1.dp))
                Text(subtitle, color = KyoraMutedForeground, fontSize = 10.5.sp)
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}

/**
 * Sheet unduhan.
 *
 * Dibuka dari **satu baris** "Download" di daftar bawah pemutar — bukan lagi deretan kualitas
 * yang langsung terhampar. Di sini kualitas menjadi kartu; mengetuknya membuka daftar host
 * (Pixeldrain, MEGA, kDrive, …) yang bisa langsung dibuka.
 */
@Composable
fun DownloadSheet(
    downloads: List<DownloadQuality>,
    episodeLabel: String?,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    KyoraSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = "Download",
            subtitle = episodeLabel?.let { "$it · ${downloads.size} kualitas" }
                ?: "${downloads.size} kualitas tersedia",
            icon = KyoraIcons.Download,
        )
        if (downloads.isEmpty()) {
            Text(
                "Episode ini tidak menyediakan tautan unduhan.",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
            )
            return@KyoraSheet
        }
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            downloads.forEach { group -> DownloadQualityCard(group, onOpen) }
        }
    }
}

@Composable
private fun DownloadQualityCard(group: DownloadQuality, onOpen: (String) -> Unit) {
    var expanded by remember { mutableStateOf(group.links.size == 1) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(KyoraPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    group.quality.removeSuffix("p"),
                    color = KyoraPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(group.quality, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${group.links.size} server",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
            }
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = KyoraMutedForeground,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(if (expanded) 90f else 0f),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                group.links.forEach { link ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpen(link.url) }
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            link.host,
                            color = KyoraForeground,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "Buka",
                            color = KyoraPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            KyoraIcons.OpenInNew,
                            contentDescription = null,
                            tint = KyoraPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

/**
 * Sheet **informasi anime** — dibuka dari ikon tanda seru di kanan atas hero detail.
 *
 * Ini menggantikan tabel informasi yang dulu terhampar permanen di tengah halaman. Datanya tetap
 * sama (studio, season, durasi, …), hanya sekarang ada di balik satu ketukan sehingga halaman
 * detail jadi lebih lega dan fokus ke episode + rekomendasi.
 */
@Composable
fun AnimeInfoSheet(detail: AnimeDetail, onDismiss: () -> Unit) {
    val rows = buildList {
        detail.studio?.let { add("Studio" to it) }
        detail.season?.let { add("Season" to it) }
        detail.duration?.let { add("Durasi" to it) }
        detail.country?.let { add("Negara" to it) }
        detail.episodesTotal?.let { add("Total Episode" to it) }
        detail.aired?.let { add("Rilis" to it.replace("\n", " ").replace(Regex("\\s+"), " ").trim()) }
        detail.adaptation?.let { add("Adaptasi" to it) }
        detail.demographic?.let { add("Demographic" to it) }
        detail.theme?.let { add("Theme" to it) }
        detail.fansCount?.let { add("Fans" to it) }
        detail.ageRating?.let { add("Rating Usia" to it) }
        detail.type?.let { add("Tipe" to it) }
        detail.status?.let { add("Status" to it) }
        detail.score?.let { add("Skor" to it) }
        detail.quality?.let { add("Kualitas" to it) }
        detail.credit?.let { add("Credit" to it) }
    }

    KyoraSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = "Informasi",
            subtitle = detail.title,
            icon = KyoraIcons.Info,
        )
        if (rows.isEmpty()) {
            Text("Data informasi belum tersedia.", color = KyoraMutedForeground, fontSize = 12.sp)
            return@KyoraSheet
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { (label, value) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KyoraCard)
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                ) {
                    Text(
                        label,
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        modifier = Modifier.width(116.dp),
                    )
                    Text(
                        value,
                        color = KyoraForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * Sheet **informasi aplikasi** — dibuka dari ikon info di header beranda.
 *
 * Berisi identitas Kyora: versi, pengembang, API, dan catatan hukum singkat. Nama sumber data
 * tidak ditampilkan (detail internal), sama seperti kebijakan lama.
 */
@Composable
fun AppInfoSheet(appVersion: String, onDismiss: () -> Unit) {
    //
    // Sengaja TIDAK menyebut penyedia katalog, nama database, atau nama layanan backend.
    // Informasi itu detail internal: menampilkannya di antarmuka hanya memberi petunjuk tentang
    // sumber data dan infrastruktur ke siapa pun yang membuka aplikasi. Yang perlu diketahui
    // pengguna cukup versi, pengembang, dan cara login.
    //
    val rows = listOf(
        "Aplikasi" to "Kyora",
        "Versi" to appVersion,
        "Pengembang" to "Gxyenn",
        "Masuk dengan" to "Akun Google",
        "Koleksi" to "Tersimpan di akunmu",
    )
    KyoraSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = "Tentang Kyora",
            subtitle = "Pemutar anime untuk Android",
            icon = KyoraIcons.Info,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { (label, value) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KyoraCard)
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                ) {
                    Text(label, color = KyoraMutedForeground, fontSize = 11.5.sp, modifier = Modifier.width(110.dp))
                    Text(
                        value,
                        color = KyoraForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        // Tautan sosial dari pemilik (diatur di Panel Pemilik). Hanya muncul kalau diisi, jadi
        // tidak ada bagian kosong di antarmuka.
        val social = com.kyora.app.KyoraApplication.repo.remoteConfig.social
        if (!social.isEmpty) {
            Spacer(Modifier.height(14.dp))
            Text(
                "Ikuti Kyora",
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            social.entries.forEach { (label, url) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KyoraCard)
                        .clickable { runCatching { uriHandler.openUri(url) } }
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.OpenInNew,
                        contentDescription = null,
                        tint = KyoraPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        label,
                        color = KyoraForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text("Buka", color = KyoraPrimary, fontSize = 10.5.sp)
                }
                Spacer(Modifier.height(6.dp))
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "Seluruh video dialirkan langsung ke pemutar. Aplikasi ini tidak menyimpan atau " +
                "meng-host konten apa pun.",
            color = KyoraMutedForeground,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            textAlign = TextAlign.Start,
        )
    }
}
