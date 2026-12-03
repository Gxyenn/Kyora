package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.PublicProfile
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.kacaCair

/**
 * Kartu profil pengguna.
 *
 * Susunannya **terpusat**: foto di tengah dengan **background** di belakangnya (foto pilihan
 * pengguna, opsional blur), lalu nama, username, ID, dan label peran di bawahnya. Semua info
 * pendukung ada di kartu terpisah di bawah supaya bagian identitas tetap bersih.
 *
 * Email hanya ditampilkan bila server mengizinkannya (akun sendiri) — selain itu barisnya tidak
 * digambar sama sekali.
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
        when {
            error != null -> {
                SheetHeader(
                    title = "Profil pengguna",
                    subtitle = "Tidak bisa dimuat",
                    icon = KyoraIcons.Person,
                )
                Text(error, color = com.kyora.app.ui.theme.KyoraRose, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
            }

            profile == null -> {
                SheetHeader(
                    title = "Profil pengguna",
                    subtitle = "Memuat…",
                    icon = KyoraIcons.Person,
                )
                Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                    LoadingDots()
                }
            }

            else -> {
                // ── Sampul: identitas ditaruh DI ATAS background, seperti profil di media sosial ──
                Box(Modifier.fillMaxWidth()) {
                    ProfileBackdrop(
                        url = profile.backgroundUrl,
                        blur = profile.backgroundBlur,
                        modifier = Modifier.fillMaxWidth().height(214.dp),
                        radius = 24.dp,
                        type = profile.backgroundType,
                        scale = profile.backgroundScale,
                        shiftX = profile.backgroundShiftX,
                        shiftY = profile.backgroundShiftY,
                    )
                    // Pita gelap di bagian bawah supaya teks selalu terbaca di atas gambar apa pun.
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                            .background(Color.Black.copy(alpha = 0.42f)),
                    )
                    // Status online di pojok kanan atas.
                    Row(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TitikStatus(profile.online)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (profile.online) "Online" else "Offline",
                            color = if (profile.online) Color(0xFF4ADE80) else Color(0xFFF87171),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 14.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Kotak foto cukup besar untuk bingkai (1,44× foto), tidak ada clip.
                        Box(Modifier.size(100.dp), contentAlignment = Alignment.Center) {
                            UserAvatar(
                                profile.avatarUrl,
                                profile.displayName,
                                size = 68.dp,
                                frameStyle = profile.avatarFrame.ifBlank { null },
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    profile.displayName,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (profile.isOwner || profile.isDeveloper) {
                                    Spacer(Modifier.width(5.dp))
                                    DevBadge(size = 16.dp, gaya = profile.devTagStyle)
                                } else if (profile.isAdmin) {
                                    Spacer(Modifier.width(5.dp))
                                    AdminBadge(size = 16.dp)
                                }
                            }
                            if (profile.username.isNotBlank()) {
                                Text(
                                    "@${profile.username}",
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            RoleChips(profile)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (profile.publicId.isNotBlank()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        KyoraIdChip(profile.publicId, fontSize = 9f)
                    }
                }
                Spacer(Modifier.height(16.dp))

                // ── Info pendukung ──────────────────────────────────────────────────────────
                Column(
                    Modifier
                        .fillMaxWidth()
                        .kacaCair(RoundedCornerShape(16.dp), elevasi = 14.dp)
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isSelf && profile.email.isNotBlank()) {
                        ProfileFact(KyoraIcons.Notif, "Email", profile.email)
                    }
                    ProfileFact(KyoraIcons.Comment, "Komentar", "${profile.comments}")
                    ProfileFact(KyoraIcons.CalendarMonth, "Bergabung", tanggalRingkas(profile.createdAt))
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
                            .kacaCair(RoundedCornerShape(14.dp), elevasi = 14.dp)
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Ini akunmu · atur background di Edit Profil",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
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
                        Text(
                            "Chat dengan ${profile.displayName}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * **Satu** label peran saja, ditampilkan di tengah bawah identitas.
 *
 * Hanya pemilik asli yang memakai lencana DEVELOPER. Admin tampil sebagai ADMIN (atau label
 * kustomnya), dan member biasa selalu tampil MEMBER.
 */
@Composable
private fun RoleChips(profile: PublicProfile) {
    if (profile.isOwner || profile.isAdmin || profile.isDeveloper) {
        LencanaPeran(
            isOwner = profile.isOwner || profile.isDeveloper,
            role = profile.role,
            tag = profile.tag,
            devTagStyle = profile.devTagStyle,
            adminTagStyle = profile.adminTagStyle,
            fontSize = 9f,
            denganMedali = false,
        )
        return
    }
    Chip(profile.tag.ifBlank { "MEMBER" }, KyoraMutedForeground)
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
