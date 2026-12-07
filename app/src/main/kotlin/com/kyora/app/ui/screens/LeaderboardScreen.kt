package com.kyora.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.DonationLeaderEntry
import com.kyora.app.data.LevelLeaderEntry
import com.kyora.app.data.KyoraUser
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraAlertDialog
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.LoadingDots
import com.kyora.app.ui.components.StateMessage
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraViolet

/**
 * Halaman **Leaderboard**.
 *
 * Tab pertama (Donatur) menampilkan peringkat pendukung developer utama lewat Saweria. Tab kedua
 * (Level) menampilkan peringkat XP tontonan — akun Developer utama sudah dibuang server, jadi
 * yang tampil murni penonton.
 *
 * Semua data donatur berasal dari endpoint publik `/leaderboard/donations`; halaman ini tidak
 * memerlukan login, sama seperti donasinya sendiri. Tombol Donate tetap boleh ditekan tanpa
 * login, tetapi dialog meminta pengguna masuk lebih dulu supaya ID Kyora-nya bisa ditautkan.
 */
@Composable
fun LeaderboardScreen(onBack: () -> Unit, tabAwal: Int = 0) {
    val repo = KyoraApplication.repo
    var tab by rememberSaveable { mutableIntStateOf(tabAwal.coerceIn(0, 1)) }
    var periode by rememberSaveable { mutableStateOf("all") }
    var daftar by remember { mutableStateOf<List<DonationLeaderEntry>>(emptyList()) }
    var memuat by remember { mutableStateOf(true) }
    var galat by remember { mutableStateOf<String?>(null) }
    var percobaan by remember { mutableIntStateOf(0) }
    var dialogDonasi by remember { mutableStateOf(false) }

    var daftarLevel by remember { mutableStateOf<List<LevelLeaderEntry>>(emptyList()) }
    var memuatLevel by remember { mutableStateOf(false) }
    var galatLevel by remember { mutableStateOf<String?>(null) }
    var percobaanLevel by remember { mutableIntStateOf(0) }

    LaunchedEffect(tab, periode, percobaan) {
        if (tab != 0) return@LaunchedEffect
        memuat = true
        galat = null
        repo.leaderboardDonasi(periode)
            .onSuccess { daftar = it }
            .onFailure { galat = it.message ?: "Tidak bisa memuat leaderboard" }
        memuat = false
    }

    // Tab Level punya pemuatan sendiri supaya membuka Donatur tidak menunggu XP.
    LaunchedEffect(tab, percobaanLevel) {
        if (tab != 1) return@LaunchedEffect
        memuatLevel = true
        galatLevel = null
        repo.leaderboardLevel()
            .onSuccess { daftarLevel = it }
            .onFailure { galatLevel = it.message ?: "Tidak bisa memuat leaderboard level" }
        memuatLevel = false
    }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
    ) {
        KyoraPageTitle(
            title = "Leaderboard",
            subtitle = if (tab == 0) "Dukungan untuk developer utama" else "Peringkat XP dari waktu menonton",
            onBack = onBack,
            modifier = Modifier.padding(horizontal = 16.dp),
            ringkas = true,
        )

        // Tombol Donate dibuat menonjol: gradient Kyora dan selebar kolom, di atas tab.
        TombolDonate { dialogDonasi = true }
        Spacer(Modifier.height(12.dp))

        // Dua tab: Donatur dan Level.
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraCard)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TabLeaderboard("Donatur", tab == 0, Modifier.weight(1f)) { tab = 0 }
            TabLeaderboard("Level", tab == 1, Modifier.weight(1f)) { tab = 1 }
        }

        if (tab == 0) {
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(PERIODE) { (nilai, label) ->
                    ChipPeriode(label, periode == nilai) { periode = nilai }
                }
            }
            Spacer(Modifier.height(4.dp))

            Box(Modifier.weight(1f)) {
                when {
                    memuat -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingDots()
                    }

                    galat != null -> ErrorState(
                        message = galat!!,
                        onRetry = { percobaan++ },
                    )

                    daftar.isEmpty() -> StateMessage(
                        title = "Belum ada donasi",
                        subtitle = "Jadilah pendukung pertama developer utama lewat Saweria.",
                        icon = KyoraIcons.Favorite,
                    )

                    else -> LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 40.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Text(
                                "Terima kasih untuk semua yang sudah mendukung Kyora.",
                                color = KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }
                        items(daftar, key = { "${it.rank}-${it.donorName}" }) { entri ->
                            KartuDonatur(entri)
                        }
                    }
                }
            }
        } else {
            Box(Modifier.weight(1f)) {
                when {
                    memuatLevel -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingDots()
                    }

                    galatLevel != null -> ErrorState(
                        message = galatLevel!!,
                        onRetry = { percobaanLevel++ },
                    )

                    daftarLevel.isEmpty() -> StateMessage(
                        title = "Belum ada penonton berlevel",
                        subtitle = "Tonton episode untuk mengumpulkan XP dan masuk peringkat.",
                        icon = KyoraIcons.Star,
                    )

                    else -> LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 40.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Text(
                                "Peringkat dari XP tontonan. Akun Developer tidak ikut diperingkat.",
                                color = KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }
                        items(daftarLevel, key = { "${it.rank}-${it.userId}" }) { entri ->
                            KartuLevel(entri)
                        }
                    }
                }
            }
        }
    }

    if (dialogDonasi) {
        DialogDonasi(
            user = repo.currentUser,
            saweriaUrl = repo.remoteConfig.donation.saweriaUrl,
            onDismiss = { dialogDonasi = false },
        )
    }
}

private val PERIODE = listOf(
    "all" to "Semua",
    "month" to "Bulan ini",
    "week" to "Minggu ini",
)

@Composable
private fun TombolDonate(onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(listOf(KyoraPrimary, KyoraViolet)),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            KyoraIcons.Favorite,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Donate",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                "Dukung Kyora lewat Saweria",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.sp,
            )
        }
        Text(
            "Buka",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Popup **wajib** sebelum donasi.
 *
 * Pengguna melihat ID Kyora-nya, menyalinnya, lalu mencentang persetujuan bahwa ID itu akan
 * ditempel di kolom nama Saweria dan email donasi sama dengan email akun. Tombol buka Saweria
 * baru aktif setelah centang terisi dan `saweria_url` sudah diisi admin di server.
 */
@Composable
private fun DialogDonasi(
    user: KyoraUser?,
    saweriaUrl: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var setuju by remember { mutableStateOf(false) }
    val idKyora = user?.publicId.orEmpty()
    val adaTautan = saweriaUrl.startsWith("http://") || saweriaUrl.startsWith("https://")
    val bisaBuka = user != null && idKyora.isNotBlank() && adaTautan && setuju

    KyoraAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Donasi lewat Saweria") },
        dismissButton = {
            Text(
                "Tutup",
                color = Color.White,
                modifier = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        },
        confirmButton = {
            Text(
                "Buka Saweria",
                color = if (bisaBuka) Color.White else Color.White.copy(alpha = 0.55f),
                modifier = Modifier
                    .clickable(enabled = bisaBuka) {
                        if (!bisaBuka) return@clickable
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(saweriaUrl)))
                        }
                        onDismiss()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        },
        text = {
            Column {
                if (user == null) {
                    Text(
                        "Masuk ke akun Kyora dulu supaya donasimu bisa tertaut ke leaderboard.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                } else {
                    Text(
                        "Tempel ID Kyora ini di kolom nama/username pada form Saweria:",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(KyoraCard)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "ID ${idKyora.ifBlank { "—" }}",
                            color = KyoraForeground,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "Salin",
                            color = KyoraPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable(enabled = idKyora.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(idKyora))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Email donasi harus SAMA dengan email akun Kyora: ${maskEmail(user.email)}. " +
                            "Bila email berbeda, donasi tidak akan tertaut ke leaderboard.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "Pesan donasi bebas diisi dan akan tampil di kartu leaderboard publik.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )

                if (!adaTautan) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Donasi belum dibuka.",
                        color = KyoraGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (user != null && idKyora.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = setuju,
                            onCheckedChange = { setuju = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = KyoraPrimary,
                                uncheckedColor = KyoraMutedForeground,
                            ),
                        )
                        Text(
                            "Saya menaruh ID Kyora di kolom nama dan memakai email akun yang sama.",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                        )
                    }
                }
            }
        },
    )
}

/** Samarkan email: `budi@gmail.com` → `bu***@gmail.com`. */
private fun maskEmail(email: String): String {
    val bersih = email.trim()
    val at = bersih.indexOf('@')
    if (at <= 0) return bersih.ifBlank { "—" }
    val lokal = bersih.substring(0, at)
    val domain = bersih.substring(at)
    val tampil = lokal.take(2).ifBlank { "*" }
    return "$tampil***$domain"
}

@Composable
private fun TabLeaderboard(
    label: String,
    aktif: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (aktif) KyoraPrimary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (aktif) Color.White else KyoraMutedForeground,
            fontSize = 13.sp,
            fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun ChipPeriode(label: String, aktif: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (aktif) Color.White else KyoraMutedForeground,
        fontSize = 12.sp,
        fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (aktif) KyoraPrimary else KyoraCard)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun KartuDonatur(entri: DonationLeaderEntry) {
    val bentuk = RoundedCornerShape(18.dp)
    val aksen = warnaPeringkat(entri.rank)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(KyoraCard)
            .border(
                width = if (entri.rank <= 3) 1.dp else 0.dp,
                color = if (entri.rank <= 3) aksen.copy(alpha = 0.45f) else Color.Transparent,
                shape = bentuk,
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Peringkat: medali untuk tiga teratas, angka biasa untuk sisanya.
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(50))
                .background(aksen.copy(alpha = if (entri.rank <= 3) 0.22f else 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            if (entri.rank <= 3) {
                Icon(
                    KyoraIcons.Star,
                    contentDescription = "Peringkat ${entri.rank}",
                    tint = aksen,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Text(
                    "${entri.rank}",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(10.dp))

        // Avatar akun tertaut; bila tidak ada foto, UserAvatar menampilkan inisial.
        UserAvatar(
            avatarUrl = entri.avatarUrl.ifBlank { null },
            name = entri.donorName,
            size = 40.dp,
        )
        Spacer(Modifier.width(11.dp))

        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entri.donorName,
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (entri.publicId.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "ID ${entri.publicId}",
                        color = KyoraPrimary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KyoraPrimary.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (entri.rank <= 3) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "#${entri.rank}",
                        color = aksen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "${entri.count} kali donasi",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
            )
            if (entri.lastMessage.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    "\u201C${entri.lastMessage}\u201D",
                    color = KyoraMutedForeground.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(8.dp))
        Text(
            "Rp${formatRupiah(entri.total)}",
            color = if (entri.rank <= 3) aksen else KyoraForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.End,
        )
    }
}

/** Warna medali: emas, perak, perunggu; sisanya ungu netral. */
internal fun warnaPeringkat(rank: Int): Color = when (rank) {
    1 -> KyoraGold
    2 -> Color(0xFFC0C7D4)
    3 -> Color(0xFFCD7F32)
    else -> KyoraPrimary
}

/** Format angka ala Indonesia: 1234567 → "1.234.567". */
internal fun formatRupiah(nilai: Long): String =
    java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID")).format(nilai)

/**
 * Satu kartu di tab **Level**.
 *
 * Isinya: peringkat, avatar, username, chip ID Kyora, tier + level, dan total XP. Email tidak
 * pernah ditampilkan — server memang tidak mengirimnya.
 */
@Composable
private fun KartuLevel(entri: LevelLeaderEntry) {
    val bentuk = RoundedCornerShape(18.dp)
    val aksen = warnaTier(entri.tierIndex)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(KyoraCard)
            .border(
                width = if (entri.rank <= 3) 1.dp else 0.dp,
                color = if (entri.rank <= 3) aksen.copy(alpha = 0.45f) else Color.Transparent,
                shape = bentuk,
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(50))
                .background(aksen.copy(alpha = if (entri.rank <= 3) 0.22f else 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            if (entri.rank <= 3) {
                Icon(
                    KyoraIcons.Star,
                    contentDescription = "Peringkat ${entri.rank}",
                    tint = warnaPeringkat(entri.rank),
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Text(
                    "${entri.rank}",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(10.dp))

        UserAvatar(
            avatarUrl = entri.avatarUrl.ifBlank { null },
            name = entri.username,
            size = 40.dp,
        )
        Spacer(Modifier.width(11.dp))

        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entri.username,
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (entri.publicId.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "ID ${entri.publicId}",
                        color = KyoraPrimary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KyoraPrimary.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entri.tier,
                    color = aksen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(aksen.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Lv.${entri.level}",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                formatRupiah(entri.xp),
                color = if (entri.rank <= 3) aksen else KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.End,
            )
            Text(
                "XP",
                color = KyoraMutedForeground,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Warna tier, mengikuti urutan `XpStore.BATAS_TIER` (0 = Stone … 9 = Eternal). */
internal fun warnaTier(indeks: Int): Color = when (indeks) {
    0 -> Color(0xFF9AA3B2)
    1 -> Color(0xFFE08A45)
    2 -> Color(0xFFCBD5E6)
    3 -> KyoraGold
    4 -> Color(0xFF2FD27A)
    5 -> Color(0xFF4FB8FF)
    6 -> Color(0xFFB076FF)
    7 -> Color(0xFFFF4D6D)
    8 -> Color(0xFFFF9F43)
    else -> Color(0xFFB794FF)
}
