package com.kyora.app.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kyora.app.KyoraApplication

/**
 * Pilihan judul English (bisa dimatikan di Pengaturan).
 *
 * API sekarang membawa `title` dan `title_english` sendiri, jadi tidak ada lagi pencarian ke
 * layanan luar maupun cache di perangkat: saklar aktif → pakai `title_english` bila terisi,
 * selain itu `title`.
 */
object JudulEnglish {
    /** Saklar dari Pengaturan; state Compose supaya layar langsung berganti saat diubah. */
    private var aktifState by mutableStateOf(KyoraApplication.repo.judulEnglish)
    val aktif: Boolean get() = aktifState

    fun setAktif(nilai: Boolean) {
        aktifState = nilai
        KyoraApplication.repo.judulEnglish = nilai
    }

    fun pilih(title: String, english: String?): String {
        if (!aktifState) return title
        return english?.trim()?.takeIf { it.isNotBlank() && !it.equals("null", true) } ?: title
    }
}

/** Judul untuk ditampilkan dari objek anime. */
@Composable
fun judulTampil(anime: Anime): String = JudulEnglish.pilih(anime.title, anime.titleEnglish)

/** Judul untuk ditampilkan dari detail anime. */
@Composable
fun judulTampil(detail: AnimeDetail): String = JudulEnglish.pilih(detail.title, detail.titleEnglish)

/** Data yang hanya punya teks judul (riwayat, favorit) tidak punya padanan English: apa adanya. */
fun judulTampil(judul: String): String = judul
