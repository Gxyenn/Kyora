package com.kyora.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ColumnScope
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
import com.kyora.app.ui.components.Icon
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
import com.kyora.app.data.GiveawayLeaderEntry
import com.kyora.app.data.LevelLeaderEntry
import com.kyora.app.data.KyoraUser
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.KyoraAlertDialog
import com.kyora.app.ui.components.permukaanPopup
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.LoadingDots
import com.kyora.app.ui.components.PapanPeringkat
import com.kyora.app.ui.components.StateMessage
import com.kyora.app.ui.components.TagPeringkat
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
fun LeaderboardScreen(onBack: () -> Unit, tabAwal: Int = 0, onOpenProfile: (String) -> Unit = {}) {
    val repo = KyoraApplication.repo
    // Tab Donatur dihapus — Leaderboard hanya Level.
    // Tab awal dari banner Explore: 2 = Giveaway; lainnya = Level.
    var tab by rememberSaveable { mutableIntStateOf(if (tabAwal == 1 || tabAwal == 3) tabAwal else 2) }
    var clanDipilih by rememberSaveable { mutableStateOf<String?>(null) }
    // Daftar mulai dari cache (bila ada) supaya halaman langsung terisi tanpa "memuat"; server
    // hanya ditanya lagi bila cache kedaluwarsa atau pengguna menekan "Segarkan".
    var daftar by remember { mutableStateOf(repo.donasiTersimpan().orEmpty()) }
    var memuat by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    var percobaan by remember { mutableIntStateOf(0) }
    var dialogDonasi by remember { mutableStateOf(false) }

    var daftarGiveaway by remember { mutableStateOf(repo.giveawayTersimpan().orEmpty()) }
    var memuatGiveaway by remember { mutableStateOf(false) }
    var galatGiveaway by remember { mutableStateOf<String?>(null) }
    var percobaanGiveaway by remember { mutableIntStateOf(0) }

    var daftarLevel by remember { mutableStateOf(repo.levelTersimpan().orEmpty()) }
    var memuatLevel by remember { mutableStateOf(false) }
    var galatLevel by remember { mutableStateOf<String?>(null) }
    var percobaanLevel by remember { mutableIntStateOf(0) }

    LaunchedEffect(tab, percobaan) {
        if (tab != 0) return@LaunchedEffect
        memuat = daftar.isEmpty()
        galat = null
        repo.leaderboardDonasi(paksa = percobaan > 0)
            .onSuccess { daftar = it }
            .onFailure { if (daftar.isEmpty()) galat = it.message ?: "Tidak bisa memuat leaderboard" }
        memuat = false
    }

    // Tab Level punya pemuatan sendiri supaya membuka Donatur tidak menunggu XP.
    LaunchedEffect(tab, percobaanLevel) {
        if (tab != 1) return@LaunchedEffect
        memuatLevel = daftarLevel.isEmpty()
        galatLevel = null
        repo.leaderboardLevel(paksa = percobaanLevel > 0)
            .onSuccess { daftarLevel = it }
            .onFailure { if (daftarLevel.isEmpty()) galatLevel = it.message ?: "Tidak bisa memuat leaderboard level" }
        memuatLevel = false
    }

    // Tab Giveaway punya pemuatan sendiri, sama seperti Level.
    LaunchedEffect(tab, percobaanGiveaway) {
        if (tab != 2) return@LaunchedEffect
        memuatGiveaway = daftarGiveaway.isEmpty()
        galatGiveaway = null
        repo.leaderboardGiveaway(paksa = percobaanGiveaway > 0)
            .onSuccess { daftarGiveaway = it }
            .onFailure { if (daftarGiveaway.isEmpty()) galatGiveaway = it.message ?: "Tidak bisa memuat leaderboard giveaway" }
        memuatGiveaway = false
    }

    clanDipilih?.let { id ->
        ClanDetailLayar(clanId = id, onBack = { clanDipilih = null }, onOpenProfile = onOpenProfile)
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
    ) {
        KyoraPageTitle(
            title = "Leaderboard",
            subtitle = when (tab) {
                2 -> "Peringkat pemberi giveaway Premium"
                3 -> "Peringkat clan"
                else -> "Peringkat XP dari waktu menonton"
            },
            onBack = onBack,
            modifier = Modifier.padding(horizontal = 16.dp),
            ringkas = true,
        )

        Spacer(Modifier.height(4.dp))

        // Pemilih papan: Giveaway | Level | Clan (tab Donatur sudah dihapus).
        Row(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(2 to "Giveaway", 1 to "Level", 3 to "Clan").forEach { (nomor, label) ->
                val aktif = tab == nomor
                Text(
                    label,
                    color = if (aktif) KyoraForeground else KyoraMutedForeground,
                    fontSize = 12.5.sp,
                    fontWeight = if (aktif) FontWeight.ExtraBold else FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (aktif) KyoraPrimary.copy(alpha = 0.22f) else KyoraCard)
                        .clickable { tab = nomor }
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        if (tab == 0) {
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
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        // Tiga teratas tetap tampil sebagai banner podium seperti di Explore;
                        // kartu di bawahnya mulai dari peringkat 4.
                        item(key = "banner-donatur") {
                            BannerTiga(
                                label = "DONATUR",
                                aksen = EMAS,
                                baris = daftar.map {
                                    BarisPapan(
                                        it.rank, it.donorName, it.avatarUrl,
                                        "Rp${formatRupiah(it.total)}", "${it.count}x donasi",
                                        warnaPeringkat(it.rank),
                                    )
                                },
                            )
                        }
                        items(daftar.filter { it.rank in 4..100 }, key = { "${it.rank}-${it.donorName}" }) { entri ->
                            KartuDonatur(entri)
                        }
                    }
                }
            }
        } else if (tab == 2) {
            Box(Modifier.weight(1f)) {
                when {
                    memuatGiveaway -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingDots()
                    }

                    galatGiveaway != null -> ErrorState(
                        message = galatGiveaway!!,
                        onRetry = { percobaanGiveaway++ },
                    )

                    daftarGiveaway.isEmpty() -> StateMessage(
                        title = "Belum ada giveaway",
                        subtitle = "Bagikan hari Premium lewat giveaway atau gift untuk masuk peringkat.",
                        icon = KyoraIcons.Favorite,
                    )

                    else -> LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 40.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        item(key = "banner-giveaway") {
                            BannerTiga(
                                label = "GIVEAWAY",
                                aksen = WARNA_GIVEAWAY,
                                baris = daftarGiveaway.map {
                                    BarisPapan(
                                        it.rank, it.username, it.avatarUrl,
                                        "${formatRupiah(it.totalDays.toLong())} hari", "${formatRupiah(it.recipients.toLong())} penerima",
                                        warnaPeringkat(it.rank),
                                        bingkai = com.kyora.app.ui.components.kodeBingkaiUntuk(it.userId, it.avatarFrame),
                                        centang = centangGiveaway(it),
                                    )
                                },
                            )
                        }
                        items(daftarGiveaway.filter { it.rank in 4..100 }, key = { "${it.rank}-${it.userId}" }) { entri ->
                            KartuGiveaway(entri)
                        }
                    }
                }
            }
        } else if (tab == 3) {
            Box(Modifier.weight(1f)) {
                val api = remember { com.kyora.app.data.ClanApi(repo.cloud) }
                PapanClan(api = api, onSelectClan = { clanDipilih = it })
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
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        item(key = "banner-level") {
                            BannerTiga(
                                label = "LEVEL",
                                aksen = KyoraPrimary,
                                baris = daftarLevel.map {
                                    BarisPapan(
                                        it.rank, it.username, it.avatarUrl,
                                        "Lv.${it.level}", "${formatRupiah(it.xp)} XP",
                                        warnaTier(it.tierIndex),
                                        bingkai = com.kyora.app.ui.components.kodeBingkaiUntuk(it.userId, it.avatarFrame),
                                        centang = centangEntri(it),
                                    )
                                },
                            )
                        }
                        items(daftarLevel.filter { it.rank in 4..100 }, key = { "${it.rank}-${it.userId}" }) { entri ->
                            KartuLevel(entri)
                        }
                    }
                }
            }
        }
    }

}

/**
 * Banner podium tiga teratas di halaman Leaderboard — gaya yang sama dengan banner Explore
 * (tanpa border, semburat warna + kilau, podium 2 · 1 · 3), hanya tanpa pager karena satu tab satu banner.
 */
@Composable
internal fun BannerTiga(label: String, aksen: Color, baris: List<BarisPapan>) {
    val bentuk = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(
                Brush.verticalGradient(
                    listOf(aksen.copy(alpha = 0.24f), aksen.copy(alpha = 0.06f), KyoraCard),
                ),
            )
            .kilauBanner(aksen)
            .padding(top = 14.dp, bottom = 10.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(KyoraIcons.Star, contentDescription = null, tint = aksen, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "TOP 3",
                color = KyoraForeground,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                color = aksen,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(aksen.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        PodiumHalaman(baris, kosong = "")
    }
}

@Composable
private fun TombolDonate(onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(KyoraCard)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraPrimary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.Favorite,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Donate",
                color = KyoraForeground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Dukung Kyora lewat Saweria",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
            )
        }
        Text(
            "Buka",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                .padding(horizontal = 16.dp, vertical = 7.dp),
        )
    }
}

/**
 * Popup **wajib** sebelum donasi.
 *
 * Disusun sebagai tiga langkah bernomor supaya jelas apa yang harus dilakukan: (1) salin ID
 * Kyora, (2) tempel di kolom nama Saweria, (3) pakai email yang sama dengan akun. Tombol buka
 * Saweria baru aktif setelah centang persetujuan terisi dan `saweria_url` sudah diisi admin.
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
    var tersalin by remember { mutableStateOf(false) }
    val idKyora = user?.publicId.orEmpty()
    val adaTautan = saweriaUrl.startsWith("http://") || saweriaUrl.startsWith("https://")
    val bisaBuka = user != null && idKyora.isNotBlank() && adaTautan && setuju
    val merah = Color(0xFFFF6B9D)

    // Tanda "Tersalin" hilang sendiri setelah sebentar.
    LaunchedEffect(tersalin) {
        if (tersalin) {
            kotlinx.coroutines.delay(1_800)
            tersalin = false
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .permukaanPopup()
                .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
            // Kepala: ikon hati bercahaya, judul, dan satu kalimat penjelas.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(merah.copy(alpha = 0.40f), merah.copy(alpha = 0.12f))))
                        .border(1.dp, merah.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.Favorite, contentDescription = null, tint = merah, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Dukung Kyora", color = KyoraForeground, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Donasi lewat Saweria dan tampil di leaderboard",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            if (user == null) {
                Text(
                    "Masuk ke akun Kyora dulu supaya donasimu bisa tertaut ke leaderboard.",
                    color = KyoraMutedForeground,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(KyoraCard)
                        .padding(14.dp),
                )
            } else {
                LangkahDonasi(1, "Salin ID Kyora-mu") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(KyoraCard)
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            idKyora.ifBlank { "—" },
                            color = KyoraForeground,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (tersalin) "Tersalin ✓" else "Salin",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (tersalin) Color(0xFF22C55E) else com.kyora.app.ui.theme.KyoraAksiIsi)
                                .clickable(enabled = idKyora.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(idKyora))
                                    tersalin = true
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                LangkahDonasi(2, "Tempel di kolom nama/username pada form Saweria") {}
                Spacer(Modifier.height(12.dp))
                LangkahDonasi(3, "Pakai email yang sama dengan akunmu") {
                    Text(
                        maskEmail(user.email),
                        color = KyoraForeground,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Bila email berbeda, donasi tidak tertaut ke leaderboard.",
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Pesan donasi bebas diisi dan akan tampil di kartu leaderboard publik.",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )

            if (!adaTautan) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Donasi belum dibuka.",
                    color = KyoraGold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KyoraGold.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            if (user != null && idKyora.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { setuju = !setuju }
                        .padding(vertical = 2.dp),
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
                        "Saya sudah menaruh ID Kyora di kolom nama dan memakai email akun yang sama.",
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraSecondary)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Tutup", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier
                        .weight(1.4f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraBiruPopup.copy(alpha = if (bisaBuka) 1f else 0.4f))
                        .clickable(enabled = bisaBuka) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(saweriaUrl)))
                            }
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Buka Saweria",
                        color = Color.White.copy(alpha = if (bisaBuka) 1f else 0.6f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** Satu langkah bernomor di popup donasi: lencana nomor, judul, dan isi opsional di bawahnya. */
@Composable
private fun LangkahDonasi(
    nomor: Int,
    judul: String,
    isi: @Composable ColumnScope.() -> Unit,
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(50))
                .background(KyoraPrimary.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Text("$nomor", color = KyoraPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                judul,
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
            isi()
        }
    }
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
            .clip(RoundedCornerShape(50))
            .background(if (aktif) com.kyora.app.ui.theme.KyoraPrimaryBrush else androidx.compose.ui.graphics.SolidColor(Color.Transparent))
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
private fun KartuDonatur(entri: DonationLeaderEntry) {
    KartuPeringkat(
        rank = entri.rank,
        nama = entri.donorName,
        avatarUrl = entri.avatarUrl,
        publicId = entri.publicId,
        aksen = warnaPeringkat(entri.rank),
        nilai = "Rp${formatRupiah(entri.total)}",
        satuan = "${entri.count}x donasi",
        papan = if (entri.rank <= 3) PapanPeringkat.DONATUR else null,
        info = {
            if (entri.lastMessage.isNotBlank()) {
                Text(
                    "\u201C${entri.lastMessage}\u201D",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    )
}

/**
 * Bingkai **mewah**: tepi berlapis logam dengan kilau yang menyapu pelan, ditambah cahaya halus
 * di sekelilingnya. Warna dasar diambil dari [aksen] (medali atau tier), kilaunya putih hangat.
 *
 * Kilau digeser lewat gradien berulang (`TileMode.Repeated`) dengan jarak tetap dalam piksel,
 * jadi tidak perlu tahu ukuran kartu. [bergerak] = false memberi bingkai logam statis.
 */
@Composable
internal fun Modifier.bingkaiMewah(
    aksen: Color,
    bentuk: Shape,
    tebal: androidx.compose.ui.unit.Dp = 1.5.dp,
    bergerak: Boolean = true,
    cahaya: androidx.compose.ui.unit.Dp = 10.dp,
): Modifier {
    val fase = if (bergerak) {
        rememberInfiniteTransition(label = "kilauBingkai").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
            label = "faseKilau",
        ).value
    } else 0f
    val jarak = 900f
    val kilau = Color(0xFFFFF4D6)
    val sikat = Brush.linearGradient(
        colors = listOf(
            aksen.copy(alpha = 0.35f),
            aksen,
            kilau.copy(alpha = 0.95f),
            aksen,
            aksen.copy(alpha = 0.35f),
        ),
        start = Offset(fase * jarak, 0f),
        end = Offset(fase * jarak + jarak, jarak * 0.45f),
        tileMode = TileMode.Repeated,
    )
    return this
        .cahayaLuar(aksen, bentuk, cahaya)
        .border(tebal, sikat, bentuk)
}

/**
 * Cahaya di **luar** bentuk saja.
 *
 * Pengganti `Modifier.shadow`: bayangan elevasi ikut tergambar di dalam bentuk dan tembus lewat
 * latar kaca yang transparan, sehingga muncul kotak gelap di dalam kartu (terlihat jelas saat
 * banner Explore berpindah halaman). Di sini cahaya digambar sebagai cincin-cincin tipis yang
 * hanya menempati area di luar tepi, jadi bagian dalam kartu tidak pernah tersentuh.
 */
private fun Modifier.cahayaLuar(
    warna: Color,
    bentuk: Shape,
    radius: androidx.compose.ui.unit.Dp,
): Modifier = this.drawBehind {
    val lapis = 8
    val langkah = radius.toPx() / lapis
    if (langkah <= 0f) return@drawBehind
    for (k in 1..lapis) {
        val sisa = 1f - (k - 1) / lapis.toFloat()
        val inflate = (k - 0.5f) * langkah
        val ukuran = Size(size.width + inflate * 2f, size.height + inflate * 2f)
        val garis = bentuk.createOutline(ukuran, layoutDirection, this)
        translate(left = -inflate, top = -inflate) {
            drawOutline(garis, color = warna.copy(alpha = 0.34f * sisa * sisa), style = Stroke(langkah))
        }
    }
}

/**
 * Lencana peringkat bersama (kartu, banner Explore): tiga teratas berupa lingkaran penuh warna
 * medali, sisanya lingkaran kaca netral berisi angka. Tanpa bingkai.
 */
@Composable
internal fun LencanaPeringkat(rank: Int, ukuran: androidx.compose.ui.unit.Dp = 34.dp) {
    val medali = rank in 1..3
    Box(
        Modifier
            .size(ukuran)
            .clip(RoundedCornerShape(50))
            .background(if (medali) warnaPeringkat(rank) else com.kyora.app.ui.theme.KyoraSecondary),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$rank",
            color = if (medali) Color(0xFF14161C) else KyoraMutedForeground,
            fontSize = (ukuran.value * 0.40f).sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

/**
 * Kartu peringkat bersama untuk tab Donatur dan Level.
 *
 * Gaya Kyora: latar [KyoraCard] membulat. Tiga teratas diberi semburat warna medali yang memudar
 * dari kiri plus [bingkaiMewah] (tepi logam berkilau); peringkat lain polos tanpa bingkai.
 */
@Composable
private fun KartuPeringkat(
    rank: Int,
    nama: String,
    avatarUrl: String,
    publicId: String,
    aksen: Color,
    nilai: String,
    satuan: String,
    tier: String? = null,
    /** Papan pemilik peringkat ini — menentukan tag peringkat top 1–3. */
    papan: PapanPeringkat? = null,
    userId: String = "",
    bingkai: String? = null,
    centang: Color? = null,
    badge: @Composable () -> Unit = {},
    info: @Composable () -> Unit = {},
) {
    val bentuk = RoundedCornerShape(18.dp)
    val latar = if (rank <= 3) {
        Brush.horizontalGradient(listOf(aksen.copy(alpha = if (rank == 1) 0.24f else 0.16f), KyoraCard, KyoraCard))
    } else {
        Brush.horizontalGradient(listOf(KyoraCard, KyoraCard))
    }
    // Tiga teratas diberi bingkai mewah: juara satu berkilau bergerak, dua dan tiga logam statis.
    val modBingkai = if (rank <= 3) {
        Modifier.bingkaiMewah(
            aksen = aksen,
            bentuk = bentuk,
            tebal = if (rank == 1) 1.8.dp else 1.2.dp,
            bergerak = rank == 1,
            cahaya = if (rank == 1) 12.dp else 6.dp,
        )
    } else Modifier
    Row(
        Modifier
            .fillMaxWidth()
            .then(modBingkai)
            // Perbaikan #1: baris peringkat memuat foto berbingkai — latarnya digambar bersudut
            // tanpa memotong isi, jadi bingkai besar tetap utuh.
            .background(latar, bentuk)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LencanaPeringkat(rank, ukuran = 32.dp)
        Spacer(Modifier.width(10.dp))
        UserAvatar(
            avatarUrl = avatarUrl.ifBlank { null },
            name = nama,
            size = 46.dp,
            userId = userId,
            frameStyle = bingkai,
        )
        Spacer(Modifier.width(10.dp))

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.kyora.app.ui.components.NamaBercentang(
                    name = nama,
                    centang = centang,
                    fontSize = 15f,
                    modifier = Modifier.weight(1f, fill = false),
                )
                // Tag peringkat "TOP LEVEL/TOP DONATUR" — hanya untuk tiga teratas, gayanya
                // mengikuti posisi (top 1 megah, top 2 sedang, top 3 sederhana).
                if (papan != null) {
                    Spacer(Modifier.width(6.dp))
                    TagPeringkat(papan = papan, rank = rank, fontSize = 7f)
                }
            }
            // Baris 2: #id dan badge sebaris, sama seperti di chat.
            com.kyora.app.ui.components.BarisBadge(publicId = publicId, lencana = badge)
            info()
        }

        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                nilai,
                color = if (rank <= 3) aksen else KyoraForeground,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.End,
            )
            Text(
                satuan,
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                textAlign = TextAlign.End,
            )
        }
    }
}

/** Warna medali: ungu (sama dengan bingkai banner), biru, perak; sisanya ungu netral. */
internal fun warnaPeringkat(rank: Int): Color = when (rank) {
    1 -> KyoraPrimary
    2 -> Color(0xFF3B82F6)
    3 -> Color(0xFFC0C7D4)
    else -> KyoraPrimary
}

/** Format angka ala Indonesia: 1234567 → "1.234.567". */
internal fun formatRupiah(nilai: Long): String =
    java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID")).format(nilai)

/** Satu kartu di tab **Level**. Email tidak pernah ditampilkan — server memang tidak mengirimnya. */
@Composable
private fun KartuLevel(entri: LevelLeaderEntry) {
    KartuPeringkat(
        rank = entri.rank,
        nama = entri.username,
        avatarUrl = entri.avatarUrl,
        publicId = entri.publicId,
        aksen = warnaTier(entri.tierIndex),
        nilai = "Lv.${entri.level}",
        satuan = "${formatRupiah(entri.xp)} XP",
        tier = entri.tier,
        papan = if (entri.rank <= 3) PapanPeringkat.LEVEL else null,
        userId = entri.userId,
        bingkai = com.kyora.app.ui.components.kodeBingkaiUntuk(entri.userId, entri.avatarFrame),
        centang = centangEntri(entri),
        badge = {
            // Pita badge/title pengguna (mis. MODERATOR) — tampil apa adanya, tidak disembunyikan.
            com.kyora.app.ui.components.LencanaPeran(
                isOwner = false,
                role = if (entri.role == "admin") com.kyora.app.data.UserRole.ADMIN else com.kyora.app.data.UserRole.MEMBER,
                tag = entri.tag,
                devTagStyle = entri.devTagStyle,
                adminTagStyle = entri.adminTagStyle,
                fontSize = 8.5f,
                userId = entri.userId,
                jarakAwal = 0.dp,
            )
        },
    )
}

/** Aksen papan Giveaway (hijau zamrud), selaras dengan tag "TOP GIVEAWAY". */
internal val WARNA_GIVEAWAY = Color(0xFF10B981)

/** Satu kartu di tab **Giveaway**. Email tidak pernah ditampilkan — server memang tidak mengirimnya. */
@Composable
private fun KartuGiveaway(entri: GiveawayLeaderEntry) {
    KartuPeringkat(
        rank = entri.rank,
        nama = entri.username,
        avatarUrl = entri.avatarUrl,
        publicId = entri.publicId,
        aksen = WARNA_GIVEAWAY,
        nilai = "${formatRupiah(entri.totalDays.toLong())} hari",
        satuan = "${formatRupiah(entri.recipients.toLong())} penerima",
        papan = if (entri.rank <= 3) PapanPeringkat.GIVEAWAY else null,
        userId = entri.userId,
        bingkai = com.kyora.app.ui.components.kodeBingkaiUntuk(entri.userId, entri.avatarFrame),
        centang = centangGiveaway(entri),
        badge = {
            // Pita badge/title pengguna (mis. MODERATOR) — tampil apa adanya, tidak disembunyikan.
            com.kyora.app.ui.components.LencanaPeran(
                isOwner = false,
                role = if (entri.role == "admin") com.kyora.app.data.UserRole.ADMIN else com.kyora.app.data.UserRole.MEMBER,
                tag = entri.tag,
                devTagStyle = entri.devTagStyle,
                adminTagStyle = entri.adminTagStyle,
                fontSize = 8.5f,
                userId = entri.userId,
                jarakAwal = 0.dp,
            )
        },
        info = {
            Text(
                "${entri.giveawayCount}x giveaway/gift",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
                maxLines = 1,
            )
        },
    )
}

/** Warna centang pengguna di Leaderboard Giveaway (admin berlabel); `null` = tanpa centang. */
@Composable
internal fun centangGiveaway(e: GiveawayLeaderEntry): Color? = com.kyora.app.ui.components.warnaCentang(
    isOwner = false,
    role = if (e.role == "admin") com.kyora.app.data.UserRole.ADMIN else com.kyora.app.data.UserRole.MEMBER,
    tag = e.tag,
    devTagStyle = e.devTagStyle,
    adminTagStyle = e.adminTagStyle,
    userId = e.userId,
)

/** Warna centang pengguna di Leaderboard (admin berlabel); `null` = tanpa centang. */
@Composable
internal fun centangEntri(e: LevelLeaderEntry): Color? = com.kyora.app.ui.components.warnaCentang(
    isOwner = false,
    role = if (e.role == "admin") com.kyora.app.data.UserRole.ADMIN else com.kyora.app.data.UserRole.MEMBER,
    tag = e.tag,
    devTagStyle = e.devTagStyle,
    adminTagStyle = e.adminTagStyle,
    userId = e.userId,
)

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
