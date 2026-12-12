package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.data.AktivitasProfil
import com.kyora.app.data.ProfilKomentar
import com.kyora.app.data.ProfilRiwayat
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.kacaCair

private const val JUMLAH_AWAL = 8
private const val TAMBAH_PER_KLIK = 10

/**
 * Bagian aktivitas di halaman profil: tab *Komentar / Riwayat*.
 *
 *  • Komentar — di anime dan episode mana saja pengguna berkomentar; menekannya membuka episode
 *    itu langsung ke komentarnya.
 *  • Riwayat — episode yang pernah ditonton beserta progresnya; menekannya membuka episode.
 *
 * Privasi aktivitas diatur di halaman Pengaturan, bukan di sini.
 *
 * [aktivitas] `null` = belum selesai dimuat (atau gagal): [memuat] membedakannya.
 */
@Composable
fun AktivitasProfilSection(
    aktivitas: AktivitasProfil?,
    memuat: Boolean,
    namaPengguna: String,
    onBukaEpisode: (episodeSlug: String, komentarId: String?) -> Unit,
    modifier: Modifier = Modifier,
    /** 0 = komentar, 1 = riwayat. Diisi bila tabnya sudah disediakan halaman pemanggil. */
    tabTetap: Int? = null,
) {
    var tabSendiri by rememberSaveable { mutableIntStateOf(0) }
    val tab = tabTetap ?: tabSendiri
    val jumlah = remember { mutableIntStateOf(JUMLAH_AWAL) }

    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        when {
            aktivitas == null && memuat -> {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    repeat(3) { ShimmerBox(Modifier.fillMaxWidth().height(124.dp), RoundedCornerShape(18.dp)) }
                }
            }

            aktivitas == null -> Kosong(KyoraIcons.History, "Aktivitas belum bisa dimuat")

            !aktivitas.visible -> Kosong(
                KyoraIcons.Lock,
                "$namaPengguna menyembunyikan aktivitasnya",
            )

            else -> {
                if (tabTetap == null) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(KyoraCard)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("Komentar", "Riwayat").forEachIndexed { i, label ->
                            PillTab(
                                label = label,
                                selected = tab == i,
                                onClick = {
                                    tabSendiri = i
                                    jumlah.intValue = JUMLAH_AWAL
                                },
                                modifier = Modifier.weight(1f),
                                icon = if (i == 0) KyoraIcons.Comment else KyoraIcons.History,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                val total = if (tab == 0) aktivitas.komentar.size else aktivitas.riwayat.size
                if (total == 0) {
                    Kosong(
                        if (tab == 0) KyoraIcons.Comment else KyoraIcons.History,
                        if (tab == 0) "Belum ada komentar" else "Belum ada riwayat tontonan",
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        if (tab == 0) {
                            aktivitas.komentar.take(jumlah.intValue).forEach { KartuKomentar(it, onBukaEpisode) }
                        } else {
                            aktivitas.riwayat.take(jumlah.intValue).forEach { KartuTonton(it, onBukaEpisode) }
                        }
                    }
                    if (total > jumlah.intValue) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(KyoraCard)
                                .clickable { jumlah.intValue += TAMBAH_PER_KLIK }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "Tampilkan lebih banyak",
                                color = KyoraPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Kosong(ikon: androidx.compose.ui.graphics.vector.ImageVector, teks: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .kacaCair(RoundedCornerShape(18.dp), elevasi = 8.dp)
            .padding(vertical = 26.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(ikon, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            teks,
            color = KyoraMutedForeground,
            fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

private fun lalu(epochMs: Long): String {
    val t = waktuRingkas(epochMs)
    return if (t.isBlank() || t == "baru saja") t else "$t lalu"
}

/** Kerangka kartu, senada kartu Riwayat di Koleksi: poster penuh sampai tepi kiri. */
@Composable
private fun KartuPoster(
    poster: String,
    judul: String,
    lencana: String,
    onClick: () -> Unit,
    isi: @Composable ColumnScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LIST_CARD_RADIUS))
            .background(KyoraCard)
            .clickable { onClick() }
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(LIST_POSTER_W)
                .fillMaxHeight()
                .heightIn(min = 124.dp)
                .background(KyoraBorder.copy(alpha = 0.25f)),
        ) {
            if (poster.isBlank()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(KyoraIcons.BrokenImage, null, tint = KyoraMutedForeground, modifier = Modifier.size(18.dp))
                }
            } else {
                AsyncImage(
                    model = poster,
                    contentDescription = judul,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            if (lencana.isNotBlank()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                            ),
                        ),
                )
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(lencana, color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(top = 12.dp, bottom = 12.dp, end = 12.dp)) {
            Text(
                com.kyora.app.data.judulTampil(judul),
                color = KyoraForeground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            isi()
        }
    }
}

@Composable
private fun KartuKomentar(k: ProfilKomentar, onBuka: (String, String?) -> Unit) {
    KartuPoster(k.poster, k.judulTampil, lencana = "", onClick = { onBuka(k.episodeSlug, k.id) }) {
        Text(
            listOf(if (k.isReply) "Membalas" else "", k.labelEpisode, lalu(k.createdAt))
                .filter { it.isNotBlank() }
                .joinToString(" • "),
            color = KyoraMutedForeground,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            // Komentar bergambar disimpan sebagai tautan; di daftar cukup penanda "[gambar]".
            (if (com.kyora.app.data.idGift(k.body) != null) "Giveaway Premium" else k.body).replace(Regex("https?://\\S+"), "[gambar]").trim(),
            color = KyoraForeground.copy(alpha = 0.9f),
            fontSize = 13.sp,
            lineHeight = 17.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun KartuTonton(r: ProfilRiwayat, onBuka: (String, String?) -> Unit) {
    val judul = r.animeTitle.ifBlank { r.animeSlug.replace('-', ' ').ifBlank { r.episodeSlug } }
    val persen = "${(r.progres * 100).toInt()}%"
    KartuPoster(
        r.poster,
        judul,
        lencana = if (r.durationMs > 0) persen else "",
        onClick = { onBuka(r.episodeSlug, null) },
    ) {
        Text(
            listOf(
                r.episodeTitle.ifBlank {
                    Regex("episode-(\\d+)").find(r.episodeSlug)?.groupValues?.get(1)?.let { "Episode $it" }.orEmpty()
                },
                lalu(r.updatedAt),
            ).filter { it.isNotBlank() }.joinToString(" • "),
            color = KyoraMutedForeground,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (r.durationMs > 0) {
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraBorder),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(r.progres)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                )
            }
            Spacer(Modifier.height(5.dp))
            Text("$persen ditonton", color = KyoraMutedForeground, fontSize = 11.sp)
        }
    }
}
