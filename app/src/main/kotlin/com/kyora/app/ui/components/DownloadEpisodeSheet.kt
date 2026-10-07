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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.Episode
import com.kyora.app.data.KyoraDownloads
import com.kyora.app.data.Stream
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraViolet

/**
 * Panel unduhan untuk **satu episode**, dipakai dari dalam pemutar.
 *
 * Di halaman detail pengguna memilih beberapa episode sekaligus (lihat [DownloadPickerSheet]),
 * karena di sana ia memang sedang menelusuri daftar episode. Di pemutar tidak demikian: yang
 * sedang ditonton sudah pasti satu episode tertentu, jadi menampilkan daftar episode lagi hanya
 * menambah satu langkah tanpa menambah pilihan. Karena itu panel ini langsung menanyakan satu hal
 * yang belum diketahui — **kualitasnya** — dan menyebut kualitas mana yang benar-benar akan
 * dipakai kalau pilihan pengguna tidak tersedia.
 */
@Composable
fun DownloadEpisodeSheet(
    episode: Episode,
    animeSlug: String,
    animeTitle: String,
    poster: String?,
    /** Kualitas yang benar-benar tersedia untuk episode ini, dari API. */
    streams: List<Stream>,
    onConfirm: (kualitas: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tersedia = remember(streams) { streams.map { it.quality } }
    // Pilihan awal: kualitas tertinggi yang memang ada, bukan 1080p yang mungkin tidak tersedia.
    var kualitas by remember(tersedia) {
        mutableStateOf(KyoraDownloads.pilihKualitas(tersedia, "1080p") ?: "1080p")
    }
    val labelEpisode = episode.number?.ifBlank { null }
        ?: episode.slug.filter { it.isDigit() }.ifBlank { "?" }

    KyoraSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = "Download",
            subtitle = "$animeTitle · Episode $labelEpisode",
            icon = KyoraIcons.Download,
        )

        if (streams.isEmpty()) {
            Text(
                "Episode ini tidak menyediakan berkas yang bisa diunduh.",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
            )
            return@KyoraSheet
        }

        Text(
            "Kualitas",
            color = KyoraForeground,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(9.dp))

        // Yang ditampilkan bukan daftar kualitas yang diinginkan, melainkan tiga pilihan baku —
        // sama dengan halaman detail. Yang tidak tersedia tetap terlihat tetapi ditandai, supaya
        // pengguna tahu apa yang akan terjadi, bukan sekadar menemukan pilihannya hilang.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KyoraDownloads.PILIHAN_KUALITAS.forEach { q ->
                val dipakai = KyoraDownloads.pilihKualitas(tersedia, q) ?: q
                val sama = KyoraDownloads.peringkat(dipakai) == KyoraDownloads.peringkat(q)
                PillTab(
                    label = if (sama) q else "$q → ${KyoraDownloads.labelKualitas(dipakai)}",
                    selected = q == kualitas,
                    onClick = { kualitas = q },
                )
            }
        }

        Spacer(Modifier.height(9.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(KyoraCard)
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                KyoraIcons.CloudOff,
                contentDescription = null,
                tint = KyoraViolet,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(9.dp))
            val dipakai = KyoraDownloads.pilihKualitas(tersedia, kualitas) ?: kualitas
            Text(
                "Akan diunduh: ${KyoraDownloads.labelKualitas(dipakai)}" +
                    if (KyoraDownloads.peringkat(dipakai) != KyoraDownloads.peringkat(kualitas))
                        " (${KyoraDownloads.catatanKualitas(kualitas, KyoraDownloads.labelKualitas(dipakai))})"
                    else "",
                color = KyoraForeground,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(12.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraPrimary)
                .clickable { onConfirm(kualitas) }
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    KyoraIcons.Download,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    "Unduh episode ini",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Berkas diambil dari server video yang sama dengan yang sedang diputar, lalu disimpan " +
                "di perangkat. Berjalan di latar belakang — kamu bisa lanjut menonton.",
            color = KyoraMutedForeground,
            fontSize = 10.sp,
            lineHeight = 14.sp,
        )
    }
}
