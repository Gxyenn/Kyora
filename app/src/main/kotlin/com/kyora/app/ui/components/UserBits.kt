package com.kyora.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraVioletDeep
import com.kyora.app.ui.theme.KyoraVioletSoft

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
) {
    BingkaiAvatar(frameStyle = frameStyle, size = size, modifier = modifier) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(KyoraCard),
            contentAlignment = Alignment.Center,
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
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
        // Bingkai peringkat menang atas bingkai pilihan sendiri selama pemiliknya di top 3;
        // bingkai pilihan tidak hilang, hanya digantikan sementara (tidak pernah bertumpuk).
        kodeBingkaiEfektif(user.avatarFrame, user.levelRank, user.donorRank),
    )

@Composable
fun UserAvatar(author: CommentAuthor, size: Dp = 40.dp, modifier: Modifier = Modifier) =
    UserAvatar(
        author.avatarUrl,
        author.name,
        size,
        modifier,
        kodeBingkaiEfektif(author.avatarFrame, author.levelRank, author.donorRank),
    )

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
        Lambang(
            ikon = BadgeIcons.Mahkota,
            warna = listOf(lerp(utama, Color.White, 0.35f), utama, kedua),
            keterangan = "Developer",
            size = size,
        )
        val bingkai = gayaBingkai ?: pilihan.bingkai
        if (bingkai != null && bingkai != BingkaiTagDev.BAWAAN) {
            DevBadgeFrame(gaya = bingkai, size = size, modifier = Modifier.matchParentSize(), warna = lerp(utama, Color.White, 0.25f))
        }
    }
}

/**
 * Medali peran beranimasi: pendar berdenyut, sinar berputar, sayap yang mengepak, cincin gradien
 * berputar, dan kerlip. Dipakai kedua lencana peran; ornamennya boleh melewati kotak [size].
 */
@Composable
private fun Lambang(
    ikon: ImageVector,
    warna: List<Color>,
    keterangan: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val waktu = waktuLencana()
    Box(
        modifier
            .size(size * 1.3f)
            .drawBehind {
                val t = waktu.value
                val dua = 2f * PI.toFloat()
                val r = this.size.minDimension / 2f
                val c = center
                val napas = 0.5f + 0.5f * sin(dua * t * 3f)
                fun titik(derajat: Float, jarak: Float): Offset {
                    val rad = derajat * PI.toFloat() / 180f
                    return Offset(c.x + r * jarak * cos(rad), c.y + r * jarak * sin(rad))
                }
                // Pendar.
                drawCircle(
                    Brush.radialGradient(
                        listOf(warna[1].copy(alpha = 0.45f + 0.35f * napas), Color.Transparent),
                        center = c,
                        radius = r * 1.45f,
                    ),
                    r * 1.45f,
                    c,
                )
                // Sinar berputar.
                repeat(8) { i ->
                    val s = i * 45f + t * 360f
                    val ujung = if (i % 2 == 0) 1.28f else 1.08f
                    drawPath(jalurBulu(titik(s, 0.6f), titik(s, ujung), r * 0.13f), warna[0].copy(alpha = 0.85f))
                }
                // Sayap kecil di kiri dan kanan.
                val kepak = sin(dua * t * 5f) * 9f
                listOf(1f, -1f).forEach { sisi ->
                    repeat(3) { i ->
                        val s = -32f + i * 24f + kepak * (1f - i * 0.3f)
                        val sudut = if (sisi > 0f) s else 180f - s
                        drawPath(
                            jalurBulu(titik(sudut, 0.6f), titik(sudut, 1.52f - i * 0.17f), r * 0.17f),
                            if (i == 0) Color.White else warna[0],
                        )
                    }
                }
                // Badan medali + cincin gradien berputar.
                drawCircle(Brush.linearGradient(warna, Offset.Zero, Offset(this.size.width, this.size.height)), r * 0.86f, c)
                rotate(t * 720f, c) {
                    drawCircle(
                        Brush.sweepGradient(listOf(Color.White, warna[1], warna[2], Color.White), c),
                        r * 0.86f,
                        c,
                        style = Stroke(r * 0.17f),
                    )
                }
                drawCircle(Color.White.copy(alpha = 0.30f), r * 0.30f, Offset(c.x - r * 0.24f, c.y - r * 0.34f))
                val nyala = sin(dua * t * 4f).coerceAtLeast(0f)
                kerlipLencana(titik(-48f, 0.98f), r * 0.55f * nyala)
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = keterangan,
            tint = Color.White,
            modifier = Modifier
                .size(size * 0.76f)
                .graphicsLayer {
                    val skala = 1f + 0.10f * sin(2f * PI.toFloat() * waktu.value * 6f)
                    scaleX = skala
                    scaleY = skala
                },
        )
    }
}

/**
 * Lencana peran lengkap (medali + pita) yang **sama persis di semua layar**: chat, komentar,
 * beranda, profil, dan daftar percakapan. Dipanggil di dalam `Row`, di sebelah nama.
 *
 * Developer = pemilik asli atau berlabel "Developer". Label tanpa peran tampil sebagai pita netral.
 *
 * Pemegang top 1–3 Leaderboard juga mendapat **tag peringkat** (JUARA/TOP DONATUR) di samping
 * pita perannya — gayanya mengikuti posisi terbaru di papan, dan hanya SATU tag yang dipakai
 * (papan Donatur menang bila dobel). Bila [userId] diisi, peringkat dibaca dari catatan lencana
 * yang sudah disamakan antar layar.
 */
@Composable
fun LencanaPeran(
    isOwner: Boolean,
    role: UserRole,
    tag: String = "",
    devTagStyle: String = "",
    adminTagStyle: String = "",
    fontSize: Float = 7.5f,
    denganMedali: Boolean = true,
    /** Id pengguna; bila diisi, data lencana disamakan di semua layar. */
    userId: String = "",
    /** Jarak di kiri lencana; `0.dp` bila lencana berdiri di barisnya sendiri. */
    jarakAwal: Dp = 4.dp,
    /** Peringkat Leaderboard Level (1..3); diabaikan bila [userId] punya catatan lengkap. */
    levelRank: Int = 0,
    /** Peringkat Leaderboard Donatur (1..3); diabaikan bila [userId] punya catatan lengkap. */
    donorRank: Int = 0,
) {
    val catatan = com.kyora.app.data.ProfilLencana[userId]
    @Suppress("NAME_SHADOWING")
    val tag = catatan?.tag ?: tag
    @Suppress("NAME_SHADOWING")
    val devTagStyle = catatan?.devTagStyle?.ifBlank { null } ?: devTagStyle
    @Suppress("NAME_SHADOWING")
    val adminTagStyle = catatan?.adminTagStyle?.ifBlank { null } ?: adminTagStyle
    // Peringkat dari catatan yang lengkap menang; sumber tanpa peringkat tidak menghapusnya.
    val levelRankEfektif = catatan?.levelRank?.takeIf { it > 0 } ?: levelRank
    val donorRankEfektif = catatan?.donorRank?.takeIf { it > 0 } ?: donorRank
    val developer = isOwner || catatan?.developer == true ||
        tag.trim().equals("developer", ignoreCase = true)
    val admin = (catatan?.role ?: role) == UserRole.ADMIN
    val tagPeringkatAktif = tagPeringkat(levelRankEfektif, donorRankEfektif)
    if (!developer && !admin && tag.isBlank() && tagPeringkatAktif == null) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(jarakAwal))
        if (denganMedali && (developer || admin)) {
            if (developer) DevBadge(size = (fontSize + 3f).dp, gaya = devTagStyle)
            else AdminBadge(size = (fontSize + 3f).dp)
            Spacer(Modifier.width(4.dp))
        }
        val gaya = when {
            developer -> devTagStyle.ifBlank { "amber.pita.mahkota.senja" }
            admin -> adminTagStyle.ifBlank { "azure.kapsul.perisai" }
            else -> "slate.kapsul.none"
        }
        TagDevBanner(
            style = gayaTagDev(gaya),
            // Teks pita mengikuti TITLE pengguna (mis. "MODERATOR") — label DEVELOPER/ADMIN
            // hanya dipakai bila title-nya kosong, bukan menimpa title yang sudah ada.
            teks = tag.ifBlank { if (developer) "DEVELOPER" else "ADMIN" }.uppercase(),
            fontSize = fontSize,
            megah = developer,
        )
        if (tagPeringkatAktif != null) {
            Spacer(Modifier.width(4.dp))
            TagPeringkat(
                papan = tagPeringkatAktif.first,
                rank = tagPeringkatAktif.second,
                fontSize = fontSize,
            )
        }
    }
}

/**
 * Bingkai tambahan di sekeliling centang Developer — gayanya dipilih Developer sendiri
 * (lihat [BingkaiTagDev]). Semua gaya menggambar efek mengelilingi [DevBadge] tanpa
 * menutupi centangnya, dan hanya menggambar di area transparan di luar ikon.
 */
@Composable
fun DevBadgeFrame(
    gaya: BingkaiTagDev,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
    warna: Color = KyoraAdminBadge,
) {
    val transisi = rememberInfiniteTransition(label = "devFrame")
    val putar by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing)),
        label = "putarFrame",
    )
    val denyut by transisi.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "denyutFrame",
    )
    Box(
        modifier
            .size(size * 1.6f)
            .drawBehind {
                val c = center
                val r = this.size.minDimension / 2f * 1.35f
                when (gaya) {
                    BingkaiTagDev.BAWAAN -> Unit // efek bawaan sudah ada di DevBadge
                    BingkaiTagDev.GLOW -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(warna.copy(alpha = 0.45f * denyut), Color.Transparent),
                                center = c,
                                radius = r,
                            ),
                            radius = r,
                            center = c,
                        )
                    }
                    BingkaiTagDev.CINCIN -> {
                        drawCircle(warna.copy(alpha = 0.85f), r * 0.94f, c, style = Stroke(1.4.dp.toPx()))
                        drawCircle(warna.copy(alpha = 0.35f), r * 0.80f, c, style = Stroke(0.8.dp.toPx()))
                    }
                    BingkaiTagDev.ORBIT -> {
                        // Dua titik kecil mengorbit centang — halus dan terus bergerak.
                        repeat(2) { i ->
                            val sudut = (putar + i * 180f) * (PI / 180f).toFloat()
                            val pos = Offset(c.x + r * 0.92f * cos(sudut), c.y + r * 0.92f * sin(sudut))
                            drawCircle(warna.copy(alpha = 0.9f), 1.6.dp.toPx(), pos)
                        }
                        drawCircle(warna.copy(alpha = 0.22f), r * 0.92f, c, style = Stroke(0.7.dp.toPx()))
                    }
                    BingkaiTagDev.BERLIAN -> {
                        // Delapan segi berlian tipis mengelilingi centang.
                        val path = Path()
                        repeat(8) { i ->
                            val sudut = (i * 45f + putar * 0.2f) * (PI / 180f).toFloat()
                            val px = c.x + r * 0.95f * cos(sudut)
                            val py = c.y + r * 0.95f * sin(sudut)
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        path.close()
                        drawPath(path, warna.copy(alpha = 0.55f), style = Stroke(1.dp.toPx()))
                    }
                    BingkaiTagDev.API -> {
                        // Aura denyut seperti nyala — membesar-mengecil lembut.
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.Transparent, warna.copy(alpha = 0.5f * denyut), Color.Transparent),
                                center = c,
                                radius = r,
                            ),
                            radius = r * (0.9f + 0.1f * denyut),
                            center = c,
                        )
                        drawCircle(warna.copy(alpha = 0.6f * denyut), r * 0.97f, c, style = Stroke(1.dp.toPx()))
                    }
                    BingkaiTagDev.AURORA -> {
                        // Tiga busur aurora berputar keliling centang — khusus Developer Utama.
                        val kotak = Size(r * 1.88f, r * 1.88f)
                        repeat(3) { i ->
                            drawArc(
                                brush = Brush.sweepGradient(
                                    0f to warna.copy(alpha = 0.85f),
                                    0.5f to warna.copy(alpha = 0.08f),
                                    1f to warna.copy(alpha = 0.85f),
                                    center = c,
                                ),
                                startAngle = putar + i * 120f,
                                sweepAngle = 92f,
                                useCenter = false,
                                topLeft = Offset(c.x - r * 0.94f, c.y - r * 0.94f),
                                size = kotak,
                                style = Stroke(1.6.dp.toPx()),
                            )
                        }
                        drawCircle(warna.copy(alpha = 0.25f), r * 0.94f, c, style = Stroke(0.7.dp.toPx()))
                    }
                    BingkaiTagDev.KAISAR -> {
                        // Dua cincin dengan delapan titik emas — gagah, khusus Developer Utama.
                        drawCircle(warna.copy(alpha = 0.85f * denyut), r * 0.97f, c, style = Stroke(1.8.dp.toPx()))
                        drawCircle(warna.copy(alpha = 0.4f), r * 0.82f, c, style = Stroke(0.8.dp.toPx()))
                        repeat(8) { i ->
                            val sudut = (i * 45f + putar * 0.15f) * (PI / 180f).toFloat()
                            val pos = Offset(c.x + r * 0.97f * cos(sudut), c.y + r * 0.97f * sin(sudut))
                            drawCircle(Color.White.copy(alpha = 0.8f * denyut), 1.5.dp.toPx(), pos)
                        }
                    }
                }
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
        modifier = modifier,
    )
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
    /** Id akun, untuk menampilkan level. */
    userId: String = "",
) {
    // Nama di barisnya sendiri; ID, level, dan lencana di bawahnya dan membungkus bila sempit.
    Column(modifier.fillMaxWidth()) {
        Text(
            text = name,
            color = KyoraForeground,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (publicId.isNotBlank()) {
                KyoraIdChip(publicId, fontSize = (fontSize - 3.5f).coerceAtLeast(7.5f))
            }
            if (userId.isNotBlank()) {
                LevelChip(userId, fontSize = 8f)
            }
            LencanaPeran(
                isOwner = isOwner,
                role = role,
                tag = tag,
                devTagStyle = devTagStyle,
                adminTagStyle = adminTagStyle,
                fontSize = (fontSize - 3.5f).coerceAtLeast(7f),
                jarakAwal = 0.dp,
            )
        }
    }
}

