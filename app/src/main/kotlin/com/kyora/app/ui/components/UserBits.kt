package com.kyora.app.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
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
                .background(KyoraCard)
                .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, CircleShape),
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
    UserAvatar(user.avatarUrl, user.displayName, size, modifier, user.avatarFrame.ifBlank { null })

@Composable
fun UserAvatar(author: CommentAuthor, size: Dp = 40.dp, modifier: Modifier = Modifier) =
    UserAvatar(author.avatarUrl, author.name, size, modifier, author.avatarFrame.ifBlank { null })

/**
 * Centang biru **khusus admin**.
 *
 * Member biasa tidak mendapat ikon apa pun — bukan centang abu, bukan centang kosong. Jadi saat
 * pengguna melihat centang biru, artinya pasti admin.
 */
@Composable
fun AdminBadge(size: Dp = 16.dp, modifier: Modifier = Modifier) {
    // ── Centang admin yang "hidup" ────────────────────────────────────────────────────────────
    //
    // Tiga lapis yang bergerak pelan dan selaras, jadi terlihat megah tanpa berisik:
    //   1. cahaya lembut di belakang centang yang bernapas (opasitas 0,22 → 0,45),
    //   2. skala yang ikut bernapas sangat tipis (1,00 → 1,05),
    //   3. kilau yang menyapu dari kiri ke kanan dengan jeda — seperti kilau logam.
    //
    // Semuanya hanya memakai satu `rememberInfiniteTransition`, sehingga biayanya tetap ringan
    // walau banyak komentar ditampilkan sekaligus. Ukuran dan warnanya tetap sama di semua tempat
    // (komentar, profil, panel pemilik) supaya tanda admin selalu terbaca konsisten.
    val transisi = rememberInfiniteTransition(label = "adminBadge")

    val napas by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "napas",
    )
    val kilau by transisi.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(3400, easing = LinearEasing, delayMillis = 700),
            repeatMode = RepeatMode.Restart,
        ),
        label = "kilau",
    )

    Box(
        modifier
            .size(size * 1.5f)
            .graphicsLayer {
                val skala = 1f + 0.05f * napas
                scaleX = skala
                scaleY = skala
            },
        contentAlignment = Alignment.Center,
    ) {
        // Cahaya di belakang: memberi kesan centang ini "menyala".
        Box(
            Modifier
                .size(size * 1.35f)
                .graphicsLayer { alpha = 0.22f + 0.23f * napas }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            KyoraAdminBadge.copy(alpha = 0.55f),
                            Color.Transparent,
                        ),
                    ),
                    shape = CircleShape,
                ),
        )

        Icon(
            imageVector = KyoraIcons.Verified,
            contentDescription = "Admin",
            tint = KyoraAdminBadge,
            modifier = Modifier.size(size),
        )

        // Kilau: gradien tipis yang bergerak di atas centang, dipotong oleh bentuk centangnya.
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    alpha = 0.55f * (1f - kotlin.math.abs(kilau - 0.5f)).coerceIn(0f, 1f)
                }
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White, Color.Transparent),
                        start = Offset(x = kilau * size.value * 1.6f, y = 0f),
                        end = Offset(x = kilau * size.value * 1.6f + size.value * 0.6f, y = size.value),
                    ),
                ),
        )
    }
}

/**
 * Lencana **DEVELOPER** - centang biru ([KyoraAdminBadge]) dengan animasi yang hidup tapi rapi.
 *
 * Warnanya tetap biru seperti sebelumnya; yang ditambahkan hanya gerak yang halus, semuanya dari
 * **satu** `rememberInfiniteTransition` supaya ringan walau muncul berkali-kali:
 *
 *   1. gelombang - cincin tipis yang memancar keluar lalu memudar,
 *   2. napas   - halo biru yang mengembang-mengempis pelan,
 *   3. kilau   - sapuan putih tipis yang melintasi centangnya.
 */
@Composable
fun DevBadge(size: Dp = 16.dp, modifier: Modifier = Modifier, gayaBingkai: BingkaiTagDev? = null) {
    val transisi = rememberInfiniteTransition(label = "devBadge")

    // Gelombang yang memancar keluar.
    val gelombang by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "gelombangDev",
    )
    // Napas halo.
    val napas by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "napasDev",
    )
    // Kilau yang menyapu.
    val kilau by transisi.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing, delayMillis = 500),
            repeatMode = RepeatMode.Restart,
        ),
        label = "kilauDev",
    )

    Box(
        modifier
            .size(size * 1.6f)
            .graphicsLayer {
                val skala = 1f + 0.04f * napas
                scaleX = skala
                scaleY = skala
            },
        contentAlignment = Alignment.Center,
    ) {
        // 1. Gelombang: cincin tipis yang membesar lalu memudar.
        Box(
            Modifier
                .size(size * (1f + 0.55f * gelombang))
                .graphicsLayer { alpha = 0.38f * (1f - gelombang) }
                .border(1.2.dp, KyoraAdminBadge, CircleShape),
        )

        // 2. Halo biru yang bernapas.
        Box(
            Modifier
                .size(size * 1.4f)
                .graphicsLayer { alpha = 0.16f + 0.22f * napas }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            KyoraAdminBadge.copy(alpha = 0.6f),
                            Color.Transparent,
                        ),
                    ),
                    shape = CircleShape,
                ),
        )

        // Centangnya: biru, tidak berubah.
        Icon(
            imageVector = KyoraIcons.Verified,
            contentDescription = "Developer",
            tint = KyoraAdminBadge,
            modifier = Modifier.size(size),
        )

        // 3. Kilau putih tipis yang menyapu centang.
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    alpha = 0.5f * (1f - kotlin.math.abs(kilau - 0.5f)).coerceIn(0f, 1f)
                }
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White, Color.Transparent),
                        start = Offset(x = kilau * size.value * 1.5f, y = 0f),
                        end = Offset(x = kilau * size.value * 1.5f + size.value * 0.5f, y = size.value),
                    ),
                ),
        )

        // 4. Bingkai pilihan Developer (glow / cincin / orbit / berlian / nyala).
        if (gayaBingkai != null && gayaBingkai != BingkaiTagDev.BAWAAN) {
            DevBadgeFrame(gaya = gayaBingkai, size = size, modifier = Modifier.matchParentSize())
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
    val warna = KyoraAdminBadge
    val bentuk = size.value

    Box(
        modifier
            .size(size * 1.6f)
            .drawBehind {
                val c = center
                val r = this.size.minDimension / 2f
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
            DevBadge(size = (fontSize + 2.5f).dp, gayaBingkai = gayaTagDev(gaya).bingkai)
            Spacer(Modifier.width(5.dp))
        }
        TagDevBanner(style = gayaTagDev(gaya), fontSize = fontSize)
    }
}

/** Nama pengguna + centang biru bila (dan hanya bila) admin. */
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
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // Lebar nama dibatasi `weight` DI SINI (bukan oleh pemanggil). Sebelumnya pemanggil yang
        // memasang `weight`, dan pada komentar nama itu tidak pernah tergambar — karena barisnya
        // sendiri tidak punya lebar yang pasti. Sekarang barisnya selalu selebar induknya, dan
        // hanya teks yang mengambil sisa ruang, sehingga nama maupun centang selalu terlihat.
        Text(
            text = name,
            color = KyoraForeground,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        // Lencana Developer dipakai untuk pemilik asli DAN untuk siapa pun yang diberi label
        // "Developer" oleh pemilik di panel. Label ikut diperiksa supaya lencana tetap tampil
        // walau komentar lama yang masih tersimpan belum membawa `is_owner`.
        val sebagaiDeveloper = isOwner || tag.trim().equals("developer", ignoreCase = true)

        if (sebagaiDeveloper) {
            Spacer(Modifier.width(4.dp))
            // Centang biru + bingkai gaya pilihan Developer: paling mewah, hanya untuk Developer.
            DevBadge(size = (fontSize + 3.5f).dp, gayaBingkai = gayaTagDev(devTagStyle).bingkai)
        } else if (role == UserRole.ADMIN) {
            Spacer(Modifier.width(4.dp))
            // Sedikit lebih besar dari tinggi teks: centang biru harus langsung terlihat,
            // tanpa perlu label "ADMIN" di sebelahnya.
            AdminBadge(size = (fontSize + 3.5f).dp)
        }
        if (sebagaiDeveloper) {
            Spacer(Modifier.width(5.dp))
            DevRoleChip(
                fontSize = (fontSize - 3.5f).coerceAtLeast(6.5f),
                gaya = devTagStyle,
                denganLencana = false,
            )
        } else if (role == UserRole.ADMIN && adminTagStyle.isNotBlank()) {
            // Admin dengan gaya pita khusus (diatur pemilik): pita bergaya sama seperti tag Dev.
            Spacer(Modifier.width(5.dp))
            TagDevBanner(
                style = gayaTagDev(adminTagStyle),
                teks = tag.ifBlank { "ADMIN" }.uppercase(),
                fontSize = (fontSize - 3.5f).coerceAtLeast(6.5f),
            )
        } else if (tag.isNotBlank()) {
            Spacer(Modifier.width(5.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KyoraAccent.copy(alpha = 0.16f))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            ) {
                Text(
                    tag.uppercase(),
                    color = KyoraAccent,
                    fontSize = (fontSize - 4f).coerceAtLeast(6.5f).sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

