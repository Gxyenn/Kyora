package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.border
import androidx.compose.runtime.remember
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
    "bulat" -> Color(0xFF94A3B8)
    else -> parseWarnaHex(warnaTingkatClan(indeksDariKodeTier(tier)), Color(0xFF94A3B8))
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
        "invite" -> "Undangan"
        "approval" -> "Persetujuan"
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
            LencanaClanBadge(
                tag = clan.tag,
                tier = tierDariLevel(level),
                level = level,
                warnaHex = clan.equippedColorHex,
                emblem = clan.equippedEmblemIcon,
                tinggi = 41.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    clan.name,
                    color = KyoraForeground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Lv $level",
                        color = KyoraGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        " · ${namaTingkatLevelClan(level)} · $policyLabel",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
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
                        frameStyle = kodeBingkaiUntuk(contributor.userId, contributor.avatarFrame),
                        animasi = true,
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
internal fun StatHero(nilai: String, label: String, modifier: Modifier = Modifier) {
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
                "${formatRupiah(item.minXp)} EXP · maks ${item.maxMembers} anggota\n" +
                    "${item.maxLeader} leader · ${item.maxVice} vice · ${item.maxAdmiral} admiral · ${item.maxOfficer} officer",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        TagBadgeGlow("${item.badgeLabel} ${romawiPeringkat(item.badgePeringkat)}", warna)
    }
}

/**
 * Bentuk plat pita untuk baris clan di leaderboard: sudut kiri membulat, ujung kanan meruncing
 * seperti pita badge. Satu bentuk konsisten menggantikan campuran lingkaran & kotak.
 */
internal class BentukPlatClan(private val radius: Float, private val potong: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): androidx.compose.ui.graphics.Outline {
        val w = size.width
        val h = size.height
        val r = radius.coerceAtMost(h / 2f)
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(r, 0f)
            lineTo(w - potong, 0f)
            lineTo(w, h / 2f)
            lineTo(w - potong, h)
            lineTo(r, h)
            quadraticBezierTo(0f, h, 0f, h - r)
            lineTo(0f, r)
            quadraticBezierTo(0f, 0f, r, 0f)
            close()
        }
        return androidx.compose.ui.graphics.Outline.Generic(p)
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
    bannerUrl: String = "",
    equippedColorHex: String = "",
    equippedEmblemIcon: String = "",
    modifier: Modifier = Modifier,
    aksenId: String = nama,
    onClick: () -> Unit,
) {
    val warna = parseWarnaHex(equippedColorHex, warnaClan(aksenId))
    val bentuk = equippedEmblemIcon.ifBlank { tierDariLevel(level) }
    val warnaRank = when (peringkat) {
        1 -> KyoraGold
        2 -> Color(0xFFE2E8F0)
        3 -> Color(0xFFCD7F32)
        else -> KyoraMutedForeground
    }
    val kerapatan = androidx.compose.ui.platform.LocalDensity.current
    val bentukPlat = remember(kerapatan) { with(kerapatan) { BentukPlatClan(18.dp.toPx(), 16.dp.toPx()) } }
    Box(
        modifier
            .fillMaxWidth()
            .clip(bentukPlat)
            .background(ClanKaca)
            .then(
                if (peringkat in 1..3) Modifier.border(1.dp, warnaRank.copy(alpha = 0.55f), bentukPlat) else Modifier,
            )
            .kyoraClickable(onClick = onClick),
    ) {
        // Garis aksen peringkat di tepi kiri.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(4.dp)
                .fillMaxHeight(0.62f)
                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                .background(if (peringkat in 1..3) warnaRank else warna.copy(alpha = 0.7f)),
        )
        if (bannerUrl.isNotBlank()) {
            AsyncImage(
                model = bannerUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xCC0D0B14),
                                Color(0x990D0B14),
                                warna.copy(alpha = 0.24f),
                            ),
                        ),
                    ),
            )
        } else {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                warna.copy(alpha = 0.22f),
                                warna.copy(alpha = 0.06f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 26.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                peringkat.toString(),
                color = warnaRank,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(26.dp),
            )
            Spacer(Modifier.width(6.dp))
            LencanaClanBadge(
                tag = tag,
                tier = tierDariLevel(level),
                level = level,
                warnaHex = equippedColorHex,
                emblem = equippedEmblemIcon,
                tinggi = 35.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    nama,
                    color = KyoraForeground,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Lv $level",
                        color = KyoraGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        " · ${namaTingkatLevelClan(level)}",
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (sub.isNotBlank()) {
                    Text(sub, color = KyoraMutedForeground, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (teksAksen.isNotBlank()) {
                    Text(teksAksen, color = warna, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Baris anggota: avatar ber-glow, nama tebal + level, badge role & lencana rapi (FlowRow), kontribusi XP. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BarisAnggotaClan(
    member: ClanMemberItem,
    weeklyXp: Long,
    totalXp: Long,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val peranGlobal = UserRole.fromWire(member.userRole)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ClanKaca)
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(
            name = member.name,
            avatarUrl = member.avatarUrl,
            size = 46.dp,
            userId = member.userId,
            frameStyle = kodeBingkaiUntuk(member.userId, member.avatarFrame),
            animasi = true,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                Text(
                    "Lv.${formatRupiah(member.level.toLong())}",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RoleBadgeChip(member.role)
                LencanaPeran(
                    isOwner = member.isDeveloper,
                    role = peranGlobal,
                    tag = member.tag,
                    devTagStyle = member.devTagStyle,
                    adminTagStyle = member.adminTagStyle,
                    fontSize = 10.5f,
                    userId = member.userId,
                    jarakAwal = 0.dp,
                    levelRank = member.levelRank,
                    donorRank = member.donorRank,
                    giveawayRank = member.giveawayRank,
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
                softWrap = false,
            )
            Text(
                if (weeklyXp > 0L) "XP minggu" else "Total XP",
                color = KyoraMutedForeground,
                fontSize = 9.5.sp,
                maxLines = 1,
                softWrap = false,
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
            "EXP clan berasal dari donasi anggota (1 Kyrstal = 10 XP, sebelum bonus). Tiap kenaikan level menambah kapasitas anggota (+1 tiap 5 level) dan kuota Officer (+1 tiap 5 level).",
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
                    "${formatRupiah(data.xp)} EXP · maks ${data.maxMembers} anggota · maks ${kuotaOfficerClan(data.currentLevel)} officer",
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
            animasi = true,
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
