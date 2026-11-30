package com.kyora.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * Keadaan header yang bisa melipat: menggulir daftar ke atas menyembunyikan header,
 * menggulir ke bawah (sedikit saja) memunculkannya lagi.
 */
class HeaderLipat : NestedScrollConnection {
    /** Tinggi header hasil pengukuran terakhir, dalam piksel. */
    internal var tinggi = 0

    /** 0 = tampil penuh, -tinggi = tersembunyi. */
    var geser by mutableFloatStateOf(0f)
        private set

    fun tampilkan() {
        geser = 0f
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val baru = (geser + available.y).coerceIn(-tinggi.toFloat(), 0f)
        val terpakai = baru - geser
        geser = baru
        return Offset(0f, terpakai)
    }
}

@Composable
fun rememberHeaderLipat(): HeaderLipat = remember { HeaderLipat() }

/**
 * Susunan header + isi. Saat header terlipat, isi naik dan **bertambah tinggi**, sehingga
 * kartu mendapat ruang penuh sampai ke bawah status bar.
 */
@Composable
fun KerangkaHeaderLipat(
    keadaan: HeaderLipat,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    isi: @Composable () -> Unit,
) {
    Layout(
        content = {
            Box { header() }
            Box { isi() }
        },
        modifier = modifier
            .statusBarsPadding()
            .clipToBounds()
            .nestedScroll(keadaan),
    ) { bagian, batas ->
        val kepala = bagian[0].measure(
            batas.copy(minHeight = 0, maxHeight = Constraints.Infinity),
        )
        keadaan.tinggi = kepala.height
        val posisi = keadaan.geser.roundToInt().coerceIn(-kepala.height, 0)
        val atas = kepala.height + posisi
        val sisa = (batas.maxHeight - atas).coerceAtLeast(0)
        val badan = bagian[1].measure(batas.copy(minHeight = sisa, maxHeight = sisa))
        layout(batas.maxWidth, batas.maxHeight) {
            badan.place(0, atas)
            kepala.place(0, posisi)
        }
    }
}
