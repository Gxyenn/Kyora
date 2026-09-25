package com.kyora.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AdminEntry
import com.kyora.app.data.AppUpdate
import com.kyora.app.data.AppUser
import com.kyora.app.data.BroadcastPopup
import com.kyora.app.data.ChatPartner
import com.kyora.app.data.MaintenanceState
import com.kyora.app.data.SocialLinks
import com.kyora.app.ui.components.KyoraFaceAvatar
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * **Panel pemilik** — hanya terbuka untuk email di `AccountConfig.OWNER_EMAILS`.
 *
 * Admin yang diangkat pemilik **tidak** melihat panel ini sama sekali, dan backend juga menolak
 * setiap perubahan pengaturan dari mereka (dua lapis: antarmuka dan server).
 *
 * Isinya:
 *
 *  1. **Admin** — mengangkat & mencabut admin. Hanya pemilik yang bisa; admin lain tidak bisa
 *     menambah admin, sesuai aturan yang diminta.
 *  2. **Sosial** — tautan media sosial yang tampil di aplikasi.
 *  3. **Popup** — pengumuman yang muncul saat aplikasi dibuka: judul, pesan, tautan berikon,
 *     foto/ikon, dan jeda berapa detik.
 *  4. **Perawatan** — mengunci aplikasi sementara; pemilik sendiri selalu kebal.
 *  5. **Rilis** — menyegarkan info rilis GitHub dan langsung memasang pembaruan.
 */
@Composable
fun OwnerPanelScreen(
    onBack: () -> Unit,
    onOpenUpdate: (AppUpdate) -> Unit,
    /** Membuka percakapan dengan salah satu pengguna yang mengirim pesan. */
    onOpenChat: (String, String, String?) -> Unit = { _, _, _ -> },
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val config = repo.remoteConfig

    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    /* ------------------------------------------------------------------------ admin ---- */
    val admins = remember { mutableStateListOf<AdminEntry>() }
    var adminsLoading by remember { mutableStateOf(true) }
    var newAdmin by remember { mutableStateOf("") }

    suspend fun loadAdmins() {
        adminsLoading = true
        repo.admins()
            .onSuccess { list -> admins.clear(); admins.addAll(list) }
            .onFailure { note = it.message }
        adminsLoading = false
    }

    /* ----------------------------------------------------------------------- sosial ---- */
    // Satu state per kolom. Sebelumnya nilai dibaca-balik dari objek SocialLinks di dalam
    // konstruktornya, dan itu membuat isian mudah "kembali kosong" sebelum sempat disimpan.
    var ig by remember { mutableStateOf("") }
    var tw by remember { mutableStateOf("") }
    var dc by remember { mutableStateOf("") }
    var tg by remember { mutableStateOf("") }
    var yt by remember { mutableStateOf("") }
    var tk by remember { mutableStateOf("") }
    var web by remember { mutableStateOf("") }
    // Nilai yang benar-benar tersimpan di server — ditampilkan sebagai bukti setelah menyimpan.
    var sosialTersimpan by remember { mutableStateOf<String?>(null) }

    // Muat nilai dari server sekali, lalu setiap kali nilai di server benar-benar berubah.
    LaunchedEffect(config.social) {
        val soc = config.social
        ig = soc.instagram
        tw = soc.x
        dc = soc.discord
        tg = soc.telegram
        yt = soc.youtube
        tk = soc.tiktok
        web = soc.website
        sosialTersimpan = if (soc.isEmpty) null else soc.entries.joinToString(" · ") { it.first }
    }

    /* ------------------------------------------------------------------------ popup ---- */
    var popup by remember { mutableStateOf(config.broadcast) }
    LaunchedEffect(config.broadcast) { popup = config.broadcast }

    /* -------------------------------------------------------------------- perawatan ---- */
    var maintenance by remember { mutableStateOf(config.maintenance) }
    LaunchedEffect(config.maintenance) { maintenance = config.maintenance }
    // Pilihan durasi: 0 = sampai dimatikan manual, sisanya menit.
    var durationMinutes by remember { mutableStateOf(0) }

    /* ------------------------------------------------------------------------ rilis ---- */
    var checkingUpdate by remember { mutableStateOf(false) }

    /* ------------------------------------------------------------------------ pesan ---- */
    val percakapan = remember { mutableStateListOf<ChatPartner>() }
    val pengguna = remember { mutableStateListOf<AppUser>() }
    var cariPengguna by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        loadAdmins()
        // Daftar percakapan ikut dimuat di sini; pembaruannya berkala lewat pemanggilan ulang
        // setelah aksi apa pun di panel.
        repo.cloud.chatPartners().onSuccess { list -> percakapan.clear(); percakapan.addAll(list) }
        repo.users().onSuccess { list -> pengguna.clear(); pengguna.addAll(list) }
    }

    // Pencarian pengguna dilakukan di server supaya tetap ringan walau penggunanya banyak.
    LaunchedEffect(cariPengguna) {
        repo.users(cariPengguna.trim()).onSuccess { list -> pengguna.clear(); pengguna.addAll(list) }
    }

    fun save(key: String, value: JSONObject, okMessage: String) {
        scope.launch {
            busy = true
            note = null
            repo.saveSetting(key, value)
                .onSuccess { note = okMessage }
                .onFailure { note = it.message ?: "Gagal menyimpan" }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().background(KyoraBackground)) {
        KyoraTopBar(title = "Panel Pemilik", onBack = onBack)

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (note != null) {
                item {
                    PanelNote(note!!)
                }
            }
            if (maintenance.blocksNow()) {
                item { MaintenanceBanner(maintenance) }
            }

            /* ------------------------------------------------------------- admin ---- */
            item {
                PanelCard(
                    icon = KyoraIcons.AdminPanelSettings,
                    title = "Admin",
                    subtitle = "Hanya kamu (pemilik) yang bisa mengangkat atau mencabut admin. " +
                        "Admin yang kamu angkat tidak bisa mengangkat admin lain.",
                ) {
                    if (adminsLoading) {
                        CircularProgressIndicator(
                            color = KyoraPrimary, strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        admins.forEach { entry ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(entry.avatarUrl, entry.name, size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        entry.name,
                                        color = KyoraForeground,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(entry.email, color = KyoraMutedForeground, fontSize = 10.5.sp)
                                }
                                if (entry.isOwner) {
                                    Text(
                                        "PEMILIK",
                                        color = KyoraAccent,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(end = 4.dp),
                                    )
                                } else {
                                    // Tombol "Cabut" berbentuk teks, bukan ikon kecil: sebelumnya
                                    // ikon silang abu-abu mudah terlewat sehingga terasa seperti
                                    // tidak ada cara mencabut admin sama sekali.
                                    Row(
                                        Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(KyoraRose.copy(alpha = 0.14f))
                                            .border(1.dp, KyoraRose.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                                            .clickable(enabled = !busy) {
                                                scope.launch {
                                                    busy = true
                                                    repo.removeAdmin(entry.email)
                                                        .onSuccess {
                                                            note = "${entry.email} bukan admin lagi."
                                                            loadAdmins()
                                                        }
                                                        .onFailure { note = it.message ?: "Gagal mencabut admin" }
                                                    busy = false
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            KyoraIcons.Close,
                                            contentDescription = null,
                                            tint = KyoraRose,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text("Cabut", color = KyoraRose, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (admins.none { !it.isOwner }) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Belum ada admin tambahan. Begitu kamu menambahkan satu, tombol " +
                                    "\"Cabut\" muncul di barisnya.",
                                color = KyoraMutedForeground,
                                fontSize = 10.sp,
                                lineHeight = 15.sp,
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PanelField(
                                label = "Email admin baru",
                                value = newAdmin,
                                hint = "nama@gmail.com",
                                keyboardType = KeyboardType.Email,
                                modifier = Modifier.weight(1f),
                                onValueChange = { newAdmin = it },
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        repo.addAdmin(newAdmin.trim())
                                            .onSuccess { newAdmin = ""; note = "Admin ditambahkan."; loadAdmins() }
                                            .onFailure { note = it.message ?: "Gagal menambah admin" }
                                        busy = false
                                    }
                                },
                                enabled = !busy && newAdmin.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                                shape = RoundedCornerShape(11.dp),
                            ) {
                                Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Email harus pernah masuk ke Kyora minimal sekali.",
                            color = KyoraMutedForeground, fontSize = 10.sp,
                        )
                    }
                }
            }

            /* ------------------------------------------------------------ sosial ---- */
            item {
                PanelCard(
                    icon = KyoraIcons.Person,
                    title = "Pengaturan Sosial",
                    subtitle = "Tautan yang diisi akan muncul di aplikasi, pada popup **Tentang Kyora** " +
                        " (ikon info di beranda). Yang dikosongkan tidak ditampilkan.",
                ) {
                    PanelField(label = "Instagram", value = ig, hint = "https://instagram.com/namamu", onValueChange = { ig = it })
                    PanelField(label = "X / Twitter", value = tw, hint = "https://x.com/namamu", onValueChange = { tw = it })
                    PanelField(label = "Discord", value = dc, hint = "https://discord.gg/…", onValueChange = { dc = it })
                    PanelField(label = "Telegram", value = tg, hint = "https://t.me/namamu", onValueChange = { tg = it })
                    PanelField(label = "YouTube", value = yt, hint = "https://youtube.com/@namamu", onValueChange = { yt = it })
                    PanelField(label = "TikTok", value = tk, hint = "https://tiktok.com/@namamu", onValueChange = { tk = it })
                    PanelField(label = "Website", value = web, hint = "https://…", onValueChange = { web = it })

                    // Bukti: apa yang benar-benar tersimpan di server, bukan yang sedang diketik.
                    Text(
                        sosialTersimpan?.let { "Tersimpan: $it" }
                            ?: "Belum ada tautan yang tersimpan.",
                        color = if (sosialTersimpan != null) KyoraSuccess else KyoraMutedForeground,
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                    )

                    Spacer(Modifier.height(6.dp))
                    SaveButton(busy) {
                        save(
                            "social",
                            JSONObject()
                                .put("instagram", ig.trim())
                                .put("x", tw.trim())
                                .put("discord", dc.trim())
                                .put("telegram", tg.trim())
                                .put("youtube", yt.trim())
                                .put("tiktok", tk.trim())
                                .put("website", web.trim()),
                            "Pengaturan sosial disimpan. Buka ikon info di beranda untuk melihatnya.",
                        )
                    }
                }
            }

            /* ------------------------------------------------------------- popup ---- */
            item {
                PanelCard(
                    icon = KyoraIcons.NewReleases,
                    title = "Popup Pengumuman",
                    subtitle = "Muncul saat aplikasi dibuka, setelah jeda yang kamu tentukan. " +
                        "Bisa memuat foto pemilik dan tautan berikon.",
                ) {
                    PanelSwitch(
                        label = "Aktifkan popup",
                        checked = popup.enabled,
                        onCheckedChange = { popup = popup.copy(enabled = it) },
                    )
                    PanelField(
                        label = "Judul",
                        value = popup.title,
                        hint = "Ada yang baru di Kyora",
                        onValueChange = { popup = popup.copy(title = it) },
                    )
                    PanelField(
                        label = "Pesan",
                        value = popup.message,
                        hint = "Tulis pengumuman singkat di sini…",
                        singleLine = false,
                        onValueChange = { popup = popup.copy(message = it) },
                    )
                    PanelField(
                        label = "Tautan (opsional)",
                        value = popup.link,
                        hint = "https://instagram.com/namamu",
                        keyboardType = KeyboardType.Uri,
                        onValueChange = { popup = popup.copy(link = it) },
                    )
                    PanelField(
                        label = "Tulisan tombol tautan",
                        value = popup.linkLabel,
                        hint = "Ikuti Instagram Gxyenn",
                        onValueChange = { popup = popup.copy(linkLabel = it) },
                    )
                    PanelField(
                        label = "URL foto/ikon (opsional)",
                        value = popup.imageUrl,
                        hint = "kosong = pakai ikon Kyora",
                        keyboardType = KeyboardType.Uri,
                        onValueChange = { popup = popup.copy(imageUrl = it) },
                    )
                    PanelChips(
                        label = "Ikon",
                        options = listOf(
                            "kyora" to "Kyora",
                            "info" to "Info",
                            "link" to "Tautan",
                            "update" to "Rilis",
                            "gift" to "Spesial",
                        ),
                        selected = popup.icon,
                        onSelect = { popup = popup.copy(icon = it) },
                    )
                    PanelChips(
                        label = "Muncul setelah",
                        options = listOf(
                            "0" to "Langsung",
                            "2" to "2 detik",
                            "5" to "5 detik",
                            "10" to "10 detik",
                        ),
                        selected = popup.delaySeconds.toString(),
                        onSelect = { popup = popup.copy(delaySeconds = it.toIntOrNull() ?: 2) },
                    )
                    PanelSwitch(
                        label = "Hanya sekali per pengumuman",
                        checked = popup.showOnce,
                        onCheckedChange = { popup = popup.copy(showOnce = it) },
                    )
                    Spacer(Modifier.height(6.dp))
                    SaveButton(busy) {
                        save(
                            "broadcast",
                            JSONObject()
                                .put("enabled", popup.enabled)
                                .put("id", popup.id.ifBlank { "bc-" + System.currentTimeMillis() })
                                .put("title", popup.title)
                                .put("message", popup.message)
                                .put("link", popup.link)
                                .put("link_label", popup.linkLabel)
                                .put("icon", popup.icon)
                                .put("image_url", popup.imageUrl)
                                .put("delay_seconds", popup.delaySeconds)
                                .put("show_once", popup.showOnce),
                            "Popup disimpan.",
                        )
                    }
                }
            }

            /* --------------------------------------------------------- perawatan ---- */
            item {
                PanelCard(
                    icon = KyoraIcons.Settings,
                    title = "Mode Perawatan",
                    subtitle = "Selama aktif, aplikasi terkunci untuk semua orang kecuali kamu.",
                ) {
                    PanelSwitch(
                        label = "Aktifkan mode perawatan",
                        checked = maintenance.enabled,
                        onCheckedChange = { maintenance = maintenance.copy(enabled = it) },
                    )
                    PanelField(
                        label = "Judul",
                        value = maintenance.title,
                        hint = MaintenanceState().title,
                        onValueChange = { maintenance = maintenance.copy(title = it) },
                    )
                    PanelField(
                        label = "Pesan",
                        value = maintenance.message,
                        hint = MaintenanceState().message,
                        singleLine = false,
                        onValueChange = { maintenance = maintenance.copy(message = it) },
                    )
                    PanelChips(
                        label = "Berakhir",
                        options = listOf(
                            "0" to "Sampai dimatikan",
                            "30" to "30 menit",
                            "60" to "1 jam",
                            "360" to "6 jam",
                            "1440" to "1 hari",
                        ),
                        selected = durationMinutes.toString(),
                        onSelect = { durationMinutes = it.toIntOrNull() ?: 0 },
                    )
                    Spacer(Modifier.height(6.dp))
                    SaveButton(busy) {
                        val until = if (durationMinutes > 0) {
                            System.currentTimeMillis() + durationMinutes * 60_000L
                        } else {
                            0L
                        }
                        save(
                            "maintenance",
                            JSONObject()
                                .put("enabled", maintenance.enabled)
                                .put("title", maintenance.title.ifBlank { MaintenanceState().title })
                                .put("message", maintenance.message.ifBlank { MaintenanceState().message })
                                .put("until_ms", until),
                            if (maintenance.enabled) "Mode perawatan disimpan." else "Perawatan dimatikan.",
                        )
                    }
                }
            }

            /* --------------------------------------------------------------- pesan ---- */
            item {
                PanelCard(
                    icon = KyoraIcons.Notif,
                    title = "Pesan Pengguna",
                    subtitle = "Hanya kamu (pemilik) yang bisa memulai dan membalas percakapan. " +
                        "Pengguna lain tidak bisa saling mengirim pesan.",
                ) {
                    if (percakapan.isEmpty()) {
                        Text(
                            "Belum ada pengguna yang mengirim pesan.",
                            color = KyoraMutedForeground,
                            fontSize = 10.5.sp,
                        )
                    } else {
                        percakapan.forEach { partner ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (partner.unread > 0) KyoraPrimary.copy(alpha = 0.10f) else KyoraInput)
                                    .border(
                                        1.dp,
                                        if (partner.unread > 0) KyoraPrimary.copy(alpha = 0.4f) else KyoraBorder,
                                        RoundedCornerShape(12.dp),
                                    )
                                    .clickable { onOpenChat(partner.id, partner.name, partner.avatarUrl) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(partner.avatarUrl, partner.name, size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            partner.name,
                                            color = KyoraForeground,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (partner.unread > 0) {
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(KyoraPrimary)
                                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                            ) {
                                                Text(
                                                    "${partner.unread}",
                                                    color = KyoraForeground,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        partner.last,
                                        color = KyoraMutedForeground,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    KyoraIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = KyoraMutedForeground,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }

            /* ---------------------------------------------------------- chat pribadi ---- */
            item {
                PanelCard(
                    icon = KyoraIcons.Send,
                    title = "Chat Pribadi",
                    subtitle = "Pilih pengguna mana pun untuk memulai percakapan pribadi. Fitur ini " +
                        "hanya ada di panel pemilik — admin biasa tidak melihatnya, dan pengguna " +
                        "tidak bisa saling mengirim pesan.",
                ) {
                    PanelField(
                        label = "Cari pengguna",
                        value = cariPengguna,
                        hint = "nama atau email",
                        onValueChange = { cariPengguna = it },
                    )
                    if (pengguna.isEmpty()) {
                        Text(
                            "Tidak ada pengguna yang cocok.",
                            color = KyoraMutedForeground,
                            fontSize = 10.5.sp,
                        )
                    } else {
                        pengguna.take(30).forEach { u ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KyoraInput)
                                    .border(1.dp, KyoraBorder, RoundedCornerShape(12.dp))
                                    .clickable { onOpenChat(u.id, u.name, u.avatarUrl) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(u.avatarUrl, u.name, size = 32.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            u.name,
                                            color = KyoraForeground,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (u.role == com.kyora.app.data.UserRole.ADMIN) {
                                            Spacer(Modifier.width(5.dp))
                                            com.kyora.app.ui.components.AdminBadge(size = 13.dp)
                                        }
                                        if (u.isOwner) {
                                            Spacer(Modifier.width(5.dp))
                                            Text("PEMILIK", color = KyoraAccent, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                    Text(u.email, color = KyoraMutedForeground, fontSize = 10.sp)
                                }
                                Row(
                                    Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(KyoraPrimary.copy(alpha = 0.16f))
                                        .border(1.dp, KyoraPrimary.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(KyoraIcons.Send, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Chat", color = KyoraPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            /* ------------------------------------------------------------- rilis ---- */
            item {
                PanelCard(
                    icon = KyoraIcons.NewReleases,
                    title = "Rilis & Pembaruan",
                    subtitle = "Info rilis dibaca langsung dari GitHub Release repo publik, " +
                        "jadi tidak ada versi yang bisa dikarang.",
                ) {
                    UpdateStatusCard(
                        installedVersion = com.kyora.app.BuildConfig.VERSION_NAME,
                        latest = config.update,
                        checking = checkingUpdate,
                        onCheck = {
                            scope.launch {
                                checkingUpdate = true
                                repo.refreshUpdateInfo()
                                    .onSuccess { note = it?.let { u -> "Rilis terbaru: ${u.version}" } ?: "Belum ada rilis APK di GitHub." }
                                    .onFailure { note = it.message }
                                checkingUpdate = false
                            }
                        },
                    )
                    val latest = config.update
                    val installed = com.kyora.app.BuildConfig.VERSION_CODE
                    if (latest != null && latest.isNewerThan(installed)) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onOpenUpdate(latest) },
                            colors = ButtonDefaults.buttonColors(containerColor = KyoraAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                KyoraIcons.Download,
                                contentDescription = null,
                                tint = KyoraBackground,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                "Unduh & pasang ${latest.version}",
                                color = KyoraBackground,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KyoraFaceAvatar(size = 26.dp)
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "Panel ini hanya untuk pemilik Kyora",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                    )
                }
            }
        }
    }
}

/* ------------------------------------------------------------------------------ bagian ---- */

@Composable
private fun PanelCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = KyoraAccent, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(9.dp))
            Text(title, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
        Text(subtitle, color = KyoraMutedForeground, fontSize = 10.5.sp, lineHeight = 16.sp)
        content()
    }
}

@Composable
private fun PanelField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String = "",
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, fontSize = 11.sp) },
        placeholder = { if (hint.isNotBlank()) Text(hint, fontSize = 11.sp, color = KyoraMutedForeground.copy(alpha = 0.7f)) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = KyoraForeground,
            unfocusedTextColor = KyoraForeground,
            focusedContainerColor = KyoraInput,
            unfocusedContainerColor = KyoraInput,
            focusedBorderColor = KyoraPrimary,
            unfocusedBorderColor = KyoraBorder,
            cursorColor = KyoraPrimary,
            focusedLabelColor = KyoraPrimary,
            unfocusedLabelColor = KyoraMutedForeground,
        ),
    )
}

/** Kolom sosial yang menulis langsung ke salinan [SocialLinks] di pemanggil. */
@Composable
private fun socialField(label: String, value: String, onChange: (String) -> Unit): String {
    PanelField(label = label, value = value, hint = "https://…", onValueChange = onChange)
    return value
}

@Composable
private fun PanelSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = KyoraForeground, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = KyoraBackground,
                checkedTrackColor = KyoraAccent,
                uncheckedThumbColor = KyoraMutedForeground,
                uncheckedTrackColor = KyoraInput,
            ),
        )
    }
}

@Composable
private fun PanelChips(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = KyoraMutedForeground, fontSize = 10.5.sp)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (key, text) ->
                val active = key == selected
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) KyoraPrimary.copy(alpha = 0.22f) else KyoraInput)
                        .border(
                            1.dp,
                            if (active) KyoraPrimary else KyoraBorder,
                            RoundedCornerShape(9.dp),
                        )
                        .clickable { onSelect(key) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text,
                        color = if (active) KyoraPrimary else KyoraMutedForeground,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun SaveButton(busy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !busy,
        colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = KyoraBackground, strokeWidth = 2.dp,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text("Simpan", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PanelNote(text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(text, color = KyoraSuccess, fontSize = 11.sp)
    }
}
