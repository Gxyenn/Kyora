package com.kyora.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.data.ClanSummary
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary

/** Warna identitas clan: tetap untuk ID yang sama, supaya tiap clan punya ciri sendiri. */
@Composable
internal fun warnaClan(id: String): Color {
    val palet = listOf(KyoraPrimary, Color(0xFF38BDF8), Color(0xFF2DD4BF), KyoraGold, Color(0xFFFF6B9D))
    return palet[Math.floorMod(id.hashCode(), palet.size)]
}

/** Parse kode hex warna kosmetik gacha (mis. "#F5C451"), kembali ke fallback bila kosong/tidak valid. */
internal fun parseWarnaHex(hex: String?, fallback: Color): Color {
    val clean = hex?.trim().orEmpty()
    if (!clean.startsWith("#") || (clean.length != 7 && clean.length != 9)) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(clean)) }.getOrDefault(fallback)
}

/** Warna identitas aktif clan: utamakan warna gacha terpasang, lalu warna bawaan ID clan. */
@Composable
internal fun warnaIdentitasClan(clan: ClanSummary): Color =
    parseWarnaHex(clan.equippedColorHex, warnaClan(clan.id))

/** Bentuk emblem aktif clan: utamakan emblem gacha terpasang, lalu tier level clan. */
internal fun emblemIdentitasClan(clan: ClanSummary, fallbackTier: String = ""): String =
    clan.equippedEmblemIcon.ifBlank { fallbackTier.ifBlank { tierDariLevel(clan.level) } }

internal fun tierDariSeed(seed: String): String = when (Math.floorMod(seed.hashCode(), 5)) {
    0 -> "bulat"
    1 -> "perisai"
    2 -> "bintang"
    3 -> "kristal"
    else -> "mahkota"
}

internal fun tierDariLevel(level: Int): String = when {
    level >= 50 -> "mahkota"
    level >= 35 -> "kristal"
    level >= 20 -> "bintang"
    level >= 10 -> "perisai"
    else -> "bulat"
}

/** Lambang clan: memakai emblem gacha terpasang atau bentuk badge sesuai tier level clan. */
@Composable
internal fun EmblemClan(
    logoUrl: String,
    tag: String,
    warna: Color,
    ukuran: Dp,
    tier: String = "",
    level: Int = 1,
) {
    val bentuk = RoundedCornerShape(ukuran * 0.28f)
    val bentukAktif = tier.ifBlank { tierDariLevel(level) }
    Box(
        Modifier
            .size(ukuran)
            .clip(bentuk)
            .background(KyoraCard)
            .background(warna.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center,
    ) {
        BentukBadgeClan(bentukAktif, warna, ukuran * 0.72f)
    }
}

/**
 * Banner Clan ringkas: sampul (bila ada), lambang, nama, level, dan jumlah anggota.
 * Tidak menampilkan XP mentah; progres level tetap dihitung di backend.
 */
@Composable
internal fun BannerClanProfil(
    clan: ClanSummary,
    level: Int,
    modifier: Modifier = Modifier,
    progres: Float? = null,
    keteranganXp: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val bentuk = RoundedCornerShape(22.dp)
    val aksen = warnaIdentitasClan(clan)
    Column(
        modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(ClanKaca)
            .then(if (onClick != null) Modifier.kyoraClickable(onClick = onClick) else Modifier),
    ) {
        if (clan.bannerUrl.isNotBlank()) {
            val kilau = if (isReduceMotion()) Modifier else Modifier.kilauBanner(ClanUngu)
            Box(Modifier.fillMaxWidth().height(100.dp).then(kilau)) {
                AsyncImage(
                    model = clan.bannerUrl,
                    contentDescription = clan.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                )
            }
        } else {
            Box(
                Modifier.fillMaxWidth().height(68.dp).bannerKacaClan(RoundedCornerShape(0.dp)),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    ClanIcons.ClanCrestActive,
                    contentDescription = null,
                    tint = ClanUngu.copy(alpha = 0.70f),
                    modifier = Modifier.padding(end = 20.dp).size(46.dp),
                )
            }
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                EmblemClan(clan.logoUrl, clan.tag, aksen, 56.dp, tier = emblemIdentitasClan(clan, tierDariLevel(level)), level = level)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        clan.name,
                        color = KyoraForeground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "[${clan.tag}] · Level $level · ${clan.memberCount}/${clan.maxMembers} anggota",
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (progres != null) {
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f))) {
                    Box(Modifier.fillMaxWidth(progres.coerceIn(0f, 1f)).height(6.dp).background(aksen))
                }
            }
            if (keteranganXp != null) {
                Text(keteranganXp, color = KyoraMutedForeground, fontSize = 11.sp)
            }
        }
    }
}

/**
 * Badge clan kecil di samping nama (chat, komentar, daftar). Bentuk, warna, dan emblem
 * mengikuti gaya yang dipasang ketua clan, jadi seluruh anggota tampil seragam.
 */
@Composable
fun LencanaClanChip(lencana: com.kyora.app.data.LencanaClan, fontSize: Float = 9.5f) {
    val warna = parseWarnaHex(lencana.warnaHex, KyoraPrimary)
    val bentuk = lencana.emblem.ifBlank { lencana.tier.ifBlank { "bulat" } }
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(warna.copy(alpha = 0.18f))
            .padding(start = 4.dp, end = 7.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BentukBadgeClan(bentuk, warna, (fontSize + 4f).dp)
        Spacer(Modifier.width(3.dp))
        Text(
            lencana.tag.uppercase(),
            color = warna,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
        )
    }
}
