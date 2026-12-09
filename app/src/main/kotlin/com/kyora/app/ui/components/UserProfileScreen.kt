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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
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
import com.kyora.app.ui.screens.PilihJenis
import com.kyora.app.ui.screens.bingkaiMewah
import com.kyora.app.ui.screens.keNode
import com.kyora.app.ui.screens.nodeKosong
import com.kyora.app.ui.screens.warna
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
    onFriendRemove: (FriendEntry) -> Unit = {},
) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    Box(
        Modifier
            .fillMaxSize()
            .background(com.kyora.app.ui.theme.KyoraBackground)
            .latarGelembung()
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
                    Box(
                        Modifier.fillMaxWidth().padding(top = 60.dp, start = 24.dp, end = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (error != null) {
                            Text(
                                error,
                                color = com.kyora.app.ui.theme.KyoraRose,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        } else {
                            LoadingDots()
                        }
                    }
                }
            }

            else -> ProfilIsi(
                profile, isSelf, onBack, onChat, onEditProfile,
                aktivitas, memuatAktivitas, onBukaEpisode,
                affinity, onAffinityRequest, onAffinityDecision, onAffinityCancel, onAffinityEnd, onOpenAffinityProfile,
                friend, onFriendRequest, onFriendDecision, onFriendCancel, onFriendRemove,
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
    onFriendRemove: (FriendEntry) -> Unit,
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
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
            .navigationBarsPadding(),
    ) {
        // ── Sampul + foto ───────────────────────────────────────────────────────────────
        Box(Modifier.fillMaxWidth()) {
            ProfileBackdrop(
                url = profile.backgroundUrl,
                blur = profile.backgroundBlur,
                modifier = Modifier.fillMaxWidth().height(232.dp),
                radius = 0.dp,
                type = profile.backgroundType,
                scale = profile.backgroundScale,
                shiftX = profile.backgroundShiftX,
                shiftY = profile.backgroundShiftY,
                pudarBawah = 150.dp,
            )
            Box(
                Modifier
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 10.dp)
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    KyoraIcons.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 12.dp, top = 16.dp)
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
            // Kotak foto memuat bingkai (±1,44× foto) tanpa clip, menimpa tepi bawah sampul.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 56.dp)
                    .size(116.dp),
                contentAlignment = Alignment.Center,
            ) {
                UserAvatar(
                    profile.avatarUrl,
                    profile.displayName,
                    size = 80.dp,
                    // Bingkai peringkat menang atas bingkai pilihan sendiri selama di top 3;
                    // bingkai yang tidak dipakai tidak pernah digambar (termasuk dari cache basi).
                    frameStyle = kodeBingkaiUntuk(
                        profile.id,
                        profile.avatarFrame,
                    ),
                )
            }
        }
        Spacer(Modifier.height(64.dp))

        // ── Identitas (rata tengah) ─────────────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                profile.displayName,
                color = KyoraForeground,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (devEfektif) {
                Spacer(Modifier.width(6.dp))
                DevBadge(size = 18.dp, gaya = devTagStyleEfektif)
            } else if (adminEfektif && (tagEfektif.isNotBlank() || adminTagStyleEfektif.isNotBlank())) {
                // Admin tanpa label/gaya pita tidak diberi badge sama sekali.
                Spacer(Modifier.width(6.dp))
                AdminBadge(size = 18.dp)
            }
        }
        if (profile.username.isNotBlank()) {
            Text(
                "@${profile.username}",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            )
        }
        if (profile.publicId.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                KyoraIdChip(profile.publicId, fontSize = 9f)
                Spacer(Modifier.width(8.dp))
                com.kyora.app.ui.components.LevelChip(profile.id, fontSize = 10f)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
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
            )
        }

        // ── Angka ringkas (semuanya data asli) ──────────────────────────────────────────
        Spacer(Modifier.height(20.dp))
        val (lamaNilai, lamaLabel) = lamaBergabung(profile.createdAt)
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            AngkaRingkas(lamaNilai, lamaLabel, Modifier.weight(1f))
            AngkaRingkas("${profile.comments}", "komentar", Modifier.weight(1f))
            if (profile.online) {
                AngkaRingkas("Online", "status", Modifier.weight(1f), warna = Color(0xFF4ADE80))
            } else {
                AngkaRingkas(
                    waktuRingkas(profile.lastSeenAt).ifBlank { "-" },
                    "terakhir terlihat",
                    Modifier.weight(1f),
                )
            }
        }

        // ── Aksi ────────────────────────────────────────────────────────────────────────
        Spacer(Modifier.height(20.dp))
        if (isSelf) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraCard)
                    // Garis hairline netral — senada kartu lain, bukan bingkai aksen tebal.
                    .clickable { onEditProfile() }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.Icon(
                    KyoraIcons.Edit,
                    contentDescription = null,
                    tint = KyoraForeground,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(9.dp))
                Text("Edit Profil", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (!isSelf) FriendProfileActions(
            profileName = profile.displayName,
            friend = friend,
            onChat = onChat,
            onRequest = onFriendRequest,
            onDecision = onFriendDecision,
            onCancel = onFriendCancel,
            onRemove = onFriendRemove,
        )

        Spacer(Modifier.height(18.dp))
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

        // ── Info pendukung ──────────────────────────────────────────────────────────────
        Spacer(Modifier.height(20.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .kacaCair(RoundedCornerShape(20.dp), elevasi = 14.dp)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isSelf && profile.email.isNotBlank()) {
                ProfileFact(KyoraIcons.Notif, "Email", profile.email)
            }
            ProfileFact(KyoraIcons.CalendarMonth, "Bergabung", tanggalRingkas(profile.createdAt))
            ProfileFact(
                KyoraIcons.History,
                "Terakhir terlihat",
                if (profile.online) "Sedang online" else waktuRingkas(profile.lastSeenAt).ifBlank { "belum tercatat" },
            )
        }

        // ── Aktivitas: komentar di mana saja + riwayat tonton ───────────────────────────
        Spacer(Modifier.height(22.dp))
        AktivitasProfilSection(
            aktivitas = aktivitas,
            memuat = memuatAktivitas,
            namaPengguna = profile.displayName,
            onBukaEpisode = onBukaEpisode,
        )
        Spacer(Modifier.height(32.dp))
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
    onRemove: (FriendEntry) -> Unit,
) {
    var konfirmasiHapus by remember { mutableStateOf(false) }
    val pair = friend?.pair
    if (konfirmasiHapus && pair != null) {
        AlertDialog(
            onDismissRequest = { konfirmasiHapus = false },
            title = { Text("Hapus teman?") },
            text = { Text("Chat pribadi dan permintaan Afinitas dengan $profileName akan terkunci setelah pertemanan dihapus.") },
            confirmButton = {
                TextButton(onClick = { konfirmasiHapus = false; onRemove(pair) }) {
                    Text("Hapus teman", color = com.kyora.app.ui.theme.KyoraRose)
                }
            },
            dismissButton = { TextButton(onClick = { konfirmasiHapus = false }) { Text("Batal") } },
        )
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            friend?.isFriend == true -> {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        .clickable { onChat() }.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Icon(KyoraIcons.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(9.dp))
                    Text("Chat dengan $profileName", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PilAksi("Hapus teman", KyoraMutedForeground.copy(alpha = 0.14f), KyoraMutedForeground) { konfirmasiHapus = true }
                }
            }
            pair?.status == "pending" && pair.fromMe -> {
                BarisStatusAfinitas("Permintaan teman sudah dikirim.", KyoraMutedForeground, AffinityKind.FRIEND) {
                    PilAksi("Batalkan", KyoraMutedForeground.copy(alpha = 0.14f), KyoraForeground) { onCancel(pair) }
                }
            }
            pair?.status == "pending" -> {
                BarisStatusAfinitas("${profileName} mengajak berteman.", KyoraMutedForeground, AffinityKind.FRIEND) {
                    PilAksi("Terima", KyoraPrimary, Color.White) { onDecision(pair, true) }
                    Spacer(Modifier.width(6.dp))
                    PilAksi("Tolak", KyoraMutedForeground.copy(alpha = 0.14f), KyoraForeground) { onDecision(pair, false) }
                }
            }
            friend?.canRequest == true -> {
                androidx.compose.material3.Button(
                    onClick = onRequest,
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                ) { Text("Tambah teman", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
            friend == null -> Text("Memuat status pertemanan…", color = KyoraMutedForeground, fontSize = 11.sp)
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
        AlertDialog(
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
        AlertDialog(
            onDismissRequest = { konfirmasiAkhiri = null },
            title = { Text("Akhiri hubungan?") },
            text = { Text("Afinitas ${entry.kind.label.lowercase()} dengan ${profile.displayName} akan berakhir. Permintaan baru bisa dikirim setelah 24 jam.") },
            confirmButton = {
                TextButton(onClick = { konfirmasiAkhiri = null; onEnd(entry) }) {
                    Text("Akhiri", color = com.kyora.app.ui.theme.KyoraRose)
                }
            },
            dismissButton = { TextButton(onClick = { konfirmasiAkhiri = null }) { Text("Batal") } },
        )
    }

    val pink = AffinityKind.PARTNER.warna
    val bentuk = RoundedCornerShape(24.dp)
    val hubungan = if (affinity != null && affinity.visible) affinity.relationships else emptyList()
    val nodes = when {
        hubungan.isNotEmpty() -> hubungan.sortedBy { it.kind.ordinal }.take(6).map { it.keNode() }
        // Di profil sendiri, simpul kosong jadi ajakan; di profil orang lain tidak ditampilkan.
        isSelf && affinity != null && affinity.visible -> AffinityKind.entries.map { nodeKosong(it) }
        else -> emptyList()
    }
    val keterangan = when {
        affinity == null -> "Memuat hubungan…"
        !affinity.visible -> "Afinitas disembunyikan oleh pemilik profil."
        hubungan.isEmpty() -> if (isSelf) "Ajak pasangan, sahabat, dan lainnya lewat tab Explore" else "Belum ada hubungan yang ditampilkan."
        hubungan.size > 6 -> "+${hubungan.size - 6} hubungan lainnya"
        else -> null
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .bingkaiMewah(aksen = pink, bentuk = bentuk, tebal = 1.5.dp, cahaya = 12.dp)
            .clip(bentuk)
            .background(Brush.verticalGradient(listOf(pink.copy(alpha = 0.22f), pink.copy(alpha = 0.05f), KyoraCard)))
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
            tinggi = if (nodes.isEmpty()) 128.dp else 188.dp,
            onKlikNode = onOpenProfile,
        )

        if (!isSelf && affinity != null) {
            val pair = affinity.pair
            val rose = com.kyora.app.ui.theme.KyoraRose
            Column(Modifier.padding(horizontal = 14.dp)) {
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
                        androidx.compose.material3.Button(
                            onClick = { pilihJenis = true },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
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

/** Lama bergabung: hari, bulan, atau tahun — dihitung dari tanggal daftar yang dikirim server. */
private fun lamaBergabung(createdAt: Long): Pair<String, String> {
    if (createdAt <= 0L) return "-" to "bergabung"
    val hari = ((System.currentTimeMillis() - createdAt) / 86_400_000L).coerceAtLeast(0L)
    return when {
        hari < 30 -> hari.coerceAtLeast(1L).toString() to "hari"
        hari < 365 -> (hari / 30).toString() to "bulan"
        else -> (hari / 365).toString() to "tahun"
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
) {
    if (isOwner || isDeveloper || (isAdmin && (tag.isNotBlank() || adminTagStyle.isNotBlank()))) {
        LencanaPeran(
            isOwner = isOwner || isDeveloper,
            role = role,
            tag = tag,
            devTagStyle = devTagStyle,
            adminTagStyle = adminTagStyle,
            fontSize = 9f,
            denganMedali = false,
            userId = userId,
            levelRank = levelRank,
            donorRank = donorRank,
        )
        return
    }
    // Member biasa: tag peringkat Leaderboard (bila memegang top 1–3), selain itu MEMBER biasa.
    val tagRank = tagPeringkat(levelRank, donorRank)
    if (tagRank != null) {
        TagPeringkat(papan = tagRank.first, rank = tagRank.second, fontSize = 9f)
    } else {
        Chip(tag.ifBlank { "MEMBER" }, KyoraMutedForeground)
    }
}

@Composable
private fun Chip(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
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
