package com.kyora.app.ui.components

import com.kyora.app.data.XpStore
import com.kyora.app.data.ProfilRiwayat
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.PublicProfile
import com.kyora.app.data.AffinityEntry
import com.kyora.app.data.AffinityKind
import com.kyora.app.data.AffinityProfile
import com.kyora.app.data.FriendEntry
import com.kyora.app.data.FriendProfile
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.screens.IkonRelasi
import com.kyora.app.ui.screens.PetaAfinitas
import com.kyora.app.ui.screens.kilauBanner
import com.kyora.app.ui.screens.BarisChipJenis
import com.kyora.app.ui.screens.PilihJenis
import com.kyora.app.ui.screens.keNode
import com.kyora.app.ui.screens.nodeKosong
import com.kyora.app.ui.screens.warna
import com.kyora.app.ui.theme.latarTema
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.kacaCair

/**
 * Halaman profil pengguna (bukan popup bawah): dibuka seperti halaman lain, dengan tombol
 * kembali di pojok kiri atas.
 *
 * Susunan: sampul (background pilihan pengguna) → foto di tengah menimpa tepi sampul → nama,
 * username, ID, label peran → tiga angka ringkas → tombol aksi → info pendukung.
 *
 * Semua angka berasal dari server (lama bergabung, jumlah komentar, status online / terakhir
 * terlihat). Email hanya tampil bila server mengizinkannya (akun sendiri).
 */
@Composable
fun UserProfileScreen(
    profile: PublicProfile?,
    error: String?,
    isSelf: Boolean,
    onBack: () -> Unit,
    onChat: () -> Unit,
    onEditProfile: () -> Unit = {},
    /** Komentar + riwayat tonton pengguna ini; `null` = belum dimuat. */
    aktivitas: com.kyora.app.data.AktivitasProfil? = null,
    memuatAktivitas: Boolean = false,
    /** Buka episode (dan komentar tertentu bila ada) dari daftar aktivitas. */
    onBukaEpisode: (episodeSlug: String, komentarId: String?) -> Unit = { _, _ -> },
    affinity: AffinityProfile? = null,
    onAffinityRequest: (AffinityKind) -> Unit = {},
    onAffinityDecision: (AffinityEntry, Boolean) -> Unit = { _, _ -> },
    onAffinityCancel: (AffinityEntry) -> Unit = {},
    onAffinityEnd: (AffinityEntry) -> Unit = {},
    onOpenAffinityProfile: (String) -> Unit = {},
    friend: FriendProfile? = null,
    onFriendRequest: () -> Unit = {},
    onFriendDecision: (FriendEntry, Boolean) -> Unit = { _, _ -> },
    onFriendCancel: (FriendEntry) -> Unit = {},
) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    // Latar SAMA dengan latar utama aplikasi (Home): gradasi LatarKyora + tema latar pilihan
    // (Premium) + gelembung. Halaman ini tampil di atas layar lain sehingga perlu latar pekat sendiri.
    Box(
        Modifier
            .fillMaxSize()
            .latarUtama()
            // Menyerap sentuhan supaya halaman di bawahnya tidak ikut tertekan.
            .clickable(
                interactionSource = androidx.compose.runtime.remember {
                    androidx.compose.foundation.interaction.MutableInteractionSource()
                },
                indication = null,
            ) {},
    ) {
        when {
            error != null || profile == null -> {
                Column(Modifier.fillMaxSize()) {
                    KyoraTopBar(title = "Profil", onBack = onBack)
                    if (error == null) ProfilSkeleton() else Box(
                        Modifier.fillMaxWidth().padding(top = 60.dp, start = 24.dp, end = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            error,
                            color = com.kyora.app.ui.theme.KyoraRose,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }

            else -> ProfilIsi(
                profile, isSelf, onBack, onChat, onEditProfile,
                aktivitas, memuatAktivitas, onBukaEpisode,
                affinity, onAffinityRequest, onAffinityDecision, onAffinityCancel, onAffinityEnd, onOpenAffinityProfile,
                friend, onFriendRequest, onFriendDecision, onFriendCancel,
            )
        }
    }
}

@Composable
private fun ProfilIsi(
    profile: PublicProfile,
    isSelf: Boolean,
    onBack: () -> Unit,
    onChat: () -> Unit,
    onEditProfile: () -> Unit,
    aktivitas: com.kyora.app.data.AktivitasProfil?,
    memuatAktivitas: Boolean,
    onBukaEpisode: (String, String?) -> Unit,
    affinity: AffinityProfile?,
    onAffinityRequest: (AffinityKind) -> Unit,
    onAffinityDecision: (AffinityEntry, Boolean) -> Unit,
    onAffinityCancel: (AffinityEntry) -> Unit,
    onAffinityEnd: (AffinityEntry) -> Unit,
    onOpenAffinityProfile: (String) -> Unit,
    friend: FriendProfile?,
    onFriendRequest: () -> Unit,
    onFriendDecision: (FriendEntry, Boolean) -> Unit,
    onFriendCancel: (FriendEntry) -> Unit,
) {
    // Data lencana bersama menang atas payload profil yang bisa tidak lengkap (beberapa sumber
    // hanya mengirim peran tanpa gaya/bingkai). Bila belum tercatat, pakai nilai dari profil.
    val catatan = com.kyora.app.data.ProfilLencana[profile.id]
    val devEfektif = catatan?.developer ?: (profile.isDeveloper || profile.isOwner)
    val adminEfektif = (catatan?.role ?: profile.role) == com.kyora.app.data.UserRole.ADMIN
    val tagEfektif = catatan?.tag ?: profile.tag
    val devTagStyleEfektif = catatan?.devTagStyle ?: profile.devTagStyle
    val adminTagStyleEfektif = catatan?.adminTagStyle ?: profile.adminTagStyle
    val levelRankEfektif = catatan?.levelRank ?: profile.levelRank
    val donorRankEfektif = catatan?.donorRank ?: profile.donorRank
    val giveawayRankEfektif = catatan?.giveawayRank ?: profile.giveawayRank
    var tab by rememberSaveable(profile.id) { mutableIntStateOf(0) }
    val hariBergabung = if (profile.createdAt > 0L) {
        ((System.currentTimeMillis() - profile.createdAt) / 86_400_000L).coerceAtLeast(1L).toString()
    } else {
        "-"
    }
    androidx.compose.runtime.LaunchedEffect(profile.id) { XpStore.minta(profile.id) }
    val xp = XpStore[profile.id]
    val hubungan = if (affinity != null && affinity.visible) affinity.relationships else emptyList()
    val pasangan = hubungan.firstOrNull { it.kind == AffinityKind.PARTNER }
    val terakhir = aktivitas?.takeIf { it.visible }?.riwayat?.firstOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ── Kartu utama: sampul, identitas, angka, dan aksi ─────────────────────────────
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(PERMUKAAN_PROFIL)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(230.dp)) {
                ProfileBackdrop(
                    url = profile.backgroundUrl,
                    blur = profile.backgroundBlur,
                    modifier = Modifier.matchParentSize(),
                    radius = 0.dp,
                    type = profile.backgroundType,
                    scale = profile.backgroundScale,
                    shiftX = profile.backgroundShiftX,
                    shiftY = profile.backgroundShiftY,
                    pudarBawah = 110.dp,
                )
                Box(
                    Modifier
                        .padding(12.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                // Saat online tidak ditampilkan apa-apa; hanya waktu terakhir dilihat saat offline.
                val dilihat = waktuRingkas(profile.lastSeenAt)
                if (!profile.online && dilihat.isNotBlank()) Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TitikStatus(false)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Terakhir dilihat " + if (dilihat == "baru saja") dilihat else "$dilihat lalu",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                // Kotak foto memuat bingkai (±1,44× foto) tanpa clip.
                Box(
                    Modifier.align(Alignment.BottomCenter).size(136.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    UserAvatar(
                        profile.avatarUrl,
                        profile.displayName,
                        size = 94.dp,
                        userId = profile.id,
                        frameStyle = kodeBingkaiUntuk(profile.id, profile.avatarFrame),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    profile.displayName,
                    color = KyoraForeground,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (devEfektif) {
                    Spacer(Modifier.width(6.dp))
                    DevBadge(size = 18.dp, gaya = devTagStyleEfektif)
                } else if (adminEfektif && (tagEfektif.isNotBlank() || adminTagStyleEfektif.isNotBlank())) {
                    Spacer(Modifier.width(6.dp))
                    AdminBadge(size = 18.dp)
                } else if (com.kyora.app.ui.components.adalahTagPremium(tagEfektif)) {
                    com.kyora.app.ui.components.warnaCentang(false, profile.role, tagEfektif, devTagStyleEfektif, adminTagStyleEfektif, profile.id)?.let { warna ->
                        Spacer(Modifier.width(6.dp))
                        Icon(KyoraIcons.Verified, contentDescription = "Premium", tint = warna, modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (profile.username.isNotBlank()) {
                Text("@${profile.username}", color = KyoraMutedForeground, fontSize = 12.sp, maxLines = 1)
            }
            Spacer(Modifier.height(8.dp))
            RoleChips(
                userId = profile.id,
                isOwner = profile.isOwner,
                isDeveloper = devEfektif,
                isAdmin = adminEfektif,
                role = catatan?.role ?: profile.role,
                tag = tagEfektif,
                devTagStyle = devTagStyleEfektif,
                adminTagStyle = adminTagStyleEfektif,
                levelRank = levelRankEfektif,
                donorRank = donorRankEfektif,
                giveawayRank = giveawayRankEfektif,
                xp = xp,
            )
            if (profile.publicId.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                KyoraIdChip(profile.publicId, fontSize = 10.5f)
            }
            if (profile.createdAt > 0L) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(KyoraIcons.CalendarMonth, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Bergabung ${tanggalRingkas(profile.createdAt)} · $hariBergabung hari",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                    )
                }
            }

            Column(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (pasangan != null) {
                    KartuPasangan(profile, pasangan) { onOpenAffinityProfile(pasangan.userId) }
                }
                // Satu panel, kolom sama lebar, supaya tidak ada kartu yang tingginya berbeda.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(ISIAN_PROFIL)
                        .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        AngkaRingkas(if (profile.friends >= 0) "${profile.friends}" else "-", "TEMAN", Modifier.weight(1f))
                        AngkaRingkas(if (affinity?.visible == true) "${hubungan.size}" else "-", "HUBUNGAN", Modifier.weight(1f))
                        AngkaRingkas("${profile.comments}", "KOMENTAR", Modifier.weight(1f))
                    }
                    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(ISIAN_PROFIL))
                    Row(Modifier.fillMaxWidth()) {
                        AngkaRingkas(xp?.let { "${XpStore.level(it)}" } ?: "-", "LEVEL", Modifier.weight(1f))
                        AngkaRingkas(xp?.toString() ?: "-", "EXP", Modifier.weight(1f))
                    }
                }
                if (isSelf) {
                    TombolUtama("Edit Profil", KyoraIcons.Edit, Modifier.fillMaxWidth(), onEditProfile)
                } else {
                    var buatGift by androidx.compose.runtime.remember {
                        androidx.compose.runtime.mutableStateOf(false)
                    }
                    if (buatGift) {
                        DialogGift(
                            onTutup = { buatGift = false },
                            keUserId = profile.id,
                            keNama = profile.displayName,
                            konteks = com.kyora.app.data.KONTEKS_GIFT_PROFIL,
                        )
                    }
                    FriendProfileActions(
                        profileName = profile.displayName,
                        friend = friend,
                        onChat = onChat,
                        onRequest = onFriendRequest,
                        onDecision = onFriendDecision,
                        onCancel = onFriendCancel,
                    )
                    // Aksi sekunder setelah aksi utama (Chat / Tambah Teman); hanya tampil untuk akun Premium.
                    TombolGift(
                        "Gift Premium",
                        Modifier.fillMaxWidth(),
                        penuh = true,
                        keterangan = "Hadiahkan hari Premium-mu ke ${profile.displayName}",
                    ) { buatGift = true }
                }
            }
        }

        // ── Terakhir ditonton ───────────────────────────────────────────────────────────
        if (memuatAktivitas && aktivitas == null) {
            ShimmerBox(Modifier.fillMaxWidth().height(116.dp), RoundedCornerShape(22.dp))
        } else if (terakhir != null) {
            KartuTerakhirDitonton(terakhir) { onBukaEpisode(terakhir.episodeSlug, null) }
        }

        // ── Tab ─────────────────────────────────────────────────────────────────────────
        val dimensProfil = com.kyora.app.ui.theme.LocalKyoraDimens.current
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(PERMUKAAN_PROFIL)
                .padding(if (dimensProfil.kompak) 4.dp else 5.dp),
        ) {
            listOf("Overview", "Komentar", "Riwayat").forEachIndexed { i, label ->
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = dimensProfil.tabTinggiMin)
                        .clip(RoundedCornerShape(50))
                        .then(if (tab == i) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush) else Modifier)
                        .clickable { tab = i }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (tab == i) Color.White else KyoraMutedForeground,
                        fontSize = dimensProfil.tabFontSp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Bagian di bawah sudah punya jarak tepi 16 dp sendiri; batalkan jarak tepi halaman.
        Column(Modifier.lebarPenuhLayar(12.dp)) {
            if (tab == 0) {
                AffinityProfileSection(
                    profile = profile,
                    isSelf = isSelf,
                    affinity = affinity,
                    onRequest = onAffinityRequest,
                    onDecision = onAffinityDecision,
                    onCancel = onAffinityCancel,
                    onEnd = onAffinityEnd,
                    onOpenProfile = onOpenAffinityProfile,
                )
                if (isSelf && profile.email.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(PERMUKAAN_PROFIL)
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                    ) {
                        ProfileFact(KyoraIcons.Notif, "Email", profile.email)
                    }
                }
            } else {
                AktivitasProfilSection(
                    aktivitas = aktivitas,
                    memuat = memuatAktivitas,
                    namaPengguna = profile.displayName,
                    onBukaEpisode = onBukaEpisode,
                    tabTetap = tab - 1,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Kartu halaman profil: kaca putih tipis, sama dengan kartu lain di aplikasi. */
private val PERMUKAAN_PROFIL = Color(0x1AFFFFFF)
private val ISIAN_PROFIL = Color(0x12FFFFFF)

/** Melebarkan isi melewati jarak tepi [tepi] milik induknya, kiri dan kanan. */
private fun Modifier.lebarPenuhLayar(tepi: Dp): Modifier = layout { measurable, constraints ->
    val tambah = tepi.roundToPx() * 2
    val lebar = constraints.maxWidth + tambah
    val placeable = measurable.measure(constraints.copy(minWidth = lebar, maxWidth = lebar))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-tambah / 2, 0) }
}

@Composable
private fun KartuPasangan(profile: PublicProfile, pasangan: AffinityEntry, onClick: () -> Unit) {
    val pink = AffinityKind.PARTNER.warna
    val sejak = pasangan.updatedAt.takeIf { it > 0L } ?: pasangan.createdAt
    val bentuk = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(Brush.linearGradient(listOf(pink.copy(alpha = 0.26f), pink.copy(alpha = 0.08f))))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(82.dp).height(50.dp)) {
            UserAvatar(profile.avatarUrl, profile.displayName, size = 48.dp)
            Box(Modifier.offset(x = 32.dp)) {
                UserAvatar(pasangan.avatarUrl, pasangan.name, size = 48.dp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("PASANGAN", color = pink, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
            Text(
                pasangan.name,
                color = KyoraForeground,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (sejak > 0L) Text("Sejak ${tanggalRingkas(sejak)}", color = KyoraMutedForeground, fontSize = 11.sp)
        }
        if (sejak > 0L) {
            val hari = ((System.currentTimeMillis() - sejak) / 86_400_000L).coerceAtLeast(1L)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$hari", color = pink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("HARI", color = pink, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
private fun TombolUtama(label: String, ikon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(50.dp)
            .clip(RoundedCornerShape(50))
            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ikon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Text(label, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun KartuTerakhirDitonton(r: ProfilRiwayat, onClick: () -> Unit) {
    val judul = r.animeTitle.ifBlank { r.animeSlug.replace('-', ' ') }
    val episode = Regex("episode-(\\d+)").find(r.episodeSlug)?.groupValues?.get(1)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(PERMUKAAN_PROFIL)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = r.poster,
            contentDescription = judul,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(66.dp).height(92.dp).clip(RoundedCornerShape(14.dp)).background(ISIAN_PROFIL),
        )
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                "TERAKHIR DITONTON",
                color = KyoraPrimary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
            )
            Text(
                com.kyora.app.data.judulTampil(judul),
                color = KyoraForeground,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (episode != null) {
                Text(
                    "Episode $episode",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                )
            }
        }
        Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(20.dp))
    }
}

/** Kerangka halaman profil selama datanya dimuat; bentuknya mengikuti halaman asli. */
@Composable
private fun ProfilSkeleton() {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ShimmerBox(Modifier.fillMaxWidth().height(150.dp), RoundedCornerShape(28.dp))
        ShimmerBox(Modifier.size(94.dp), CircleShape)
        ShimmerBox(Modifier.width(180.dp).height(22.dp))
        ShimmerBox(Modifier.width(100.dp).height(13.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) { ShimmerBox(Modifier.weight(1f).height(62.dp), RoundedCornerShape(20.dp)) }
        }
        ShimmerBox(Modifier.fillMaxWidth().height(64.dp), RoundedCornerShape(22.dp))
        ShimmerBox(Modifier.fillMaxWidth().height(50.dp), RoundedCornerShape(50))
        ShimmerBox(Modifier.fillMaxWidth().height(116.dp), RoundedCornerShape(22.dp))
    }
}

@Composable
private fun FriendProfileActions(
    profileName: String,
    friend: FriendProfile?,
    onChat: () -> Unit,
    onRequest: () -> Unit,
    onDecision: (FriendEntry, Boolean) -> Unit,
    onCancel: (FriendEntry) -> Unit,
) {
    val pair = friend?.pair
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            friend?.isFriend == true ->
                TombolUtama("Chat dengan $profileName", KyoraIcons.Send, Modifier.fillMaxWidth(), onChat)
            pair?.status == "pending" && pair.fromMe -> {
                BarisStatusAfinitas("Permintaan teman sudah dikirim.", KyoraMutedForeground, AffinityKind.FRIEND) {
                    PilAksi("Batalkan", KyoraMutedForeground.copy(alpha = 0.14f), KyoraForeground) { onCancel(pair) }
                }
            }
            pair?.status == "pending" -> {
                BarisStatusAfinitas("$profileName mengajak berteman.", KyoraMutedForeground, AffinityKind.FRIEND) {
                    PilAksi("Terima", KyoraPrimary, Color.White) { onDecision(pair, true) }
                    Spacer(Modifier.width(6.dp))
                    PilAksi("Tolak", KyoraMutedForeground.copy(alpha = 0.14f), KyoraForeground) { onDecision(pair, false) }
                }
            }
            friend?.canRequest == true ->
                TombolUtama("Tambah Teman", KyoraIcons.Person, Modifier.fillMaxWidth(), onRequest)
            friend == null -> ShimmerBox(Modifier.fillMaxWidth().height(50.dp), RoundedCornerShape(50))
            else -> Text("Kalian harus berteman untuk memulai chat pribadi.", color = KyoraMutedForeground, fontSize = 11.sp)
        }
    }
}

@Composable
private fun AffinityProfileSection(
    profile: PublicProfile,
    isSelf: Boolean,
    affinity: AffinityProfile?,
    onRequest: (AffinityKind) -> Unit,
    onDecision: (AffinityEntry, Boolean) -> Unit,
    onCancel: (AffinityEntry) -> Unit,
    onEnd: (AffinityEntry) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    var pilihJenis by remember { mutableStateOf(false) }
    var konfirmasiAkhiri by remember { mutableStateOf<AffinityEntry?>(null) }
    if (pilihJenis) {
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { pilihJenis = false },
            title = { Text("Minta afinitas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pilih jenis hubungan. ${profile.displayName} harus menyetujui permintaanmu.", fontSize = 13.sp)
                    // Dua jenis per baris, sama seperti di layar Afinitas.
                    AffinityKind.entries.chunked(2).forEach { baris ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            baris.forEach { kind ->
                                PilihJenis(
                                    kind = kind,
                                    modifier = Modifier.weight(1f),
                                    onClick = { pilihJenis = false; onRequest(kind) },
                                )
                            }
                            if (baris.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pilihJenis = false }) { Text("Batal") } },
        )
    }
    konfirmasiAkhiri?.let { entry ->
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { konfirmasiAkhiri = null },
            bahaya = true,
            title = { Text("Akhiri hubungan?") },
            text = { Text("Afinitas ${entry.kind.label.lowercase()} dengan ${profile.displayName} akan berakhir. Permintaan baru bisa dikirim setelah 24 jam.") },
            confirmButton = {
                TextButton(onClick = { konfirmasiAkhiri = null; onEnd(entry) }) {
                    Text("Akhiri")
                }
            },
            dismissButton = { TextButton(onClick = { konfirmasiAkhiri = null }) { Text("Batal") } },
        )
    }

    val pink = AffinityKind.PARTNER.warna
    val bentuk = RoundedCornerShape(24.dp)
    val hubungan = if (affinity != null && affinity.visible) affinity.relationships else emptyList()
    // Semua hubungan ditampilkan (maks. 1 pasangan + 5 sahabat + 5 saudara + 5 kepercayaan); tidak ada yang disembunyikan.
    val nodes = when {
        hubungan.isNotEmpty() -> hubungan.sortedBy { it.kind.ordinal }.map { it.keNode() }
        // Di profil sendiri, simpul kosong jadi ajakan; di profil orang lain tidak ditampilkan.
        isSelf && affinity != null && affinity.visible -> AffinityKind.entries.map { nodeKosong(it) }
        else -> emptyList()
    }
    val keterangan = when {
        affinity == null -> "Memuat hubungan…"
        !affinity.visible -> "Afinitas disembunyikan oleh pemilik profil."
        hubungan.isEmpty() -> if (isSelf) "Ajak pasangan, sahabat, dan lainnya lewat tab Explore" else "Belum ada hubungan yang ditampilkan."
        else -> null
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(bentuk)
            .background(Brush.verticalGradient(listOf(pink.copy(alpha = 0.22f), pink.copy(alpha = 0.05f), KyoraCard)))
            .kilauBanner(pink)
            .padding(top = 13.dp, bottom = 12.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(KyoraIcons.Favorite, contentDescription = null, tint = pink, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("AFINITAS", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
            if (hubungan.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "${hubungan.size} HUBUNGAN",
                    color = pink,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pink.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        BarisChipJenis(hubungan)
        PetaAfinitas(
            pusatNama = profile.displayName,
            pusat = {
                UserAvatar(
                    profile.avatarUrl,
                    profile.displayName,
                    size = 62.dp,
                    frameStyle = kodeBingkaiUntuk(profile.id, profile.avatarFrame),
                )
            },
            nodes = nodes,
            keterangan = keterangan,
            pusatBerbingkai = bingkaiAvatarAktif(kodeBingkaiUntuk(profile.id, profile.avatarFrame)) != null,
            onKlikNode = onOpenProfile,
        )

        if (!isSelf && affinity != null) {
            val pair = affinity.pair
            val rose = com.kyora.app.ui.theme.KyoraRose
            // Jarak atas supaya tombol/status tidak menempel ke peta di atasnya.
            Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp)) {
                when {
                    pair?.status == "accepted" -> BarisStatusAfinitas(
                        teks = "Kalian terhubung sebagai ${pair.kind.label.lowercase()}.",
                        warnaTeks = pair.kind.warna,
                        kind = pair.kind,
                    ) { PilAksi("Akhiri", rose.copy(alpha = 0.14f), rose) { konfirmasiAkhiri = pair } }
                    pair?.status == "pending" && !affinity.isFriend -> BarisStatusAfinitas(
                        teks = "Berteman dulu untuk melanjutkan permintaan Afinitas.",
                        warnaTeks = KyoraMutedForeground,
                        kind = pair.kind,
                    ) {
                        if (pair.fromMe) {
                            PilAksi("Batalkan", KyoraMutedForeground.copy(alpha = 0.16f), KyoraForeground) { onCancel(pair) }
                        } else {
                            PilAksi("Tolak", rose.copy(alpha = 0.14f), rose) { onDecision(pair, false) }
                        }
                    }
                    pair?.status == "pending" && pair.fromMe -> BarisStatusAfinitas(
                        teks = "Permintaan ${pair.kind.label.lowercase()} sudah dikirim.",
                        warnaTeks = KyoraMutedForeground,
                        kind = pair.kind,
                    ) { PilAksi("Batalkan", KyoraMutedForeground.copy(alpha = 0.16f), KyoraForeground) { onCancel(pair) } }
                    pair?.status == "pending" -> BarisStatusAfinitas(
                        teks = "${profile.displayName} mengajak ${pair.kind.label.lowercase()}.",
                        warnaTeks = KyoraMutedForeground,
                        kind = pair.kind,
                    ) {
                        PilAksi("Terima", KyoraPrimary, Color.White) { onDecision(pair, true) }
                        Spacer(Modifier.width(6.dp))
                        PilAksi("Tolak", rose.copy(alpha = 0.14f), rose) { onDecision(pair, false) }
                    }
                    pair?.status == "ended" || pair?.status == "declined" ->
                        Text("Permintaan baru ke orang ini tersedia setelah jeda 24 jam.", color = KyoraMutedForeground, fontSize = 10.5.sp)
                    affinity.canRequest -> {
                        Button(
                            onClick = { pilihJenis = true },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = com.kyora.app.ui.theme.KyoraAksiIsi),
                        ) { Text("Minta afinitas dengan ${profile.displayName}", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    !affinity.requestEnabled -> Text("Pengguna ini sedang tidak menerima permintaan afinitas.", color = KyoraMutedForeground, fontSize = 10.5.sp)
                    !affinity.isFriend -> Text("Berteman dulu untuk meminta Afinitas.", color = KyoraMutedForeground, fontSize = 10.5.sp)
                }
            }
        }
    }
}

/** Status hubungan dengan orang ini dalam satu baris: ikon jenis + teks di kiri, tombol di kanan. */
@Composable
private fun BarisStatusAfinitas(
    teks: String,
    warnaTeks: Color,
    kind: AffinityKind,
    aksi: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IkonRelasi(kind, 14.dp)
        Spacer(Modifier.width(6.dp))
        Text(
            teks,
            color = warnaTeks,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        aksi()
    }
}

@Composable
private fun PilAksi(label: String, latar: Color, teks: Color, onClick: () -> Unit) {
    Text(
        label,
        color = teks,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(latar)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

@Composable
internal fun AngkaRingkas(
    nilai: String,
    label: String,
    modifier: Modifier = Modifier,
    warna: Color = KyoraForeground,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            nilai,
            color = warna,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        Text(label, color = KyoraMutedForeground, fontSize = 11.sp, maxLines = 1)
    }
}

/**
 * **Satu** label peran saja, ditampilkan di tengah bawah identitas.
 *
 * Hanya pemilik asli yang memakai lencana DEVELOPER. Admin tampil sebagai ADMIN (atau label
 * kustomnya), dan member biasa selalu tampil MEMBER.
 */
@Composable
private fun RoleChips(
    userId: String,
    isOwner: Boolean,
    isDeveloper: Boolean,
    isAdmin: Boolean,
    role: com.kyora.app.data.UserRole,
    tag: String,
    devTagStyle: String,
    adminTagStyle: String,
    levelRank: Int,
    donorRank: Int,
    giveawayRank: Int = 0,
    xp: Long? = null,
) {
    val punyaLencanaClan = com.kyora.app.data.LencanaClanStore[userId] != null
    val punyaAdmin = isAdmin && (tag.isNotBlank() || adminTagStyle.isNotBlank())
    val punyaPeringkat = daftarTagPeringkat(levelRank, giveawayRank).isNotEmpty()
    if (isOwner || isDeveloper || punyaAdmin || punyaLencanaClan || punyaPeringkat) {
        LencanaPeran(
            isOwner = isOwner || isDeveloper,
            role = role,
            tag = tag,
            devTagStyle = devTagStyle,
            adminTagStyle = adminTagStyle,
            fontSize = 13f,
            denganMedali = false,
            userId = userId,
            jarakAwal = 0.dp,
            levelRank = levelRank,
            donorRank = donorRank,
            giveawayRank = giveawayRank,
            rataTengah = true,
            tampilkanSemuaLencana = true,
            tinggiSeragam = 26.dp,
            lencanaTambahan = {
                LevelChip(userId = userId, fontSize = 12.5f, xpOverride = xp, ikonExtra = 8.5f)
            },
        )
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Chip("MEMBER", KyoraMutedForeground)
        LevelChip(userId = userId, fontSize = 13f, xpOverride = xp, ikonExtra = 8f)
    }
}

@Composable
private fun Chip(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 11.dp, vertical = 4.dp),
    ) {
        Text(text, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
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
