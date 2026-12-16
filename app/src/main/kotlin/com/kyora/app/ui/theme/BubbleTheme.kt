package com.kyora.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Jenis animasi latar yang bisa dimainkan di dalam obrolan.
 *
 * Satu efek dipakai ulang oleh beberapa tema dengan warna berbeda — jadi menambah tema baru
 * biasanya cukup menambah entri di [KATALOG_TEMA], bukan menulis animasi baru. Semua efek
 * digambar sendiri memakai Canvas Compose: tidak ada berkas gambar, video, atau aset pihak ketiga,
 * sehingga ukuran APK tidak bertambah dan tidak ada hak cipta orang lain yang ikut dibundel.
 */
enum class EfekChat {
    /** Tanpa animasi — latar polos bergradasi. */
    HALUS,
    /** Titik bintang berpendar + bokeh lembut. */
    BINTANG,
    /** Pita cahaya bergeser seperti aurora. */
    AURORA,
    /** Kelopak jatuh sambil berputar. */
    SAKURA,
    /** Komet melintas cepat dengan jejak. */
    KOMET,
    /** Karakter digital jatuh seperti hujan kode. */
    MATRIX,
    /** Kilau kecil yang berkedip acak. */
    KILAU,
    /** Serpihan warna berjatuhan. */
    KONFETI,
    /** Ledakan kembang api berkala. */
    KEMBANG_API,
    /** Kepingan salju turun tertiup angin. */
    SALJU,
    /** Pecahan kristal yang tumbuh. */
    KRISTAL,
    /** Objek naik meninggalkan jejak dan asap. */
    ROKET,
    /** Bola plasma mengalir. */
    PLASMA,
    /** Partikel berputar menuju pusat. */
    PUSARAN,
    /** Pita pelangi mengalir. */
    PELANGI,
    /** Gelembung naik. */
    GELEMBUNG,
    /** Not musik melayang. */
    NOT,
    /** Titik lampu berkedip di sepanjang tali. */
    LAMPU,
    /** Hati berdenyut. */
    HATI,
    /** Kilatan petir sesekali. */
    PETIR,
    /** Bara api naik dari bawah. */
    BARA,
    /** Garis pindai dan derau digital. */
    GLITCH,
    /** Rune mengorbit sambil memancarkan sinar. */
    RUNE,
    /** Sapuan kilau berputar. */
    KILAP,
    /** Sapuan kuas tinta. */
    TINTA,
    /** Semua efek utama sekaligus — paling ramai. */
    CAMPUR,
}

/**
 * Satu tema obrolan.
 *
 * @param id kode stabil yang disimpan di perangkat/akun (huruf kecil, tanpa spasi).
 * @param nama nama yang tampil di daftar pilihan.
 * @param deskripsi kalimat singkat yang menjelaskan efeknya.
 * @param kategori kelompok di daftar pilihan ("Alam", "Neon", "Perayaan", "Gaya", "Aksesori").
 * @param efek animasi latar yang dimainkan.
 * @param dari warna awal gradien gelembung pesan sendiri.
 * @param ke warna akhir gradien gelembung pesan sendiri.
 * @param teks warna teks di dalam gelembung sendiri (dipilih agar tetap kontras).
 * @param aksen warna aksen efek (partikel, glow).
 */
data class TemaChat(
    val id: String,
    val nama: String,
    val deskripsi: String,
    val kategori: String,
    val efek: EfekChat,
    val dari: Color,
    val ke: Color,
    val teks: Color = Color.White,
    val aksen: Color = ke,
)

/** Kategori tema, dipakai untuk menyusun daftar pilihan. */
val KATEGORI_TEMA = listOf("Alam", "Neon", "Perayaan", "Gaya", "Aksesori", "Ramai")

/**
 * Katalog tema Kyora.
 *
 * Semuanya gratis dan langsung tersedia — tidak ada pembelian di dalam aplikasi. Tema hanya
 * mengubah **tampilan** obrolan; tidak ada efek samping ke data atau performa di luar animasi.
 */
val KATALOG_TEMA: List<TemaChat>
    // Dibangun ulang setiap kali dibaca, bukan disimpan sebagai `val` sekali jalan: tema "Kyora"
    // memakai warna aksen aktif, jadi kalau disimpan ia akan terbekukan pada aksen yang aktif
    // saat aplikasi pertama kali dibuka. Daftarnya hanya belasan objek kecil, jadi murah.
    get() = daftarTema()

private fun daftarTema(): List<TemaChat> = listOf(
    /* ------------------------------------------------------------------------ bawaan ---- */
    TemaChat(
        id = "kyora",
        nama = "Kyora",
        deskripsi = "Tema bawaan — mengikuti warna aksen pilihanmu, tanpa animasi ramai.",
        kategori = "Gaya",
        efek = EfekChat.HALUS,
        dari = KyoraChatFrom,
        ke = KyoraChatTo,
        aksen = KyoraAccent,
    ),

    /* --------------------------------------------------------------------------- alam ---- */
    TemaChat(
        id = "aurora",
        nama = "Aurora Dream",
        deskripsi = "Cahaya aurora bergeser lembut di langit malam.",
        kategori = "Alam",
        efek = EfekChat.AURORA,
        dari = Color(0xFF6D5BD0),
        ke = Color(0xFF3FBFA8),
        aksen = Color(0xFF7BF1D0),
    ),
    TemaChat(
        id = "galaxy",
        nama = "Galaxy",
        deskripsi = "Peta bintang berpendar dengan bokeh jauh.",
        kategori = "Alam",
        efek = EfekChat.BINTANG,
        dari = Color(0xFF5B4BC4),
        ke = Color(0xFF8B5CF6),
        aksen = Color(0xFFC4B5FD),
    ),
    TemaChat(
        id = "sakura",
        nama = "Sakura Storm",
        deskripsi = "Kelopak sakura beterbangan lembut.",
        kategori = "Alam",
        efek = EfekChat.SAKURA,
        dari = Color(0xFFD8699E),
        ke = Color(0xFFF0A8C6),
        aksen = Color(0xFFFFC2DA),
    ),
    TemaChat(
        id = "snow",
        nama = "Snow Blizzard",
        deskripsi = "Salju turun tertiup angin.",
        kategori = "Alam",
        efek = EfekChat.SALJU,
        dari = Color(0xFF4A6FA5),
        ke = Color(0xFF9CC4E8),
        aksen = Color(0xFFE8F4FF),
    ),
    TemaChat(
        id = "crystal",
        nama = "Crystal",
        deskripsi = "Kristal es tumbuh, salju turun perlahan.",
        kategori = "Alam",
        efek = EfekChat.KRISTAL,
        dari = Color(0xFF3E8FB8),
        ke = Color(0xFF8FD8E8),
        aksen = Color(0xFFD6F6FF),
    ),
    TemaChat(
        id = "ocean",
        nama = "Ocean Bubbles",
        deskripsi = "Gelombang biru dan gelembung naik.",
        kategori = "Alam",
        efek = EfekChat.GELEMBUNG,
        dari = Color(0xFF2A6FA8),
        ke = Color(0xFF4FB3D9),
        aksen = Color(0xFFAEE8FA),
    ),
    TemaChat(
        id = "petir",
        nama = "Lightning Storm",
        deskripsi = "Badai petir dengan kilatan sesaat.",
        kategori = "Alam",
        efek = EfekChat.PETIR,
        dari = Color(0xFF3B4A8C),
        ke = Color(0xFF7C86E8),
        aksen = Color(0xFFE8EAFF),
    ),
    TemaChat(
        id = "inferno",
        nama = "Inferno",
        deskripsi = "Api nyata dan bara yang naik.",
        kategori = "Alam",
        efek = EfekChat.BARA,
        dari = Color(0xFFB03A1A),
        ke = Color(0xFFF07316),
        aksen = Color(0xFFFFC24B),
    ),
    TemaChat(
        id = "volcano",
        nama = "Volcano",
        deskripsi = "Api, petir, dan meteor sekaligus — paling ramai.",
        kategori = "Ramai",
        efek = EfekChat.CAMPUR,
        dari = Color(0xFF8C1F14),
        ke = Color(0xFFE04A1E),
        aksen = Color(0xFFFFB13B),
    ),

    /* --------------------------------------------------------------------------- neon ---- */
    TemaChat(
        id = "cyberpunk",
        nama = "Cyberpunk",
        deskripsi = "Laser, glitch, dan aliran data neon.",
        kategori = "Neon",
        efek = EfekChat.GLITCH,
        dari = Color(0xFF6A1FB0),
        ke = Color(0xFF00D4FF),
        aksen = Color(0xFF00F5D4),
    ),
    TemaChat(
        id = "neon",
        nama = "Neon Cyber",
        deskripsi = "Cincin neon berdenyut dengan kilau.",
        kategori = "Neon",
        efek = EfekChat.RUNE,
        dari = Color(0xFF5B2BE0),
        ke = Color(0xFFB14BFF),
        aksen = Color(0xFF00E5FF),
    ),
    TemaChat(
        id = "matrix",
        nama = "Matrix Rain",
        deskripsi = "Garis pindai dan hujan karakter digital.",
        kategori = "Neon",
        efek = EfekChat.MATRIX,
        dari = Color(0xFF1F6B3A),
        ke = Color(0xFF3DDC84),
        aksen = Color(0xFF7CFF9E),
    ),
    TemaChat(
        id = "plasma",
        nama = "Plasma Storm",
        deskripsi = "Inti plasma dengan busur dan cincin.",
        kategori = "Neon",
        efek = EfekChat.PLASMA,
        dari = Color(0xFF5A2BC4),
        ke = Color(0xFFB44BFF),
        aksen = Color(0xFF7BF1FF),
    ),
    TemaChat(
        id = "vortex",
        nama = "Vortex",
        deskripsi = "Partikel spiral terhisap menuju pusat.",
        kategori = "Neon",
        efek = EfekChat.PUSARAN,
        dari = Color(0xFF4A2A9E),
        ke = Color(0xFF9B6BFF),
        aksen = Color(0xFFD3BBFF),
    ),
    TemaChat(
        id = "reactor",
        nama = "Energy Reactor",
        deskripsi = "Cincin energi berputar dan berdenyut.",
        kategori = "Neon",
        efek = EfekChat.RUNE,
        dari = Color(0xFF1F7A8C),
        ke = Color(0xFF3DD9C0),
        aksen = Color(0xFF9BFFF0),
    ),

    /* ----------------------------------------------------------------------- perayaan ---- */
    TemaChat(
        id = "fireworks",
        nama = "Fireworks",
        deskripsi = "Ledakan kembang api dan percikan.",
        kategori = "Perayaan",
        efek = EfekChat.KEMBANG_API,
        dari = Color(0xFF7A2BC4),
        ke = Color(0xFFE04BB0),
        aksen = Color(0xFFFFD166),
    ),
    TemaChat(
        id = "confetti",
        nama = "Confetti Cannon",
        deskripsi = "Hujan konfeti warna-warni.",
        kategori = "Perayaan",
        efek = EfekChat.KONFETI,
        dari = Color(0xFFB03AA0),
        ke = Color(0xFFE86BB0),
        aksen = Color(0xFFFFE066),
    ),
    TemaChat(
        id = "natal",
        nama = "Christmas",
        deskripsi = "Salju, lampu kelap-kelip, dan bintang.",
        kategori = "Perayaan",
        efek = EfekChat.LAMPU,
        dari = Color(0xFF1F6B4A),
        ke = Color(0xFF3FBF7F),
        aksen = Color(0xFFFF5A5A),
    ),
    TemaChat(
        id = "eid",
        nama = "Eid Mubarak",
        deskripsi = "Bulan sabit, lentera, dan bintang.",
        kategori = "Perayaan",
        efek = EfekChat.BINTANG,
        dari = Color(0xFF1F7A6B),
        ke = Color(0xFF46C4A0),
        aksen = Color(0xFFFFE08A),
    ),
    TemaChat(
        id = "merdeka",
        nama = "Merdeka 17 Agustus",
        deskripsi = "Merah putih dengan kilau perayaan.",
        kategori = "Perayaan",
        efek = EfekChat.KILAU,
        dari = Color(0xFFB01B1B),
        ke = Color(0xFFE04A4A),
        aksen = Color(0xFFFFF5F5),
    ),

    /* --------------------------------------------------------------------------- gaya ---- */
    TemaChat(
        id = "lofi",
        nama = "Lofi",
        deskripsi = "Not musik melayang santai.",
        kategori = "Gaya",
        efek = EfekChat.NOT,
        dari = Color(0xFF6B5B8C),
        ke = Color(0xFFA88BC4),
        aksen = Color(0xFFE0C8FF),
    ),
    TemaChat(
        id = "macaron",
        nama = "Macaron",
        deskripsi = "Warna pastel lembut, tanpa keramaian.",
        kategori = "Gaya",
        efek = EfekChat.KILAU,
        dari = Color(0xFFB48BC4),
        ke = Color(0xFFF0B8D8),
        aksen = Color(0xFFFFE0F0),
    ),
    TemaChat(
        id = "chrome",
        nama = "Chrome",
        deskripsi = "Kilau logam berputar.",
        kategori = "Gaya",
        efek = EfekChat.KILAP,
        dari = Color(0xFF5A5F7A),
        ke = Color(0xFF9BA3C4),
        aksen = Color(0xFFFFFFFF),
    ),
    TemaChat(
        id = "comic",
        nama = "Comic Book",
        deskripsi = "Warna tebal bergaya komik.",
        kategori = "Gaya",
        efek = EfekChat.KONFETI,
        dari = Color(0xFF3B5BC4),
        ke = Color(0xFF6B8BFF),
        aksen = Color(0xFFFFD93B),
    ),
    TemaChat(
        id = "notebook",
        nama = "Notebook",
        deskripsi = "Kertas catatan dengan garis tipis.",
        kategori = "Gaya",
        efek = EfekChat.HALUS,
        dari = Color(0xFF6B6250),
        ke = Color(0xFF9C8F76),
        teks = Color(0xFF1A1610),
        aksen = Color(0xFFE8DCC0),
    ),
    TemaChat(
        id = "polaroid",
        nama = "Polaroid",
        deskripsi = "Bingkai foto jadul dengan kilau.",
        kategori = "Gaya",
        efek = EfekChat.KILAP,
        dari = Color(0xFF6B6355),
        ke = Color(0xFFA89880),
        aksen = Color(0xFFF5EDE0),
    ),
    TemaChat(
        id = "brutalist",
        nama = "Brutalist",
        deskripsi = "Bentuk tegas, warna berani.",
        kategori = "Gaya",
        efek = EfekChat.GLITCH,
        dari = Color(0xFFB01B1B),
        ke = Color(0xFFE85A1B),
        aksen = Color(0xFFFFE03B),
    ),
    TemaChat(
        id = "tinta",
        nama = "Ink Brush",
        deskripsi = "Sapuan kuas tinta dan stempel merah.",
        kategori = "Gaya",
        efek = EfekChat.TINTA,
        dari = Color(0xFF3A3A3A),
        ke = Color(0xFF6B6B6B),
        aksen = Color(0xFFD93030),
    ),
    TemaChat(
        id = "pelangi",
        nama = "Rainbow Wave",
        deskripsi = "Pita pelangi mengalir.",
        kategori = "Gaya",
        efek = EfekChat.PELANGI,
        dari = Color(0xFF7A5BC4),
        ke = Color(0xFFE86BA8),
        aksen = Color(0xFFFFD166),
    ),

    /* ----------------------------------------------------------------------- aksesori ---- */
    TemaChat(
        id = "heart",
        nama = "Heart Pulse",
        deskripsi = "Hati berdenyut lembut.",
        kategori = "Aksesori",
        efek = EfekChat.HATI,
        dari = Color(0xFFB03A6B),
        ke = Color(0xFFE86B9E),
        aksen = Color(0xFFFFB8D4),
    ),
    TemaChat(
        id = "magical",
        nama = "Magical Girl",
        deskripsi = "Rune mengorbit dengan sinar surgawi.",
        kategori = "Aksesori",
        efek = EfekChat.RUNE,
        dari = Color(0xFF8B4BC4),
        ke = Color(0xFFE0A8FF),
        aksen = Color(0xFFFFE8A8),
    ),
    TemaChat(
        id = "disco",
        nama = "Disco Glitter",
        deskripsi = "Kilau berputar seperti bola disko.",
        kategori = "Aksesori",
        efek = EfekChat.KILAP,
        dari = Color(0xFF5A2BA8),
        ke = Color(0xFFB44BE8),
        aksen = Color(0xFFFFE066),
    ),
    TemaChat(
        id = "sparkle",
        nama = "Sparkle Storm",
        deskripsi = "Badai kilau kecil di seluruh layar.",
        kategori = "Aksesori",
        efek = EfekChat.KILAU,
        dari = Color(0xFF6B4BC4),
        ke = Color(0xFFB49CFF),
        aksen = Color(0xFFFFF5B8),
    ),
    TemaChat(
        id = "fairy",
        nama = "Fairy Lights",
        deskripsi = "Lampu kecil berkedip di sepanjang tali.",
        kategori = "Aksesori",
        efek = EfekChat.LAMPU,
        dari = Color(0xFF7A5BA8),
        ke = Color(0xFFC49BE8),
        aksen = Color(0xFFFFE8A8),
    ),

    /* -------------------------------------------------------------------------- ramai ---- */
    TemaChat(
        id = "komet",
        nama = "Comet Storm",
        deskripsi = "Komet melintas cepat di antara bintang.",
        kategori = "Ramai",
        efek = EfekChat.KOMET,
        dari = Color(0xFF4B5BC4),
        ke = Color(0xFF8B9CFF),
        aksen = Color(0xFFFFFFFF),
    ),
    TemaChat(
        id = "rokets",
        nama = "Rocket Launch",
        deskripsi = "Roket meluncur dengan jejak dan asap.",
        kategori = "Ramai",
        efek = EfekChat.ROKET,
        dari = Color(0xFF8C5A1F),
        ke = Color(0xFFE0A03B),
        aksen = Color(0xFFFFE9B8),
    ),
    TemaChat(
        id = "ledakan",
        nama = "Star Burst",
        deskripsi = "Ledakan bintang dengan gelombang dan pecahan.",
        kategori = "Ramai",
        efek = EfekChat.KEMBANG_API,
        dari = Color(0xFF6A2BC4),
        ke = Color(0xFFC44BFF),
        aksen = Color(0xFFFFF0A8),
    ),
    TemaChat(
        id = "campur",
        nama = "Semua Efek",
        deskripsi = "Semua efek sekaligus — paling ramai.",
        kategori = "Ramai",
        efek = EfekChat.CAMPUR,
        dari = Color(0xFF6D28D9),
        ke = Color(0xFFC44BFF),
        aksen = Color(0xFF7BF1FF),
    ),
)

/** Cari tema berdasarkan kodenya; tema bawaan dipakai kalau kode kosong atau tidak dikenal. */
fun temaChat(id: String?): TemaChat {
    val kunci = (id ?: "").trim().lowercase()
    if (kunci.isEmpty()) return KATALOG_TEMA.first()
    return KATALOG_TEMA.firstOrNull { it.id == kunci } ?: KATALOG_TEMA.first()
}

/** Tema dikelompokkan per kategori, urut sesuai [KATEGORI_TEMA]. */
fun temaPerKategori(): List<Pair<String, List<TemaChat>>> =
    KATEGORI_TEMA.mapNotNull { kategori ->
        KATALOG_TEMA.filter { it.kategori == kategori }.takeIf { it.isNotEmpty() }?.let { kategori to it }
    }
