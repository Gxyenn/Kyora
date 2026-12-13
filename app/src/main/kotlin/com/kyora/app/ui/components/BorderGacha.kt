package com.kyora.app.ui.components

import androidx.compose.ui.graphics.Color
import com.kyora.app.data.RaritasBorder

/** Sifat gambar sebuah bingkai; dipakai bersama oleh bingkai admin/Developer dan border gacha. */
interface GayaBingkai {
    val id: String
    val nama: String
    val warna: List<Color>
    val sayap: Sayap
    val atas: Atas
    val partikel: Partikel
    val cincin: Cincin
    val khususDev: Boolean
    /** 0 = biasa, 1 = Mythic, 2 = Imortal: menentukan efek tambahan saat digambar. */
    val tingkatEfek: Int get() = 0
}

/** Satu border hasil gacha. Gayanya dibangun otomatis oleh [KatalogBorderGacha]. */
class BorderGacha(
    override val id: String,
    override val nama: String,
    val raritas: RaritasBorder,
    override val warna: List<Color>,
    override val sayap: Sayap,
    override val atas: Atas,
    override val partikel: Partikel,
    override val cincin: Cincin,
) : GayaBingkai {
    override val khususDev: Boolean get() = false
    override val tingkatEfek: Int
        get() = when (raritas) {
            RaritasBorder.MYTHIC -> 1
            RaritasBorder.IMORTAL -> 2
            else -> 0
        }
}

/** Nama bingkai untuk ditampilkan (bingkai lama, border gacha, atau id apa adanya). */
fun namaBingkai(id: String): String =
    GayaBingkaiAvatar.entries.firstOrNull { it.id == id }?.nama
        ?: KatalogBorderGacha.cari(id)?.nama
        ?: id

/**
 * **Katalog 506 border gacha** — semuanya baru; bingkai lama ([GayaBingkaiAvatar]) tidak ada di sini.
 *
 * Id dan jumlah per tingkat HARUS sama dengan `ISI_KOLAM` di `supabase/functions/kyora/index.ts`:
 * Basic `gb001`–`gb200`, Langka `gl001`–`gl140`, Super Langka `gs001`–`gs090`,
 * Epik `ge001`–`ge050`, Legendaris `gx001`–`gx020`.
 *
 * Makin langka, makin banyak ornamen: Basic hanya cincin dan partikel, Langka menambah hiasan
 * atas, Super Langka menambah sayap, Epik dan Legendaris memakai sayap + hiasan atas lengkap.
 * Katalog dibangun deterministik, jadi hasilnya selalu sama di semua perangkat.
 */
object KatalogBorderGacha {
    val semua: List<BorderGacha> by lazy { bangun() }
    private val peta: Map<String, BorderGacha> by lazy { semua.associateBy { it.id } }

    fun cari(id: String): BorderGacha? = peta[id]

    fun tingkat(r: RaritasBorder): List<BorderGacha> = semua.filter { it.raritas == r }

    val total: Int get() = semua.size

    // ── Palet warna: nama, lalu terang → utama → gelap ───────────────────────────────────────
    private class Palet(val nama: String, val warna: List<Color>)

    private fun p(nama: String, vararg hex: Long) = Palet(nama, hex.map { Color(0xFF000000L or it) })

    private val PALET: List<Palet> = listOf(
        p("Fajar", 0xFDE68A, 0xF59E0B, 0xEA580C),
        p("Embun", 0xBAE6FD, 0x38BDF8, 0x0EA5E9),
        p("Lumut", 0xBBF7D0, 0x4ADE80, 0x15803D),
        p("Senja", 0xFDBA74, 0xFB7185, 0x9333EA),
        p("Rembulan", 0xE0E7FF, 0xA5B4FC, 0x6366F1),
        p("Karang", 0xFECDD3, 0xFB7185, 0xE11D48),
        p("Giok", 0xA7F3D0, 0x10B981, 0x047857),
        p("Safir", 0xBFDBFE, 0x3B82F6, 0x1E3A8A),
        p("Rubi", 0xFCA5A5, 0xEF4444, 0x7F1D1D),
        p("Ametis", 0xE9D5FF, 0xA855F7, 0x581C87),
        p("Zamrud", 0x6EE7B7, 0x059669, 0x064E3B),
        p("Topaz", 0xFEF08A, 0xEAB308, 0x854D0E),
        p("Mutiara", 0xF8FAFC, 0xE2E8F0, 0x94A3B8),
        p("Obsidian", 0x94A3B8, 0x475569, 0x1E293B),
        p("Magma", 0xFDE047, 0xF97316, 0xB91C1C),
        p("Tundra", 0xCFFAFE, 0x22D3EE, 0x0E7490),
        p("Anggrek", 0xFBCFE8, 0xEC4899, 0x9D174D),
        p("Lavender", 0xDDD6FE, 0x8B5CF6, 0x4C1D95),
        p("Tembaga", 0xFED7AA, 0xEA580C, 0x7C2D12),
        p("Kelabu", 0xE5E7EB, 0x9CA3AF, 0x4B5563),
        p("Pagi", 0xFEF3C7, 0xFCD34D, 0x38BDF8),
        p("Fjord", 0xCCFBF1, 0x2DD4BF, 0x0F766E),
        p("Marun", 0xFECACA, 0xB91C1C, 0x450A0A),
        p("Nila", 0xC7D2FE, 0x4F46E5, 0x1E1B4B),
        p("Pualam", 0xFAFAF9, 0xD6D3D1, 0x78716C),
        p("Jeruk", 0xFFEDD5, 0xFB923C, 0xC2410C),
        p("Mint", 0xD1FAE5, 0x34D399, 0x0D9488),
        p("Gading", 0xFFFBEB, 0xFDE68A, 0xA16207),
        p("Jelaga", 0xA8A29E, 0x44403C, 0x0C0A09),
        p("Lilac", 0xF5D0FE, 0xD946EF, 0x86198F),
        p("Cendana", 0xE7C9A9, 0xB45309, 0x78350F),
        p("Teluk", 0x7DD3FC, 0x0284C7, 0x082F49),
        p("Pinus", 0x86EFAC, 0x16A34A, 0x14532D),
        p("Kabut", 0xE2E8F0, 0x94A3B8, 0x64748B),
        p("Delima", 0xFDA4AF, 0xF43F5E, 0x881337),
        p("Fuchsia", 0xF0ABFC, 0xC026D3, 0x701A75),
        p("Kobalt", 0x93C5FD, 0x2563EB, 0x172554),
        p("Citrun", 0xECFCCB, 0xA3E635, 0x4D7C0F),
        p("Arang", 0xD4D4D8, 0x52525B, 0x18181B),
        p("Persik", 0xFFE4E6, 0xFDA4AF, 0xFB923C),
        p("Telaga", 0xA5F3FC, 0x06B6D4, 0x155E75),
        p("Madu", 0xFEF9C3, 0xFACC15, 0xCA8A04),
        p("Kopi", 0xD6C7B0, 0x92400E, 0x451A03),
        p("Plum", 0xE9D5FF, 0x9333EA, 0x3B0764),
        p("Karamel", 0xFCD9A0, 0xD97706, 0x92400E),
        p("Lagun", 0x99F6E4, 0x14B8A6, 0x134E4A),
        p("Wisteria", 0xC4B5FD, 0x7C3AED, 0x312E81),
        p("Peony", 0xFBCFE8, 0xF472B6, 0xBE185D),
        p("Zaitun", 0xD9F99D, 0x84CC16, 0x3F6212),
        p("Baja", 0xCBD5E1, 0x64748B, 0x0F172A),
    )

    /** Palet empat warna khusus Legendaris (satu nama untuk satu border). */
    private val PALET_LEGENDARIS: List<Palet> = listOf(
        p("Surya", 0xFFF7D6, 0xFFC53D, 0xFF7A1A, 0xFFFFFF),
        p("Candra", 0xF1F5FF, 0xA5B4FC, 0x6366F1, 0xFDE68A),
        p("Fenix", 0xFFE08A, 0xFF5A36, 0x9A1B1B, 0xFFB347),
        p("Leviathan", 0xA5F3FC, 0x0EA5E9, 0x1E3A8A, 0x67E8F9),
        p("Bimasakti", 0xBAE6FD, 0x818CF8, 0xC026D3, 0xFFFFFF),
        p("Garuda", 0xFEF3C7, 0xF59E0B, 0xB45309, 0xFCD34D),
        p("Titan", 0xE2E8F0, 0x64748B, 0x1E293B, 0xFBBF24),
        p("Kirana", 0xFBCFE8, 0xF472B6, 0x9D174D, 0xFFF1F2),
        p("Nirwana", 0xD1FAE5, 0x34D399, 0x0F766E, 0xFDE68A),
        p("Gerhana", 0xC4B5FD, 0x4C1D95, 0x0F0A1F, 0xFB7185),
        p("Samudera", 0xCFFAFE, 0x22D3EE, 0x1D4ED8, 0xE0F2FE),
        p("Petaka", 0xFCA5A5, 0xDC2626, 0x450A0A, 0xFBBF24),
        p("Arunika", 0xFFE4B5, 0xFB923C, 0xDB2777, 0xFDE68A),
        p("Mahameru", 0xF8FAFC, 0x94A3B8, 0x334155, 0x7DD3FC),
        p("Taksu", 0xFDE68A, 0x84CC16, 0x14532D, 0xFFFBEB),
        p("Wangsa", 0xF5D0FE, 0xA855F7, 0x3B0764, 0xFDE047),
        p("Sagara", 0x99F6E4, 0x0D9488, 0x042F2E, 0xA7F3D0),
        p("Kencana", 0xFFF1A6, 0xFFD000, 0xB45309, 0xFFFFFF),
        p("Baruna", 0xBFDBFE, 0x2563EB, 0x172554, 0xA5F3FC),
        p("Cakra", 0xFDBA74, 0xEF4444, 0x7C3AED, 0xFDE68A),
    )

    /** Mythic (`gm001`–`gm005`) dan satu-satunya Imortal (`gi001`); jumlahnya sama dengan `ISI_KOLAM` server. */
    private fun puncak(): List<BorderGacha> {
        fun m(no: Int, nama: String, atas: Atas, cincin: Cincin, partikel: Partikel, vararg hex: Long) = BorderGacha(
            "gm00$no", nama, RaritasBorder.MYTHIC, p(nama, *hex).warna, Sayap.BULU, atas, partikel, cincin,
        )
        return listOf(
            m(1, "Ragnarok", Atas.TANDUK, Cincin.API, Partikel.BARA, 0xFFE08A, 0xFF3D2E, 0x7F1D1D, 0xFFB347),
            m(2, "Valkyrie", Atas.MAHKOTA, Cincin.LAUREL, Partikel.KRISTAL, 0xFFFFFF, 0x93C5FD, 0x4F46E5, 0xFDE68A),
            m(3, "Yggdrasil", Atas.HALO, Cincin.BUNGA, Partikel.DAUN, 0xECFCCB, 0x22C55E, 0x065F46, 0xFDE047),
            m(4, "Nebula Ratu", Atas.MAHKOTA, Cincin.GANDA, Partikel.KOMET, 0xFBCFE8, 0xD946EF, 0x4C1D95, 0x67E8F9),
            m(5, "Kronos", Atas.HALO, Cincin.DURI, Partikel.PETIR, 0xFEF9C3, 0x22D3EE, 0x0F172A, 0xFBBF24),
            BorderGacha(
                "gi001", "Dewa Angin Abadi", RaritasBorder.IMORTAL,
                p("Abadi", 0xFFFFFF, 0x7DD3FC, 0xA78BFA, 0xFDE68A).warna,
                Sayap.BULU, Atas.HALO, Partikel.KRISTAL, Cincin.GANDA,
            ),
        )
    }

    private class Ciri(val sayap: Sayap, val atas: Atas, val cincin: Cincin, val partikel: Partikel)

    private fun kombinasi(
        sayap: List<Sayap>,
        atas: List<Atas>,
        cincin: List<Cincin>,
        partikel: List<Partikel>,
        wajibHiasan: Boolean = false,
    ): List<Ciri> = buildList {
        for (s in sayap) for (a in atas) for (c in cincin) for (k in partikel) {
            if (wajibHiasan && s == Sayap.TANPA && a == Atas.TANPA) continue
            add(Ciri(s, a, c, k))
        }
    }

    private val KOMBO_BASIC = kombinasi(
        listOf(Sayap.TANPA), listOf(Atas.TANPA),
        listOf(Cincin.POLOS, Cincin.GANDA, Cincin.SEGMEN, Cincin.GELOMBANG),
        listOf(Partikel.KERLIP, Partikel.KOMET, Partikel.GELEMBUNG, Partikel.KELOPAK, Partikel.DAUN),
    )
    private val KOMBO_LANGKA = kombinasi(
        listOf(Sayap.TANPA), listOf(Atas.TANPA, Atas.HALO),
        listOf(Cincin.GANDA, Cincin.SEGMEN, Cincin.GELOMBANG, Cincin.DURI, Cincin.BUNGA, Cincin.LAUREL),
        listOf(Partikel.KERLIP, Partikel.KOMET, Partikel.KELOPAK, Partikel.HATI, Partikel.DAUN, Partikel.GELEMBUNG, Partikel.KRISTAL),
    )
    private val KOMBO_SUPER = kombinasi(
        listOf(Sayap.TANPA, Sayap.BULU, Sayap.BILAH), listOf(Atas.TANPA, Atas.HALO, Atas.MAHKOTA),
        listOf(Cincin.GANDA, Cincin.SEGMEN, Cincin.DURI, Cincin.LAUREL, Cincin.GELOMBANG, Cincin.BUNGA),
        listOf(Partikel.KOMET, Partikel.KRISTAL, Partikel.PETIR, Partikel.HATI, Partikel.KELOPAK, Partikel.KERLIP),
        wajibHiasan = true,
    )
    private val KOMBO_EPIK = kombinasi(
        listOf(Sayap.BULU, Sayap.BILAH, Sayap.NAGA), listOf(Atas.HALO, Atas.MAHKOTA, Atas.TANDUK, Atas.KUCING),
        listOf(Cincin.GANDA, Cincin.DURI, Cincin.LAUREL, Cincin.API, Cincin.SEGMEN),
        listOf(Partikel.KOMET, Partikel.BARA, Partikel.KRISTAL, Partikel.PETIR, Partikel.HATI),
    )
    private val KOMBO_LEGENDARIS = kombinasi(
        listOf(Sayap.BULU, Sayap.NAGA, Sayap.BILAH), listOf(Atas.MAHKOTA, Atas.TANDUK, Atas.HALO),
        listOf(Cincin.LAUREL, Cincin.API, Cincin.DURI, Cincin.GANDA),
        listOf(Partikel.KRISTAL, Partikel.BARA, Partikel.KOMET, Partikel.PETIR),
    )

    private fun kata(c: Ciri): List<String> = listOfNotNull(
        when (c.atas) { Atas.TANPA -> null; Atas.HALO -> "Halo"; Atas.MAHKOTA -> "Mahkota"; Atas.TANDUK -> "Tanduk"; Atas.KUCING -> "Telinga" },
        when (c.sayap) { Sayap.TANPA -> null; Sayap.BULU -> "Bulu"; Sayap.NAGA -> "Sisik"; Sayap.BILAH -> "Bilah" },
        when (c.cincin) {
            Cincin.POLOS -> null; Cincin.GANDA -> "Ganda"; Cincin.SEGMEN -> "Segmen"; Cincin.GELOMBANG -> "Ombak"
            Cincin.API -> "Bara"; Cincin.DURI -> "Duri"; Cincin.BUNGA -> "Bunga"; Cincin.LAUREL -> "Laurel"
        },
        when (c.partikel) {
            Partikel.KERLIP -> null; Partikel.KOMET -> "Komet"; Partikel.BARA -> "Percik"; Partikel.GELEMBUNG -> "Gelembung"
            Partikel.KELOPAK -> "Kelopak"; Partikel.HATI -> "Hati"; Partikel.DAUN -> "Daun"; Partikel.PETIR -> "Kilat"
            Partikel.KRISTAL -> "Kristal"
        },
    )

    private fun bangun(): List<BorderGacha> {
        val hasil = ArrayList<BorderGacha>(500)
        val namaDipakai = HashSet<String>()
        // Nama bingkai lama tidak boleh terpakai ulang.
        GayaBingkaiAvatar.entries.forEach { namaDipakai.add(it.nama.lowercase()) }

        fun isiTingkat(
            r: RaritasBorder, awalan: String, jumlah: Int, palet: List<Palet>, kombo: List<Ciri>, geserPalet: Int, langkahKombo: Int,
            namaPalet: Boolean = false,
        ) {
            val pasang = HashSet<Pair<Int, Int>>()
            for (i in 0 until jumlah) {
                val pi = (i + geserPalet) % palet.size
                var ci = (i * langkahKombo + i / palet.size) % kombo.size
                while (!pasang.add(pi to ci)) ci = (ci + 1) % kombo.size
                val pal = palet[pi]
                val ciri = kombo[ci]
                val id = awalan + (i + 1).toString().padStart(3, '0')
                // Nama: palet + hiasan paling mencolok; ditambah kata lain bila belum unik.
                val kataCiri = kata(ciri)
                var nama = pal.nama
                var n = if (namaPalet) 0 else minOf(2, kataCiri.size)
                while (true) {
                    nama = (listOf(pal.nama) + kataCiri.take(n)).joinToString(" ")
                    if (namaDipakai.add(nama.lowercase())) break
                    if (n < kataCiri.size) n++
                    else {
                        var angka = 2
                        while (!namaDipakai.add("$nama $angka".lowercase())) angka++
                        nama = "$nama $angka"
                        break
                    }
                }
                hasil.add(BorderGacha(id, nama, r, pal.warna, ciri.sayap, ciri.atas, ciri.partikel, ciri.cincin))
            }
        }

        isiTingkat(RaritasBorder.BASIC, "gb", 200, PALET, KOMBO_BASIC, 0, 3)
        isiTingkat(RaritasBorder.LANGKA, "gl", 140, PALET, KOMBO_LANGKA, 7, 5)
        isiTingkat(RaritasBorder.SUPER_LANGKA, "gs", 90, PALET, KOMBO_SUPER, 19, 11)
        isiTingkat(RaritasBorder.EPIK, "ge", 50, PALET, KOMBO_EPIK, 31, 13)
        isiTingkat(RaritasBorder.LEGENDARIS, "gx", 20, PALET_LEGENDARIS, KOMBO_LEGENDARIS, 0, 7, namaPalet = true)
        hasil.addAll(puncak())
        return hasil
    }
}
