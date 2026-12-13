package com.kyora.app.data

/** Kelangkaan border gacha (kode sama dengan yang dikirim server). */
enum class RaritasBorder(val kode: String, val label: String) {
    BASIC("basic", "Basic"),
    LANGKA("langka", "Langka"),
    SUPER_LANGKA("super", "Super Langka"),
    EPIK("epik", "Epik"),
    LEGENDARIS("legendaris", "Legendaris"),
    MYTHIC("mythic", "Mythic"),
    IMORTAL("imortal", "Imortal");

    companion object {
        fun dari(kode: String): RaritasBorder =
            entries.firstOrNull { it.kode == kode } ?: BASIC
    }
}

/** Satu border di koleksi; [jumlah] 0 = belum dimiliki. */
data class BorderKoleksi(val id: String, val raritas: RaritasBorder, val jumlah: Int) {
    val dimiliki: Boolean get() = jumlah > 0
}

data class PeluangBorder(val raritas: RaritasBorder, val persen: Double, val kembali: Int, val kembali10: Int)

data class KyrstalInfo(
    val saldo: Long,
    /** Developer utama: Kyrstal tak terbatas. */
    val takTerbatas: Boolean,
    val hargaTarik: Int,
    val hargaTarik10: Int,
    /** Sisa tarikan sampai Epik atau lebih dijamin. */
    val pitySisa: Int,
    val pityMaks: Int,
    /** Kode bingkai yang sedang terpasang di foto profil. */
    val terpasang: String,
    val perLevel: Int,
    val premiumPerHari: Int,
    val peluang: List<PeluangBorder>,
    val kolam: List<BorderKoleksi>,
)

data class HasilTarik(val id: String, val raritas: RaritasBorder, val baru: Boolean, val kembali: Int)

data class HasilGacha(val hasil: List<HasilTarik>, val saldo: Long, val pitySisa: Int)
