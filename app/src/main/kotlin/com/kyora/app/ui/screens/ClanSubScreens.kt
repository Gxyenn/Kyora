package com.kyora.app.ui.screens

import android.provider.Settings
import com.kyora.app.ui.components.warnaKolomPopup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ClanMeData
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.ClanApi
import com.kyora.app.data.InboxItem
import com.kyora.app.ui.components.insetChatBawah
import com.kyora.app.data.ClanChatMsg
import com.kyora.app.data.ClanJoinRequestItem
import com.kyora.app.data.ClanSettings
import com.kyora.app.data.ClanSummary
import com.kyora.app.data.ImageUpload
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.ShimmerBox
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.latarUtama
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.icons.RoleBadgeChip
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraDestructive
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun isReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember(ctx) {
        runCatching {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

/** Kolom isian clan memakai gaya popup Kyora yang sama (tanpa garis tepi, sudut 18dp). */
@Composable
internal fun clanFieldColors() = warnaKolomPopup()

@Composable
internal fun ClanSkeletonList(rows: Int = 4) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(rows) {
            ShimmerBox(Modifier.fillMaxWidth().height(74.dp), RoundedCornerShape(20.dp))
        }
    }
}

@Composable
internal fun ClanStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = KyoraPrimary,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(ClanKaca)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = KyoraMutedForeground, fontSize = 12.5.sp, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                actionLabel,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ClanUnguPenuh)
                    .kyoraClickable(onClick = onAction)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }
    }
}

/** Layar Clan Chat dengan polling 3,5 detik, status online, dan moderasi. */
@Composable
internal fun ClanChatTab(
    api: ClanApi,
    clanId: String,
    isMember: Boolean,
    canModerate: Boolean,
    onOpenProfile: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var messages by remember { mutableStateOf<List<ClanChatMsg>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var balas by remember { mutableStateOf<ClanChatMsg?>(null) }
    var edit by remember { mutableStateOf<ClanChatMsg?>(null) }
    var sorotId by remember { mutableStateOf<String?>(null) }
    var sorotToken by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val panelStiker = com.kyora.app.ui.components.rememberPanelStiker()
    val lampiran = remember { mutableStateListOf<com.kyora.app.ui.components.Lampiran>() }
    var galat by remember { mutableStateOf<String?>(null) }
    com.kyora.app.ui.components.UnggahOtomatis(lampiran, KyoraApplication.repo.cloud, jenis = "chat_clan")
    val semuaTerunggah = lampiran.all { it.url != null }
    // Pemilih foto: maksimal 2 per pesan, ukuran dicek sebelum diunggah.
    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val sisa = (MAKS_FOTO_CLAN - lampiran.size).coerceAtLeast(0)
        if (sisa == 0) {
            galat = "Maksimal $MAKS_FOTO_CLAN foto dalam satu pesan."
            return@rememberLauncherForActivityResult
        }
        uris.distinct().filter { u -> lampiran.none { it.uri == u } }.take(sisa).forEach { uri ->
            val ukuran = ImageUpload.sizeOf(ctx, uri)
            if (ukuran > ImageUpload.MAKS_BYTE) {
                galat = "Ada foto yang terlalu besar, jadi tidak dilampirkan."
            } else {
                lampiran.add(com.kyora.app.ui.components.Lampiran(uri = uri, ukuran = ukuran))
            }
        }
        if (uris.size > sisa) galat = "Hanya $MAKS_FOTO_CLAN foto pertama yang dilampirkan."
    }

    if (!isMember) {
        ClanStateCard(
            icon = ClanIcons.InviteLock,
            title = "Khusus Anggota Clan",
            subtitle = "Gabung ke clan ini dulu untuk membaca dan mengirim pesan di chat clan.",
        )
        return
    }

    LaunchedEffect(clanId, refreshKey) {
        while (true) {
            api.getChat(clanId).onSuccess { (_, list) ->
                messages = list
                error = null
                loading = false
            }.onFailure {
                if (loading) error = it.message ?: "Gagal memuat chat clan."
                loading = false
            }
            delay(3500)
        }
    }

    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    val dalamPopup = com.kyora.app.ui.components.LocalChatDalamPopup.current
    val padSamping = if (dalamPopup) 10.dp else dimens.chatPaddingH
    val akuId = KyoraApplication.repo.myId

    /** Lompat ke pesan yang dibalas, lalu sorot sebentar supaya jelas. */
    fun bukaKutipan(id: String) {
        val posisi = messages.indexOfFirst { it.id == id }
        if (posisi < 0) {
            Toast.makeText(ctx, "Pesan yang dibalas sudah tidak ada di daftar.", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            // Daftar ini terbalik (terbaru di bawah): offset negatif menaikkan pesan ke tengah layar.
            listState.animateScrollToItem(posisi, -(listState.layoutInfo.viewportSize.height * 0.55f).toInt())
            val token = ++sorotToken
            sorotId = null
            delay(16)
            sorotId = id
            delay(2_600)
            if (sorotToken == token) sorotId = null
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                loading -> ClanSkeletonList(4)
                error != null -> ClanStateCard(
                    icon = ClanIcons.ClanChat,
                    title = "Chat Gagal Dimuat",
                    subtitle = error ?: "Terjadi kesalahan.",
                    actionLabel = "Coba Lagi",
                    onAction = { loading = true; refreshKey++ },
                )
                messages.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    com.kyora.app.ui.components.ChatKosong(
                        "Belum ada pesan",
                        "Mulai obrolan pertama dengan anggota clanmu.",
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    reverseLayout = true,
                    contentPadding = PaddingValues(start = padSamping, end = padSamping, top = 6.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Daftar dari server berurutan terbaru → terlama (cocok dengan `reverseLayout`),
                    // jadi pesan "sebelumnya" secara waktu adalah elemen berikutnya di daftar.
                    itemsIndexed(messages, key = { _, m -> m.id }) { indeks, m ->
                        val sendiri = m.userId.isNotBlank() && m.userId == akuId
                        val lebihLama = messages.getOrNull(indeks + 1)
                        val kutipan = m.replyId.takeIf { it.isNotBlank() }
                            ?.let { rid -> messages.firstOrNull { it.id == rid } }
                        // Gelembung, badge, tag, dan bingkai SAMA dengan Chat Global; yang
                        // ditambahkan hanya tag peran clan (Leader/Officer) di baris badge.
                        com.kyora.app.ui.components.ChatBubble(
                            pesanId = m.id,
                            authorId = m.userId,
                            authorName = m.name,
                            authorAvatar = m.avatarUrl.ifBlank { null },
                            authorRole = com.kyora.app.data.UserRole.fromWire(m.userRole),
                            authorTag = m.userTag,
                            authorIsDeveloper = m.isDeveloper,
                            authorDevTagStyle = m.devTagStyle,
                            authorAdminTagStyle = m.adminTagStyle,
                            authorFrameStyle = m.avatarFrame,
                            authorPublicId = m.publicId,
                            tema = com.kyora.app.data.ThemeStore.aktif.value,
                            images = m.images,
                            caption = m.caption,
                            sticker = m.sticker,
                            createdAt = isoKeMillis(m.createdAt),
                            dariAku = sendiri,
                            tampilkanIdentitas = lebihLama?.userId != m.userId,
                            replyId = m.replyId,
                            replyName = kutipan?.name ?: m.replyName,
                            replyPreview = kutipan?.let { cuplikanClan(it) } ?: m.replyPreview.ifBlank { "Pesan" },
                            replyIsFoto = (kutipan?.images?.isNotEmpty() == true) || (kutipan == null && m.replyIsFoto),
                            tersorot = sorotId == m.id,
                            sorotToken = sorotToken,
                            edited = m.edited,
                            onReply = {
                                edit = null
                                panelStiker.tutup()
                                balas = m
                            },
                            onOpenQuoted = { id -> bukaKutipan(id) },
                            onEdit = if (sendiri && m.sticker.isEmpty()) {
                                ({
                                    balas = null
                                    edit = m
                                    panelStiker.tutup()
                                    com.kyora.app.ui.components.bersihkanLampiran(lampiran, KyoraApplication.repo.cloud)
                                    draft = m.caption
                                })
                            } else null,
                            lencanaTambahan = if (m.role.lowercase() in URUTAN_ROLE_CLAN && m.role.lowercase() != "member") {
                                ({ RoleBadgeChip(m.role, ringkas = true) })
                            } else null,
                            onOpenAuthor = { if (m.userId.isNotBlank()) onOpenProfile(m.userId) },
                            onDelete = if (canModerate || sendiri) {
                                ({
                                    scope.launch {
                                        api.deleteChat(clanId, m.id).onSuccess { refreshKey++ }
                                            .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_SHORT).show() }
                                    }
                                    Unit
                                })
                            } else null,
                        )
                    }
                }
            }
        }

        // Dock dan kolom tulis yang sama dengan Chat Global, lengkap dengan lampiran foto dan stiker.
        // Inset keyboard/navbar diurus di sini (panel stiker menggantikan keyboard saat terbuka).
        fun kirim(stiker: String? = null) {
            if (sending) return
            val teks = if (stiker == null) draft.trim() else ""
            val sasaranEdit = if (stiker == null) edit else null
            val sasaranBalas = balas
            val akanKirim = if (stiker == null) lampiran.toList() else emptyList()
            val urls = akanKirim.mapNotNull { it.url }
            if (stiker == null && teks.isEmpty() && urls.isEmpty()) return
            if (stiker == null && !semuaTerunggah) return

            if (sasaranEdit != null && teks == sasaranEdit.caption.trim()) {
                // Tidak ada yang berubah: cukup tutup mode edit.
                edit = null
                draft = ""
                return
            }
            // Satu pesan: foto di baris pertama, keterangan menempel di bawahnya.
            val isi = when {
                stiker != null -> InboxItem.StickerMark + stiker
                urls.isNotEmpty() -> {
                    val kepala = InboxItem.ImagesMark + urls.joinToString("|")
                    if (teks.isNotBlank()) "$kepala\n$teks" else kepala
                }
                else -> teks
            }
            sending = true
            galat = null
            scope.launch {
                val hasil = if (sasaranEdit != null) {
                    api.editChat(clanId, sasaranEdit.id, teks)
                } else {
                    api.sendChat(clanId, isi, sasaranBalas?.id)
                }
                hasil.onSuccess {
                    if (stiker == null) draft = ""
                    edit = null
                    balas = null
                    lampiran.removeAll(akanKirim)
                    refreshKey++
                }.onFailure {
                    Toast.makeText(ctx, it.message ?: "Gagal mengirim pesan", Toast.LENGTH_SHORT).show()
                }
                sending = false
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .insetChatBawah(panelStiker.terbuka)
                .padding(
                    horizontal = if (dalamPopup) 8.dp else dimens.chatDokPaddingH,
                    vertical = if (dalamPopup) 6.dp else dimens.chatDokPaddingV,
                ),
        ) {
            galat?.let {
                Text(it, color = KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.padding(bottom = 6.dp))
            }
            com.kyora.app.ui.components.ChatDock {
                if (lampiran.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        lampiran.forEach { item ->
                            com.kyora.app.ui.components.LampiranPreview(
                                item = item,
                                onRemove = { com.kyora.app.ui.components.hapusLampiran(lampiran, item, KyoraApplication.repo.cloud) },
                                onUlang = { com.kyora.app.ui.components.ulangiUnggah(lampiran, item) },
                                onCrop = { com.kyora.app.ui.components.gantiLampiran(lampiran, item, it, KyoraApplication.repo.cloud) },
                            )
                        }
                    }
                }
                edit?.let { target ->
                    com.kyora.app.ui.components.ChatBalasBar(
                        nama = "",
                        judul = "Mengedit pesan",
                        cuplikan = target.caption,
                        adaFoto = false,
                        onBatal = { edit = null; draft = "" },
                    )
                }
                balas?.let { target ->
                    com.kyora.app.ui.components.ChatBalasBar(
                        nama = target.name,
                        cuplikan = cuplikanClan(target),
                        adaFoto = target.images.isNotEmpty(),
                        onBatal = { balas = null },
                    )
                }
                com.kyora.app.ui.components.ChatKolomTulis(
                    nilai = draft,
                    onUbah = { if (it.length <= (if (lampiran.isNotEmpty()) 500 else 1000)) draft = it },
                    petunjuk = if (!semuaTerunggah) "Mengunggah foto…" else "Tulis pesan clan…",
                    bisaLampir = edit == null,
                    onLampir = { pilihGambar.launch("image/*") },
                    bisaKirim = !sending && semuaTerunggah && (draft.isNotBlank() || lampiran.isNotEmpty()),
                    mengirim = sending,
                    jeda = 0,
                    onKirim = { kirim() },
                    onStiker = if (edit == null) panelStiker.alih else null,
                    fokus = panelStiker.fokus,
                    onFokusTeks = panelStiker.keKeyboard,
                )
                // Panel stiker duduk di bawah kolom tulis, menggantikan keyboard.
                if (panelStiker.terbuka && edit == null) {
                    com.kyora.app.ui.components.StikerPanel(panelStiker.tinggi) { url -> kirim(url) }
                }
            }
        }
    }
}

/** Maksimal foto dalam satu pesan Chat Clan (sama dengan batas server). */
private const val MAKS_FOTO_CLAN = 2

/** Ringkasan pesan untuk kutipan balasan: URL foto/stiker tidak pernah tampil. */
private fun cuplikanClan(m: ClanChatMsg): String = when {
    m.sticker.isNotEmpty() -> "Stiker"
    m.images.isNotEmpty() -> m.caption.take(60)
    else -> m.body
}

/** Ubah timestamp ISO server jadi epoch milidetik (0 bila tak terbaca). */
private fun isoKeMillis(iso: String): Long =
    runCatching { java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli() }
        .recoverCatching { java.time.Instant.parse(iso).toEpochMilli() }
        .getOrDefault(System.currentTimeMillis())

/** Layar Pengaturan Clan (edit profil, pengaturan invite, tinjau request, preview ikon). */
@Composable
internal fun ClanSettingsTab(
    api: ClanApi,
    clan: ClanSummary,
    settings: ClanSettings?,
    permissions: Set<String>,
    onUpdated: () -> Unit,
    onOpenIconPreview: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val canEdit = permissions.contains("edit_clan")
    val canSettings = permissions.contains("edit_settings")
    val canReview = permissions.contains("review_requests")
    val canInvite = permissions.contains("invite_member")

    if (!canEdit && !canSettings) {
        ClanStateCard(
            icon = ClanIcons.InviteLock,
            title = "Khusus Leader & Vice Leader",
            subtitle = "Pengaturan clan hanya dapat diubah oleh Leader atau Vice Leader.",
            actionLabel = "Lihat Preview Ikon Clan",
            onAction = onOpenIconPreview,
        )
        return
    }

    var name by remember(clan.id) { mutableStateOf(clan.name) }
    var tag by remember(clan.id) { mutableStateOf(clan.tag) }
    var desc by remember(clan.id) { mutableStateOf(clan.description) }
    var memType by remember(clan.id) { mutableStateOf(clan.membershipType) }
    var minLevel by remember(clan.id) { mutableStateOf(clan.minLevel.toString()) }
    var inviteUserId by remember { mutableStateOf("") }
    var unggahBanner by remember { mutableStateOf(false) }
    var mengunggah by remember { mutableStateOf(false) }
    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val keBanner = unggahBanner
        scope.launch {
            mengunggah = true
            var urlTerunggah: String? = null
            ImageUpload.uploadMedia(ctx, uri, "image", KyoraApplication.repo.cloud, kategori = "clan")
                .mapCatching { url ->
                    urlTerunggah = url
                    api.updateClan(clan.id, logoUrl = if (keBanner) null else url, bannerUrl = if (keBanner) url else null)
                        .getOrThrow()
                }
                .onSuccess {
                    Toast.makeText(ctx, if (keBanner) "Banner clan diperbarui" else "Logo clan diperbarui", Toast.LENGTH_SHORT).show()
                    onUpdated()
                }
                .onFailure {
                    if (urlTerunggah != null) ImageUpload.hapusDiLatar(KyoraApplication.repo.cloud, urlTerunggah)
                    Toast.makeText(ctx, it.message ?: "Unggahan gagal", Toast.LENGTH_LONG).show()
                }
            mengunggah = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (canEdit) {
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(ClanKaca).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Profil & Tipe Keanggotaan", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Ganti nama/tag: Kelola Clan > Profil (10.000 Kyr).", color = KyoraMutedForeground, fontSize = 11.sp)
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(300) }, label = { Text("Deskripsi") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = minLevel, onValueChange = { minLevel = it.filter(Char::isDigit).take(5) }, label = { Text("Syarat Level minimal (wajib, 1 = bebas)") }, colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("public" to "Publik", "approval" to "Persetujuan", "invite_only" to "Undangan").forEach { (k, l) ->
                            val sel = memType == k
                            Text(
                                l,
                                color = if (sel) Color.White else KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) ClanUnguPenuh else KyoraSecondary)
                                    .kyoraClickable { memType = k }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Text(
                        "Simpan Profil",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(ClanUnguPenuh)
                            .kyoraClickable {
                                scope.launch {
                                    api.updateClan(clan.id, description = desc, membershipType = memType, minLevel = (minLevel.toIntOrNull() ?: 1).coerceIn(1, 99999))
                                        .onSuccess { Toast.makeText(ctx, "Profil clan diperbarui", Toast.LENGTH_SHORT).show(); onUpdated() }
                                        .onFailure { Toast.makeText(ctx, it.message ?: "Gagal menyimpan", Toast.LENGTH_LONG).show() }
                                }
                            }
                            .padding(vertical = 11.dp),
                    )
                }
            }
        }

        if (canInvite) {
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(ClanKaca).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Undang Anggota", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Buka menu Kelola Clan di Beranda untuk mengundang teman dari daftar teman Kyora.", color = KyoraMutedForeground, fontSize = 12.sp)
                }
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ClanKaca)
                    .kyoraClickable(onClick = onOpenIconPreview)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Preview Sistem Ikon Clan Kyora", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Icon(ClanIcons.CosmeticBadge, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(20.dp))
            }
        }

        item { Spacer(Modifier.height(100.dp + RuangBawah.mini)) }
    }
}

/** Halaman preview untuk mengecek konsistensi seluruh ikon kustom Clan (16/20/24/32dp + badge peran). */
@Composable
internal fun ClanIconPreviewScreen(onBack: () -> Unit) {
    val all = remember { ClanIcons.semuaUntukPreview() }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground, modifier = Modifier.size(24.dp).kyoraClickable(onClick = onBack))
                Spacer(Modifier.width(12.dp))
                Text("Preview Ikon Clan Kyora", color = KyoraForeground, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                URUTAN_ROLE_CLAN.forEach { RoleBadgeChip(it) }
            }
        }
        items(all, key = { it.first }) { (label, icon) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ClanKaca).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(label, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(16.dp))
                    Icon(icon, contentDescription = null, tint = KyoraForeground, modifier = Modifier.size(20.dp))
                    Icon(icon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(24.dp))
                    Icon(icon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}
