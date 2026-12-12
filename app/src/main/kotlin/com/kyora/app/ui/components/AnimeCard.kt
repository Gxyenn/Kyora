package com.kyora.app.ui.components

import com.kyora.app.ui.theme.KyoraSecondary
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassSurfaceSoft
import com.kyora.app.ui.theme.cahayaLembut
import com.kyora.app.ui.theme.kacaCair
import com.kyora.app.ui.theme.kacaCairTipis
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSuccess
import com.kyora.app.ui.theme.KyoraVioletDeep

/**
 * Kartu anime — gaya baru v2.48.
 *
 * Desainnya beranjak dari "kartu berkotak" ke poster yang **mengapung**: poster rasio 2:3 dengan
 * sudut membulat lembut, tanpa bingkai dan tanpa latar kotak; hierarki dibawa oleh bayangan halus
 * dan gradien di kaki poster. Info penting (episode, skor) menempel di dalam poster, sedangkan
 * judul duduk di bawahnya dengan tipografi yang lebih lega. Hasilnya grid terasa lapang, modern,
 * dan poster-nya jadi bintang utama — bukan kerangka kartunya.
 */
@Composable
fun AnimeCard(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
) {
    Column(
        modifier
            // Tanpa kotak/kaca: poster langsung di atas latar hitam.
            .kyoraClickable(onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraCard)
        ) {
            val poster = anime.poster
            if (!poster.isNullOrBlank()) {
                AsyncImage(
                    model = poster,
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        KyoraIcons.BrokenImage,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Scrim di kaki poster supaya penanda episode terbaca di gambar apa pun.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.62f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.7f),
                        )
                    )
            )

            EpisodeBadgeText(anime.episode)?.let { ep ->
                Box(Modifier.align(Alignment.BottomStart).padding(7.dp)) {
                    EpisodeBadge(ep, overPoster = true)
                }
            }

            // Tag kualitas (HD/WEB-DL) sengaja dihapus dari kartu: tidak informatif dan
            // mengotori poster. Cukup tipe di bawah judul.

            val score = anime.score
            if (!score.isNullOrBlank()) {
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text("★", color = KyoraGold, fontSize = 10.5.sp)
                    Text(
                        formatScore(score),
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        if (showTitle) {
            Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                Text(
                    text = com.kyora.app.data.judulTampil(anime),
                    color = KyoraForeground,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp,
                )
                val sub = listOfNotNull(anime.type, anime.status).firstOrNull()
                if (sub != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = sub,
                        color = KyoraMutedForeground,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Ukuran poster di [AnimeListRow] (2:3). Dipakai bersama oleh skeleton-nya. */
internal val LIST_POSTER_W = 116.dp
internal val LIST_POSTER_H = 176.dp

/** Lengkung kartu daftar (anime, riwayat) — satu nilai supaya semua kartu daftar seragam. */
internal val LIST_CARD_RADIUS = 22.dp

/** "9.30" -> "9.3", "N/A" -> apa adanya. */
fun formatScore(raw: String): String = runCatching { "%.1f".format(raw.toFloat()) }.getOrDefault(raw)

/**
 * Baris daftar anime - dipakai bersama oleh Jadwal, Browse, Cari, dan katalog "Lihat Semua".
 *
 * Gaya v2.62: kartu membulat besar dengan poster **penuh sampai tepi kiri** (tanpa bingkai),
 * lalu di kanannya berurutan: chip jumlah episode + status + tanggal, judul, genre, studio ·
 * skor, dan sinopsis tiga baris. Semua data datang dari API (`title_english`, `synopsis`, ...);
 * bagian yang kosong dilewati tanpa meninggalkan celah.
 */
@Composable
fun AnimeListRow(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int? = null,
    /** Jarak kiri-kanan; 0 bila layar pemakai sudah punya jarak tepi sendiri. */
    tepi: androidx.compose.ui.unit.Dp = 13.dp,
    /**
     * Varian kompak: teks dan chip lebih kecil, isi naik ke atas dan sisa tinggi poster dibiarkan
     * lega di bawah. Sinopsis boleh 3 baris, jadi kalau panjang kartu tetap terisi dan menyesuaikan.
     */
    kompak: Boolean = false,
) {
    val shape = RoundedCornerShape(LIST_CARD_RADIUS)
    val judul = com.kyora.app.data.judulTampil(anime)
    val jumlahEps = (anime.totalEpisodes ?: EpisodeBadgeText(anime.episode))
        ?.trim()?.takeIf { it.isNotBlank() }
        ?.let { if (it.contains("eps", true)) it else "$it Eps" }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = tepi)
            .kyoraClickable(onClick = onClick)
            .cahayaLembut(jangkauan = 14.dp, intensitas = 0.11f, geserY = 5.dp)
            .clip(shape)
            .background(KyoraCard)
            .height(IntrinsicSize.Min),
    ) {
        // Poster penuh setinggi kartu; sudut kirinya ikut lengkung kartu karena di-clip bersama.
        Box(
            Modifier
                .width(LIST_POSTER_W)
                .fillMaxHeight()
                .background(KyoraBorder.copy(alpha = 0.25f)),
        ) {
            val poster = anime.poster
            if (poster.isNullOrBlank()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        KyoraIcons.BrokenImage,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                AsyncImage(
                    model = poster,
                    contentDescription = judul,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (index != null) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(bottomEnd = 12.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        "${index + 1}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .heightIn(min = LIST_POSTER_H)
                .padding(start = 12.dp, end = 12.dp, top = if (kompak) 7.dp else 5.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (kompak) 3.dp else 5.dp),
        ) {
            val status = anime.status?.takeIf { it.isNotBlank() }
            val tanggal = anime.tanggal?.takeIf { it.isNotBlank() }
            val relasi = if (kompak) anime.relation?.takeIf { it.isNotBlank() } else null
            if (relasi != null || jumlahEps != null || status != null || tanggal != null) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (kompak) 6.dp else 5.dp),
                ) {
                    relasi?.let { CardInfoTag(it.trim(), kecil = kompak) }
                    jumlahEps?.let { CardInfoTag(it, kecil = kompak) }
                    status?.let { CardInfoTag(it.trim(), kecil = kompak, modifier = Modifier.weight(1f, fill = false)) }
                    Spacer(Modifier.weight(1f))
                    tanggal?.let { CardInfoTag(it.trim(), kecil = kompak) }
                }
            }
            Text(
                judul,
                color = KyoraForeground,
                fontSize = if (kompak) 14.5.sp else 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = if (kompak) 18.sp else 21.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (anime.genres.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(if (kompak) 6.dp else 6.dp)) {
                    anime.genres.take(2).forEach { CardInfoTag(it, netral = true, kecil = kompak) }
                }
            }
            val studio = anime.studio?.takeIf { it.isNotBlank() }
            val skor = anime.score?.takeIf { it.isNotBlank() }
            if (studio != null || skor != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    studio?.let {
                        Text(
                            it,
                            color = KyoraMutedForeground,
                            fontSize = if (kompak) 11.5.sp else 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (studio != null && skor != null) {
                        Text("  •  ", color = KyoraMutedForeground, fontSize = if (kompak) 11.5.sp else 12.sp)
                    }
                    skor?.let {
                        Icon(
                            KyoraIcons.Star,
                            contentDescription = "Skor",
                            tint = KyoraGold,
                            modifier = Modifier.size(if (kompak) 12.dp else 13.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            formatScore(it),
                            color = KyoraForeground,
                            fontSize = if (kompak) 11.5.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            anime.synopsis?.trim()?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    color = KyoraMutedForeground,
                    fontSize = if (kompak) 11.5.sp else 12.sp,
                    lineHeight = if (kompak) 15.sp else 16.sp,
                    maxLines = if (kompak) 5 else 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Tag kecil di baris daftar — netral, tidak mengotori poster. */
@Composable
private fun CardInfoTag(
    text: String,
    netral: Boolean = false,
    kecil: Boolean = false,
    modifier: Modifier = Modifier,
) {
    // Varian kompak tetap 8.5sp (dipakai di ruang sempit). Varian biasa dibesarkan: tag genre
    // 10sp, tag meta (eps/status/tanggal) 9.5sp supaya baris meta tetap muat di lebar kartu.
    val ukuran = when {
        kecil -> 8.5.sp
        netral -> 10.sp
        else -> 9.5.sp
    }
    Text(
        text,
        color = if (netral) KyoraMutedForeground else com.kyora.app.ui.theme.KyoraTagTeks,
        fontSize = ukuran,
        lineHeight = if (kecil) 11.sp else 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(com.kyora.app.ui.theme.KyoraTagIsi)
            .padding(
                horizontal = if (kecil) 6.dp else if (netral) 8.dp else 6.5.dp,
                vertical = if (kecil) 1.5.dp else 2.5.dp,
            ),
    )
}

/** Baris meta ringkas: `TIPE · status · ★ skor`, hanya bagian yang terisi. */
private fun metaBaris(anime: Anime): String {
    val bagian = mutableListOf<String>()
    anime.type?.takeIf { it.isNotBlank() }?.let { bagian += it.uppercase() }
    // Status diterjemahkan supaya terbaca jelas, bukan potongan istilah asing.
    anime.status?.takeIf { it.isNotBlank() }?.let { bagian += statusRingkas(it) }
    anime.score?.takeIf { it.isNotBlank() }?.let { bagian += "★ ${formatScore(it)}" }
    // Satu spasi saja: jarak ganda membuat baris terlihat berlubang.
    return bagian.joinToString(" · ")
}

/** Istilah status yang lebih terbaca. */
private fun statusRingkas(status: String): String = when (status.trim().lowercase()) {
    "completed", "complete", "finished" -> "Tamat"
    "ongoing", "airing", "currently airing" -> "Tayang"
    "upcoming", "not yet aired" -> "Segera"
    else -> status.trim()
}


/**
 * Nilai episode yang layak ditampilkan sebagai badge.
 *
 * Kalau kolom episode kosong atau bukan angka (mis. berupa kata status), badge tidak ditampilkan
 * supaya tidak muncul teks aneh seperti "EP MISS".
 */
fun EpisodeBadgeText(raw: String?): String? {
    val text = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    // API sudah menaruh awalan "Eps"/"Episode", sehingga badge sempat tampil ganda
    // ("EP Eps 12"). Buang awalannya, lalu sisakan yang benar-benar angka.
    val lowered = text.lowercase()
    val withoutPrefix = when {
        lowered.startsWith("episode") -> text.substring(7)
        lowered.startsWith("eps") -> text.substring(3)
        lowered.startsWith("ep") -> text.substring(2)
        else -> text
    }.trim().trimStart('.', ':', '-', ' ', '\t')
    return withoutPrefix.takeIf { it.isNotBlank() && it.any(Char::isDigit) }
}

/**
 * Badge "EP n".
 *
 * @param overPoster `true` saat dipasang di atas poster (latar gelap transparan); `false` saat
 *   berada di atas permukaan gelap aplikasi (kaca terang transparan). Tidak ada gradien atau
 *   cahaya berwarna, jadi tidak bertabrakan dengan tema.
 */
@Composable
fun EpisodeBadge(number: String, overPoster: Boolean = false) {
    // Bentuk & warna disamakan dengan badge skor supaya keduanya terbaca sebagai satu
    // keluarga penanda di poster, bukan dua tempelan berbeda gaya. Semuanya netral:
    // scrim gelap di atas poster, kaca putih tipis di atas permukaan aplikasi.
    val shape = if (overPoster) RoundedCornerShape(8.dp) else RoundedCornerShape(50)
    val bg: androidx.compose.ui.graphics.Brush =
        if (overPoster) androidx.compose.ui.graphics.SolidColor(Color.Black.copy(alpha = 0.62f))
        else androidx.compose.ui.graphics.SolidColor(com.kyora.app.ui.theme.KyoraTagIsi)
    val fg = if (overPoster) Color.White else com.kyora.app.ui.theme.KyoraTagTeks
    Box(
        Modifier
            .clip(shape)
            .background(bg)
            .padding(horizontal = if (overPoster) 7.dp else 10.dp, vertical = 3.dp)
    ) {
        Text(
            // Di daftar (bukan di atas poster) ditulis lengkap supaya jelas; di poster tetap
            // singkat karena ruangnya sempit.
            text = if (overPoster) "EP $number" else "Episode $number",
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp,
            maxLines = 1,
        )
    }
}

/**
 * Kartu katalog bergaya editorial untuk Browse.
 *
 * Bukan kartu kotak dengan border dan latar, melainkan poster telanjang dengan nomor urut
 * kecil di atasnya dan judul besar di bawahnya — persis daftar isi majalah. Lebih lapang,
 * lebih sedikit "kotak", dan tipografinya yang membawa hierarki.
 */
@Composable
fun EditorialAnimeCard(
    anime: Anime,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(10.dp))
                .background(KyoraCard)
        ) {
            val poster = anime.poster
            if (!poster.isNullOrBlank()) {
                AsyncImage(
                    model = poster,
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        KyoraIcons.BrokenImage,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.35f),
                            0.35f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.6f),
                        )
                    )
            )
            Text(
                "%02d".format(index + 1),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = com.kyora.app.data.judulTampil(anime),
            color = KyoraForeground,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 17.sp,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            listOfNotNull(anime.type, anime.status).joinToString(" · ").uppercase(),
            color = KyoraMutedForeground,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Grid statis 3 kolom (dipakai di beranda, di mana tiap seksi hanya menampilkan 12 item).
 * Untuk daftar panjang dengan paging, pakai LazyVerticalGrid di layar daftar.
 */
@Composable
fun AnimeGridStatic(
    items: List<Anime>,
    columns: Int = 3,
    onOpen: (Anime) -> Unit,
    modifier: Modifier = Modifier,
    limit: Int = 12,
) {
    val shown = items.take(limit)
    Column(modifier.fillMaxWidth()) {
        shown.chunked(columns).forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                row.forEach { anime ->
                    AnimeCard(
                        anime = anime,
                        onClick = { onOpen(anime) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
