package com.kyora.app.ui.components

import com.kyora.app.ui.theme.KyoraSecondary
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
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
    // Judul dewasa tidak pernah digambar.
    //
    // Pemeriksaan di sini — bukan hanya saat daftar dimuat — membuat kartu **langsung hilang**
    // begitu penyaring menandai judulnya dewasa. Penilaian judul baru berjalan di latar karena
    // halaman detailnya butuh sekitar dua detik; `tertutup` membaca versi penyaring, sehingga
    // Compose menggambar ulang kartu ini begitu hasil penilaian masuk.
    if (KyoraApplication.repo.filterDewasa.tertutup(anime.slug)) return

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
                .border(1.dp, com.kyora.app.ui.theme.KyoraHairlineSoft, RoundedCornerShape(14.dp))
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
                    text = anime.title,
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
internal val LIST_POSTER_W = 92.dp
internal val LIST_POSTER_H = 132.dp

/** "9.30" -> "9.3", "N/A" -> apa adanya. */
fun formatScore(raw: String): String = runCatching { "%.1f".format(raw.toFloat()) }.getOrDefault(raw)

/**
 * Baris daftar anime - dipakai bersama oleh Jadwal, Browse, Cari, dan katalog "Lihat Semua".
 *
 * Gaya baru v2.48: baris **tanpa kotak** — latar halaman dibiarkan terlihat, pemisahnya berupa
 * jarak, bukan bingkai. Poster 2:3 membulat dengan bayangan lembut jadi satu-satunya elemen yang
 * "berat", sedangkan judul dan meta mengalir di kanannya. Daftar panjang terasa lapang dan
 * modern, tidak lagi seperti kumpulan kartu yang berjejer kaku.
 */
@Composable
fun AnimeListRow(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int? = null,
) {
    // Judul dewasa tidak pernah digambar.
    //
    // Pemeriksaan di sini — bukan hanya saat daftar dimuat — membuat kartu **langsung hilang**
    // begitu penyaring menandai judulnya dewasa. Penilaian judul baru berjalan di latar karena
    // halaman detailnya butuh sekitar dua detik; `tertutup` membaca versi penyaring, sehingga
    // Compose menggambar ulang kartu ini begitu hasil penilaian masuk.
    if (KyoraApplication.repo.filterDewasa.tertutup(anime.slug)) return

    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            // Jarak tipis ke tepi layar: kartu tetap membulat tanpa terlihat menyempit.
            .padding(horizontal = 13.dp)
            .kyoraClickable(onClick = onClick)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(KyoraSecondary, KyoraCard)))
            .border(1.dp, com.kyora.app.ui.theme.KyoraHairline, shape)
            .padding(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                // Ukuran ini dipakai juga oleh [AnimeListRowSkeleton]; ubah keduanya bersama.
                .size(width = LIST_POSTER_W, height = LIST_POSTER_H)
                .clip(RoundedCornerShape(14.dp))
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
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (index != null) {
                // Peringkat: scrim gelap di atas poster — satu keluarga dengan badge skor.
                // Dulu pil aksen penuh; sekarang netral supaya daftar tidak berwarna-warni.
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

        Spacer(Modifier.width(13.dp))

        // Tinggi minimal setinggi poster: judul di atas, skor & tombol putar di bawah.
        Column(
            Modifier
                .weight(1f)
                .heightIn(min = LIST_POSTER_H)
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    anime.title,
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    anime.type?.takeIf { it.isNotBlank() }?.let { CardInfoTag(it.uppercase()) }
                    anime.status?.takeIf { it.isNotBlank() }?.let { CardInfoTag(statusRingkas(it)) }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    anime.score?.takeIf { it.isNotBlank() }?.let { skor ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                KyoraIcons.Star,
                                contentDescription = "Skor",
                                tint = KyoraGold,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                formatScore(skor),
                                color = KyoraForeground,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    EpisodeBadgeText(anime.episode)?.let { EpisodeBadge(it, overPoster = false) }
                }
                // Penanda visual saja; seluruh kartu yang bisa diketuk.
                // Gaya kaca netral ala chat global: tanpa blok aksen yang berat.
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** Tag kecil di baris daftar — netral, tidak mengotori poster. */
@Composable
private fun CardInfoTag(text: String) {
    Text(
        text,
        color = KyoraMutedForeground,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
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
    val shape = RoundedCornerShape(8.dp)
    val bg: androidx.compose.ui.graphics.Brush =
        if (overPoster) androidx.compose.ui.graphics.SolidColor(Color.Black.copy(alpha = 0.62f))
        else androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.09f))
    val fg = if (overPoster) Color.White else Color.White.copy(alpha = 0.86f)
    Box(
        Modifier
            .clip(shape)
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp)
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
    // Judul dewasa tidak pernah digambar.
    //
    // Pemeriksaan di sini — bukan hanya saat daftar dimuat — membuat kartu **langsung hilang**
    // begitu penyaring menandai judulnya dewasa. Penilaian judul baru berjalan di latar karena
    // halaman detailnya butuh sekitar dua detik; `tertutup` membaca versi penyaring, sehingga
    // Compose menggambar ulang kartu ini begitu hasil penilaian masuk.
    if (KyoraApplication.repo.filterDewasa.tertutup(anime.slug)) return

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
                .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(10.dp))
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
            text = anime.title,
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
