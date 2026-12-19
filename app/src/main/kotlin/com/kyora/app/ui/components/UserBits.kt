package com.kyora.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.data.CommentAuthor
import com.kyora.app.data.KyoraUser
import com.kyora.app.data.UserRole
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraAdminBadge
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground

/**
 * Avatar pengguna.
 *
 * Kalau foto profil Google tidak tersedia (atau gagal dimuat), huruf pertama namanya dipakai
 * sebagai ganti — jadi tidak pernah muncul kotak kosong.
 */
@Composable
fun UserAvatar(
    avatarUrl: String?,
    name: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
    frameStyle: String? = null,
    /** Id pemilik foto; dipakai untuk menentukan apakah GIF Google boleh bergerak (Premium). */
    userId: String = "",
    /** `false` = bingkai digambar diam (untuk daftar panjang). */
    animasi: Boolean = true,
) {
    // Foto profil Google bisa berupa GIF beranimasi. Hanya Premium/admin/Developer yang boleh
    // menampilkannya bergerak; yang lain selalu mendapat bingkai pertamanya (gambar diam).
    val bolehGerak = bolehGifAvatar(userId)
    val urlTampil = remember(avatarUrl, bolehGerak) {
        if (avatarUrl.isNullOrBlank() || bolehGerak) avatarUrl else urlAvatarStatis(avatarUrl)
    }
    BingkaiAvatar(frameStyle = frameStyle, size = size, modifier = modifier, animasi = animasi) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(KyoraCard),
            contentAlignment = Alignment.Center,
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = urlTampil,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size).clip(CircleShape),
                )
            } else {
                Text(
                    text = name.trim().firstOrNull()?.uppercase() ?: "?",
                    color = KyoraForeground,
                    fontSize = (size.value * 0.4f).sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun UserAvatar(user: KyoraUser, size: Dp = 40.dp, modifier: Modifier = Modifier) =
    UserAvatar(
        user.avatarUrl,
        user.displayName,
        size,
        modifier,
        kodeBingkaiUntuk(user.id, user.avatarFrame),
        user.id,
    )

@Composable
fun UserAvatar(author: CommentAuthor, size: Dp = 40.dp, modifier: Modifier = Modifier) =
    UserAvatar(
        author.avatarUrl,
        author.name,
        size,
        modifier,
        kodeBingkaiUntuk(author.id, author.avatarFrame),
        author.id,
    )

/** Premium/admin/Developer boleh menampilkan foto GIF (mis. foto Google beranimasi). */
@Composable
fun bolehGifAvatar(userId: String): Boolean {
    if (userId.isBlank()) return false
    val repo = com.kyora.app.KyoraApplication.repo
    if (repo.currentUser?.id == userId) return repo.punyaAksesPremium()
    val c = com.kyora.app.data.ProfilLencana[userId] ?: return false
    return c.developer || c.role == UserRole.ADMIN || adalahTagPremium(c.tag)
}

/**
 * Ubah alamat foto Google menjadi versi **gambar diam** (JPEG, bingkai pertama) dengan
 * menambahkan opsi `-rj`. Alamat lain dibiarkan apa adanya.
 */
fun urlAvatarStatis(url: String): String {
    if (!url.contains("googleusercontent.com")) return url
    val akhir = url.substringAfterLast('/')
    val idx = akhir.indexOf('=')
    if (idx < 0) return "$url=s256-c-rj"
    if (akhir.substring(idx).contains("-rj")) return url
    return url + "-rj"
}

/** Lencana **admin**: perisai bergradien biru dengan bintang putih. */
@Composable
fun AdminBadge(size: Dp = 16.dp, modifier: Modifier = Modifier) {
    Lambang(
        ikon = BadgeIcons.Perisai,
        warna = listOf(Color(0xFF67E8F9), KyoraAdminBadge, Color(0xFF4338CA)),
        keterangan = "Admin",
        size = size,
        modifier = modifier,
    )
}

/**
 * Lencana **Developer**: medali bersegi bergradien berisi mahkota. Warnanya mengikuti gaya pita
 * ([gaya]) yang dipilih Developer, jadi lencana dan pita selalu serasi.
 */
@Composable
fun DevBadge(
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
    gayaBingkai: BingkaiTagDev? = null,
    gaya: String = "",
) {
    val pilihan = gayaTagDev(gaya)
    val utama = if (gaya.isBlank()) Color(0xFFF59E0B) else pilihan.warna.warna
    val kedua = if (gaya.isBlank()) Color(0xFFDB2777) else warnaPasangan(utama, pilihan.tema)
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        val tint = if (gaya.isBlank()) WarnaCentangBiru else warnaCentangDariGaya(gaya)
        if (tint != null) {
            Icon(KyoraIcons.Verified, contentDescription = "Terverifikasi", tint = tint, modifier = Modifier.size(size))
        }
    }
}

/**
 * Medali peran **datar**: satu lingkaran berwarna aksen dengan ikon putih. Tanpa pendar, sinar
 * berputar, sayap, atau animasi — cukup untuk menandai peran dan tetap jelas di ukuran kecil.
 */
@Composable
private fun Lambang(
    ikon: ImageVector,
    warna: List<Color>,
    keterangan: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    // Logo medali dihapus: semua peran kini tampil sebagai centang biru sederhana.
    Icon(
        imageVector = KyoraIcons.Verified,
        contentDescription = keterangan,
        tint = WarnaCentangBiru,
        modifier = modifier.size(size),
    )
}

/**
 * Gaya teks **rapat** untuk nama / #id / level: tanpa padding font bawaan dan tinggi baris pas
 * ukuran huruf, supaya tumpukan identitas (nama, id, level, badge) tidak berjarak lebar.
 */
fun gayaTeksRapat(fontSize: Float): androidx.compose.ui.text.TextStyle = androidx.compose.ui.text.TextStyle(
    lineHeight = (fontSize * 1.15f).sp,
    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
        alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
        trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
    ),
)

/** Tag yang diberikan server ke pemegang Premium aktif. */
const val TAG_PREMIUM = "PREMIUM"

fun adalahTagPremium(tag: String?): Boolean = tag.orEmpty().trim().equals(TAG_PREMIUM, ignoreCase = true)

/** Warna centang biru verifikasi. */
val WarnaCentangBiru = Color(0xFF1D9BF0)

/**
 * Apakah pengguna ini mendapat **centang biru** (Developer atau Admin berlabel). Logikanya sama
 * dengan [LencanaPeran] supaya centang dan pita selalu konsisten.
 */
@Composable
fun warnaCentang(
    isOwner: Boolean,
    role: UserRole,
    tag: String = "",
    devTagStyle: String = "",
    adminTagStyle: String = "",
    userId: String = "",
): Color? {
    val catatan = com.kyora.app.data.ProfilLencana[userId]
    val t = catatan?.tag ?: tag
    val gayaAdmin = catatan?.adminTagStyle?.ifBlank { null } ?: adminTagStyle
    val gayaDev = catatan?.devTagStyle?.ifBlank { null } ?: devTagStyle
    val developer = isOwner || catatan?.developer == true || t.trim().equals("developer", ignoreCase = true)
    // Semua admin selalu bercentang (dulu hanya admin yang punya label/gaya → banyak admin tanpa centang).
    val moderator = (catatan?.role ?: role) == UserRole.ADMIN
    val admin = moderator || adalahTagPremium(t)
    if (!developer && !admin) return null
    // Premium biasa: centang selalu biru. Warna custom hanya untuk Developer & Moderator.
    if (!developer && !moderator) return WarnaCentangBiru
    val gaya = if (developer) gayaDev else gayaAdmin
    return if (gaya.isBlank()) WarnaCentangBiru else warnaCentangDariGaya(gaya)
}

/** Nama + centang biru di sampingnya (bila terverifikasi). Nama dipotong `…` bila panjang. */
@Composable
fun NamaBercentang(
    name: String,
    /** Warna centang; `null` = tanpa centang. */
    centang: Color?,
    color: Color = KyoraForeground,
    fontSize: Float = 12f,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = name,
            color = color,
            fontSize = fontSize.sp,
            fontWeight = fontWeight,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = gayaTeksRapat(fontSize),
            modifier = Modifier.weight(1f, fill = false),
        )
        if (centang != null) {
            Spacer(Modifier.width(3.dp))
            Icon(
                KyoraIcons.Verified,
                contentDescription = "Terverifikasi",
                tint = centang,
                modifier = Modifier.size((fontSize + 2.5f).dp),
            )
        }
    }
}

/**
 * Lencana peran lengkap (medali + pita) yang **sama persis di semua layar**: chat, komentar,
 * beranda, profil, dan daftar percakapan. Dipanggil di dalam `Row`, di sebelah nama.
 *
 * Developer = pemilik asli atau berlabel "Developer". Label tanpa peran tampil sebagai pita netral.
 *
 * Pemegang top 1–3 Leaderboard juga mendapat **tag peringkat** (TOP LEVEL/TOP DONATUR) di samping
 * pita perannya — gayanya mengikuti posisi terbaru di papan, dan hanya SATU tag yang dipakai
 * (papan Donatur menang bila dobel). Bila [userId] diisi, peringkat dibaca dari catatan lencana
 * yang sudah disamakan antar layar — termasuk peringkat 0, supaya tag/bingkai peringkat langsung
 * hilang begitu pemiliknya keluar dari top 3.
 *
 * [hanyaPeringkat] dipakai di permukaan Leaderboard: di sana hanya badge peringkat yang boleh
 * tampil, bukan lencana peran Developer/Admin.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LencanaPeran(
    isOwner: Boolean,
    role: UserRole,
    tag: String = "",
    devTagStyle: String = "",
    adminTagStyle: String = "",
    fontSize: Float = 10f,
    denganMedali: Boolean = false,
    /** Id pengguna; bila diisi, data lencana disamakan di semua layar. */
    userId: String = "",
    /** Jarak di kiri lencana; `0.dp` bila lencana berdiri di barisnya sendiri. */
    jarakAwal: Dp = 4.dp,
    /** Peringkat Leaderboard Level (1..3); diabaikan bila [userId] punya catatan lengkap. */
    levelRank: Int = 0,
    /** Peringkat Leaderboard Donatur (1..3); diabaikan bila [userId] punya catatan lengkap. */
    donorRank: Int = 0,
    /** Peringkat Leaderboard Giveaway (1..3); diabaikan bila [userId] punya catatan lengkap. */
    giveawayRank: Int = 0,
    /** `true` = hanya tag peringkat Leaderboard yang digambar (tanpa lencana Developer/Admin). */
    hanyaPeringkat: Boolean = false,
    /**
     * `true` = badge rata kanan (gelembung milik sendiri). Bila badge terlalu banyak untuk satu
     * baris, sisanya turun ke baris berikutnya dan mengikuti sisi ini.
     */
    rataKanan: Boolean = false,
    /** `true` = badge rata tengah (halaman profil). Dua baris, masing-masing di tengah. */
    rataTengah: Boolean = false,
    /** `true` = tampilkan lengkap (Moderator/Admin + Top LB + Clan), khusus di halaman Profil. */
    tampilkanSemuaLencana: Boolean = false,
    /** Lencana tambahan di baris utama (mis. peran clan atau LevelChip di halaman Profil). */
    lencanaTambahan: (@Composable () -> Unit)? = null,
    /**
     * Bila diisi, semua badge utama (pita peran, badge clan) digambar setinggi ini supaya rata.
     * Pemanggil menyamakan sendiri [lencanaTambahan] (mis. LevelChip) ke tinggi yang sama.
     */
    tinggiSeragam: Dp? = null,
    /** Lencana tambahan kedua yang ikut membungkus mandiri di dalam FlowRow (mis. LevelChip setelah peran clan). */
    lencanaKedua: (@Composable () -> Unit)? = null,
) {
    val ukuran = fontSize.coerceAtLeast(9.5f)
    val catatan = com.kyora.app.data.ProfilLencana[userId]
    @Suppress("NAME_SHADOWING")
    val tag = catatan?.tag ?: tag
    @Suppress("NAME_SHADOWING")
    val devTagStyle = catatan?.devTagStyle?.ifBlank { null } ?: devTagStyle
    @Suppress("NAME_SHADOWING")
    val adminTagStyle = catatan?.adminTagStyle?.ifBlank { null } ?: adminTagStyle
    val levelRankEfektif = catatan?.levelRank ?: levelRank
    val giveawayRankEfektif = catatan?.giveawayRank ?: giveawayRank
    val developer = !hanyaPeringkat && (
        isOwner || catatan?.developer == true ||
            tag.trim().equals("developer", ignoreCase = true)
        )
    val admin = tampilkanSemuaLencana && !hanyaPeringkat &&
        ((catatan?.role ?: role) == UserRole.ADMIN && (tag.isNotBlank() || adminTagStyle.isNotBlank()))
    val tagTampil = tampilkanSemuaLencana && !hanyaPeringkat && tag.isNotBlank() && !adalahTagPremium(tag)
    val peranTampil = developer || admin
    val tagPeringkatSemua = if (tampilkanSemuaLencana) daftarTagPeringkat(levelRankEfektif, giveawayRankEfektif) else emptyList()
    val lencanaClan = if (hanyaPeringkat) null else com.kyora.app.data.LencanaClanStore[userId]
    if (!peranTampil && !tagTampil && tagPeringkatSemua.isEmpty() && lencanaClan == null && lencanaTambahan == null && lencanaKedua == null) return

    val susunan = when {
        rataTengah -> Alignment.CenterHorizontally
        rataKanan -> Alignment.End
        else -> Alignment.Start
    }
    val susunanBaris = when {
        rataTengah -> Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        rataKanan -> Arrangement.spacedBy(5.dp, Alignment.End)
        else -> Arrangement.spacedBy(5.dp, Alignment.Start)
    }
    Column(
        modifier = Modifier.padding(start = jarakAwal),
        horizontalAlignment = susunan,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (peranTampil || tagTampil || lencanaClan != null || lencanaTambahan != null || lencanaKedua != null) {
            FlowRow(
                horizontalArrangement = susunanBaris,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (peranTampil || tagTampil) {
                    if (peranTampil && denganMedali) {
                        Box(Modifier.align(Alignment.CenterVertically)) {
                            if (developer) DevBadge(size = (ukuran + 3f).dp, gaya = devTagStyle)
                            else AdminBadge(size = (ukuran + 3f).dp)
                        }
                    }
                    val gaya = when {
                        developer -> devTagStyle.ifBlank { "amber.kapsul.none" }
                        admin -> adminTagStyle.ifBlank { "azure.kapsul.none" }
                        else -> "slate.kapsul.none"
                    }
                    Box(Modifier.align(Alignment.CenterVertically)) {
                        TagDevBanner(
                            style = gayaTagDev(gaya),
                            teks = tag.ifBlank { if (developer) "DEVELOPER" else "ADMIN" }.uppercase(),
                            fontSize = tinggiSeragam?.let { it.value * 0.5f } ?: ukuran,
                            tingkat = if (developer) TingkatTagDev.DEVELOPER else TingkatTagDev.ADMIN,
                            modifier = if (tinggiSeragam != null) Modifier.height(tinggiSeragam) else Modifier,
                        )
                    }
                }
                if (lencanaClan != null) {
                    Box(Modifier.align(Alignment.CenterVertically)) {
                        com.kyora.app.ui.screens.LencanaClanChip(lencanaClan, fontSize = ukuran, tinggiPaksa = tinggiSeragam?.let { it / 0.8f })
                    }
                }
                if (lencanaTambahan != null) {
                    Box(Modifier.align(Alignment.CenterVertically)) { lencanaTambahan.invoke() }
                }
                if (lencanaKedua != null) {
                    Box(Modifier.align(Alignment.CenterVertically)) { lencanaKedua.invoke() }
                }
            }
        }
        if (tagPeringkatSemua.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = susunanBaris,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TagPeringkatSemua(levelRank = levelRankEfektif, giveawayRank = giveawayRankEfektif, fontSize = ukuran)
            }
        }
    }
}

/**
 * Bingkai tambahan di sekeliling centang Developer. Semua gaya sekarang memakai satu bahasa
 * visual yang sama: **cincin tipis statis** berwarna aksen. Efek orbit/aurora/nyala yang dulu
 * ada dihapus supaya lencana tidak terlihat berlebihan; pilihan gaya tetap dikenali agar kode
 * tersimpan milik pengguna tidak hilang.
 */
@Composable
fun DevBadgeFrame(
    gaya: BingkaiTagDev,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
    warna: Color = KyoraAdminBadge,
) {
    if (gaya == BingkaiTagDev.BAWAAN) return
    Box(
        modifier
            .size(size * 1.15f)
            .drawBehind {
                drawCircle(
                    warna.copy(alpha = 0.55f),
                    radius = this.size.minDimension / 2f * 0.92f,
                    style = Stroke(1.dp.toPx()),
                )
            },
    )
}

/**
 * Chip **DEVELOPER** berupa pita bergaya (lihat [GayaTagDev]).
 *
 * Bentuk dan warnanya mengikuti gaya yang dipilih Developer di pengaturan profil, jadi tag ini
 * tampil sama di komentar maupun obrolan. `denganLencana = false` dipakai saat centang birunya
 * sudah tampil di sebelah nama, supaya tidak muncul dua kali dalam satu baris.
 */
@Composable
fun DevRoleChip(
    fontSize: Float = 8.5f,
    modifier: Modifier = Modifier,
    gaya: String = "",
    denganLencana: Boolean = true,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (denganLencana) {
            DevBadge(size = (fontSize + 2.5f).dp, gaya = gaya)
            Spacer(Modifier.width(5.dp))
        }
        TagDevBanner(style = gayaTagDev(gaya), fontSize = fontSize)
    }
}

/**
 * **ID publik** pengguna (1–9 digit), ditulis polos sebagai `#id` tanpa pil atau tema.
 *
 * ID ini bukan data sensitif — justru dipakai orang untuk menyebut/mencari akun.
 */
@Composable
fun KyoraIdChip(id: String, modifier: Modifier = Modifier, fontSize: Float = 8f) {
    if (id.isBlank()) return
    Text(
        "#$id",
        color = KyoraMutedForeground,
        fontSize = (fontSize + 1.5f).sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        style = gayaTeksRapat(fontSize + 1.5f),
        modifier = modifier,
    )
}

/**
 * Satu baris ringkas **#id · level · title**; otomatis turun baris hanya bila tidak muat.
 * Dipakai di chat, daftar percakapan, komentar, dan Leaderboard supaya susunannya sama.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarisBadge(
    publicId: String,
    modifier: Modifier = Modifier,
    /** `true` = rata kanan (gelembung milik sendiri). */
    rataKanan: Boolean = false,
    level: @Composable () -> Unit = {},
    lencana: @Composable () -> Unit = {},
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier.padding(top = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, if (rataKanan) Alignment.End else Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(1.5.dp),
    ) {
        if (publicId.isNotBlank()) {
            Box(Modifier.align(Alignment.CenterVertically)) { KyoraIdChip(publicId, fontSize = 9f) }
        }
        // Urutan seragam di semua layar: lencana (tag peran + clan) dulu, baru level.
        Box(Modifier.align(Alignment.CenterVertically)) { lencana() }
        Box(Modifier.align(Alignment.CenterVertically)) { level() }
    }
}

/** Nama pengguna + centang biru bila (dan hanya bila) admin. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserNameWithRole(
    name: String,
    role: UserRole,
    fontSize: Float = 12f,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    /** Label dari Developer, mis. "Moderator". Kosong = tanpa label. */
    tag: String = "",
    /**
     * `true` hanya untuk **pemilik asli** (gxyenndev@gmail.com). Member yang diberi akses panel
     * tidak pernah memakai lencana ini - mereka tampil sebagai admin/member biasa.
     */
    isOwner: Boolean = false,
    /** Gaya pita tag DEVELOPER milik pengguna ini (dipilih Developer di pengaturan profil). */
    devTagStyle: String = "",
    /** Gaya pita tag ADMIN milik pengguna ini (diatur pemilik di panel). */
    adminTagStyle: String = "",
    /** ID publik singkat yang ditampilkan di samping nama. */
    publicId: String = "",
    /** Id akun, untuk menampilkan level dan menyamakan lencana/peringkat antar layar. */
    userId: String = "",
    /** Peringkat Leaderboard dari payload baris ini (dipakai bila belum ada catatan lencana). */
    levelRank: Int = 0,
    donorRank: Int = 0,
    giveawayRank: Int = 0,
) {
    // Menurun seperti di dalam chat: nama / #id / level / badge, rapat.
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
        NamaBercentang(
            name = name,
            centang = warnaCentang(isOwner, role, tag, devTagStyle, adminTagStyle, userId),
            fontSize = fontSize,
        )
        if (publicId.isNotBlank()) {
            KyoraIdChip(publicId, fontSize = (fontSize * 0.62f).coerceAtLeast(9f))
        }
        LencanaPeran(
            isOwner = isOwner,
            role = role,
            tag = tag,
            devTagStyle = devTagStyle,
            adminTagStyle = adminTagStyle,
            fontSize = (fontSize - 3.5f).coerceAtLeast(10f),
            jarakAwal = 0.dp,
            userId = userId,
            levelRank = levelRank,
            donorRank = donorRank,
            giveawayRank = giveawayRank,
            // Level selalu setelah badge clan.
            lencanaTambahan = if (userId.isNotBlank()) {
                { LevelChip(userId, fontSize = (fontSize * 0.74f).coerceAtLeast(10f)) }
            } else null,
        )
    }
}

