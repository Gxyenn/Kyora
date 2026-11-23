package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * Skeleton untuk daftar kartu (Cari, Jelajah, Jadwal, Lihat Semua, Beranda).
 *
 * Setiap skeleton meniru kartu aslinya — ukuran poster, jumlah baris judul, deret tag, jarak, dan
 * radius — supaya saat data tiba tidak ada lompatan tata letak. Kalau ukuran kartu asli diubah
 * ([AnimeListRow] / [AnimeCard]), ubah juga skeleton di sini.
 */

/**
 * Daftar skeleton untuk [AnimeListRow] (poster kecil di kiri, judul + tag di kanan).
 * Jarak antar baris 10dp, sama dengan `PagedAnimeList`.
 */
@Composable
fun AnimeListSkeleton(
    count: Int = 8,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clipToBounds(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(count) { AnimeListRowSkeleton() }
    }
}

/** Satu baris skeleton: bentuk dan ukuran sama dengan [AnimeListRow]. */
@Composable
fun AnimeListRowSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(20.dp))
            .padding(horizontal = 9.dp, vertical = 9.dp),
    ) {
        KyoraSkeleton(
            Modifier.size(width = LIST_POSTER_W, height = LIST_POSTER_H),
            radius = 11.dp,
        )
        Spacer(Modifier.width(11.dp))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Judul 2 baris (tinggi baris asli 18dp → total 36dp).
            Column {
                KyoraSkeleton(Modifier.fillMaxWidth(0.92f).height(13.dp), radius = 5.dp)
                Spacer(Modifier.height(10.dp))
                KyoraSkeleton(Modifier.fillMaxWidth(0.6f).height(13.dp), radius = 5.dp)
            }
            // Tag: tipe · status · skor.
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(36, 48, 40).forEach { w ->
                    KyoraSkeleton(Modifier.size(width = w.dp, height = 13.dp), radius = 50.dp)
                }
            }
            // Lencana episode.
            Spacer(Modifier.height(3.dp))
            KyoraSkeleton(Modifier.size(width = 64.dp, height = 18.dp), radius = 50.dp)
        }
    }
}

/**
 * Grid skeleton 3 kolom untuk [AnimeCard] di [AnimeGridStatic] (beranda): poster 2:3, judul dua
 * baris, dan keterangan satu baris; jarak antarkolom 13dp, antarbaris 16dp.
 */
@Composable
fun AnimeGridSkeleton(
    count: Int = 6,
    columns: Int = 3,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        var sisa = count
        while (sisa > 0) {
            val diBaris = minOf(columns, sisa)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                repeat(diBaris) {
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(com.kyora.app.ui.theme.KacaBrush)
                            .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(22.dp))
                            .padding(6.dp),
                    ) {
                        KyoraSkeleton(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f),
                            radius = 16.dp,
                        )
                        // Judul (2 baris × 16dp) + keterangan, sama dengan AnimeCard.
                        Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                            KyoraSkeleton(Modifier.fillMaxWidth(0.9f).height(11.dp), radius = 5.dp)
                            Spacer(Modifier.height(5.dp))
                            KyoraSkeleton(Modifier.fillMaxWidth(0.6f).height(11.dp), radius = 5.dp)
                            Spacer(Modifier.height(6.dp))
                            KyoraSkeleton(Modifier.fillMaxWidth(0.35f).height(8.dp), radius = 4.dp)
                        }
                    }
                }
                repeat(columns - diBaris) { Spacer(Modifier.weight(1f)) }
            }
            sisa -= diBaris
        }
    }
}
