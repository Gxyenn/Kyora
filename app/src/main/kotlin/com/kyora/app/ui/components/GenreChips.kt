package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.Genre
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSheetSurface

/** Deretan chip genre yang bisa di-scroll horizontal. */
@Composable
fun GenreChips(
    genres: List<Genre>,
    onGenre: (Genre) -> Unit,
    modifier: Modifier = Modifier,
    limit: Int = 16,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp),
    ) {
        items(genres.take(limit), key = { it.slug }) { g ->
            GenreChip(label = g.name, onClick = { onGenre(g) })
        }
    }
}

@Composable
fun GenreChip(
    label: String,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    // Chip pil yang bersih: permukaan netral tipis, aksen hanya saat dipilih.
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(
                if (selected) androidx.compose.ui.graphics.Brush.linearGradient(com.kyora.app.ui.theme.gradienDari(label))
                else androidx.compose.ui.graphics.Brush.linearGradient(listOf(com.kyora.app.ui.theme.KacaIsi, com.kyora.app.ui.theme.KacaIsi)),
            )
            .border(1.dp, com.kyora.app.ui.theme.KacaGaris, shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            color = if (selected) Color.White else KyoraForeground.copy(alpha = 0.92f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** Baris chip khusus: tombol "Semua Genre" bergaya sama. */
@Composable
fun AllGenresChip(onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(KyoraPrimary.copy(alpha = 0.14f))
            .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            KyoraIcons.Apps,
            contentDescription = null,
            tint = KyoraPrimary,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "Semua Genre",
            color = KyoraPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Bottom sheet daftar seluruh genre — padanan `GenreBottomSheet.tsx` pada web.
 */
/**
 * Bottom sheet **Semua Genre**.
 *
 * Genre disusun **membungkus** (deret horizontal yang melanjutkan ke baris berikutnya) dan seluruh
 * isinya digulir **ke bawah** — jadi mata membaca baris per baris, dan jumlah genre yang banyak
 * tidak membuat satu kolom panjang yang melelahkan.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GenreBottomSheet(
    genres: List<Genre>,
    onGenre: (Genre) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KyoraSheetSurface,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(KyoraBorder)
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(KyoraPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.Apps, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(11.dp))
                Column {
                    Text(
                        "Semua Genre",
                        color = KyoraForeground,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "${genres.size} genre · ketuk untuk menjelajah",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                genres.forEach { g ->
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(com.kyora.app.ui.theme.KacaIsi)
                            .border(1.dp, com.kyora.app.ui.theme.KacaGaris, RoundedCornerShape(12.dp))
                            .clickable { onGenre(g) }
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            g.name,
                            color = KyoraForeground,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            KyoraIcons.ChevronRight,
                            contentDescription = null,
                            tint = KyoraMutedForeground,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Daftar genre vertikal untuk halaman detail.
 *
 * Diminta khusus: genre di halaman detail sekarang menggulir **ke bawah**, bukan membungkus ke
 * samping. Tiap baris memakai pola editorial — nomor urut kecil, nama genre, garis rambut
 * pemisah — jadi daftarnya terbaca seperti daftar isi dan tidak lagi mendorong konten lain
 * jauh ke bawah saat genrenya banyak.
 */
@Composable
fun GenreVerticalList(
    genres: List<Genre>,
    onGenre: (Genre) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 246.dp),
    ) {
        itemsIndexed(genres, key = { _, g -> g.slug }) { index, g ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onGenre(g) }
                    .padding(vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "%02d".format(index + 1),
                    color = KyoraMutedForeground.copy(alpha = 0.7f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(13.dp))
                Text(
                    g.name,
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    KyoraIcons.ChevronRight,
                    contentDescription = null,
                    tint = KyoraMutedForeground,
                    modifier = Modifier.size(14.dp),
                )
            }
            if (index < genres.lastIndex) {
                Hairline(color = KyoraBorder.copy(alpha = 0.55f))
            }
        }
    }
}

/**
 * Deretan chip genre yang membungkus sendiri.
 *
 * Chip-nya selebar isinya, bukan dibagi rata per kolom. Versi sebelumnya memakai dua kolom
 * ber-`weight`, sehingga tiap chip melar jadi setengah lebar layar dan menyisakan celah besar di
 * tengah — terlihat berantakan dan merusak tampilan halaman.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GenreWrap(
    genres: List<Genre>,
    onGenre: (Genre) -> Unit,
    selectedSlug: String?,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        genres.forEach { g ->
            GenreChip(
                label = g.name,
                selected = g.slug == selectedSlug,
                onClick = { onGenre(g) },
            )
        }
    }
}
