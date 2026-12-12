package com.kyora.app.ui.theme

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import com.kyora.app.KyoraApplication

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
        "kyora", "Kyora (bawaan)",
        // Violet khas Kyora — TIDAK dicampur putih ataupun hitam. Ujung gradien memakai
        // **putih transparan** (alpha rendah), bukan ungu pucat hasil campuran putih: begitu
        // digambar di atas latar gelap, gradiennya menyatu lembut dan ungunya tetap murni.
        // v2.81: ungu minimalis & transparan. `primary` (teks/ikon/semburat) jadi lavender lembut;
        // isian aksi (`actionFrom`, `bannerFrom`, `chatFrom`) jadi violet TEMBUS PANDANG — di atas
        // latar gelap hasilnya ungu tua redup (seperti chip "Giveaway"), bukan blok ungu terang.
        primary = 0xFFA78BFA.toInt(),
        glowTop = 0xFF4C1D95.toInt(), glowBottom = 0xFF7C4DE0.toInt(),
        actionFrom = 0x617C4DE0.toInt(), actionTo = 0x40FFFFFF.toInt(),
        bannerFrom = 0x617C4DE0.toInt(), bannerTo = 0x26FFFFFF.toInt(),
        chatFrom = 0x8C7C4DE0.toInt(), chatTo = 0x40FFFFFF.toInt(),
    ),
    Aksen(
        "hutan", "Hutan Pinus",
        primary = 0xFF7BC47F.toInt(), glowTop = 0xFF14532D.toInt(), glowBottom = 0xFFA7F3D0.toInt(),
        actionFrom = 0xFF16A34A.toInt(), actionTo = 0xFFDCFCE7.toInt(),
        bannerFrom = 0xFF052E16.toInt(), bannerTo = 0xFFDCFCE7.toInt(),
        chatFrom = 0xFF4ADE80.toInt(), chatTo = 0xFFA7F3D0.toInt(),
    ),
    Aksen(
        "laut", "Laut Dalam",
        primary = 0xFF67E8F9.toInt(), glowTop = 0xFF164E63.toInt(), glowBottom = 0xFFA5F3FC.toInt(),
        actionFrom = 0xFF0891B2.toInt(), actionTo = 0xFFCFFAFE.toInt(),
        bannerFrom = 0xFF083344.toInt(), bannerTo = 0xFFCFFAFE.toInt(),
        chatFrom = 0xFF22D3EE.toInt(), chatTo = 0xFFA5F3FC.toInt(),
    ),
    Aksen(
        "sakura", "Sakura",
        primary = 0xFFF9A8D4.toInt(), glowTop = 0xFF9D174D.toInt(), glowBottom = 0xFFFBCFE8.toInt(),
        actionFrom = 0xFFDB2777.toInt(), actionTo = 0xFFFCE7F3.toInt(),
        bannerFrom = 0xFF831843.toInt(), bannerTo = 0xFFFCE7F3.toInt(),
        chatFrom = 0xFFF472B6.toInt(), chatTo = 0xFFFBCFE8.toInt(),
    ),
    Aksen(
        "senja", "Senja Jingga",
        primary = 0xFFFDBA74.toInt(), glowTop = 0xFF7C2D12.toInt(), glowBottom = 0xFFFED7AA.toInt(),
        actionFrom = 0xFFEA580C.toInt(), actionTo = 0xFFFFEDD5.toInt(),
        bannerFrom = 0xFF431407.toInt(), bannerTo = 0xFFFFEDD5.toInt(),
        chatFrom = 0xFFFB923C.toInt(), chatTo = 0xFFFED7AA.toInt(),
    ),
    Aksen(
        "kabut", "Kabut Pagi",
        primary = 0xFFCBD5E1.toInt(), glowTop = 0xFF475569.toInt(), glowBottom = 0xFFE2E8F0.toInt(),
        actionFrom = 0xFF64748B.toInt(), actionTo = 0xFFF1F5F9.toInt(),
        bannerFrom = 0xFF1E293B.toInt(), bannerTo = 0xFFF1F5F9.toInt(),
        chatFrom = 0xFF94A3B8.toInt(), chatTo = 0xFFE2E8F0.toInt(),
    ),
    Aksen(
        "bara", "Bara Merah",
        primary = 0xFFF87171.toInt(), glowTop = 0xFF7F1D1D.toInt(), glowBottom = 0xFFFECACA.toInt(),
        actionFrom = 0xFFDC2626.toInt(), actionTo = 0xFFFEE2E2.toInt(),
        bannerFrom = 0xFF450A0A.toInt(), bannerTo = 0xFFFEE2E2.toInt(),
        chatFrom = 0xFFEF4444.toInt(), chatTo = 0xFFFECACA.toInt(),
    ),
    Aksen(
        "emas", "Emas Tua",
        primary = 0xFFFCD34D.toInt(), glowTop = 0xFF78350F.toInt(), glowBottom = 0xFFFDE68A.toInt(),
        actionFrom = 0xFFB45309.toInt(), actionTo = 0xFFFEF3C7.toInt(),
        bannerFrom = 0xFF451A03.toInt(), bannerTo = 0xFFFEF3C7.toInt(),
        chatFrom = 0xFFF59E0B.toInt(), chatTo = 0xFFFDE68A.toInt(),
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
    GayaLatar("kyora", "Kyora (Malam Biru)", "Gelap bersemburat biru — bawaan aplikasi."),
    GayaLatar("aurora", "Aurora", "Tiga pita cahaya bertumpuk, dramatis tapi tetap gelap."),
    GayaLatar("hutan", "Rimba", "Hijau pekat di bawah, cahaya menyaring dari atas."),
    GayaLatar("laut", "Samudra", "Biru dalam merata dengan kilau tipis di kaki layar."),
    GayaLatar("kabut", "Kabut", "Rata dan tenang, hampir tanpa gradasi."),
    GayaLatar("sepi", "Sepi", "Hampir hitam, cahaya hanya menyentuh tepi atas."),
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
    EfekLatar("kilau", "Kilau Menyapu"),
    EfekLatar("ombak", "Ombak Halus"),
    // ── Efek tambahan (v2.5x) ──────────────────────────────────────────────────────────────
    EfekLatar("nebula", "Nebula Mengalun"),
    EfekLatar("grid", "Grid Sinematik"),
    EfekLatar("berlian", "Kilau Berlian"),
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
    private const val KEY_TERAKHIR = "akun_terakhir"
    // Versi skema latar. Dinaikkan saat latar bawaan berubah, supaya pengguna yang pernah
    // menyimpan latar lama ikut melihat latar bawaan yang baru satu kali.
    private const val KEY_VERSI_LATAR = "versi_latar"

    val aktif: MutableState<GayaAktif> = mutableStateOf(GayaAktif())

    private fun prefs(context: android.content.Context) =
        context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)

    /**
     * Pemilih tema sudah dihapus, jadi semua akun memakai gaya bawaan Kyora — pilihan lama yang
     * tersimpan diabaikan supaya tidak ada yang tertahan di tema yang tak bisa diganti lagi.
     *
     * Latar aplikasi dari tema chat hanya untuk Premium/admin/Developer. Akun tanpa hak selalu
     * memakai [GayaAktif]`()` bawaan, dan nilai `temalatar` yang pernah tersimpan **dihapus** dari
     * perangkat (kunci lain seperti aksen/latar/efek tidak disentuh).
     */
    @Suppress("UNUSED_PARAMETER")
    fun muat(context: android.content.Context, akunId: String?) {
        // Hanya dihapus saat akunnya sudah dikenal; saat aplikasi baru dibuka (akun belum
        // dimuat) jangan menyentuh penyimpanan, supaya latar milik akun Premium tidak hilang.
        if (!bolehTemaLatar() && akunId != null) hapusTemaLatar(context)
        aktif.value = GayaAktif()
        turunkanWarnaPermukaan(AKSEN_BAWAAN)
    }

    /** `true` bila akun yang sedang masuk boleh memasang latar dari tema chat. */
    private fun bolehTemaLatar(): Boolean = runCatching {
        KyoraApplication.repo.punyaAksesPremium()
    }.getOrDefault(false)

    /**
     * Hapus **hanya** kunci `*.temalatar` milik semua akun di perangkat ini. Aksen, latar, dan
     * efek tetap utuh — pengguna tidak kehilangan gaya lain yang tidakPremium.
     */
    fun hapusTemaLatar(context: android.content.Context, akunId: String? = null) {
        val p = prefs(context)
        val awalan = if (akunId != null) KEY_AKUN + akunId + ".temalatar" else null
        val kunci = p.all.keys.filter { k ->
            if (awalan != null) k == awalan else k.endsWith(".temalatar")
        }
        if (kunci.isEmpty()) return
        val editor = p.edit()
        kunci.forEach { editor.remove(it) }
        editor.apply()
        aktif.value = aktif.value.copy(idTemaLatar = GayaAktif().idTemaLatar)
    }

    /**
     * Muat tema milik akun yang terakhir dipakai — dipanggil sekali saat aplikasi dibuka,
     * sebelum layar pertama digambar, supaya tidak ada kedipan ke tema bawaan.
     */
    fun muatTerakhir(context: android.content.Context) {
        val pemilik = prefs(context).getString(KEY_TERAKHIR, null)
        muat(context, if (pemilik == "tamu") null else pemilik)
    }

    /** Simpan gaya untuk satu akun dan langsung terapkan. */
    fun simpan(context: android.content.Context, akunId: String?, gaya: GayaAktif) {
        val kunci = KEY_AKUN + (akunId ?: "tamu")
        // Latar dari tema chat adalah fitur Premium: akun tanpa hak selalu disimpan sebagai
        // bawaan, dan nilai lama dihapus — bukan hanya diabaikan saat dibaca.
        val bolehLatar = bolehTemaLatar()
        val gayaFinal = if (bolehLatar) gaya else gaya.copy(idTemaLatar = GayaAktif().idTemaLatar)
        val editor = prefs(context).edit()
            // Ingat pemilik tema ini. Tanpa ini, saat aplikasi dibuka ulang tema dimuat
            // dengan kunci "tamu" dulu (bawaan), lalu berganti ketika akun dikenali —
            // itulah kedipan "balik ke default" yang terasa seperti delay.
            .putString(KEY_TERAKHIR, akunId ?: "tamu")
            .putString("$kunci.aksen", gayaFinal.aksen.id)
            .putString("$kunci.latar", gayaFinal.latar.id)
            .putString("$kunci.efek", gayaFinal.efek.id)
        if (bolehLatar) editor.putString("$kunci.temalatar", gayaFinal.idTemaLatar)
        else editor.remove("$kunci.temalatar")
        editor.apply()
        aktif.value = gayaFinal
        turunkanWarnaPermukaan(gayaFinal.aksen)
    }
}

/** Warna aksi utama — **solid**, satu warna ungu tanpa gradien (identitas Kyora). */
fun aksiGradien(): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.SolidColor(warnaAksen())

/** Latar banner/hero — **solid**, mengikuti aksen aktif tanpa gradien. */
fun bannerGradien(): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.SolidColor(warnaAksen())

/** Warna aksen utama dinamis — pemakaian satu baris di layar mana pun. */
fun warnaAksen(): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(StyleStore.aktif.value.aksen.primary)

/** Warna gradien gelembung chat — mengikuti aksen aktif. */
fun chatDari(): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(StyleStore.aktif.value.aksen.primary)

fun chatKe(): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(StyleStore.aktif.value.aksen.primary)

/** Warna aksen percakapan — mengikuti aksen aktif. */
fun chatAksen(): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(StyleStore.aktif.value.aksen.primary)
