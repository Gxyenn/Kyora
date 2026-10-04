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
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.8f), CircleShape),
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

@Composable
fun UserAvatar(user: KyoraUser, size: Dp = 40.dp, modifier: Modifier = Modifier) =
    UserAvatar(user.avatarUrl, user.displayName, size, modifier)

@Composable
fun UserAvatar(author: CommentAuthor, size: Dp = 40.dp, modifier: Modifier = Modifier) =
    UserAvatar(author.avatarUrl, author.name, size, modifier)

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
 * Lencana **DEVELOPER** - centang biru sederhana.
 *
 * Sengaja tanpa animasi, gradasi, atau kilau: cukup centang biru yang rapi seperti lencana
 * terverifikasi biasa. Sama persis dengan warna centang admin ([KyoraAdminBadge]).
 */
@Composable
fun DevBadge(size: Dp = 16.dp, modifier: Modifier = Modifier) {
    Icon(
        imageVector = KyoraIcons.Verified,
        contentDescription = "Developer",
        tint = KyoraAdminBadge,
        modifier = modifier.size(size),
    )
}

/**
 * Chip **DEVELOPER** sederhana - pasangan teks dari [DevBadge].
 *
 * Bentuknya sama seperti label lain di aplikasi: kapsul tipis dengan latar biru transparan dan
 * teks biru. `denganLencana = false` dipakai saat centangnya sudah tampil di sebelah nama,
 * supaya tidak muncul dua kali dalam satu baris.
 */
@Composable
fun DevRoleChip(
    fontSize: Float = 9f,
    modifier: Modifier = Modifier,
    denganLencana: Boolean = true,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(KyoraAdminBadge.copy(alpha = 0.16f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (denganLencana) {
            DevBadge(size = (fontSize + 2.5f).dp)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            "DEVELOPER",
            color = KyoraAdminBadge,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp,
        )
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
            // Centang biru + aura api berputar: paling mewah, hanya untuk Developer.
            DevBadge(size = (fontSize + 3.5f).dp)
        } else if (role == UserRole.ADMIN) {
            Spacer(Modifier.width(4.dp))
            // Sedikit lebih besar dari tinggi teks: centang biru harus langsung terlihat,
            // tanpa perlu label "ADMIN" di sebelahnya.
            AdminBadge(size = (fontSize + 3.5f).dp)
        }
        // Chip DEVELOPER berapi ditaruh paling kanan supaya nama tetap punya ruang terbanyak.
        // Lencananya tidak diulang di dalam chip karena sudah tampil di sebelah nama.
        if (sebagaiDeveloper) {
            Spacer(Modifier.width(5.dp))
            DevRoleChip(
                fontSize = (fontSize - 2f).coerceAtLeast(7f),
                denganLencana = false,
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

