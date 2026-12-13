package com.kyora.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.AnimeDetail
import com.kyora.app.data.Stream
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
    /** `true` = latar halaman Kyora (gelap berpartikel), bukan permukaan sheet polos. */
    latarKyora: Boolean = false,
    /** `true` = permukaan kaca gelap bersemburat ungu (dipakai popup Notifikasi & Feedback). */
    permukaanKaca: Boolean = false,
    /**
     * Bila > 0, isi sheet dibatasi setinggi sekian bagian layar (mis. `0.5f` = setengah) dan
     * bisa digulir — dipakai daftar panjang supaya sheet tidak membengkak jadi layar penuh.
     */
    tinggiMaks: Float = 0f,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val tinggiBatas = if (tinggiMaks > 0f)
        androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * tinggiMaks
    else androidx.compose.ui.unit.Dp.Unspecified
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = when {
            permukaanKaca -> Color.White.copy(alpha = 0.06f).compositeOver(com.kyora.app.ui.theme.LatarAtas)
            latarKyora -> com.kyora.app.ui.theme.LatarAtas
            else -> KyoraSheetSurface
        },
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        scrimColor = Color.Black.copy(alpha = 0.34f),
        dragHandle = { com.kyora.app.ui.components.KyoraDragHandle() },
    ) {
        com.kyora.app.ui.components.EfekKaburPopup()
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (latarKyora && !permukaanKaca) Modifier.kyoraAmbientGlow() else Modifier)
                // Tanpa ini, kolom yang diketuk di dalam sheet (mis. pencarian akun) tertutup
                // keyboard: yang terlihat hanya keyboard, teks yang sedang diketik tidak.
                .imePadding()
                .then(
                    if (tinggiMaks > 0f) Modifier
                        .heightIn(max = tinggiBatas)
                        .verticalScroll(androidx.compose.foundation.rememberScrollState())
                    else Modifier
                )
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
                .clip(RoundedCornerShape(12.dp))
                .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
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
 * Sheet **informasi anime** — dibuka dari ikon tanda seru di kanan atas hero detail.
 *
 * Ini menggantikan tabel informasi yang dulu terhampar permanen di tengah halaman. Datanya tetap
 * sama (studio, season, durasi, …), hanya sekarang ada di balik satu ketukan sehingga halaman
 * detail jadi lebih lega dan fokus ke episode + rekomendasi.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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
      // Bisa digulir: daftar detail bisa lebih tinggi dari sheet.
      androidx.compose.foundation.layout.Column(
        Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())
      ) {
        SheetHeader(
            title = "Informasi",
            subtitle = detail.title,
            icon = KyoraIcons.Info,
        )
        if (rows.isEmpty()) {
            Text("Data informasi belum tersedia.", color = KyoraMutedForeground, fontSize = 12.sp)
            return@KyoraSheet
        }
        // Tanpa tabel/kartu: ringkasan berupa chip transparan (gaya genre), sisanya daftar
        // ke bawah — label kecil redup di atas, nilai putih di bawahnya.
        val ringkas = rows.filter { it.first in setOf("Tipe", "Status", "Skor", "Kualitas") }
        val sisa = rows.filter { it.first !in setOf("Tipe", "Status", "Skor", "Kualitas") }
        if (ringkas.isNotEmpty()) {
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ringkas.forEach { (label, value) ->
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(com.kyora.app.ui.theme.KyoraSecondary)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(label, color = Color.White.copy(alpha = 0.55f), fontSize = 11.5.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            value,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
        // Daftar ke bawah bergaya kutipan markdown: garis tipis di kiri, label kecil redup,
        // nilai putih. Urutannya tetap supaya selalu rapi.
        val urutan = listOf(
            "Studio", "Season", "Rilis", "Total Episode", "Durasi", "Negara",
            "Adaptasi", "Demographic", "Theme", "Rating Usia", "Fans", "Credit",
        )
        val tersusun = sisa.sortedBy { r -> urutan.indexOf(r.first).let { if (it < 0) 99 else it } }
        if (tersusun.isNotEmpty()) {
            Text(
                "Detail",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            tersusun.forEach { (label, value) ->
                Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                    Box(
                        Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(1.dp))
                            .background(Color.White.copy(alpha = 0.22f)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            label,
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            value,
                            color = Color.White,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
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
            subtitle = "Stream anime untuk Android",
            icon = KyoraIcons.Info,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { (label, value) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(com.kyora.app.ui.theme.KyoraSecondary)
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
                        .background(com.kyora.app.ui.theme.KyoraSecondary)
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
            "Seluruh video dialirkan langsung ke aplikasi. Aplikasi ini tidak menyimpan atau " +
                "meng-host konten apa pun.",
            color = KyoraMutedForeground,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            textAlign = TextAlign.Start,
        )
    }
}