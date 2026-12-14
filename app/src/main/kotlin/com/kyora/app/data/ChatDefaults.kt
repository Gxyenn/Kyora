package com.kyora.app.data

/**
 * Room **Chat Global bawaan aplikasi**.
 *
 * Sebelumnya daftar room hanya muncul setelah server menjawab `/global/rooms`, sehingga layar
 * sempat menampilkan "Memuat room…" dan — bila jaringan lambat — daftar kosong. Padahal kedua
 * room ini memang bagian tetap dari aplikasi: **Obrolan Global** dan **Pengumuman**. Server
 * (server Kyora) tetap menjadi **sumber** isinya — pesan, jumlah belum dibaca, dan room tambahan —
 * tetapi keberadaan keduanya tidak lagi bergantung pada satu perjalanan ke database.
 *
 * Id di sini memakai **slug** sebagai penanda awal, karena id asli berupa UUID baru diketahui
 * setelah server menjawab sekali. [gabung] menggantinya dengan room asli dari server begitu
 * tersedia, jadi daftar tidak pernah kosong dan tidak pernah memuat ulang dari nol.
 */
object ChatDefaults {

    /** Room bawaan, urut sesuai `sortOrder` (Pengumuman di atas, lalu Obrolan Global). */
    val rooms: List<GlobalRoom> = listOf(
        GlobalRoom(
            id = "pengumuman",
            name = "Pengumuman",
            description = "Info resmi dari Developer dan admin — hanya mereka yang bisa menulis.",
            slug = "pengumuman",
            kind = "announcement",
            icon = "campaign",
            sortOrder = 0,
            slowSeconds = 0,
        ),
        GlobalRoom(
            id = "global",
            name = "Obrolan Global",
            description = "Room percakapan untuk semua pengguna Kyora.",
            slug = "global",
            kind = "room",
            icon = "chat",
            sortOrder = 1,
            slowSeconds = 5,
        ),
    )

    /**
     * Gabungkan room dari server dengan room bawaan.
     *
     * Aturannya sederhana dan tidak pernah menghasilkan daftar kosong:
     *  • server **menang** untuk room yang sama (slug cocok) — id asli + jumlah belum dibaca;
     *  • room bawaan yang belum ada di server tetap ditampilkan (dengan id slug sementara);
     *  • room tambahan dari server (bila Developer pernah membuatnya) ikut disertakan.
     */
    fun gabung(dariServer: List<GlobalRoom>): List<GlobalRoom> {
        val aktif = dariServer.filter { it.isActive }
        if (aktif.isEmpty()) return rooms
        val sisa = aktif.toMutableList()
        val hasil = ArrayList<GlobalRoom>(aktif.size + rooms.size)
        rooms.forEach { bawaan ->
            // Cocokkan lewat slug (paling pasti), lalu lewat jenis + urutan sebagai cadangan
            // untuk room lama yang belum punya slug.
            val cocok = sisa.firstOrNull { it.slug.isNotBlank() && it.slug == bawaan.slug }
                ?: sisa.firstOrNull {
                    it.slug.isBlank() && it.kind == bawaan.kind && it.sortOrder == bawaan.sortOrder
                }
            if (cocok != null) {
                hasil.add(cocok)
                sisa.remove(cocok)
            } else {
                hasil.add(bawaan)
            }
        }
        hasil.addAll(sisa)
        return hasil.sortedBy { it.sortOrder }
    }

    /**
     * Apakah [nilai] berupa UUID (id asli dari server)?
     *
     * Dipakai untuk menahan pemuatan pesan selama id yang dipilih masih berupa slug bawaan —
     * server menolak slug, jadi lebih baik menunggu sekejap sampai room asli diketahui daripada
     * memunculkan galat yang tidak perlu.
     */
    fun isUuid(nilai: String): Boolean = POLA_UUID.matches(nilai.trim())

    private val POLA_UUID =
        Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
}
