package com.kyora.app.ui.screens

import androidx.compose.foundation.background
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
import com.kyora.app.data.ClanContributor
import com.kyora.app.data.ClanDonationRow
import com.kyora.app.data.ClanLevelItem
import com.kyora.app.data.ClanMemberItem
import com.kyora.app.data.ClanSummary
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.LencanaPeran
import com.kyora.app.ui.components.NamaBercentang
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kodeBingkaiUntuk
import com.kyora.app.ui.components.warnaCentang
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.icons.RoleBadgeChip
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraSuccess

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
            .background(warna.copy(alpha = 0.34f))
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
    tier: String = "",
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
            BentukBadgeClan(
                tier = tier.ifBlank { "bulat" },
                warna = warna,
                ukuran = ukuran * 0.78f,
            )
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
    badgeTier: String = "bulat",
    topContributors: List<ClanContributor> = emptyList(),
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val bentuk = RoundedCornerShape(24.dp)
    val aksen = warnaIdentitasClan(clan)
    val emblemAktif = emblemIdentitasClan(clan, badgeTier.ifBlank { tierDariLevel(level) })
    val policyLabel = when (clan.joinPolicy) {
        "approval" -> "Persetujuan"
        "invite" -> "Undangan"
        else -> "Terbuka"
    }
    Column(
        modifier
            .fillMaxWidth()
            .bannerKacaClan(bentuk, aksen)
            .then(if (onClick != null) Modifier.kyoraClickable(onClick = onClick) else Modifier),
    ) {
        if (clan.bannerUrl.isNotBlank()) {
            Box(Modifier.fillMaxWidth().height(92.dp)) {
                AsyncImage(
                    model = clan.bannerUrl,
                    contentDescription = clan.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(92.dp),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.12f), Color(0xCC12101F)))),
                )
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoClanBulat(clan.logoUrl, clan.tag, aksen, 60.dp, ring = if (level >= 35) KyoraGold else aksen, tier = emblemAktif)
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagBadgeGlow(clan.tag, aksen)
                    Text(
                        "${labelTier(badgeTier)} · $policyLabel",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
        if (topContributors.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                topContributors.take(3).forEach { contributor ->
                    UserAvatar(
                        name = contributor.name,
                        avatarUrl = contributor.avatarUrl,
                        size = 30.dp,
                        userId = contributor.userId,
                        frameStyle = contributor.avatarFrame,
                        animasi = false,
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    "Kontributor clan",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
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
                    .background(ClanUngu),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(xpLabel, color = KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("+${formatRupiah(weeklyXp)} minggu ini", color = aksen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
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
            .background(ClanKaca)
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
                    .background(if (aktif) ClanUnguPenuh else Color.Transparent)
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
            .background(if (aktif) ClanUnguPenuh else ClanUnguPenuh.copy(alpha = 0.32f))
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
            .background(ClanKaca)
            .padding(13.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(KyoraIcons.Info, contentDescription = null, tint = ClanUngu, modifier = Modifier.size(18.dp))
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
            .background(ClanKaca)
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
    level: Int = 1,
    modifier: Modifier = Modifier,
    aksenId: String = nama,
    onClick: () -> Unit,
) {
    val warna = warnaClan(aksenId)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ClanKaca)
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
        LogoClanBulat(logoUrl, tag, warna, 44.dp, ring = if (peringkat <= 3) KyoraGold else warna.copy(alpha = 0.8f), tier = tierDariLevel(level))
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
            if (teksAksen.isNotBlank()) {
                Text(teksAksen, color = ClanUngu, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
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
            .background(ClanKaca)
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(ClanUngu.copy(alpha = 0.55f))
                .padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            UserAvatar(
                name = member.name,
                avatarUrl = member.avatarUrl,
                size = 48.dp,
                userId = member.userId,
                frameStyle = kodeBingkaiUntuk(member.userId, member.avatarFrame),
                animasi = false,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val peranGlobal = UserRole.fromWire(member.userRole)
                NamaBercentang(
                    name = member.name,
                    centang = warnaCentang(
                        member.isDeveloper,
                        peranGlobal,
                        member.tag,
                        member.devTagStyle,
                        member.adminTagStyle,
                        member.userId,
                    ),
                    fontSize = 14f,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (member.online) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(KyoraSuccess))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RoleBadgeChip(member.role)
                LencanaPeran(
                    isOwner = member.isDeveloper,
                    role = UserRole.fromWire(member.userRole),
                    tag = member.tag,
                    devTagStyle = member.devTagStyle,
                    adminTagStyle = member.adminTagStyle,
                    fontSize = 9.5f,
                    userId = member.userId,
                    jarakAwal = 0.dp,
                    levelRank = member.levelRank,
                    donorRank = member.donorRank,
                    giveawayRank = member.giveawayRank,
                )
                Text(
                    "Lv.${member.level}",
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                if (weeklyXp > 0L) "+${ringkasAngka(weeklyXp)}" else ringkasAngka(totalXp),
                color = if (weeklyXp > 0L) ClanUngu else KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                if (weeklyXp > 0L) "XP minggu" else "Total XP",
                color = KyoraMutedForeground,
                fontSize = 9.5.sp,
                maxLines = 1,
            )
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
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ClanKaca)
                .padding(12.dp),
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

/** Baris kontributor clan (3 teratas): kartu daftar polos seperti daftar clan, lengkap dengan bingkai & lencana. */
@Composable
internal fun BarisKontributorClan(
    peringkat: Int,
    kontributor: ClanContributor,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val peranGlobal = UserRole.fromWire(kontributor.userRole)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ClanKaca)
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "#$peringkat",
            color = if (peringkat <= 3) KyoraGold else KyoraMutedForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.width(30.dp),
        )
        UserAvatar(
            name = kontributor.name,
            avatarUrl = kontributor.avatarUrl,
            size = 44.dp,
            userId = kontributor.userId,
            frameStyle = kontributor.avatarFrame.ifBlank { kodeBingkaiUntuk(kontributor.userId, kontributor.avatarFrame) },
            animasi = false,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NamaBercentang(
                    name = kontributor.name,
                    centang = warnaCentang(
                        kontributor.isDeveloper,
                        peranGlobal,
                        kontributor.tag,
                        kontributor.devTagStyle,
                        kontributor.adminTagStyle,
                        kontributor.userId,
                    ),
                    fontSize = 13.5f,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            LencanaPeran(
                isOwner = kontributor.isDeveloper,
                role = peranGlobal,
                tag = kontributor.tag,
                devTagStyle = kontributor.devTagStyle,
                adminTagStyle = kontributor.adminTagStyle,
                fontSize = 9.5f,
                userId = kontributor.userId,
                jarakAwal = 0.dp,
                levelRank = kontributor.levelRank,
                donorRank = kontributor.donorRank,
                giveawayRank = kontributor.giveawayRank,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "${formatRupiah(kontributor.totalDonated)} Kyrstal",
            color = KyoraMutedForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}


/** Warna aksen role clan (konsisten di daftar anggota, donasi, dan riwayat gacha). */
internal fun warnaRoleClan(role: String): Color = when (role.lowercase()) {
    "leader" -> Color(0xFFF5C451)
    "vice" -> Color(0xFFA78BFA)
    "admiral" -> Color(0xFFFB923C)
    "officer" -> Color(0xFF38BDF8)
    else -> Color(0xFF94A3B8)
}

/** Label singkat role clan untuk pil kecil di bawah avatar. */
internal fun labelRoleRingkas(role: String): String = when (role.lowercase()) {
    "leader" -> "LEADER"
    "vice" -> "VICE LEADER"
    "admiral" -> "ADMIRAL"
    "officer" -> "OFFICER"
    else -> "MEMBER"
}

/** Pil role ringkas berwarna (ditaruh di bawah avatar atau sejajar ID). */
@Composable
internal fun PilRoleRingkas(role: String, modifier: Modifier = Modifier) {
    val warna = warnaRoleClan(role)
    val teksGelap = role.lowercase() in setOf("leader", "admiral", "officer")
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(warna.copy(alpha = if (role.lowercase() == "member") 0.24f else 0.92f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            labelRoleRingkas(role),
            color = if (teksGelap) Color(0xFF14111E) else Color.White,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
    }
}

/** Header bagian dengan garis aksen vertikal di kiri (seperti Menu Clan & Riwayat Pull). */
@Composable
internal fun SectionHeaderAksen(
    judul: String,
    aksen: Color = ClanUngu,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(aksen),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            judul.uppercase(),
            color = KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.9.sp,
            maxLines = 1,
        )
    }
}

/**
 * Lencana pita tag + emblem clan (dipakai di hero beranda, baris anggota, Menu Clan, dan riwayat gacha).
 * Tetap memakai permukaan kaca gelap dan warna identitas/gacha clan Kyora.
 */
@Composable
internal fun ClanTagRibbon(
    tag: String,
    warna: Color,
    emblemTier: String = "bulat",
    compact: Boolean = false,
    showCrown: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tinggi = if (compact) 24.dp else 40.dp
    val ukuranEmblem = if (compact) 24.dp else 40.dp
    val fontTag = if (compact) 9.5.sp else 14.sp
    val padKanan = if (compact) 10.dp else 16.dp
    val padKiri = if (compact) 6.dp else 10.dp
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        warna.copy(alpha = 0.42f),
                        warna.copy(alpha = 0.22f),
                        Color(0xFF1E1A30).copy(alpha = 0.85f),
                    ),
                ),
            )
            .padding(end = padKanan),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(ukuranEmblem)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(if (showCrown) KyoraGold else warna, warna.copy(alpha = 0.7f))))
                .padding(if (compact) 1.5.dp else 2.5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(ukuranEmblem - if (compact) 3.dp else 5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF171424)),
                contentAlignment = Alignment.Center,
            ) {
                BentukBadgeClan(
                    tier = emblemTier.ifBlank { "bulat" },
                    warna = if (showCrown) KyoraGold else warna,
                    ukuran = ukuranEmblem * 0.72f,
                )
            }
        }
        Spacer(Modifier.width(padKiri))
        Text(
            tag.uppercase(),
            color = Color.White,
            fontSize = fontTag,
            fontWeight = FontWeight.Black,
            letterSpacing = if (compact) 0.6.sp else 1.2.sp,
            maxLines = 1,
        )
    }
}

/**
 * Baris anggota clan bergaya referensi (avatar + pil role di bawahnya, nama + #ID, pita tag + Lvl + Grade,
 * dan dua pil stat kanan: total donasi & total XP).
 */
@Composable
internal fun BarisAnggotaWibuku(
    member: ClanMemberItem,
    clanTag: String,
    clanColor: Color,
    clanEmblem: String,
    clanShowCrown: Boolean,
    grade: Int,
    totalDonated: Long,
    totalXp: Long,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val peranGlobal = UserRole.fromWire(member.userRole)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ClanKaca)
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.width(64.dp),
        ) {
            UserAvatar(
                name = member.name,
                avatarUrl = member.avatarUrl,
                size = 46.dp,
                userId = member.userId,
                frameStyle = kodeBingkaiUntuk(member.userId, member.avatarFrame),
                animasi = false,
            )
            PilRoleRingkas(member.role)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                NamaBercentang(
                    name = member.name,
                    centang = warnaCentang(
                        member.isDeveloper,
                        peranGlobal,
                        member.tag,
                        member.devTagStyle,
                        member.adminTagStyle,
                        member.userId,
                    ),
                    fontSize = 13.5f,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (member.publicId.isNotBlank()) {
                    Text(
                        "#${member.publicId}",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClanTagRibbon(
                    tag = clanTag,
                    warna = clanColor,
                    emblemTier = clanEmblem,
                    compact = true,
                    showCrown = clanShowCrown,
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ClanUngu.copy(alpha = 0.24f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        "Lvl. ${formatRupiah(member.level.toLong())}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            if (grade > 0) {
                val warnaGrade = when {
                    grade >= 15 -> KyoraGold
                    grade >= 8 -> ClanUngu
                    else -> Color(0xFF94A3B8)
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(warnaGrade.copy(alpha = 0.22f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        "Grade ${angkaRomawi(grade)}",
                        color = warnaGrade,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(ClanIcons.WalletHexActive, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(12.dp))
                Text(
                    ringkasAngka(totalDonated),
                    color = KyoraForeground,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(KyoraIcons.Star, contentDescription = null, tint = KyoraGold, modifier = Modifier.size(12.dp))
                Text(
                    ringkasAngka(totalXp),
                    color = KyoraForeground,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Baris tabel donasi bergaya referensi: #, Avatar + Nama + Role, Hari ini, Mingguan, Total. */
@Composable
internal fun BarisDonasiWibuku(
    peringkat: Int,
    row: ClanDonationRow,
    adaTarget: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ClanKaca.copy(alpha = 0.55f))
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            peringkat.toString(),
            color = if (peringkat <= 3) KyoraGold else KyoraMutedForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(22.dp),
        )
        Spacer(Modifier.width(6.dp))
        UserAvatar(
            name = row.name,
            avatarUrl = row.avatarUrl,
            size = 34.dp,
            userId = row.userId,
            animasi = false,
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1.35f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                row.name,
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            PilRoleRingkas(row.role)
        }
        Row(
            Modifier.weight(0.75f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (adaTarget && row.targetMet && row.todayDonated > 0L) {
                Icon(KyoraIcons.CheckCircle, contentDescription = null, tint = KyoraSuccess, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
            }
            Text(
                ringkasAngka(row.todayDonated),
                color = if (row.todayDonated > 0L) KyoraForeground else KyoraMutedForeground,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        Text(
            ringkasAngka(row.weekDonated),
            color = KyoraForeground.copy(alpha = 0.85f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.7f),
        )
        Text(
            ringkasAngka(row.totalDonated),
            color = KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.65f),
        )
    }
}
