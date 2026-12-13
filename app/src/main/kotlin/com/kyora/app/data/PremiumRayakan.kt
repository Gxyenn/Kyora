package com.kyora.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Isi popup "segel Premium terbuka". */
class PremiumRayakanData(
    val idTransaksi: String,
    val namaPaket: String,
    /** Masa aktif Premium (ms epoch); 0 bila tidak diketahui. */
    val berlakuSampai: Long,
    /** Bonus Kyrstal dari paket ini; 0 = tidak ditampilkan. */
    val bonusKyrstal: Int,
)

/**
 * Mendeteksi bahwa pembayaran Premium **baru saja disetujui** lalu memunculkan popup perayaan.
 *
 * Pembayaran diverifikasi manual oleh Developer Utama, jadi persetujuan bisa datang saat pembeli
 * masih di dalam aplikasi, atau setelah ia keluar dan membuka aplikasi lagi. Dua-duanya ditangani
 * dengan satu cara: status transaksi (`/premium` → riwayat) diperiksa saat aplikasi dibuka/kembali
 * ke depan, dan lebih sering (tiap [JEDA_CEPAT_MS]) selama ada transaksi yang masih menunggu.
 *
 * Tiap transaksi hanya dirayakan **sekali** (id-nya dicatat di perangkat), dan transaksi yang
 * disetujui lebih dari [JENDELA_MS] lalu tidak dirayakan, supaya pengguna lama tidak dikejutkan
 * popup untuk pembelian yang sudah lewat.
 */
object PremiumRayakan {
    /** Popup yang sedang tampil; `null` = tidak ada. */
    var popup by mutableStateOf<PremiumRayakanData?>(null)
        private set

    /**
     * Ada transaksi Premium milik pengguna yang menunggu verifikasi. Diisi oleh hasil pemeriksaan,
     * dan oleh layar pembelian begitu bukti bayar terkirim, supaya pengecekan langsung dipercepat.
     */
    @Volatile
    var menunggu: Boolean = false

    const val JEDA_CEPAT_MS = 12_000L
    const val JEDA_SANTAI_MS = 300_000L
    private const val JENDELA_MS = 3L * 24 * 60 * 60 * 1000
    private const val PREFS = "kyora_premium_rayakan"
    private const val KEY_SUDAH = "sudah_dirayakan"

    fun tutup() {
        popup = null
    }

    /**
     * Periksa status transaksi sekali. Mengembalikan `true` bila masih ada transaksi menunggu
     * (pemanggil memakainya untuk memilih jeda pemeriksaan berikutnya).
     */
    suspend fun periksa(context: Context, repo: KyoraRepo): Boolean {
        if (repo.currentUser == null) return false
        val info = repo.cloud.premiumInfo().getOrNull() ?: return menunggu
        menunggu = info.pendingRequest != null || info.pending

        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val sudah = prefs.getStringSet(KEY_SUDAH, emptySet()).orEmpty()
        val disetujui = info.history.filter { it.status == "approved" }
        val sekarang = System.currentTimeMillis()
        val baru = disetujui
            .filter { it.id !in sudah && it.decidedAt > 0L && sekarang - it.decidedAt <= JENDELA_MS }
            .maxByOrNull { it.decidedAt }

        if (baru != null && popup == null) {
            // Semua yang disetujui dicatat sekaligus: dua transaksi berurutan hanya memunculkan satu popup.
            prefs.edit().putStringSet(KEY_SUDAH, sudah + disetujui.map { it.id }).apply()
            // Samakan identitas/masa aktif Premium sekarang juga, supaya fitur langsung terbuka
            // begitu popup ditutup.
            runCatching { repo.sinkronkanIdentitas() }
            val hari = info.packages.firstOrNull { it.name == baru.packageName }?.durationDays ?: 0
            popup = PremiumRayakanData(
                idTransaksi = baru.id,
                namaPaket = baru.packageName,
                berlakuSampai = info.until,
                bonusKyrstal = bonusKyrstalPaket(hari),
            )
        }
        return menunggu
    }
}
