package com.kyora.app.ui.components

import androidx.compose.ui.Alignment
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.kyora.app.ui.theme.kacaCair
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraHairline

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
            .lebarkan(16.dp)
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
            .padding(horizontal = 13.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF121A2B))
            .border(1.dp, KyoraHairline, RoundedCornerShape(20.dp))
            .padding(8.dp),
    ) {
        KyoraSkeleton(
            Modifier.size(width = LIST_POSTER_W, height = LIST_POSTER_H),
            radius = 14.dp,
            dasar = DASAR_SKELETON_KARTU,
        )
        Spacer(Modifier.width(13.dp))
        Column(
            Modifier.weight(1f).height(LIST_POSTER_H).padding(vertical = 2.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                KyoraSkeleton(Modifier.fillMaxWidth(0.92f).height(17.dp), radius = 5.dp, dasar = DASAR_SKELETON_KARTU)
                KyoraSkeleton(Modifier.fillMaxWidth(0.62f).height(17.dp), radius = 5.dp, dasar = DASAR_SKELETON_KARTU)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KyoraSkeleton(Modifier.size(width = 42.dp, height = 18.dp), radius = 8.dp, dasar = DASAR_SKELETON_KARTU)
                    KyoraSkeleton(Modifier.size(width = 58.dp, height = 18.dp), radius = 8.dp, dasar = DASAR_SKELETON_KARTU)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                KyoraSkeleton(Modifier.size(width = 42.dp, height = 16.dp), radius = 5.dp, dasar = DASAR_SKELETON_KARTU)
                Spacer(Modifier.width(8.dp))
                KyoraSkeleton(Modifier.size(width = 72.dp, height = 18.dp), radius = 8.dp, dasar = DASAR_SKELETON_KARTU)
                Spacer(Modifier.weight(1f))
                KyoraSkeleton(Modifier.size(40.dp), radius = 50.dp, dasar = DASAR_SKELETON_KARTU)
            }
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
                    // Meniru AnimeCard: poster 2:3 rounded 14dp, lalu blok judul 2 baris + sub.
                    Column(Modifier.weight(1f)) {
                        KyoraSkeleton(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f),
                            radius = 14.dp,
                        )
                        // Judul minLines 2 (12.5sp, lineHeight 16sp) + sub (10sp) — jarak sama dengan AnimeCard.
                        Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                            KyoraSkeleton(Modifier.fillMaxWidth(0.92f).height(12.dp), radius = 4.dp)
                            Spacer(Modifier.height(6.dp))
                            KyoraSkeleton(Modifier.fillMaxWidth(0.58f).height(12.dp), radius = 4.dp)
                            Spacer(Modifier.height(8.dp))
                            KyoraSkeleton(Modifier.fillMaxWidth(0.38f).height(10.dp), radius = 4.dp)
                        }
                    }
                }
                repeat(columns - diBaris) { Spacer(Modifier.weight(1f)) }
            }
            sisa -= diBaris
        }
    }
}
