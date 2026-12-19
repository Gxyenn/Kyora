package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground

/** Urutan role clan dari paling berwenang ke paling rendah (sama dengan `clan_roles` di server). */
internal val URUTAN_ROLE_CLAN = listOf("leader", "vice", "admiral", "officer", "member")

internal fun labelRoleClan(role: String?): String = when (role?.lowercase()) {
    "leader" -> "Leader"
    "vice" -> "Vice Leader"
    "admiral" -> "Admiral"
    "officer" -> "Officer"
    else -> "Member"
}

/**
 * Role yang boleh diberikan [roleSaya] ke orang lain: hanya yang peringkatnya di bawah dirinya.
 * Role Leader (slot tambahan) hanya bisa diberikan oleh Pemilik clan ([pemilik] = true).
 */
internal fun roleBisaDiberikan(roleSaya: String?, pemilik: Boolean = false): List<String> =
    listOf("member", "officer", "admiral", "vice").filter { peringkatJabatan(roleSaya) > peringkatJabatan(it) } +
        if (pemilik && roleSaya == "leader") listOf("leader") else emptyList()

/** Slot Leader per clan: 1 Pemilik + 3 Leader tambahan (sama dengan `kyora_clan_role_quota` di server). */
internal const val SLOT_LEADER_CLAN = 4

/** Kuota Admiral: 1 + 1 tiap 10 level clan (sama dengan `kyora_clan_role_quota` di server). */
internal fun kuotaAdmiralClan(level: Int): Int = 1 + (level.coerceIn(1, LEVEL_MAKS_CLAN) / 10)

/** Kuota Vice Leader: 1 + 1 tiap 50 level clan (sama dengan `kyora_clan_role_quota` di server). */
internal fun kuotaViceClan(level: Int): Int = 1 + (level.coerceIn(1, LEVEL_MAKS_CLAN) / 50)

/** Siapa saja yang boleh memulai/mengontrol nobar (Clan Hall). */
internal fun bisaHostNobar(role: String?): Boolean = peringkatJabatan(role) >= peringkatJabatan("officer")

private data class InfoRole(
    val kode: String,
    val deskripsi: String,
    val kemampuan: String,
    val warna: Color,
)

private val DAFTAR_INFO_ROLE = listOf(
    InfoRole(
        "leader",
        "Pemimpin clan. Ada 4 slot Leader: 1 Pemilik dan 3 Leader tambahan yang diangkat Pemilik.",
        "Kontrol penuh: kelola identitas & pengaturan clan, atur semua role di bawahnya, review request join, undang, pengumuman, moderasi chat, kelola kas (gacha & beli slot anggota), jalankan nobar, dan kick anggota. Khusus Pemilik: angkat/turunkan Leader tambahan, pindah Pemilik, dan hapus clan.",
        Color(0xFFF5C451),
    ),
    InfoRole(
        "vice",
        "Tangan kanan Leader. Menjaga clan tetap jalan meskipun Leader lagi sibuk.",
        "Ubah identitas clan, atur Admiral/Officer/Member, review request join, undang, pengumuman (boleh disematkan), moderasi chat, kick role di bawahnya, tarik gacha & pasang emblem, dan bantu buka nobar.",
        Color(0xFF7C6CF0),
    ),
    InfoRole(
        "admiral",
        "Pengurus senior yang ikut mengawasi ritme member dan aktivitas clan.",
        "Atur Officer dan Member, review request join, undang, pengumuman (boleh disematkan), moderasi chat, kick role di bawahnya, plus kontrol penuh saat nobar berjalan.",
        Color(0xFFFB923C),
    ),
    InfoRole(
        "officer",
        "Pengurus harian. Menyambut member baru dan menjaga suasana chat & event tetap hidup.",
        "Review request join, undang, pasang pengumuman, moderasi chat, kick Member, dan mulai / kontrol nobar. Belum bisa mengatur role.",
        Color(0xFF38BDF8),
    ),
    InfoRole(
        "member",
        "Anggota utama clan. Fokus ikut aktivitas, donate, dan naik XP bareng.",
        "Donate ke treasury, klaim daily clan, gabung Nobar & Clan Chat, ikut nobar, dan bantu kontribusi clan naik level.",
        Color(0xFF94A3B8),
    ),
)

/**
 * Sheet penjelasan role clan. Role milik pemakai ditampilkan paling atas ("Role dipilih"),
 * sisanya menyusul urut dari yang paling berwenang. Tanpa garis tepi, mengikuti gaya kartu Clan.
 */
@Composable
internal fun ClanRoleInfoSheet(roleSaya: String?, onDismiss: () -> Unit) {
    val milik = DAFTAR_INFO_ROLE.firstOrNull { it.kode == (roleSaya ?: "member") } ?: DAFTAR_INFO_ROLE.last()
    val lainnya = DAFTAR_INFO_ROLE.filter { it.kode != milik.kode }
    KyoraSheet(onDismiss = onDismiss, permukaanKaca = true, tinggiMaks = 0.9f) {
        SheetHeader("Role Clan", "Pembagian peran untuk bantu mengelola clan.", KyoraIcons.Info)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelBagian("ROLE DIPILIH")
            KartuRole(milik, utama = true)
            LabelBagian("URUTAN ROLE LAINNYA")
            lainnya.forEach { KartuRole(it, utama = false) }
        }
    }
}

@Composable
private fun LabelBagian(teks: String) {
    Text(teks, color = KyoraMutedForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
}

@Composable
private fun KartuRole(info: InfoRole, utama: Boolean) {
    val bentuk = RoundedCornerShape(22.dp)
    val latar = Brush.verticalGradient(
        listOf(info.warna.copy(alpha = if (utama) 0.28f else 0.16f), info.warna.copy(alpha = if (utama) 0.10f else 0.05f)),
    )
    Column(
        Modifier.fillMaxWidth().clip(bentuk).background(latar).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(labelRoleClan(info.kode), color = KyoraForeground, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            if (info.kode == "leader") {
                Text(
                    "$SLOT_LEADER_CLAN slot Leader",
                    color = Color(0xFF241A00),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(info.warna).padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Text(info.deskripsi, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
        Text(info.kemampuan, color = KyoraMutedForeground, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
