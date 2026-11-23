package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.PublicProfile
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraAdminBadge
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSuccess

/**
 * Kartu profil pengguna.
 *
 * Muncul ketika nama atau foto di komentar ditekan. Isinya sengaja singkat dan pasti: siapa
 * orangnya (nama, username), perannya (DEVELOPER / ADMIN / MEMBER), label dari Developer,
 * kapan bergabung, terakhir terlihat, dan berapa komentar yang pernah ia tulis — plus satu
 * tombol **Chat** supaya percakapan bisa langsung dimulai dari tempat itu.
 *
 * Email hanya ditampilkan bila server mengizinkannya (Developer, atau akun sendiri). Untuk
 * pengguna biasa kolomnya kosong dan barisnya tidak digambar — jadi tidak ada kotak kosong.
 */
@Composable
fun UserProfileSheet(
    profile: PublicProfile?,
    error: String?,
    isSelf: Boolean,
    onDismiss: () -> Unit,
    onChat: () -> Unit,
) {
    KyoraSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = profile?.displayName ?: "Profil pengguna",
            subtitle = profile?.let { "@${it.username}" }?.takeIf { profile.username.isNotBlank() }
                ?: "Informasi akun",
            icon = KyoraIcons.Person,
        )

        when {
            error != null -> {
                Text(error, color = com.kyora.app.ui.theme.KyoraRose, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
            }

            profile == null -> {
                Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                    LoadingDots()
                }
            }

            else -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(profile.avatarUrl, profile.displayName, size = 62.dp, frameStyle = profile.avatarFrame.ifBlank { null })
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                profile.displayName,
                                color = KyoraForeground,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                            if (profile.isOwner) {
                                Spacer(Modifier.width(2.dp))
                                DevBadge(size = 15.dp)
                            } else if (profile.isAdmin) {
                                Spacer(Modifier.width(2.dp))
                                AdminBadge(size = 15.dp)
                            }
                        }
                        if (profile.username.isNotBlank()) {
                            Text("@${profile.username}", color = KyoraMutedForeground, fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        RoleChips(profile)
                    }
                }

                Spacer(Modifier.height(16.dp))

                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(com.kyora.app.ui.theme.KacaBrush)
                        .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    if (profile.publicId.isNotBlank()) {
                        ProfileFact(KyoraIcons.Person, "ID pengguna", profile.publicId)
                    }
                    if (profile.email.isNotBlank()) {
                        ProfileFact(KyoraIcons.Notif, "Email", profile.email)
                    }
                    ProfileFact(KyoraIcons.Comment, "Komentar", "${profile.comments}")
                    ProfileFact(
                        KyoraIcons.CalendarMonth,
                        "Bergabung",
                        tanggalRingkas(profile.createdAt),
                    )
                    ProfileFact(
                        KyoraIcons.History,
                        "Terakhir terlihat",
                        waktuRingkas(profile.lastSeenAt).ifBlank { "belum tercatat" },
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (isSelf) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(com.kyora.app.ui.theme.KacaBrush)
                            .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(14.dp))
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Ini akunmu", color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                            .clickable { onChat() }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Icon(
                            KyoraIcons.Send,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(9.dp))
                        Text("Chat dengan ${profile.displayName}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * **Satu** label peran saja.
 *
 * Sebelumnya bisa tampil dua label sekaligus (mis. "DEVELOPER" dan "MODERATOR"), padahal yang
 * dimaksudkan hanya satu: label yang diberikan Developer saat mengangkat admin. Sekarang label itu
 * yang dipakai; kalau kosong, baru peran umum.
 */
@Composable
private fun RoleChips(profile: PublicProfile) {
    // Hanya pemilik asli yang memakai lencana DEVELOPER. Admin yang diberi akses panel tampil
    // sebagai ADMIN (atau label kustomnya), dan member biasa selalu tampil MEMBER - tidak pernah
    // diberi label "Developer".
    if (profile.isOwner) {
        // denganLencana = false: centang biru sudah tampil di samping nama di atas —
        // tanpa ini centangnya dobel (bug lama yang dilaporkan pengguna).
        DevRoleChip(gaya = profile.devTagStyle, denganLencana = false)
        return
    }
    val (warna, teks) = when {
        profile.isAdmin && profile.tag.isNotBlank() -> KyoraGold to profile.tag
        profile.isAdmin -> KyoraAdminBadge to "ADMIN"
        else -> KyoraMutedForeground to "MEMBER"
    }
    Chip(teks, warna)
}

@Composable
private fun Chip(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.42f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(text, color = color, fontSize = 9.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun ProfileFact(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Icon(
            icon,
            contentDescription = null,
            tint = KyoraMutedForeground,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(9.dp))
        Text(label, color = KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.width(104.dp))
        Text(
            value,
            color = KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Tanggal singkat `dd Mmm yyyy` tanpa perlu API waktu tambahan. */
internal fun tanggalRingkas(epochMs: Long): String {
    if (epochMs <= 0L) return "tidak diketahui"
    return runCatching {
        val fmt = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("id", "ID"))
        fmt.format(java.util.Date(epochMs))
    }.getOrDefault("tidak diketahui")
}
