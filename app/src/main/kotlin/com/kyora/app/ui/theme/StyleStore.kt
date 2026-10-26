package com.kyora.app.ui.theme

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

/**
 * **Aksen** — satu warna yang menguasai identitas aplikasi.
 *
 * Setiap aksen mendefinisikan:
 *  • [primary] — warna aksi utama (tombol, tab aktif, penanda episode).
 *  • [glowTop] / [glowBottom] — warna cahaya latar (sangat transparan saat digambar).
 *  • [actionFrom] / [actionTo] — gradien tombol "Tonton Sekarang" & badge.
 *  • [bannerFrom] / [bannerTo] — gradien banner/hero.
 *  • [chatFrom] / [chatTo] — gelembung pesan & semburat latar percakapan.
 *
 * Latar tetap **hitam pekat** di semua aksen — hanya semburatnya yang berubah warna, sesuai
 * bahasa desain Kyora. Aksen bawaan adalah violet asli Kyora.
 */
data class Aksen(
    val id: String,
    val nama: String,
    val primary: Int,
    val glowTop: Int,
    val glowBottom: Int,
    val actionFrom: Int,
    val actionTo: Int,
    val bannerFrom: Int,
    val bannerTo: Int,
    val chatFrom: Int,
    val chatTo: Int,
)

/** Katalog aksen — semua gratis, dipilih pengguna di Pengaturan → Gaya. */
val KATALOG_AKSEN: List<Aksen> = listOf(
    Aksen(
        "ungulavender", "Ungu Lavender",
        primary = 0xFFA78BFA.toInt(), glowTop = 0xFF7C3AED.toInt(), glowBottom = 0xFFC4B5FD.toInt(),
        actionFrom = 0xFF8B5CF6.toInt(), actionTo = 0xFFDDD6FE.toInt(),
        bannerFrom = 0xFF7C3AED.toInt(), bannerTo = 0xFFE9D5FF.toInt(),
        chatFrom = 0xFFA78BFA.toInt(), chatTo = 0xFFC4B5FD.toInt(),
    ),
    Aksen(
        "langit", "Biru Langit",
        primary = 0xFF38BDF8.toInt(), glowTop = 0xFF0369A1.toInt(), glowBottom = 0xFF7DD3FC.toInt(),
        actionFrom = 0xFF0EA5E9.toInt(), actionTo = 0xFFBAE6FD.toInt(),
        bannerFrom = 0xFF0369A1.toInt(), bannerTo = 0xFFE0F2FE.toInt(),
        chatFrom = 0xFF38BDF8.toInt(), chatTo = 0xFF7DD3FC.toInt(),
    ),
    Aksen(
        "oranye", "Oranye Mangga",
        primary = 0xFFFB923C.toInt(), glowTop = 0xFFC2410C.toInt(), glowBottom = 0xFFFDBA74.toInt(),
        actionFrom = 0xFFEA580C.toInt(), actionTo = 0xFFFED7AA.toInt(),
        bannerFrom = 0xFF9A3412.toInt(), bannerTo = 0xFFFFEDD5.toInt(),
        chatFrom = 0xFFFB923C.toInt(), chatTo = 0xFFFDBA74.toInt(),
    ),
    Aksen(
        "lime", "Hijau Neon",
        primary = 0xFFA3E635.toInt(), glowTop = 0xFF4D7C0F.toInt(), glowBottom = 0xFFD9F99D.toInt(),
        actionFrom = 0xFF65A30D.toInt(), actionTo = 0xFFECFCCB.toInt(),
        bannerFrom = 0xFF3F6212.toInt(), bannerTo = 0xFFF7FEE7.toInt(),
        chatFrom = 0xFFA3E635.toInt(), chatTo = 0xFFD9F99D.toInt(),
    ),
    Aksen(
        "violet", "Violet",
        primary = 0xFF8B5CF6.toInt(), glowTop = 0xFF6D4BD0.toInt(), glowBottom = 0xFF8B5CF6.toInt(),
        actionFrom = 0xFF8B5CF6.toInt(), actionTo = 0xFFB98CFF.toInt(),
        bannerFrom = 0xFF635BEC.toInt(), bannerTo = 0xFFBC9CFF.toInt(),
        chatFrom = 0xFF7C5CF6.toInt(), chatTo = 0xFFA855F7.toInt(),
    ),
    Aksen(
        "biru", "Biru Samudra",
        primary = 0xFF3B82F6.toInt(), glowTop = 0xFF1D4ED8.toInt(), glowBottom = 0xFF3B82F6.toInt(),
        actionFrom = 0xFF2563EB.toInt(), actionTo = 0xFF7DB4FF.toInt(),
        bannerFrom = 0xFF1E40AF.toInt(), bannerTo = 0xFF93C5FD.toInt(),
        chatFrom = 0xFF2563EB.toInt(), chatTo = 0xFF38BDF8.toInt(),
    ),
    Aksen(
        "toska", "Toska",
        primary = 0xFF14B8A6.toInt(), glowTop = 0xFF0F766E.toInt(), glowBottom = 0xFF2DD4BF.toInt(),
        actionFrom = 0xFF0D9488.toInt(), actionTo = 0xFF5EEAD4.toInt(),
        bannerFrom = 0xFF0F766E.toInt(), bannerTo = 0xFF99F6E4.toInt(),
        chatFrom = 0xFF14B8A6.toInt(), chatTo = 0xFF2DD4BF.toInt(),
    ),
    Aksen(
        "hijau", "Hijau Rimba",
        primary = 0xFF22C55E.toInt(), glowTop = 0xFF15803D.toInt(), glowBottom = 0xFF22C55E.toInt(),
        actionFrom = 0xFF16A34A.toInt(), actionTo = 0xFF86EFAC.toInt(),
        bannerFrom = 0xFF14532D.toInt(), bannerTo = 0xFF86EFAC.toInt(),
        chatFrom = 0xFF16A34A.toInt(), chatTo = 0xFF4ADE80.toInt(),
    ),
    Aksen(
        "amber", "Amber Senja",
        primary = 0xFFF59E0B.toInt(), glowTop = 0xFFB45309.toInt(), glowBottom = 0xFFFBBF24.toInt(),
        actionFrom = 0xFFD97706.toInt(), actionTo = 0xFFFCD34D.toInt(),
        bannerFrom = 0xFF92400E.toInt(), bannerTo = 0xFFFDE68A.toInt(),
        chatFrom = 0xFFF59E0B.toInt(), chatTo = 0xFFFBBF24.toInt(),
    ),
    Aksen(
        "rose", "Rose",
        primary = 0xFFF43F5E.toInt(), glowTop = 0xFFBE123C.toInt(), glowBottom = 0xFFFB7185.toInt(),
        actionFrom = 0xFFE11D48.toInt(), actionTo = 0xFFFDA4AF.toInt(),
        bannerFrom = 0xFF9F1239.toInt(), bannerTo = 0xFFFECDD3.toInt(),
        chatFrom = 0xFFF43F5E.toInt(), chatTo = 0xFFFB7185.toInt(),
    ),
    Aksen(
        "merah", "Merah Bara",
        primary = 0xFFEF4444.toInt(), glowTop = 0xFF991B1B.toInt(), glowBottom = 0xFFF87171.toInt(),
        actionFrom = 0xFFDC2626.toInt(), actionTo = 0xFFFCA5A5.toInt(),
        bannerFrom = 0xFF7F1D1D.toInt(), bannerTo = 0xFFFCA5A5.toInt(),
        chatFrom = 0xFFEF4444.toInt(), chatTo = 0xFFF87171.toInt(),
    ),
    Aksen(
        "cyan", "Cyan Es",
        primary = 0xFF06B6D4.toInt(), glowTop = 0xFF0E7490.toInt(), glowBottom = 0xFF22D3EE.toInt(),
        actionFrom = 0xFF0891B2.toInt(), actionTo = 0xFF67E8F9.toInt(),
        bannerFrom = 0xFF155E75.toInt(), bannerTo = 0xFFA5F3FC.toInt(),
        chatFrom = 0xFF06B6D4.toInt(), chatTo = 0xFF22D3EE.toInt(),
    ),
    Aksen(
        "pink", "Pink Bubble",
        primary = 0xFFEC4899.toInt(), glowTop = 0xFFBE185D.toInt(), glowBottom = 0xFFF472B6.toInt(),
        actionFrom = 0xFFDB2777.toInt(), actionTo = 0xFFF9A8D4.toInt(),
        bannerFrom = 0xFF9D174D.toInt(), bannerTo = 0xFFFBCFE8.toInt(),
        chatFrom = 0xFFEC4899.toInt(), chatTo = 0xFFF472B6.toInt(),
    ),
    Aksen(
        "indigo", "Indigo Malam",
        primary = 0xFF6366F1.toInt(), glowTop = 0xFF4338CA.toInt(), glowBottom = 0xFF818CF8.toInt(),
        actionFrom = 0xFF4F46E5.toInt(), actionTo = 0xFFA5B4FC.toInt(),
        bannerFrom = 0xFF3730A3.toInt(), bannerTo = 0xFFC7D2FE.toInt(),
        chatFrom = 0xFF6366F1.toInt(), chatTo = 0xFF818CF8.toInt(),
    ),
    // ── Palet tambahan: nada dalam dan tenang, diambil dari logam & cahaya senja ──────────
    Aksen(
        "rosegold", "Rose Gold",
        primary = 0xFFF9A8A8.toInt(), glowTop = 0xFF9F1239.toInt(), glowBottom = 0xFFFECDD3.toInt(),
        actionFrom = 0xFFE11D48.toInt(), actionTo = 0xFFFFE4E6.toInt(),
        bannerFrom = 0xFF881337.toInt(), bannerTo = 0xFFFFE4E6.toInt(),
        chatFrom = 0xFFFB7185.toInt(), chatTo = 0xFFFECDD3.toInt(),
    ),
    Aksen(
        "zamrud", "Zamrud Dalam",
        primary = 0xFF34D399.toInt(), glowTop = 0xFF065F46.toInt(), glowBottom = 0xFF6EE7B7.toInt(),
        actionFrom = 0xFF059669.toInt(), actionTo = 0xFFA7F3D0.toInt(),
        bannerFrom = 0xFF064E3B.toInt(), bannerTo = 0xFFD1FAE5.toInt(),
        chatFrom = 0xFF10B981.toInt(), chatTo = 0xFF6EE7B7.toInt(),
    ),
    Aksen(
        "safir", "Safir Tengah Malam",
        primary = 0xFF60A5FA.toInt(), glowTop = 0xFF1E3A8A.toInt(), glowBottom = 0xFF93C5FD.toInt(),
        actionFrom = 0xFF2563EB.toInt(), actionTo = 0xFFBFDBFE.toInt(),
        bannerFrom = 0xFF172554.toInt(), bannerTo = 0xFFDBEAFE.toInt(),
        chatFrom = 0xFF3B82F6.toInt(), chatTo = 0xFF93C5FD.toInt(),
    ),
    Aksen(
        "senja", "Senja Amber",
        primary = 0xFFFBBF24.toInt(), glowTop = 0xFF92400E.toInt(), glowBottom = 0xFFFDE68A.toInt(),
        actionFrom = 0xFFD97706.toInt(), actionTo = 0xFFFEF3C7.toInt(),
        bannerFrom = 0xFF78350F.toInt(), bannerTo = 0xFFFEF3C7.toInt(),
        chatFrom = 0xFFF59E0B.toInt(), chatTo = 0xFFFDE68A.toInt(),
    ),
    Aksen(
        "grafit", "Grafit Elegan",
        primary = 0xFFE2E8F0.toInt(), glowTop = 0xFF334155.toInt(), glowBottom = 0xFFCBD5E1.toInt(),
        actionFrom = 0xFF64748B.toInt(), actionTo = 0xFFE2E8F0.toInt(),
        bannerFrom = 0xFF1E293B.toInt(), bannerTo = 0xFFF1F5F9.toInt(),
        chatFrom = 0xFF94A3B8.toInt(), chatTo = 0xFFE2E8F0.toInt(),
    ),
    Aksen(
        "teal", "Teal Samudra",
        primary = 0xFF2DD4BF.toInt(), glowTop = 0xFF115E59.toInt(), glowBottom = 0xFF99F6E4.toInt(),
        actionFrom = 0xFF0D9488.toInt(), actionTo = 0xFFCCFBF1.toInt(),
        bannerFrom = 0xFF134E4A.toInt(), bannerTo = 0xFFCCFBF1.toInt(),
        chatFrom = 0xFF14B8A6.toInt(), chatTo = 0xFF99F6E4.toInt(),
    ),
)

/** Aksen bawaan — violet asli Kyora. */
val AKSEN_BAWAAN: Aksen = KATALOG_AKSEN.first()

/** Ambil aksen berdasar id; id kosong/tak dikenal kembali ke bawaan. */
fun aksenById(id: String?): Aksen =
    KATALOG_AKSEN.firstOrNull { it.id == id } ?: AKSEN_BAWAAN

/**
 * **Gaya latar** — karakter semburat di belakang konten. Latar dasarnya tetap hitam pekat.
 */
data class GayaLatar(val id: String, val nama: String, val deskripsi: String)

val KATALOG_LATAR: List<GayaLatar> = listOf(
    GayaLatar("klasik", "Klasik", "Gradasi ungu tipis seperti bawaan."),
    GayaLatar("fokus", "Fokus", "Semburat nyaris tidak terlihat — konten paling menonjol."),
    GayaLatar("gemini", "Gemini", "Dua cahaya dari dua sisi yang bertemu di tengah."),
    GayaLatar("horizon", "Horizon", "Cahaya lebar hanya di atas, bagian bawah pekat."),
    GayaLatar("aurora", "Aurora", "Tiga pita cahaya bertumpuk, dramatis tapi tetap gelap."),
    GayaLatar("sepi", "Sepi", "Hampir hitam rata, cahaya hanya menyentuh tepi atas."),
)

/**
 * **Efek animasi latar** — partikel hidup yang bergerak pelan di belakang konten.
 * Digambar dengan Canvas (tanpa aset), sangat transparan supaya tidak mengganggu.
 */
data class EfekLatar(val id: String, val nama: String)

val KATALOG_EFEK: List<EfekLatar> = listOf(
    EfekLatar("mati", "Tanpa Efek"),
    EfekLatar("bintang", "Bintang Kelap-Kelip"),
    EfekLatar("gelembung", "Gelembung Naik"),
    EfekLatar("salju", "Salju Turun"),
    EfekLatar("debu", "Debu Cahaya"),
    EfekLatar("hujan", "Hujan Digital"),
)

/** Gaya menyeluruh yang sedang aktif — dibaca Compose di seluruh aplikasi. */
data class GayaAktif(
    val aksen: Aksen = AKSEN_BAWAAN,
    val latar: GayaLatar = KATALOG_LATAR.first(),
    val efek: EfekLatar = KATALOG_EFEK.first(),
    /** Id tema chat yang dipakai sebagai paket latar aplikasi (kosong = bawaan). */
    val idTemaLatar: String = "kyora",
) {
    /** Tema chat aktif sebagai paket latar aplikasi (efek + warna dari katalog tema). */
    val temaLatar: TemaChat
        get() = temaChat(idTemaLatar)
}

/**
 * Penyimpanan **gaya aplikasi** milik pengguna (per akun, di SharedPreferences).
 *
 * Berbeda dari tema obrolan (yang hanya mengubah chat), gaya ini menyentuh **seluruh aplikasi**:
 * warna aksi, cahaya latar, gradien banner, gelembung chat, dan efek partikel halaman.
 */
object StyleStore {

    private const val PREFS = "kyora_gaya"
    private const val KEY_AKUN = "gaya_"

    val aktif: MutableState<GayaAktif> = mutableStateOf(GayaAktif())

    private fun prefs(context: android.content.Context) =
        context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)

    /** Muat gaya tersimpan untuk satu akun. Dipanggil saat aplikasi dibuka / akun berganti. */
    fun muat(context: android.content.Context, akunId: String?) {
        val kunci = KEY_AKUN + (akunId ?: "tamu")
        val p = prefs(context)
        val aksen = aksenById(p.getString("$kunci.aksen", "") ?: "")
        val latar = KATALOG_LATAR.firstOrNull { it.id == p.getString("$kunci.latar", "") } ?: KATALOG_LATAR.first()
        val efek = KATALOG_EFEK.firstOrNull { it.id == p.getString("$kunci.efek", "") } ?: KATALOG_EFEK.first()
        val temaLatar = p.getString("$kunci.temalatar", "") ?: ""
        aktif.value = GayaAktif(aksen, latar, efek, temaLatar)
    }

    /** Simpan gaya untuk satu akun dan langsung terapkan. */
    fun simpan(context: android.content.Context, akunId: String?, gaya: GayaAktif) {
        val kunci = KEY_AKUN + (akunId ?: "tamu")
        prefs(context).edit()
            .putString("$kunci.aksen", gaya.aksen.id)
            .putString("$kunci.latar", gaya.latar.id)
            .putString("$kunci.efek", gaya.efek.id)
            .putString("$kunci.temalatar", gaya.idTemaLatar)
            .apply()
        aktif.value = gaya
    }
}

/** Gradien tombol aksi utama — mengikuti aksen aktif. */
fun aksiGradien(): androidx.compose.ui.graphics.Brush {
    val aksen = StyleStore.aktif.value.aksen
    return androidx.compose.ui.graphics.Brush.horizontalGradient(
        listOf(androidx.compose.ui.graphics.Color(aksen.actionFrom), androidx.compose.ui.graphics.Color(aksen.actionTo)),
    )
}

/** Gradien banner/hero — mengikuti aksen aktif. */
fun bannerGradien(): androidx.compose.ui.graphics.Brush {
    val aksen = StyleStore.aktif.value.aksen
    return androidx.compose.ui.graphics.Brush.horizontalGradient(
        listOf(androidx.compose.ui.graphics.Color(aksen.bannerFrom), androidx.compose.ui.graphics.Color(aksen.bannerTo)),
    )
}

/** Warna aksen utama dinamis — pemakaian satu baris di layar mana pun. */
fun warnaAksen(): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(StyleStore.aktif.value.aksen.primary)

/** Warna gradien gelembung chat — mengikuti aksen aktif. */
fun chatDari(): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(StyleStore.aktif.value.aksen.chatFrom)

fun chatKe(): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(StyleStore.aktif.value.aksen.chatTo)

/** Warna aksen percakapan — mengikuti aksen aktif. */
fun chatAksen(): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(StyleStore.aktif.value.aksen.primary)
