package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.kyora.app.ui.theme.KyoraAdminBadge
import com.kyora.app.ui.theme.KyoraBorder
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
fun AdminBadge(size: Dp = 14.dp, modifier: Modifier = Modifier) {
    Icon(
        imageVector = KyoraIcons.Verified,
        contentDescription = "Admin",
        tint = KyoraAdminBadge,
        modifier = modifier.size(size),
    )
}

/** Nama pengguna + centang biru bila (dan hanya bila) admin. */
@Composable
fun UserNameWithRole(
    name: String,
    role: UserRole,
    fontSize: Float = 12f,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = name,
            color = KyoraForeground,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
        if (role == UserRole.ADMIN) {
            Spacer(Modifier.width(4.dp))
            AdminBadge(size = (fontSize + 2).dp)
        }
    }
}

/**
 * Label kecil "ADMIN" di samping nama — dipakai di kartu komentar supaya perannya langsung
 * terbaca, bukan hanya dari centang biru.
 */
@Composable
fun AdminTag(modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(KyoraAdminBadge.copy(alpha = 0.15f))
            .border(1.dp, KyoraAdminBadge.copy(alpha = 0.4f), CircleShape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "ADMIN",
            color = KyoraAdminBadge,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
