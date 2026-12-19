package com.kyora.app.ui.icons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.components.Icon

/**
 * Sistem ikon kustom Clan Kyora.
 *
 * Spesifikasi: grid 24dp, padding 2dp, stroke 1.75f, ujung dan sudut rounded, bisa di-tint warna
 * tema, tanpa emoji atau ikon stock. Bahasa visual: garis bersih + aksen kristal/aurora.
 */
object ClanIcons {

    private fun strokeIcon(
        name: String,
        strokes: List<String>,
        fills: List<String> = emptyList(),
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val white = SolidColor(Color.White)
        val soft = SolidColor(Color.White.copy(alpha = 0.24f))
        for (d in fills) {
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = soft,
            )
        }
        for (d in strokes) {
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = white,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

    /** Perisai kristal untuk Clan. */
    val ClanCrest: ImageVector by lazy {
        strokeIcon(
            "ClanCrest",
            strokes = listOf(
                "M12 2.5 L19.5 5.8 V11.5 C19.5 16.4 16.3 20.1 12 21.5 C7.7 20.1 4.5 16.4 4.5 11.5 V5.8 Z",
                "M12 7.5 L14.5 11.5 L12 15.5 L9.5 11.5 Z",
            ),
        )
    }

    val ClanCrestActive: ImageVector by lazy {
        strokeIcon(
            "ClanCrestActive",
            strokes = listOf(
                "M12 2.5 L19.5 5.8 V11.5 C19.5 16.4 16.3 20.1 12 21.5 C7.7 20.1 4.5 16.4 4.5 11.5 V5.8 Z",
                "M12 7.5 L14.5 11.5 L12 15.5 L9.5 11.5 Z",
            ),
            fills = listOf("M12 2.5 L19.5 5.8 V11.5 C19.5 16.4 16.3 20.1 12 21.5 C7.7 20.1 4.5 16.4 4.5 11.5 V5.8 Z"),
        )
    }

    /** Orbit dengan satu titik bintang untuk Level / XP. */
    val LevelOrbit: ImageVector by lazy {
        strokeIcon(
            "LevelOrbit",
            strokes = listOf(
                "M12 12 m-5.5 0 a5.5 5.5 0 1 0 11 0 a5.5 5.5 0 1 0 -11 0",
                "M3.5 15.5 C5.2 19 10.5 20 15.5 17.5 C20 15.2 21.5 10.5 19.5 7.2",
                "M18.2 4.8 L19.2 6.2 L18.2 7.6 L17.2 6.2 Z",
            ),
        )
    }

    val LevelOrbitActive: ImageVector by lazy {
        strokeIcon(
            "LevelOrbitActive",
            strokes = listOf(
                "M12 12 m-5.5 0 a5.5 5.5 0 1 0 11 0 a5.5 5.5 0 1 0 -11 0",
                "M3.5 15.5 C5.2 19 10.5 20 15.5 17.5 C20 15.2 21.5 10.5 19.5 7.2",
            ),
            fills = listOf("M12 12 m-5.5 0 a5.5 5.5 0 1 0 11 0 a5.5 5.5 0 1 0 -11 0"),
        )
    }

    /** Segi-enam kristal untuk Wallet Clan. */
    val WalletHex: ImageVector by lazy {
        strokeIcon(
            "WalletHex",
            strokes = listOf(
                "M12 2.5 L20 7.2 V16.8 L12 21.5 L4 16.8 V7.2 Z",
                "M12 7.5 L15.5 12 L12 16.5 L8.5 12 Z",
            ),
        )
    }

    val WalletHexActive: ImageVector by lazy {
        strokeIcon(
            "WalletHexActive",
            strokes = listOf(
                "M12 2.5 L20 7.2 V16.8 L12 21.5 L4 16.8 V7.2 Z",
                "M12 7.5 L15.5 12 L12 16.5 L8.5 12 Z",
            ),
            fills = listOf("M12 2.5 L20 7.2 V16.8 L12 21.5 L4 16.8 V7.2 Z"),
        )
    }

    /** Mahkota berujung bintang untuk Leader. */
    val RoleLeader: ImageVector by lazy {
        strokeIcon(
            "RoleLeader",
            strokes = listOf(
                "M3.5 17.5 L5 8.5 L9.5 12.5 L12 6 L14.5 12.5 L19 8.5 L20.5 17.5 Z",
                "M5 20 H19",
            ),
            fills = listOf("M3.5 17.5 L5 8.5 L9.5 12.5 L12 6 L14.5 12.5 L19 8.5 L20.5 17.5 Z"),
        )
    }

    /** Tiga chevron bersusun untuk Vice. */
    val RoleVice: ImageVector by lazy {
        strokeIcon(
            "RoleVice",
            strokes = listOf(
                "M6 18 L12 13.5 L18 18",
                "M6 13.5 L12 9 L18 13.5",
                "M6 9 L12 4.5 L18 9",
            ),
        )
    }

    /** Dua chevron bersusun untuk Admiral. */
    val RoleAdmiral: ImageVector by lazy {
        strokeIcon(
            "RoleAdmiral",
            strokes = listOf(
                "M6 16.5 L12 11.5 L18 16.5",
                "M6 11.5 L12 6.5 L18 11.5",
            ),
        )
    }

    /** Satu chevron + titik kristal untuk Officer. */
    val RoleOfficer: ImageVector by lazy {
        strokeIcon(
            "RoleOfficer",
            strokes = listOf(
                "M6 15.5 L12 9.5 L18 15.5",
                "M12 5.5 L13.2 7 L12 8.5 L10.8 7 Z",
            ),
        )
    }

    /** Berlian kristal sederhana untuk Member. */
    val RoleMember: ImageVector by lazy {
        strokeIcon(
            "RoleMember",
            strokes = listOf("M12 6 L17 12 L12 18 L7 12 Z"),
        )
    }

    /** Kunci celah aurora untuk Invite Only. */
    val InviteLock: ImageVector by lazy {
        strokeIcon(
            "InviteLock",
            strokes = listOf(
                "M6 10.5 H18 V19.5 C18 20.3 17.3 21 16.5 21 H7.5 C6.7 21 6 20.3 6 19.5 Z",
                "M8.5 10.5 V7.5 C8.5 5.3 10.1 3.5 12 3.5 C13.9 3.5 15.5 5.3 15.5 7.5 V10.5",
                "M12 14.5 V17.5",
            ),
        )
    }

    /** Gerbang melengkung untuk Join / Approval. */
    val JoinGate: ImageVector by lazy {
        strokeIcon(
            "JoinGate",
            strokes = listOf(
                "M5 20 V10.5 C5 6.4 8.1 3.5 12 3.5 C15.9 3.5 19 6.4 19 10.5 V20",
                "M9.5 13 H14.5 M12 10.5 V15.5",
            ),
        )
    }

    /** Busur cahaya untuk Daily Reward. */
    val DailyArc: ImageVector by lazy {
        strokeIcon(
            "DailyArc",
            strokes = listOf(
                "M4.5 17.5 C6.5 11.5 17.5 11.5 19.5 17.5",
                "M12 4.5 L14.5 8.5 L12 12.5 L9.5 8.5 Z",
                "M6 8.5 L7 9.5 M18 8.5 L17 9.5",
            ),
        )
    }

    /** Puncak podium bergaris untuk Leaderboard. */
    val LeaderboardPodium: ImageVector by lazy {
        strokeIcon(
            "LeaderboardPodium",
            strokes = listOf(
                "M3.5 19.5 V13.5 H8.5 V19.5 Z",
                "M9.5 19.5 V8.5 H14.5 V19.5 Z",
                "M15.5 19.5 V11.5 H20.5 V19.5 Z",
                "M12 4 L13 5.5 L12 7 L11 5.5 Z",
            ),
        )
    }

    val LeaderboardPodiumActive: ImageVector by lazy {
        strokeIcon(
            "LeaderboardPodiumActive",
            strokes = listOf(
                "M3.5 19.5 V13.5 H8.5 V19.5 Z",
                "M9.5 19.5 V8.5 H14.5 V19.5 Z",
                "M15.5 19.5 V11.5 H20.5 V19.5 Z",
            ),
            fills = listOf("M9.5 19.5 V8.5 H14.5 V19.5 Z"),
        )
    }

    /** Gelembung dengan ekor miring untuk Clan Chat. */
    val ClanChat: ImageVector by lazy {
        strokeIcon(
            "ClanChat",
            strokes = listOf(
                "M4.5 6.5 C4.5 5.4 5.4 4.5 6.5 4.5 H17.5 C18.6 4.5 19.5 5.4 19.5 6.5 V14.5 C19.5 15.6 18.6 16.5 17.5 16.5 H9.5 L5.5 20 V16.5 C4.9 16.3 4.5 15.5 4.5 14.5 Z",
                "M9 10.5 H15",
            ),
        )
    }

    val ClanChatActive: ImageVector by lazy {
        strokeIcon(
            "ClanChatActive",
            strokes = listOf(
                "M4.5 6.5 C4.5 5.4 5.4 4.5 6.5 4.5 H17.5 C18.6 4.5 19.5 5.4 19.5 6.5 V14.5 C19.5 15.6 18.6 16.5 17.5 16.5 H9.5 L5.5 20 V16.5 C4.9 16.3 4.5 15.5 4.5 14.5 Z",
                "M9 10.5 H15",
            ),
            fills = listOf("M4.5 6.5 C4.5 5.4 5.4 4.5 6.5 4.5 H17.5 C18.6 4.5 19.5 5.4 19.5 6.5 V14.5 C19.5 15.6 18.6 16.5 17.5 16.5 H9.5 L5.5 20 V16.5 C4.9 16.3 4.5 15.5 4.5 14.5 Z"),
        )
    }

    /** Megafon sudut tipis untuk Announcement. */
    val AnnouncementMegaphone: ImageVector by lazy {
        strokeIcon(
            "AnnouncementMegaphone",
            strokes = listOf(
                "M4.5 10.5 H8.5 L17.5 5.5 V17.5 L8.5 13.5 H4.5 Z",
                "M8.5 13.5 L10 19",
                "M19.8 9.5 V13.5",
            ),
        )
    }

    /** Jejak garis berdenyut untuk Activity. */
    val ActivityPulse: ImageVector by lazy {
        strokeIcon(
            "ActivityPulse",
            strokes = listOf("M3 12.5 H7 L9.8 6.5 L14.2 17.5 L17 12.5 H21"),
        )
    }

    val ActivityPulseActive: ImageVector by lazy {
        strokeIcon(
            "ActivityPulseActive",
            strokes = listOf("M3 12.5 H7 L9.8 6.5 L14.2 17.5 L17 12.5 H21"),
            fills = listOf("M9.8 6.5 L14.2 17.5 L17 12.5 H7 Z"),
        )
    }

    /** Lencana bersudut potong untuk Cosmetic. */
    val CosmeticBadge: ImageVector by lazy {
        strokeIcon(
            "CosmeticBadge",
            strokes = listOf(
                "M7 3.5 H17 L20.5 7 V17 L17 20.5 H7 L3.5 17 V7 Z",
                "M12 8 L15 12 L12 16 L9 12 Z",
            ),
        )
    }

    /** Bentuk badge clan: perisai, bintang, kristal, dan mahkota per tier level. */
    val BadgePerisai: ImageVector by lazy {
        strokeIcon("BadgePerisai", listOf("M12 2.5 L19 5.8 V11.5 C19 16.3 16 20 12 21.5 C8 20 5 16.3 5 11.5 V5.8 Z"))
    }
    val BadgeBintang: ImageVector by lazy {
        strokeIcon("BadgeBintang", listOf("M12 3 L14.7 9.2 L21.5 9.8 L16.3 14.2 L17.9 20.8 L12 17.2 L6.1 20.8 L7.7 14.2 L2.5 9.8 L9.3 9.2 Z"))
    }
    val BadgeKristal: ImageVector by lazy {
        strokeIcon("BadgeKristal", listOf("M12 2.5 L19 9 L12 21.5 L5 9 Z", "M5 9 H19", "M12 2.5 L9 9 L12 21.5 L15 9 Z"))
    }
    val BadgeMahkota: ImageVector by lazy {
        strokeIcon("BadgeMahkota", listOf("M3.5 17.5 L5 8.5 L9.5 12.5 L12 6 L14.5 12.5 L19 8.5 L20.5 17.5 Z", "M5 20 H19"))
    }

    fun semuaUntukPreview(): List<Pair<String, ImageVector>> = listOf(
        "Clan Crest" to ClanCrest,
        "Clan Crest Active" to ClanCrestActive,
        "Level Orbit" to LevelOrbit,
        "Level Orbit Active" to LevelOrbitActive,
        "Wallet Hex" to WalletHex,
        "Wallet Hex Active" to WalletHexActive,
        "Role Leader" to RoleLeader,
        "Role Vice" to RoleVice,
        "Role Admiral" to RoleAdmiral,
        "Role Officer" to RoleOfficer,
        "Role Member" to RoleMember,
        "Invite Lock" to InviteLock,
        "Join Gate" to JoinGate,
        "Daily Arc" to DailyArc,
        "Leaderboard" to LeaderboardPodium,
        "Leaderboard Active" to LeaderboardPodiumActive,
        "Clan Chat" to ClanChat,
        "Clan Chat Active" to ClanChatActive,
        "Announcement" to AnnouncementMegaphone,
        "Activity Pulse" to ActivityPulse,
        "Activity Active" to ActivityPulseActive,
        "Cosmetic" to CosmeticBadge,
        "Badge Perisai" to BadgePerisai,
        "Badge Bintang" to BadgeBintang,
        "Badge Kristal" to BadgeKristal,
        "Badge Mahkota" to BadgeMahkota,
    )
}

/**
 * Badge peran yang dibedakan dengan bentuk ikon + warna aksen turunan palet Kyora.
 */
@Composable
fun RoleBadgeChip(role: String, modifier: Modifier = Modifier, ringkas: Boolean = false) {
    val (label, icon, tint) = when (role.lowercase()) {
        "leader" -> Triple("Leader", ClanIcons.RoleLeader, Color(0xFFF5C451))
        "vice" -> Triple("Vice Leader", ClanIcons.RoleVice, Color(0xFFA78BFA))
        "admiral" -> Triple("Admiral", ClanIcons.RoleAdmiral, Color(0xFFFB923C))
        "officer" -> Triple("Officer", ClanIcons.RoleOfficer, Color(0xFF38BDF8))
        else -> Triple("Member", ClanIcons.RoleMember, Color(0xFF94A3B8))
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.16f))
            .padding(horizontal = if (ringkas) 6.dp else 8.dp, vertical = if (ringkas) 2.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(if (ringkas) 11.dp else 13.dp))
        Spacer(Modifier.width(if (ringkas) 3.dp else 4.dp))
        Text(label, color = tint, fontSize = if (ringkas) 9.5.sp else 10.5.sp, fontWeight = FontWeight.Bold)
    }
}
