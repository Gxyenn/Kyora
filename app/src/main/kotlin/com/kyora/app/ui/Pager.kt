package com.kyora.app.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kyora.app.data.Page
import kotlinx.coroutines.CancellationException

/**
 * State paging generik untuk daftar anime.
 *
 * Menyimpan halaman yang sudah dimuat, status loading awal, status loading tambahan,
 * dan pesan error — dipakai semua layar daftar (recent, ongoing, popular, genre, search, ...).
 */
@Stable
class Pager<T>(
    private val loader: suspend (Int) -> Page<T>,
) {
    var items by mutableStateOf<List<T>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var hasMore by mutableStateOf(true)
        private set

    private var page = 0
    private var loadingMoreActive = false

    /**
     * Nomor "generasi" pemuatan.
     *
     * Setiap [refresh] menaikkannya. Pemuatan yang selesai setelah ada refresh yang lebih baru
     * **tidak boleh** menimpa hasil terbaru. Ini yang memperbaiki bug pencarian: dulu, saat
     * pengguna mengetik cepat, satu penyegaran yang masih berjalan membuat penyegaran kata kunci
     * baru ikut dibatalkan diam-diam — daftar tetap kosong dan layar menampilkan
     * "Anime tidak ditemukan" padahal API mengembalikan hasil.
     */
    private var generation = 0

    /** Muat ulang dari halaman pertama. */
    suspend fun refresh() {
        // Sengaja TIDAK menunggu pemuatan sebelumnya: penantian itu justru bug lama. Pemuatan
        // yang lebih baru selalu menang, dan yang lama dibuang saat selesai.
        val gen = ++generation
        loading = true
        error = null
        try {
            val result = loader(1)
            if (gen != generation) return
            items = result.items
            page = 1
            hasMore = result.hasNext
        } catch (c: CancellationException) {
            // Pembatalan (mis. layar dikomposisi ulang) BUKAN kegagalan. Sebelumnya ini
            // ditangkap sebagai error sehingga daftar tampil "Gagal memuat" dan baru benar
            // setelah menekan "Coba Lagi".
            throw c
        } catch (t: Throwable) {
            if (gen != generation) return
            // Kalau daftar sudah terisi, kegagalan menyegarkan cukup diabaikan diam-diam: isi lama
            // tetap tampil dan posisi gulir tidak hilang. Hanya daftar kosong yang menampilkan
            // pesan gagal.
            if (items.isEmpty()) {
                error = t.message ?: "Terjadi kesalahan tak terduga"
                hasMore = false
            }
        } finally {
            // Hanya generasi terbaru yang boleh mematikan penanda memuat; generasi lama bisa
            // menyalakannya kembali secara tidak sengaja kalau tidak dijaga.
            if (gen == generation) loading = false
        }
    }

    /** Muat halaman berikutnya (dipanggil saat trigger scroll terakhir terlihat). */
    suspend fun loadMore() {
        if (loadingMoreActive || loading || !hasMore) return
        val gen = generation
        loadingMoreActive = true
        loadingMore = true
        try {
            val result = loader(page + 1)
            if (gen != generation) return
            if (result.items.isEmpty()) {
                hasMore = false
            } else {
                items = items + result.items
                page += 1
                hasMore = result.hasNext
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
            // Kegagalan paging tidak boleh menghapus daftar yang sudah tampil.
            if (gen == generation) hasMore = false
        } finally {
            loadingMoreActive = false
            if (gen == generation) loadingMore = false
        }
    }
}
