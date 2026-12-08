package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.kacaCair

/** Satu baris di tab "Semua": komentar atau tontonan, diurutkan menurut waktu. */
private sealed interface ItemAktivitas {
    val waktu: Long

    data class Komentar(val k: ProfilKomentar) : ItemAktivitas {
        override val waktu get() = k.createdAt
    }

    data class Tonton(val r: ProfilRiwayat) : ItemAktivitas {
        override val waktu get() = r.updatedAt
    }
}

private const val JUMLAH_AWAL = 8
private const val TAMBAH_PER_KLIK = 10

/**
 * Bagian **Aktivitas** di halaman profil: tab *Semua / Komentar / Riwayat*.
 *
 *  • Komentar — di anime dan episode mana saja pengguna berkomentar; menekannya membuka episode
 *    itu langsung ke komentarnya.
 *  • Riwayat — episode yang pernah ditonton beserta progresnya; menekannya membuka episode.
 *  • Pemilik akun melihat sakelar "Aktivitas publik" untuk menyembunyikannya dari orang lain.
 *
 * [aktivitas] `null` = belum selesai dimuat (atau gagal): [memuat] membedakannya.
 */
@Composable
fun AktivitasProfilSection(
    aktivitas: AktivitasProfil?,
    memuat: Boolean,
    isSelf: Boolean,
    namaPengguna: String,
    onBukaEpisode: (episodeSlug: String, komentarId: String?) -> Unit,
    onUbahPublik: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val jumlah = remember { mutableIntStateOf(JUMLAH_AWAL) }

    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            "Aktivitas",
            color = KyoraForeground,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(10.dp))

        if (isSelf && aktivitas != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .kacaCair(RoundedCornerShape(16.dp), elevasi = 8.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (aktivitas.isPublic) KyoraIcons.LockOpen else KyoraIcons.Lock,
                    contentDescription = null,
                    tint = KyoraMutedForeground,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Aktivitas publik",
                        color = KyoraForeground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (aktivitas.isPublic) "Orang lain bisa melihat komentar dan riwayat tontonanmu"
                        else "Hanya kamu yang bisa melihat komentar dan riwayat tontonanmu",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                    )
                }
                Switch(checked = aktivitas.isPublic, onCheckedChange = onUbahPublik)
            }
            Spacer(Modifier.height(10.dp))
        }

        when {
            aktivitas == null && memuat -> {
                Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                    LoadingDots()
                }
            }

            aktivitas == null -> Kosong(KyoraIcons.History, "Aktivitas belum bisa dimuat")

            !aktivitas.visible -> Kosong(
                KyoraIcons.Lock,
                "$namaPengguna menyembunyikan aktivitasnya",
            )

            else -> {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("Semua", "Komentar", "Riwayat").forEachIndexed { i, label ->
                        PillTab(
                            label = label,
                            selected = tab == i,
                            onClick = {
                                tab = i
                                jumlah.intValue = JUMLAH_AWAL
                            },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                val semua: List<ItemAktivitas> = when (tab) {
                    1 -> aktivitas.komentar.map { ItemAktivitas.Komentar(it) }
                    2 -> aktivitas.riwayat.map { ItemAktivitas.Tonton(it) }
                    else -> (aktivitas.komentar.map { ItemAktivitas.Komentar(it) } +
                        aktivitas.riwayat.map { ItemAktivitas.Tonton(it) })
                        .sortedByDescending { it.waktu }
                }
                if (semua.isEmpty()) {
                    Kosong(
                        if (tab == 2) KyoraIcons.History else KyoraIcons.Comment,
                        when (tab) {
                            1 -> "Belum ada komentar"
                            2 -> "Belum ada riwayat tontonan"
                            else -> "Belum ada aktivitas"
                        },
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        semua.take(jumlah.intValue).forEach { item ->
                            when (item) {
                                is ItemAktivitas.Komentar -> KartuKomentar(item.k, onBukaEpisode)
                                is ItemAktivitas.Tonton -> KartuTonton(item.r, onBukaEpisode)
                            }
                        }
                    }
                    if (semua.size > jumlah.intValue) {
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

@Composable
private fun Poster(url: String, judul: String) {
    Box(
        Modifier
            .size(width = 44.dp, height = 62.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isBlank()) {
            Icon(KyoraIcons.BrokenImage, null, tint = KyoraMutedForeground, modifier = Modifier.size(16.dp))
        } else {
            AsyncImage(
                model = url,
                contentDescription = judul,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(62.dp),
            )
        }
    }
}

private fun lalu(epochMs: Long): String {
    val t = waktuRingkas(epochMs)
    return if (t.isBlank() || t == "baru saja") t else "$t lalu"
}

@Composable
private fun KartuKomentar(k: ProfilKomentar, onBuka: (String, String?) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .kacaCair(RoundedCornerShape(18.dp), elevasi = 8.dp)
            .clickable { onBuka(k.episodeSlug, k.id) }
            .padding(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Poster(k.poster, k.judulTampil)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                k.judulTampil,
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (k.isReply) KyoraIcons.Reply else KyoraIcons.Comment,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(11.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    listOf(if (k.isReply) "Membalas" else "Komentar", k.labelEpisode, lalu(k.createdAt))
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                // Komentar bergambar disimpan sebagai tautan; di daftar cukup penanda "[gambar]".
                k.body.replace(Regex("https?://\\S+"), "[gambar]").trim(),
                color = KyoraForeground.copy(alpha = 0.9f),
                fontSize = 12.5.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun KartuTonton(r: ProfilRiwayat, onBuka: (String, String?) -> Unit) {
    val judul = r.animeTitle.ifBlank { r.animeSlug.replace('-', ' ').ifBlank { r.episodeSlug } }
    Row(
        Modifier
            .fillMaxWidth()
            .kacaCair(RoundedCornerShape(18.dp), elevasi = 8.dp)
            .clickable { onBuka(r.episodeSlug, null) }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Poster(r.poster, judul)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                judul,
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(KyoraIcons.PlayArrow, null, tint = KyoraPrimary, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    listOf("Menonton", r.episodeTitle.ifBlank { Regex("episode-(\\d+)").find(r.episodeSlug)?.groupValues?.get(1)?.let { "Episode $it" }.orEmpty() }, lalu(r.updatedAt))
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (r.durationMs > 0) {
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.10f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(r.progres.coerceAtLeast(0.02f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                    )
                }
            }
        }
    }
}
