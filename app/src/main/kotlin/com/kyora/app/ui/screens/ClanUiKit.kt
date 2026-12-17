package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.data.ClanLevelItem
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ClanSummary
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.icons.RoleBadgeChip
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraHairline
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraSuccess

/** Palet gelap cosmic aurora untuk komponen clan (tetap turunan aksen Kyora). */
internal val ClanHeroMulai = Color(0xFF2A1E4A)
internal val ClanHeroTengah = Color(0xFF1B1630)
internal val ClanHeroAkhir = Color(0xFF12202B)
internal val ClanInfoLatar = Color(0xFF1C1B33)

internal fun warnaTierClan(tier: String): Color = when (tier) {
    "perisai" -> KyoraPrimary
    "bintang" -> Color(0xFF38BDF8)
    "kristal" -> Color(0xFFA855F7)
    "mahkota" -> KyoraGold
    else -> Color(0xFF94A3B8)
}

/** Badge tag/marga bergaya pita bercahaya, tetap memakai palet ungu Kyora. */
@Composable
internal fun TagBadgeGlow(teks: String, warna: Color = KyoraPrimary, modifier: Modifier = Modifier) {
    val bentuk = RoundedCornerShape(50)
    Box(
        modifier
            .clip(bentuk)
            .background(Brush.horizontalGradient(listOf(warna.copy(alpha = 0.42f), warna.copy(alpha = 0.18f))))
            .border(1.dp, warna.copy(alpha = 0.62f), bentuk)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            teks.uppercase(),
            color = Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}

/** Logo clan bulat dengan cincin bercahaya (ring emas/ungu). */
@Composable
internal fun LogoClanBulat(
    logoUrl: String,
    tag: String,
    warna: Color,
    ukuran: Dp = 56.dp,
    ring: Color = KyoraGold,
) {
    val luar = ukuran + 8.dp
    Box(
        Modifier
            .size(luar)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(ring, warna, ring))),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(ukuran)
                .clip(CircleShape)
                .background(Color(0xFF1B1828)),
            contentAlignment = Alignment.Center,
        ) {
            if (logoUrl.isNotBlank()) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = tag,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(ukuran).clip(CircleShape),
                )
            } else {
                Text(
                    tag.take(3).uppercase(),
                    color = KyoraForeground,
                    fontSize = (ukuran.value * 0.28f).sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Header kartu clan gaya referensi: gradient gelap, logo ber-ring, stat ringkas, progress tipis. */
@Composable
internal fun HeroClanCard(
    clan: ClanSummary,
    level: Int,
    progress: Float,
    xpLabel: String,
    weeklyXp: Long,
    weeklyRank: Int?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val bentuk = RoundedCornerShape(24.dp)
    val aksen = warnaClan(clan.id)
    Column(
        modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(Brush.linearGradient(listOf(ClanHeroMulai, ClanHeroTengah, ClanHeroAkhir)))
            .border(1.dp, Color.White.copy(alpha = 0.12f), bentuk)
            .then(if (onClick != null) Modifier.kyoraClickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoClanBulat(clan.logoUrl, clan.tag, aksen, 60.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        clan.name,
                        color = KyoraForeground,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                TagBadgeGlow(clan.tag, aksen)
            }
        }
        if (clan.description.isNotBlank()) {
            Text(
                clan.description,
                color = KyoraForeground.copy(alpha = 0.78f),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatHero("Lv $level", "Level", Modifier.weight(1f))
            StatHero("${clan.memberCount}/${clan.maxMembers}", "Anggota", Modifier.weight(1f))
            StatHero(formatRupiah(weeklyXp), "Minggu ini", Modifier.weight(1f))
            StatHero(weeklyRank?.let { "#$it" } ?: "—", "Peringkat", Modifier.weight(1f))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.10f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(KyoraPrimary, Color(0xFF38BDF8)))),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(xpLabel, color = KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("+${formatRupiah(weeklyXp)} minggu ini", color = Color(0xFF9B8CFF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatHero(nilai: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(nilai, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, color = KyoraMutedForeground, fontSize = 10.sp, maxLines = 1)
    }
}

/** Segmented tab pill (track gelap, tab aktif ungu penuh). */
@Composable
internal fun SegmentedTabClan(
    items: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF1B1926))
            .border(1.dp, KyoraHairline, RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (kode, label) ->
            val aktif = selected == kode
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (aktif) KyoraAksiIsi else Color.Transparent)
                    .kyoraClickable { onSelect(kode) }
                    .padding(vertical = 9.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (aktif) Color.White else KyoraMutedForeground,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Tombol pill lebar (aktif ungu penuh, nonaktif redup). */
@Composable
internal fun TombolPilLebar(
    label: String,
    ikon: ImageVector,
    modifier: Modifier = Modifier,
    aktif: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(50))
            .background(if (aktif) KyoraAksiIsi else KyoraAksiIsi.copy(alpha = 0.32f))
            .then(if (aktif) Modifier.kyoraClickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ikon, contentDescription = null, tint = if (aktif) Color.White else Color.White.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            color = if (aktif) Color.White else Color.White.copy(alpha = 0.6f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** Banner info gelap kebiruan seperti referensi, tetap ungu-navy Kyora. */
@Composable
internal fun BannerInfoClan(teks: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ClanInfoLatar)
            .border(1.dp, KyoraPrimary.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
            .padding(13.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(KyoraIcons.Info, contentDescription = null, tint = Color(0xFF9B8CFF), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Text(teks, color = KyoraForeground.copy(alpha = 0.86f), fontSize = 12.sp, lineHeight = 17.sp)
    }
}

/** Kartu satu tingkat clan: Lv + ceklis, nama, syarat, badge tier kanan. */
@Composable
internal fun KartuLevelClan(item: ClanLevelItem, modifier: Modifier = Modifier) {
    val warna = warnaTierClan(item.badgeTier)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(KyoraCard)
            .border(1.dp, if (item.achieved) warna.copy(alpha = 0.22f) else KyoraHairline, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(42.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Lv ${item.level}", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
            if (item.achieved) {
                Icon(KyoraIcons.CheckCircle, contentDescription = "Tercapai", tint = KyoraSuccess, modifier = Modifier.size(16.dp))
            } else {
                Icon(KyoraIcons.Lock, contentDescription = "Terkunci", tint = KyoraMutedForeground.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Tingkat ${item.name}", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(
                "${formatRupiah(item.minXp)} EXP · maks ${item.maxMembers} anggota · ${item.maxVice} wakil",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        TagBadgeGlow(item.badgeLabel, warna)
    }
}

/** Baris clan berperingkat untuk jelajah & papan peringkat. */
@Composable
internal fun BarisClanPeringkat(
    peringkat: Int,
    logoUrl: String,
    tag: String,
    nama: String,
    sub: String,
    teksAksen: String,
    modifier: Modifier = Modifier,
    aksenId: String = nama,
    onClick: () -> Unit,
) {
    val warna = warnaClan(aksenId)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraHairline, RoundedCornerShape(20.dp))
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            peringkat.toString(),
            color = if (peringkat <= 3) KyoraGold else KyoraMutedForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(24.dp),
        )
        Spacer(Modifier.width(6.dp))
        LogoClanBulat(logoUrl, tag, warna, 44.dp, ring = if (peringkat <= 3) KyoraGold else warna.copy(alpha = 0.8f))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    nama,
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                TagBadgeGlow(tag, warna)
            }
            Text(sub, color = KyoraMutedForeground, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(teksAksen, color = Color(0xFF9B8CFF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Baris anggota: avatar ber-glow, nama tebal, badge role berwarna, kontribusi XP nyata. */
@Composable
internal fun BarisAnggotaClan(
    member: ClanMemberItem,
    weeklyXp: Long,
    totalXp: Long,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val warna = warnaClan(member.userId)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraHairline, RoundedCornerShape(20.dp))
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(warna, KyoraPrimary, KyoraGold)))
                .padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            UserAvatar(name = member.name, avatarUrl = member.avatarUrl, size = 44.dp, userId = member.userId, animasi = false)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    member.name,
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (member.online) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(KyoraSuccess))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RoleBadgeChip(member.role)
                Text(
                    "${formatRupiah(weeklyXp)} EXP minggu ini · total ${formatRupiah(totalXp)}",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Ikon item gacha dari nama ikon backend (ClanIcons / titik warna). */
@Composable
internal fun IkonItemGacha(kind: String, icon: String, warna: Color, modifier: Modifier = Modifier) {
    val bentuk = RoundedCornerShape(10.dp)
    Box(
        modifier
            .clip(bentuk)
            .background(warna.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            kind == "warna" -> Box(Modifier.size(16.dp).clip(CircleShape).background(warna))
            icon == "perisai" -> Icon(ClanIcons.BadgePerisai, null, tint = warna, modifier = Modifier.size(18.dp))
            icon == "bintang" -> Icon(ClanIcons.BadgeBintang, null, tint = warna, modifier = Modifier.size(18.dp))
            icon == "kristal" -> Icon(ClanIcons.BadgeKristal, null, tint = warna, modifier = Modifier.size(18.dp))
            icon == "mahkota" -> Icon(ClanIcons.BadgeMahkota, null, tint = warna, modifier = Modifier.size(18.dp))
            else -> Icon(ClanIcons.CosmeticBadge, null, tint = warna, modifier = Modifier.size(18.dp))
        }
    }
}

/** Isi tab Level (dipakai di layar detail yang bisa digulir). */
@Composable
internal fun KontenLevelClan(data: com.kyora.app.data.ClanLevelData, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BannerInfoClan(
            "EXP clan berasal dari donasi anggota (1 Kyrstal = 10 XP, sebelum bonus). Tiap tingkat menaikkan syarat XP, kapasitas anggota mengikuti pengaturan clan, dan kuota wakil mengikuti aturan role server.",
        )
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard)
                .border(1.dp, KyoraHairline, RoundedCornerShape(18.dp)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Level saat ini", color = KyoraMutedForeground, fontSize = 11.sp)
                Text("Lv ${data.currentLevel} · ${data.badgeLabel}", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Black)
                Text(
                    "${formatRupiah(data.xp)} EXP · maks ${data.maxMembers} anggota · kuota wakil dari server",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                )
            }
            TagBadgeGlow(data.badgeLabel, warnaTierClan(data.badgeTier))
        }
        data.groups.forEach { g ->
            Text(
                g.label,
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            g.levels.forEach { lv -> KartuLevelClan(lv) }
        }
    }
}
