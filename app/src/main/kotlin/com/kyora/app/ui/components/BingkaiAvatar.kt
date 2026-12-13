package com.kyora.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.kyora.app.data.ProfilLencana
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * **Bingkai foto profil** — satu hiasan beranimasi yang utuh di sekeliling foto bundar.
 *
 * Fitur ini **khusus Developer dan admin** (dijaga di server lewat `/profile/avatar-frame`).
 * Hanya **satu** bingkai yang dipakai; tiap gaya sudah lengkap (cincin gradien + ornamennya).
 * Nilai lama berupa daftar dipisah koma tetap dibaca: yang pertama dikenali yang dipakai.
 */
/** Sayap di kiri dan kanan foto. */
enum class Sayap { TANPA, BULU, NAGA, BILAH }

/** Hiasan di puncak bingkai. */
enum class Atas { TANPA, HALO, MAHKOTA, TANDUK, KUCING }

/** Partikel yang bergerak di sekitar bingkai. */
enum class Partikel { KERLIP, KOMET, BARA, GELEMBUNG, KELOPAK, HATI, DAUN, PETIR, KRISTAL }

/** Ornamen yang menempel pada cincin. */
enum class Cincin { POLOS, GANDA, SEGMEN, GELOMBANG, API, DURI, BUNGA, LAUREL }

enum class GayaBingkaiAvatar(
    override val id: String,
    override val nama: String,
    override val warna: List<Color>,
    override val sayap: Sayap = Sayap.TANPA,
    override val atas: Atas = Atas.TANPA,
    override val partikel: Partikel = Partikel.KERLIP,
    override val cincin: Cincin = Cincin.POLOS,
    /** `true` = hanya Developer yang boleh memakai (Admin hanya bisa melihat). */
    override val khususDev: Boolean = false,
) : GayaBingkai {
    CINCIN("ring", "Royal", listOf(Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFFA5B4FC)), atas = Atas.MAHKOTA, cincin = Cincin.GANDA),
    GLOW("glow", "Plasma", listOf(Color(0xFF22D3EE), Color(0xFF818CF8), Color(0xFFE879F9)), partikel = Partikel.KOMET, cincin = Cincin.GELOMBANG),
    AURORA("aurora", "Aurora", listOf(Color(0xFF22D3EE), Color(0xFFA78BFA), Color(0xFF34D399)), sayap = Sayap.BULU),
    NEON("neon", "Neon", listOf(Color(0xFFF472B6), Color(0xFF22D3EE), Color(0xFFA3E635)), partikel = Partikel.KOMET, cincin = Cincin.SEGMEN),
    EMAS("emas", "Mahkota", listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309)), atas = Atas.MAHKOTA, cincin = Cincin.LAUREL),
    ES("es", "Kristal Es", listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF6366F1)), sayap = Sayap.BILAH, partikel = Partikel.KRISTAL, cincin = Cincin.DURI),
    SAKURA("sakura", "Sakura", listOf(Color(0xFFFBCFE8), Color(0xFFF472B6), Color(0xFFFDA4AF)), partikel = Partikel.KELOPAK, cincin = Cincin.BUNGA),
    NYALA("nyala", "Api", listOf(Color(0xFFFDE047), Color(0xFFF97316), Color(0xFFDC2626)), sayap = Sayap.BILAH, partikel = Partikel.BARA, cincin = Cincin.API),
    KILAU("kilau", "Bintang", listOf(Color(0xFFFEF9C3), Color(0xFFC4B5FD), Color(0xFF60A5FA)), atas = Atas.HALO),
    ORBIT("orbit", "Galaksi", listOf(Color(0xFF818CF8), Color(0xFF312E81), Color(0xFF22D3EE)), partikel = Partikel.KOMET, cincin = Cincin.GANDA),
    GRADIEN("gradien", "Pelangi", listOf(Color(0xFFF87171), Color(0xFFFBBF24), Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFA78BFA)), cincin = Cincin.SEGMEN),
    DENYUT("denyut", "Pulsar", listOf(Color(0xFF2DD4BF), Color(0xFF34D399), Color(0xFFBEF264)), partikel = Partikel.KOMET, cincin = Cincin.GELOMBANG),
    SEGMEN("segmen", "Cyber", listOf(Color(0xFF38BDF8), Color(0xFF6366F1), Color(0xFF22D3EE)), sayap = Sayap.BILAH, cincin = Cincin.SEGMEN),
    PERAK("perak", "Permata", listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF67E8F9)), atas = Atas.MAHKOTA, partikel = Partikel.KRISTAL, cincin = Cincin.DURI),
    MALAIKAT("malaikat", "Malaikat", listOf(Color(0xFFFFFFFF), Color(0xFFBAE6FD), Color(0xFFFDE68A)), sayap = Sayap.BULU, atas = Atas.HALO),
    IBLIS("iblis", "Iblis", listOf(Color(0xFFF87171), Color(0xFF991B1B), Color(0xFFF97316)), sayap = Sayap.NAGA, atas = Atas.TANDUK, partikel = Partikel.BARA),
    NAGA("naga", "Naga", listOf(Color(0xFFFCA5A5), Color(0xFFDC2626), Color(0xFFFBBF24)), sayap = Sayap.NAGA, atas = Atas.TANDUK, partikel = Partikel.BARA, cincin = Cincin.DURI),
    KUCING("kucing", "Kucing", listOf(Color(0xFFFDA4AF), Color(0xFFC084FC), Color(0xFFF9A8D4)), atas = Atas.KUCING, partikel = Partikel.HATI),
    CINTA("cinta", "Cinta", listOf(Color(0xFFFB7185), Color(0xFFE11D48), Color(0xFFF9A8D4)), sayap = Sayap.BULU, partikel = Partikel.HATI),
    DAUN("daun", "Laurel", listOf(Color(0xFFBBF7D0), Color(0xFF22C55E), Color(0xFFFDE047)), partikel = Partikel.DAUN, cincin = Cincin.LAUREL),
    PETIR("petir", "Petir", listOf(Color(0xFFFEF08A), Color(0xFF38BDF8), Color(0xFF4F46E5)), sayap = Sayap.BILAH, partikel = Partikel.PETIR),
    SAMUDRA("samudra", "Samudra", listOf(Color(0xFFA5F3FC), Color(0xFF0EA5E9), Color(0xFF1D4ED8)), partikel = Partikel.GELEMBUNG, cincin = Cincin.GELOMBANG),
    KAISAR("kaisar", "Kaisar", listOf(Color(0xFFFEF3C7), Color(0xFFFBBF24), Color(0xFF7C3AED)), sayap = Sayap.BULU, atas = Atas.MAHKOTA, cincin = Cincin.LAUREL),
    VOID("void", "Void", listOf(Color(0xFFC084FC), Color(0xFF4C1D95), Color(0xFFF472B6)), sayap = Sayap.BILAH, partikel = Partikel.BARA, cincin = Cincin.DURI),

    // ── Khusus Developer: bingkai premium, paling megah ───────────────────────────────────────
    SINGGASANA("dev_singgasana", "Singgasana", listOf(Color(0xFFFFF7D6), Color(0xFFFFC53D), Color(0xFFB7791F), Color(0xFFFFFFFF)), sayap = Sayap.BULU, atas = Atas.MAHKOTA, partikel = Partikel.KRISTAL, cincin = Cincin.LAUREL, khususDev = true),
    DEWA_NAGA("dev_dewanaga", "Dewa Naga", listOf(Color(0xFFFFE08A), Color(0xFFFF5A36), Color(0xFF7F1D1D), Color(0xFFFFB347)), sayap = Sayap.NAGA, atas = Atas.TANDUK, partikel = Partikel.BARA, cincin = Cincin.API, khususDev = true),
    SEMESTA("dev_semesta", "Semesta", listOf(Color(0xFFBAE6FD), Color(0xFF818CF8), Color(0xFFC026D3), Color(0xFFFFFFFF)), sayap = Sayap.BILAH, atas = Atas.HALO, partikel = Partikel.KOMET, cincin = Cincin.GANDA, khususDev = true),

}

/**
 * **Aturan pemasangan — jangan dipotong.**
 *
 * Kotak bingkai memang hanya [FAKTOR_BINGKAI] kali ukuran foto, tetapi ornamen terbesar (sayap
 * "megah" milik bingkai Developer, aura, dan mahkota) sengaja tumbuh **sampai ±1,2x ukuran foto
 * dari titik tengahnya**. Artinya sebagian hiasan itu berada di luar kotak bingkainya.
 *
 * Jadi: **jangan menaruh bingkai ini di dalam wadah yang memotong isinya** — `.clip(...)`,
 * `kacaCair(...)` tanpa `potong = false`, atau `clipToBounds()`. Kalau wadahnya memang perlu
 * bersudut, gambar saja latarnya dengan bentuk itu (`.background(warna, bentuk)`): tepinya tetap
 * rapi, tetapi hiasannya tidak lagi terpangkas.
 *
 * Perbaikan #1 memakai aturan ini untuk kartu komentar, panel notifikasi, kartu percakapan, dan
 * baris daftar pengguna — di sanalah bingkai besar paling sering terlihat terpotong.
 */
/** Perbandingan kotak bingkai terhadap foto; sisa ruangnya dipakai ornamen (mahkota, sayap). */
private const val FAKTOR_BINGKAI = 1.44f

/** Lama satu putaran animasi. Semua gerak memakai kelipatan bulatnya, jadi tidak pernah meloncat. */
private const val SIKLUS_MS = 8000

/** Penanda di daftar gaya bingkai: sayap tidak digambar. */
const val TANPA_SAYAP = "nowing"

fun sayapDisembunyikan(kode: String?): Boolean =
    kode.orEmpty().lowercase().split(",").any { it.trim() == TANPA_SAYAP }

/** Awalan token warna kustom border Imortal di kode bingkai: `gi001,w=RRGGBB-RRGGBB-RRGGBB-RRGGBB`. */
const val TOKEN_WARNA = "w="

/** Empat warna kustom (inti, sayap tengah, sayap luar, kilau) dari kode bingkai; `null` bila tidak ada/rusak. */
fun warnaKustomDari(kode: String?): List<Color>? {
    val token = (kode ?: "").lowercase().split(",").map { it.trim() }.firstOrNull { it.startsWith(TOKEN_WARNA) }
        ?: return null
    val hex = token.removePrefix(TOKEN_WARNA).split("-")
    if (hex.size != 4 || hex.any { it.length != 6 }) return null
    val warna = hex.map { h -> h.toLongOrNull(16)?.let { Color(0xFF000000L or it) } ?: return null }
    return warna
}

/** Warna sebagai 6 digit heksadesimal huruf kecil (tanpa `#`), mis. `7dd3fc`. */
fun hexWarna(c: Color): String = (c.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0')

/** Kode bingkai Imortal dengan warna kustom ([warna] `null` = warna bawaan, tanpa token). */
fun kodeImortal(id: String, warna: List<Color>?): String =
    if (warna == null || warna.size != 4) id
    else id + "," + TOKEN_WARNA + warna.joinToString("-") { hexWarna(it) }

/** Pemilik siklus hidup (Activity) dari sebuah Context, menembus pembungkus (mis. dialog). */
private fun pemilikSiklus(context: Context): LifecycleOwner? {
    var c: Context? = context
    while (c != null) {
        if (c is LifecycleOwner) return c
        c = (c as? ContextWrapper)?.baseContext
    }
    return null
}

/** Gaya Imortal yang warnanya diganti pemakai; semua sifat lain mengikuti [dasar]. */
private class GayaDenganWarna(dasar: GayaBingkai, override val warna: List<Color>) : GayaBingkai by dasar

/** Bingkai yang aktif dari sebuah kode tersimpan (`""`/tidak dikenal → tidak ada). */
fun bingkaiAvatarAktif(kode: String?): GayaBingkai? {
    val dasar = (kode ?: "").trim().lowercase()
        .split(",")
        .firstNotNullOfOrNull { id ->
            val k = id.trim()
            GayaBingkaiAvatar.entries.firstOrNull { it.id == k } ?: KatalogBorderGacha.cari(k)
        } ?: return null
    // Warna kustom hanya berlaku untuk border Imortal.
    val kustom = if (dasar.tingkatEfek == 2) warnaKustomDari(kode) else null
    return if (kustom != null) GayaDenganWarna(dasar, kustom) else dasar
}

/** Papan skor pemilik tag peringkat: Leaderboard **Level**, **Donatur**, atau **Giveaway**. */
enum class PapanPeringkat { LEVEL, DONATUR, GIVEAWAY }

/**
 * Kode bingkai yang **benar-benar dipakai** seseorang, dibaca dari catatan lencana bersama.
 *
 * Catatan [ProfilLencana] menang atas data baris/payload yang mungkin basi: bila di sana tertulis
 * tanpa bingkai (`""`), tidak ada bingkai yang digambar. [cadangan] (bingkai dari payload
 * pemanggil) hanya dipakai bila pengguna belum pernah dicatat.
 */
fun kodeBingkaiUntuk(id: String, cadangan: String?): String? {
    val catatan = ProfilLencana[id]
    val pilihan = if (catatan != null) catatan.bingkai else cadangan
    return pilihan?.takeIf { it.isNotBlank() }
}

/** Alat gambar satu bingkai. [r] radius foto, [t] waktu 0..1; semua ukuran diturunkan dari [r]. */
private class Pelukis(
    private val d: DrawScope,
    private val gaya: GayaBingkai,
    private val r: Float,
    private val t: Float,
    private val tanpaSayap: Boolean,
) {
    private val c = d.center
    private val a = gaya.warna[0]
    private val b = gaya.warna[1]
    private val e = gaya.warna[2]

    /** Gelombang -1..1 yang berulang [kali] kali per siklus. */
    private fun ayun(kali: Int, geser: Float = 0f): Float =
        sin(2f * PI.toFloat() * (t * kali + geser))

    /** Pecahan 0..1 yang berulang [kali] kali per siklus. */
    private fun fase(kali: Int, geser: Float = 0f): Float = (t * kali + geser) % 1f

    /** Titik pada jarak [jarak]×r dari pusat; 0° = kanan, -90° = atas. */
    private fun titik(derajat: Float, jarak: Float): Offset {
        val rad = derajat * PI.toFloat() / 180f
        return Offset(c.x + r * jarak * cos(rad), c.y + r * jarak * sin(rad))
    }

    private fun xy(x: Float, y: Float): Offset = Offset(c.x + r * x, c.y + r * y)

    private fun poligon(isi: Color, p: List<Offset>) {
        val path = Path()
        p.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
        path.close()
        d.drawPath(path, isi)
    }

    private fun jalurKelopak(dari: Offset, ke: Offset, lebar: Float): Path {
        val tengah = Offset((dari.x + ke.x) / 2f, (dari.y + ke.y) / 2f)
        val panjang = hypot(ke.x - dari.x, ke.y - dari.y).coerceAtLeast(1f)
        val n = Offset(-(ke.y - dari.y) / panjang * lebar, (ke.x - dari.x) / panjang * lebar)
        return Path().apply {
            moveTo(dari.x, dari.y)
            quadraticBezierTo(tengah.x + n.x, tengah.y + n.y, ke.x, ke.y)
            quadraticBezierTo(tengah.x - n.x, tengah.y - n.y, dari.x, dari.y)
            close()
        }
    }

    /** Daun/kelopak/bulu/lidah api: dua lengkung dari pangkal ke ujung. */
    private fun kelopak(dari: Offset, ke: Offset, lebar: Float, isi: Color) {
        d.drawPath(jalurKelopak(dari, ke, lebar), isi)
    }

    /** Kerlip empat sudut dengan pendar. */
    private fun kerlip(p: Offset, besar: Float, isi: Color) {
        if (besar <= 0.5f) return
        d.drawCircle(isi.copy(alpha = 0.25f), besar * 0.8f, p)
        kelopak(Offset(p.x - besar, p.y), Offset(p.x + besar, p.y), besar * 0.28f, isi)
        kelopak(Offset(p.x, p.y - besar), Offset(p.x, p.y + besar), besar * 0.28f, isi)
        d.drawCircle(Color.White, besar * 0.2f, p)
    }

    private fun hati(p: Offset, h: Float, isi: Color) {
        d.drawCircle(isi, h * 0.62f, Offset(p.x - h * 0.5f, p.y - h * 0.3f))
        d.drawCircle(isi, h * 0.62f, Offset(p.x + h * 0.5f, p.y - h * 0.3f))
        poligon(
            isi,
            listOf(Offset(p.x - h * 1.08f, p.y - h * 0.08f),
            Offset(p.x + h * 1.08f, p.y - h * 0.08f),
            Offset(p.x, p.y + h * 1.1f))
        )
    }

    fun gambar() {
        aura()
        if (gaya.tingkatEfek == 2) angin()
        if (!tanpaSayap) {
            when {
                gaya.tingkatEfek == 2 -> sayapAbadi()
                gaya.khususDev || gaya.tingkatEfek == 1 -> sayapMegah()
                else -> sayap()
            }
        }
        cincinBelakang()
        cincinUtama()
        cincinDepan()
        atas()
        if (gaya.khususDev || gaya.tingkatEfek > 0) efekMewah()
        partikel()
        if (gaya.tingkatEfek > 0) petirOrbit()
        if (gaya.tingkatEfek == 2) buluTerbang()
    }

    private fun aura() {
        val napas = 0.5f + 0.5f * ayun(4)
        val jari = r * (1.42f + 0.08f * napas)
        d.drawCircle(
            Brush.radialGradient(
                0.55f to b.copy(alpha = 0.34f + 0.20f * napas),
                0.80f to a.copy(alpha = 0.12f + 0.08f * napas),
                1f to Color.Transparent,
                center = c,
                radius = jari,
            ),
            jari,
            c,
        )
        // Sinar halus yang berputar pelan.
        d.rotate(t * 360f, c) {
            repeat(8) { i ->
                val s = i * 45f
                poligon(
                    a.copy(alpha = 0.10f + 0.12f * napas),
                    listOf(titik(s - 5f, 1.05f), titik(s, 1.46f), titik(s + 5f, 1.05f))
                )
            }
        }
    }

    private fun sayap() {
        if (gaya.sayap == Sayap.TANPA) return
        val kepak = ayun(3) * 7f
        listOf(1f, -1f).forEach { sisi ->
            fun sudut(s: Float) = if (sisi > 0f) s else 180f - s
            when (gaya.sayap) {
                Sayap.BULU -> repeat(3) { lapis ->
                    val jumlah = 7 - lapis
                    val warna = when (lapis) {
                        0 -> b
                        1 -> lerp(a, b, 0.35f)
                        else -> lerp(a, Color.White, 0.5f)
                    }
                    repeat(jumlah) { i ->
                        val s = -46f + i * 13f + kepak * (1f - i * 0.1f) + lapis * 4f
                        val ujung = 1.66f - i * 0.075f - lapis * 0.14f
                        val pangkal = titik(sudut(14f + i * 5f), 0.86f)
                        val puncak = titik(sudut(s), ujung)
                        kelopak(pangkal, puncak, r * (0.13f - lapis * 0.015f), warna.copy(alpha = 0.95f))
                        d.drawLine(Color.White.copy(alpha = 0.45f), pangkal, puncak, r * 0.012f)
                    }
                }
                Sayap.NAGA -> {
                    val akar = titik(sudut(-12f), 0.9f)
                    val siku = titik(sudut(-50f + kepak), 1.36f)
                    val ujung = titik(sudut(-24f + kepak), 1.70f)
                    val gigi = listOf(
                        titik(sudut(0f + kepak * 0.7f), 1.56f),
                        titik(sudut(22f + kepak * 0.5f), 1.42f),
                        titik(sudut(42f), 1.18f),
                    )
                    val path = Path()
                    path.moveTo(akar.x, akar.y)
                    path.lineTo(siku.x, siku.y)
                    path.lineTo(ujung.x, ujung.y)
                    var dari = ujung
                    gigi.forEach { ke ->
                        // Selaput melengkung ke dalam di antara dua tulang.
                        val tengah = Offset((dari.x + ke.x) / 2f, (dari.y + ke.y) / 2f)
                        val dalam = Offset(
                            tengah.x + (c.x - tengah.x) * 0.28f,
                            tengah.y + (c.y - tengah.y) * 0.28f,
                        )
                        path.quadraticBezierTo(dalam.x, dalam.y, ke.x, ke.y)
                        dari = ke
                    }
                    path.close()
                    d.drawPath(path, Brush.radialGradient(listOf(b, lerp(b, Color.Black, 0.45f)), c, r * 1.7f))
                    d.drawPath(path, a, style = Stroke(r * 0.028f))
                    (gigi + ujung).forEach { d.drawLine(a.copy(alpha = 0.85f), siku, it, r * 0.022f) }
                    poligon(e, listOf(siku, titik(sudut(-60f + kepak), 1.50f), titik(sudut(-45f + kepak), 1.40f)))
                }
                Sayap.BILAH -> repeat(4) { i ->
                    val s = -40f + i * 25f + ayun(4, i * 0.12f) * 5f
                    val ujung = 1.66f - i * 0.1f
                    val warna = gaya.warna[i % 3]
                    poligon(
                        warna.copy(alpha = 0.9f),
                        listOf(titik(sudut(s + 13f), 0.98f), titik(sudut(s - 6f), 1.24f),
                        titik(sudut(s - 10f), ujung), titik(sudut(s + 5f), 1.20f))
                    )
                    d.drawLine(
                        Color.White.copy(alpha = 0.7f),
                        titik(sudut(s + 8f), 1.02f),
                        titik(sudut(s - 9f), ujung - 0.05f),
                        r * 0.016f,
                    )
                }
                Sayap.TANPA -> Unit
            }
        }
    }

    /**
     * Sayap **megah** khusus bingkai Developer: empat lapis bulu, jauh lebih besar dari sayap biasa,
     * mengepak pelan, dengan titik cahaya yang berlari di sepanjang bulu.
     */
    private fun sayapMegah() {
        val kepak = ayun(2) * 6f
        listOf(1f, -1f).forEach { sisi ->
            fun sudut(s: Float) = if (sisi > 0f) s else 180f - s
            repeat(4) { lapis ->
                val jumlah = 9 - lapis
                val warna = when (lapis) {
                    0 -> gaya.warna[1]
                    1 -> lerp(a, b, 0.45f)
                    2 -> a
                    else -> Color.White
                }
                repeat(jumlah) { i ->
                    val s = -74f + i * 11.5f + kepak * (1f - i * 0.08f) + lapis * 3f
                    val ujung = 2.42f - i * 0.11f - lapis * 0.24f
                    val pangkal = titik(sudut(8f + i * 4f), 0.9f)
                    val puncak = titik(sudut(s), ujung)
                    kelopak(pangkal, puncak, r * (0.21f - lapis * 0.035f), warna.copy(alpha = 0.92f - lapis * 0.06f))
                    if (lapis < 3) {
                        d.drawLine(Color.White.copy(alpha = 0.40f), pangkal, puncak, r * 0.012f)
                        // Titik cahaya berlari dari pangkal ke ujung bulu.
                        val p = fase(2, i * 0.09f + lapis * 0.21f)
                        val pos = Offset(pangkal.x + (puncak.x - pangkal.x) * p, pangkal.y + (puncak.y - pangkal.y) * p)
                        d.drawCircle(Color.White.copy(alpha = sin(PI.toFloat() * p).coerceIn(0f, 1f)), r * 0.04f, pos)
                    }
                }
            }
            // Kerlip di ujung sayap.
            kerlip(titik(sudut(-74f + kepak), 2.42f), r * 0.20f * (0.5f + 0.5f * ayun(4, if (sisi > 0f) 0f else 0.5f)), Color.White)
        }
    }

    /**
     * Sayap Imortal: lima lapis bulu yang benar-benar **mengepak**. Ujung bulu tertinggal sedikit
     * dari pangkalnya, jadi kepakannya bergelombang seperti tertiup angin.
     */
    private fun sayapAbadi() {
        listOf(1f, -1f).forEach { sisi ->
            fun sudut(s: Float) = if (sisi > 0f) s else 180f - s
            repeat(5) { lapis ->
                val jumlah = 11 - lapis
                val warna = when (lapis) {
                    0 -> gaya.warna[2]
                    1 -> b
                    2 -> lerp(a, b, 0.5f)
                    3 -> lerp(a, gaya.warna[3], 0.35f)
                    else -> Color.White
                }
                repeat(jumlah) { i ->
                    val kepak = ayun(5, -i * 0.035f - lapis * 0.02f) * 17f
                    val s = -78f + i * 10f + kepak * (1f - i * 0.05f) + lapis * 3f
                    val ujung = 2.75f - i * 0.11f - lapis * 0.27f + 0.08f * ayun(5, -i * 0.06f)
                    val pangkal = titik(sudut(6f + i * 4f), 0.9f)
                    val puncak = titik(sudut(s), ujung)
                    kelopak(pangkal, puncak, r * (0.22f - lapis * 0.03f), warna.copy(alpha = 0.90f))
                    d.drawLine(Color.White.copy(alpha = 0.45f), pangkal, puncak, r * 0.012f)
                }
            }
            val ujungSayap = titik(sudut(-78f + ayun(5) * 17f), 2.75f)
            kerlip(ujungSayap, r * (0.20f + 0.10f * ayun(8)), Color.White)
        }
    }

    /** Pusaran angin: garis-garis lengkung yang berputar pada jarak berbeda. */
    private fun angin() {
        repeat(9) { i ->
            val jari = r * (1.35f + (i % 5) * 0.27f)
            val putar = fase(1 + i % 3, i * 0.113f) * 360f
            repeat(3) { ekor ->
                d.drawArc(
                    color = (if (i % 2 == 0) Color.White else a).copy(alpha = 0.10f + ekor * 0.14f),
                    startAngle = putar + ekor * 22f,
                    sweepAngle = 24f,
                    useCenter = false,
                    topLeft = Offset(c.x - jari, c.y - jari * 0.82f),
                    size = Size(jari * 2f, jari * 1.64f),
                    style = Stroke(r * (0.015f + ekor * 0.014f), cap = StrokeCap.Round),
                )
            }
        }
    }

    /** Kilat pendek yang menyambar bergantian di sekeliling cincin (Mythic & Imortal). */
    private fun petirOrbit() {
        repeat(6) { i ->
            val p = fase(8, i * 0.167f)
            if (p < 0.4f) {
                val s = i * 60f + t * 360f
                val titikKilat = listOf(titik(s, 1.12f), titik(s + 9f, 1.34f), titik(s + 3f, 1.42f), titik(s + 14f, 1.68f))
                val pudar = 1f - p * 2.2f
                titikKilat.zipWithNext().forEach { (x, y) ->
                    d.drawLine(a.copy(alpha = pudar * 0.5f), x, y, r * 0.08f, StrokeCap.Round)
                    d.drawLine(Color.White.copy(alpha = pudar), x, y, r * 0.025f, StrokeCap.Round)
                }
            }
        }
    }

    /** Bulu lepas yang terbawa angin melintasi bingkai (Imortal). */
    private fun buluTerbang() {
        repeat(10) { i ->
            val p = fase(1 + i % 2, i * 0.1f)
            val pos = xy(-2.3f + 4.6f * p, -1.6f + (i % 5) * 0.8f + 0.28f * ayun(4, i * 0.13f))
            val sudutBulu = (ayun(3, i * 0.21f) * 40f) * PI.toFloat() / 180f
            val geser = Offset(r * 0.17f * cos(sudutBulu), r * 0.17f * sin(sudutBulu))
            val pudar = sin(PI.toFloat() * p).coerceIn(0f, 1f)
            kelopak(pos - geser, pos + geser, r * 0.06f, Color.White.copy(alpha = 0.85f * pudar))
        }
    }

    /** Efek tambahan bingkai Developer: cahaya besar, cincin putus-putus berputar, gelombang, dan kerlip mengorbit. */
    private fun efekMewah() {
        val napas = 0.5f + 0.5f * ayun(3)
        d.drawCircle(
            Brush.radialGradient(
                0.30f to a.copy(alpha = 0.22f + 0.12f * napas),
                0.70f to b.copy(alpha = 0.10f),
                1f to Color.Transparent,
                center = c,
                radius = r * 2.3f,
            ),
            r * 2.3f,
            c,
        )
        // Cincin putus-putus emas yang berputar.
        d.rotate(-t * 360f, c) {
            val jari = r * 1.55f
            repeat(16) { i ->
                d.drawArc(
                    color = gaya.warna[i % gaya.warna.size].copy(alpha = 0.55f + 0.4f * napas),
                    startAngle = i * 22.5f,
                    sweepAngle = 9f,
                    useCenter = false,
                    topLeft = Offset(c.x - jari, c.y - jari),
                    size = Size(jari * 2f, jari * 2f),
                    style = Stroke(r * 0.05f, cap = StrokeCap.Round),
                )
            }
        }
        // Gelombang yang memancar keluar.
        repeat(2) { i ->
            val p = fase(2, i * 0.5f)
            d.drawCircle(Color.White.copy(alpha = 0.55f * (1f - p)), r * (1.15f + 0.9f * p), c, style = Stroke(r * 0.03f))
        }
        // Kerlip mengorbit.
        repeat(6) { i ->
            val s = t * 720f + i * 60f
            kerlip(titik(s, 1.55f), r * 0.14f * (0.6f + 0.4f * ayun(4, i * 0.17f)), if (i % 2 == 0) Color.White else a)
        }
    }

    private fun cincinBelakang() {
        when (gaya.cincin) {
            Cincin.API -> repeat(18) { i ->
                val s = i * 20f + t * 360f
                val tinggi = 1.30f + 0.14f * ayun(6, i * 0.37f)
                kelopak(titik(s - 10f, 1.02f), titik(s + 12f, tinggi), r * 0.11f, gaya.warna[i % 3].copy(alpha = 0.9f))
            }
            Cincin.DURI -> d.rotate(t * 360f, c) {
                repeat(14) { i ->
                    val s = i * (360f / 14f)
                    val ujung = if (i % 2 == 0) 1.36f + 0.05f * ayun(4) else 1.22f
                    poligon(gaya.warna[i % 3], listOf(titik(s - 7f, 1.06f), titik(s, ujung), titik(s + 7f, 1.06f)))
                }
            }
            else -> Unit
        }
    }

    private fun cincinUtama() {
        val cincin = r * 1.08f
        d.drawCircle(a.copy(alpha = 0.30f), cincin, c, style = Stroke(r * 0.24f))
        d.rotate(t * 720f, c) {
            d.drawCircle(Brush.sweepGradient(gaya.warna + gaya.warna.first(), c), cincin, c, style = Stroke(r * 0.13f))
        }
        // Dua kilatan yang berlari berlawanan arah.
        listOf(t * 1440f, -t * 1080f + 180f).forEachIndexed { k, mulai ->
            val jari = cincin + r * (if (k == 0) 0.035f else -0.035f)
            repeat(3) { i ->
                d.drawArc(
                    color = Color.White.copy(alpha = 0.30f + i * 0.25f),
                    startAngle = mulai + (if (k == 0) i * 14f else -i * 14f),
                    sweepAngle = 16f,
                    useCenter = false,
                    topLeft = Offset(c.x - jari, c.y - jari),
                    size = Size(jari * 2f, jari * 2f),
                    style = Stroke(r * 0.035f, cap = StrokeCap.Round),
                )
            }
        }
        d.drawCircle(Color.White.copy(alpha = 0.75f), r * 1.012f, c, style = Stroke(r * 0.022f))
    }

    private fun cincinDepan() {
        when (gaya.cincin) {
            Cincin.GANDA -> {
                d.drawCircle(e.copy(alpha = 0.8f), r * 1.23f, c, style = Stroke(r * 0.022f))
                d.rotate(-t * 720f, c) {
                    repeat(3) { i -> kerlip(titik(i * 120f, 1.23f), r * 0.10f, a) }
                }
            }
            Cincin.SEGMEN -> d.rotate(-t * 720f, c) {
                val jari = r * 1.25f
                repeat(8) { i ->
                    d.drawArc(
                        color = gaya.warna[i % gaya.warna.size],
                        startAngle = i * 45f,
                        sweepAngle = 16f + 12f * (0.5f + 0.5f * ayun(8, i * 0.125f)),
                        useCenter = false,
                        topLeft = Offset(c.x - jari, c.y - jari),
                        size = Size(jari * 2f, jari * 2f),
                        style = Stroke(r * 0.065f, cap = StrokeCap.Round),
                    )
                }
            }
            Cincin.GELOMBANG -> repeat(3) { i ->
                val p = fase(4, i / 3f)
                d.drawCircle(
                    gaya.warna[i % 3].copy(alpha = 0.85f * (1f - p)),
                    r * (1.10f + 0.40f * p),
                    c,
                    style = Stroke(r * 0.055f * (1f - p) + 1f),
                )
            }
            Cincin.BUNGA -> listOf(-142f, -112f, 38f, 66f).forEachIndexed { k, s ->
                val pusat = titik(s, 1.13f)
                val besar = r * (if (k % 2 == 0) 0.22f else 0.15f) * (1f + 0.08f * ayun(4, k * 0.25f))
                repeat(5) { i ->
                    val rad = (i * 72f + t * 360f) * PI.toFloat() / 180f
                    kelopak(pusat, Offset(pusat.x + besar * cos(rad), pusat.y + besar * sin(rad)), besar * 0.55f, gaya.warna[k % 2])
                }
                d.drawCircle(Color(0xFFFEF08A), besar * 0.22f, pusat)
            }
            Cincin.LAUREL -> listOf(-1f, 1f).forEach { sisi ->
                repeat(6) { i ->
                    val s = 90f - sisi * (12f + i * 22f)
                    val goyang = ayun(4, i * 0.08f) * 4f
                    kelopak(titik(s, 1.10f), titik(s - sisi * (16f + goyang), 1.36f), r * 0.085f, if (i % 2 == 0) b else a)
                }
            }
            Cincin.POLOS, Cincin.API, Cincin.DURI -> Unit
        }
    }

    private fun atas() {
        val apung = ayun(4) * 0.045f
        when (gaya.atas) {
            Atas.HALO -> {
                val emas = Color(0xFFFDE68A)
                fun cincinMalaikat(warna: Color, tebal: Float) = d.drawOval(
                    color = warna,
                    topLeft = xy(-0.60f, -1.58f + apung),
                    size = Size(r * 1.20f, r * 0.34f),
                    style = Stroke(r * tebal),
                )
                cincinMalaikat(emas.copy(alpha = 0.30f), 0.20f)
                cincinMalaikat(emas, 0.085f)
                cincinMalaikat(Color.White, 0.028f)
                val s = t * 1440f * PI.toFloat() / 180f
                kerlip(xy(0.60f * cos(s), -1.41f + apung + 0.17f * sin(s)), r * 0.13f, Color.White)
            }
            Atas.MAHKOTA -> {
                val isi = Brush.verticalGradient(
                    listOf(Color(0xFFFEF9C3), Color(0xFFFBBF24), Color(0xFFB45309)),
                    startY = c.y - r * 1.6f,
                    endY = c.y - r * 1.0f,
                )
                val y = apung
                val p = listOf(
                    xy(-0.46f, -1.04f + y), xy(-0.56f, -1.46f + y), xy(-0.24f, -1.27f + y),
                    xy(0f, -1.62f + y), xy(0.24f, -1.27f + y), xy(0.56f, -1.46f + y),
                    xy(0.46f, -1.04f + y),
                )
                val path = Path()
                path.moveTo(p[0].x, p[0].y)
                p.drop(1).forEach { path.lineTo(it.x, it.y) }
                path.close()
                d.drawPath(path, isi)
                d.drawPath(path, Color.White.copy(alpha = 0.8f), style = Stroke(r * 0.022f))
                d.drawCircle(e, r * 0.075f, xy(0f, -1.22f + y))
                d.drawCircle(Color.White, r * 0.025f, xy(-0.02f, -1.24f + y))
                listOf(p[1], p[3], p[5]).forEachIndexed { i, o ->
                    kerlip(o, r * 0.14f * (0.5f + 0.5f * ayun(6, i * 0.33f)), Color.White)
                }
            }
            Atas.TANDUK -> listOf(-1f, 1f).forEach { sisi ->
                kelopak(titik(-90f + sisi * 42f, 0.98f), titik(-90f + sisi * 24f, 1.56f), r * 0.19f, b)
                kelopak(titik(-90f + sisi * 40f, 1.04f), titik(-90f + sisi * 25f, 1.48f), r * 0.075f, e)
                d.drawCircle(e.copy(alpha = 0.5f + 0.4f * ayun(6)), r * 0.055f, titik(-90f + sisi * 24f, 1.56f))
            }
            Atas.KUCING -> listOf(-1f, 1f).forEach { sisi ->
                val s = -90f + sisi * 40f
                val kedut = ayun(2) * 3f * sisi
                poligon(a, listOf(titik(s - 21f, 1.04f), titik(s + kedut, 1.52f), titik(s + 21f, 1.04f)))
                poligon(Color.White.copy(alpha = 0.75f), listOf(titik(s - 10f, 1.10f), titik(s + kedut, 1.38f), titik(s + 10f, 1.10f)))
            }
            Atas.TANPA -> Unit
        }
    }

    private fun partikel() {
        when (gaya.partikel) {
            Partikel.KERLIP -> repeat(7) { i ->
                val nyala = ayun(4, i * 0.143f).coerceAtLeast(0f)
                kerlip(titik(i * 51.4f + 12f, 1.24f + (i % 3) * 0.09f), r * 0.17f * nyala, if (i % 2 == 0) Color.White else a)
            }
            Partikel.KOMET -> listOf(0f, 180f).forEachIndexed { k, mulai ->
                repeat(9) { i ->
                    val s = t * 1080f + mulai - i * 7f
                    d.drawCircle(
                        gaya.warna[k * 2].copy(alpha = 1f - i * 0.11f),
                        r * (0.095f - i * 0.009f),
                        titik(s, 1.31f),
                    )
                }
                d.drawCircle(Color.White, r * 0.045f, titik(t * 1080f + mulai, 1.31f))
            }
            // Naik: bara, gelembung, dan hati.
            Partikel.BARA, Partikel.GELEMBUNG, Partikel.HATI -> repeat(9) { i ->
                val p = fase(3, i * 0.111f)
                val sisi = if (i % 2 == 0) 1f else -1f
                val x = sisi * (0.55f + (i % 4) * 0.24f) + 0.10f * ayun(6, i * 0.2f)
                val pos = xy(x, 1.15f - 2.4f * p)
                val pudar = sin(PI.toFloat() * p).coerceIn(0f, 1f)
                val warna = gaya.warna[i % 3].copy(alpha = pudar)
                val besar = r * (0.045f + (i % 3) * 0.022f)
                when (gaya.partikel) {
                    Partikel.HATI -> hati(pos, besar * 1.25f, warna)
                    Partikel.GELEMBUNG -> {
                        d.drawCircle(warna.copy(alpha = pudar * 0.35f), besar * 1.4f, pos)
                        d.drawCircle(warna, besar * 1.4f, pos, style = Stroke(r * 0.022f))
                        d.drawCircle(Color.White.copy(alpha = pudar), besar * 0.35f, Offset(pos.x - besar * 0.4f, pos.y - besar * 0.4f))
                    }
                    else -> {
                        d.drawCircle(warna.copy(alpha = pudar * 0.35f), besar * 1.8f, pos)
                        d.drawCircle(warna, besar * 0.8f, pos)
                    }
                }
            }
            // Gugur: kelopak dan daun.
            Partikel.KELOPAK, Partikel.DAUN -> repeat(8) { i ->
                val p = fase(2, i * 0.125f)
                val sisi = if (i % 2 == 0) 1f else -1f
                val x = sisi * (0.6f + (i % 3) * 0.3f) + 0.18f * ayun(4, i * 0.17f)
                val pos = xy(x, -1.35f + 2.6f * p)
                val pudar = sin(PI.toFloat() * p).coerceIn(0f, 1f)
                val rad = (t * 1440f + i * 45f) * PI.toFloat() / 180f
                val panjang = r * 0.12f
                val geser = Offset(panjang * cos(rad), panjang * sin(rad))
                kelopak(pos - geser, pos + geser, r * 0.075f, gaya.warna[i % 2].copy(alpha = pudar))
            }
            Partikel.PETIR -> repeat(4) { i ->
                // Menyambar sebentar secara bergantian.
                val p = fase(6, i * 0.25f)
                if (p < 0.35f) {
                    val s = i * 90f + 45f
                    val warna = a.copy(alpha = 1f - p * 2f)
                    poligon(
                        warna,
                        listOf(titik(s - 4f, 1.62f), titik(s - 15f, 1.28f), titik(s - 3f, 1.31f),
                        titik(s + 2f, 1.06f), titik(s + 11f, 1.38f), titik(s, 1.35f))
                    )
                }
            }
            Partikel.KRISTAL -> repeat(6) { i ->
                val s = i * 60f + t * 360f
                val jarak = 1.34f + 0.07f * ayun(4, i * 0.17f)
                poligon(
                    gaya.warna[i % 3].copy(alpha = 0.95f),
                    listOf(titik(s, jarak - 0.14f), titik(s - 4.5f, jarak), titik(s, jarak + 0.14f), titik(s + 4.5f, jarak))
                )
                poligon(Color.White.copy(alpha = 0.7f), listOf(titik(s, jarak - 0.14f), titik(s - 4.5f, jarak), titik(s, jarak + 0.14f)))
            }
        }
    }
}

/**
 * Foto profil dengan bingkai bergaya.
 *
 * Bingkai digambar **di luar** area foto, jadi wajah tidak tertutup. [animasi] dimatikan di
 * daftar pemilih supaya puluhan pratinjau tidak berjalan sekaligus.
 */
@Composable
fun BingkaiAvatar(
    frameStyle: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    animasi: Boolean = true,
    content: @Composable () -> Unit,
) {
    val gaya = remember(frameStyle) { bingkaiAvatarAktif(frameStyle) }
    if (gaya == null) {
        Box(modifier.size(size), contentAlignment = Alignment.Center) { content() }
        return
    }
    // Waktu dibaca di dalam Canvas saja, jadi tiap frame hanya menggambar ulang (tanpa recompose).
    val waktu: State<Float> = if (animasi) {
        rememberInfiniteTransition(label = "bingkaiAvatar").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SIKLUS_MS, easing = LinearEasing)),
            label = "waktuBingkai",
        )
    } else {
        rememberUpdatedState(0.06f)
    }
    // Bunyi kibasan sayap Imortal, di mana pun bingkainya tampil. Siapa yang boleh berbunyi (satu saja,
    // yang terlihat, volume menurut ukuran) diputuskan oleh [KoordinatorKepak].
    val bersuara = animasi && gaya.tingkatEfek == 2 && !sayapDisembunyikan(frameStyle)
    val kunciSuara = remember { Any() }
    if (bersuara) {
        val context = LocalContext.current
        val ukuranDp = size.value
        DisposableEffect(kunciSuara) {
            val siklus = pemilikSiklus(context)?.lifecycle
            KoordinatorKepak.daftarkan(kunciSuara, context, ukuranDp)
            KoordinatorKepak.setAktif(kunciSuara, siklus?.currentState?.isAtLeast(Lifecycle.State.RESUMED) ?: true)
            val pengamat = LifecycleEventObserver { _, e ->
                when (e) {
                    Lifecycle.Event.ON_RESUME -> KoordinatorKepak.setAktif(kunciSuara, true)
                    Lifecycle.Event.ON_PAUSE -> KoordinatorKepak.setAktif(kunciSuara, false)
                    else -> Unit
                }
            }
            siklus?.addObserver(pengamat)
            onDispose {
                siklus?.removeObserver(pengamat)
                KoordinatorKepak.lepas(kunciSuara)
            }
        }
        LaunchedEffect(kunciSuara) {
            // Sayap mengepak 5× per siklus (lihat ayun(5) di sayapAbadi): lapor tiap kepakan baru.
            snapshotFlow { (waktu.value * 5f).toInt() }
                .distinctUntilChanged()
                .collect { KoordinatorKepak.kepak(kunciSuara) }
        }
    }
    val penanda = if (bersuara) {
        Modifier.onGloballyPositioned { KoordinatorKepak.perbarui(kunciSuara, size.value, it) }
    } else {
        Modifier
    }
    Box(modifier.size(size * FAKTOR_BINGKAI).then(penanda), contentAlignment = Alignment.Center) {
        // Aura, sayap, dan cincin digambar dulu; foto di atasnya menutup pangkal ornamen.
        Canvas(Modifier.matchParentSize()) {
            // Radius diambil dari ukuran FOTO, bukan dari kotak kanvas: wadah yang lebih sempit
            // (podium, peta Afinitas) dulu mengecilkan cincin sehingga foto menimpa bingkai.
            val rFoto = minOf(size.toPx(), this.size.minDimension) / 2f
            Pelukis(this, gaya, rFoto, waktu.value, sayapDisembunyikan(frameStyle)).gambar()
        }
        Box(Modifier.size(size), contentAlignment = Alignment.Center) { content() }
    }
}
