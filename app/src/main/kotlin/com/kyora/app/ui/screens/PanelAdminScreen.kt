package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AccountConfig
import com.kyora.app.data.AppUser
import com.kyora.app.data.StaffRequest
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraPrimaryBrush
import com.kyora.app.ui.theme.KacaGaris
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.launch

/**
 * **Panel Admin** — versi ringkas.
 *
 * Alurnya sekarang satu arah: **pilih pengguna dulu** dari daftar, baru pengaturan (nama,
 * jabatan, atau alasan) muncul. Tidak ada lagi kolom email manual di atas daftar, dan email
 * pengguna tidak ditampilkan sama sekali.
 *
 * Admin biasa tidak langsung mengangkat admin atau memblokir: permintaannya masuk sebagai
 * **menunggu persetujuan Developer**, tampil di Panel Developer untuk disetujui/ditolak, dan
 * bisa dibatalkan dari sini selama belum diputuskan.
 */
@Composable
fun PanelAdminScreen(
    onBack: () -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val ownerAsli = AccountConfig.isOwner(repo.currentUser?.email)

    val pengguna = remember { mutableStateListOf<AppUser>() }
    val menunggu = remember { mutableStateListOf<StaffRequest>() }
    var cari by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf<String?>(null) }
    var noteTipe by remember { mutableStateOf("info") } // "info" | "sukses" | "galat"

    var mode by remember { mutableStateOf("admin") } // "admin" | "blokir" | "filter"
    var pilihUser by remember { mutableStateOf<AppUser?>(null) }
    var konfirmasiBlokir by remember { mutableStateOf(false) }
    // Jabatan (title) admin baru — hanya muncul setelah pengguna dipilih.
    var judulAdmin by remember { mutableStateOf("Admin") }
    var alasan by remember { mutableStateOf("") }
    var sibuk by remember { mutableStateOf(false) }

    // ── Filter Kata Chat Global ────────────────────────────────────────────────────────────
    // Pengaturan ini boleh diubah admin DAN Developer (beda dengan pengaturan lain yang
    // owner-only). Daftar dasar di server selalu aktif; di sini mengatur nyala/matikan dan
    // kata tambahan.
    var filterAktif by remember { mutableStateOf(true) }
    val filterKata = remember { mutableStateListOf<String>() }
    var filterBaru by remember { mutableStateOf("") }
    var filterSibuk by remember { mutableStateOf(false) }
    var filterDimuat by remember { mutableStateOf(false) }

    fun info(t: String) { note = t; noteTipe = "info" }
    fun sukses(t: String) { note = t; noteTipe = "sukses" }
    fun galat(t: String) { note = t; noteTipe = "galat" }

    fun resetForm() {
        pilihUser = null
        judulAdmin = "Admin"
        alasan = ""
        konfirmasiBlokir = false
    }

    fun muat() {
        scope.launch {
            loading = true
            repo.users()
                .onSuccess { list -> pengguna.clear(); pengguna.addAll(list) }
                .onFailure { galat(it.message ?: "Gagal memuat pengguna") }
            // Permintaan yang masih menunggu (admin biasa hanya menerima miliknya sendiri).
            repo.staffRequests("pending")
                .onSuccess { list -> menunggu.clear(); menunggu.addAll(list) }
            // Pengaturan filter Chat Global — hanya perlu ditarik sekali per layar.
            repo.refreshRemoteConfig().let { cfg ->
                filterAktif = cfg.chatFilter.enabled
                filterKata.clear()
                filterKata.addAll(cfg.chatFilter.words)
                filterDimuat = true
            }
            loading = false
        }
    }
    LaunchedEffect(Unit) { muat() }

    fun bolehDisentuh(u: AppUser) =
        u.role != UserRole.ADMIN && !u.isDeveloper && !u.isOwner && u.id != repo.currentUser?.id

    // Pencarian: nama, username, atau ID publik. Email tidak ikut — tidak ditampilkan dan tidak
    // diperlukan lagi karena aksi selalu memakai akun yang dipilih dari daftar.
    val hasil = pengguna.filter { u ->
        val q = cari.trim()
        q.isBlank() || u.displayName.contains(q, true) ||
            u.username.contains(q, true) || u.publicId.contains(q, true)
    }

    fun pilih(u: AppUser) {
        if (!bolehDisentuh(u)) {
            info("Admin, Developer, dan akunmu sendiri tidak bisa diatur dari sini.")
            return
        }
        pilihUser = if (pilihUser?.id == u.id) null else u
        alasan = ""
        konfirmasiBlokir = false
        note = null
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground)
            .statusBarsPadding(),
    ) {
        KyoraTopBar(title = "Panel Admin", onBack = onBack)

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            /* --------------------------------------------------------- judul panel ---- */
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (mode == "blokir") SolidColor(KyoraRose) else KyoraPrimaryBrush)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            when (mode) {
                                "blokir" -> KyoraIcons.Lock
                                "filter" -> KyoraIcons.DeleteSweep
                                else -> KyoraIcons.AdminPanelSettings
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            when (mode) {
                                "blokir" -> "Blokir pengguna"
                                "filter" -> "Filter Kata Chat Global"
                                else -> "Angkat admin baru"
                            },
                            color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            when (mode) {
                                "blokir" -> "Pilih akun, lalu tulis alasannya."
                                "filter" -> "Atur penyaringan kata kasar di Chat Global."
                                else -> "Pilih akun, lalu atur jabatannya."
                            },
                            color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp,
                        )
                    }
                    if (menunggu.isNotEmpty()) {
                        Text(
                            "${menunggu.size} menunggu",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.20f))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            /* ------------------------------------------------------------- tab aksi ---- */
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(KyoraCard)
                        .border(1.dp, KacaGaris, RoundedCornerShape(20.dp))
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TabPilihan(
                        ikon = KyoraIcons.AdminPanelSettings,
                        judul = "Admin",
                        aktif = mode == "admin",
                        modifier = Modifier.weight(1f),
                    ) { mode = "admin"; resetForm(); note = null }
                    TabPilihan(
                        ikon = KyoraIcons.Lock,
                        judul = "Blokir",
                        aktif = mode == "blokir",
                        bahaya = true,
                        modifier = Modifier.weight(1f),
                    ) { mode = "blokir"; resetForm(); note = null }
                    TabPilihan(
                        ikon = KyoraIcons.DeleteSweep,
                        judul = "Filter Kata",
                        aktif = mode == "filter",
                        modifier = Modifier.weight(1f),
                    ) { mode = "filter"; resetForm(); filterBaru = ""; note = null }
                }
            }

            /* ---------------------------------------------- filter kata chat global ---- */
            if (mode == "filter") {
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(KyoraCard)
                            .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            .padding(16.dp),
                    ) {
                        Text(
                            "Saringan kata kasar",
                            color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Pesan di Chat Global yang memuat kata terlarang ditolak sebelum terkirim. " +
                                "Daftar bawaan server selalu aktif — yang diatur di sini adalah nyala/matikan " +
                                "saringan tambahan dan daftar katanya.",
                            color = KyoraMutedForeground, fontSize = 10.5.sp, lineHeight = 15.sp,
                        )
                        Spacer(Modifier.height(13.dp))

                        // Saklar nyala/matikan.
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (filterAktif) KyoraPrimary.copy(alpha = 0.10f)
                                    else KyoraMutedForeground.copy(alpha = 0.08f),
                                )
                                .clickable(enabled = !filterSibuk) { filterAktif = !filterAktif }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                KyoraIcons.DeleteSweep, null,
                                tint = if (filterAktif) KyoraPrimary else KyoraMutedForeground,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Filter " + if (filterAktif) "aktif" else "mati",
                                    color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    if (filterAktif) "Kata kasar ditolak saat dikirim."
                                    else "Hanya daftar bawaan server yang tetap berlaku.",
                                    color = KyoraMutedForeground, fontSize = 9.5.sp,
                                )
                            }
                            Text(
                                if (filterAktif) "AKTIF" else "MATI",
                                color = if (filterAktif) KyoraPrimary else KyoraMutedForeground,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        (if (filterAktif) KyoraPrimary else KyoraMutedForeground)
                                            .copy(alpha = 0.16f),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }

                        Spacer(Modifier.height(13.dp))

                        // Tambah kata baru.
                        Text(
                            "Kata tambahan",
                            color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                KyoraField(
                                    filterBaru,
                                    { if (it.length <= 40) filterBaru = it },
                                    "tulis kata, lalu tekan Tambah",
                                )
                            }
                            Spacer(Modifier.width(9.dp))
                            Text(
                                "Tambah",
                                color = KyoraPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KyoraPrimary.copy(alpha = 0.14f))
                                    .clickable(enabled = filterBaru.isNotBlank()) {
                                        val kata = filterBaru.trim().lowercase()
                                        if (kata.isNotBlank() && !filterKata.any { it.equals(kata, true) }) {
                                            filterKata.add(kata)
                                        }
                                        filterBaru = ""
                                    }
                                    .padding(horizontal = 13.dp, vertical = 12.dp),
                            )
                        }

                        if (filterKata.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "${filterKata.size} kata tambahan — ketuk ✕ untuk menghapus",
                                color = KyoraMutedForeground, fontSize = 9.5.sp,
                            )
                            Spacer(Modifier.height(6.dp))
                            filterKata.forEachIndexed { i, kata ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KyoraPrimary.copy(alpha = 0.08f))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        kata,
                                        color = KyoraForeground, fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        "✕",
                                        color = KyoraRose, fontSize = 12.sp, fontWeight = FontWeight.Black,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { filterKata.removeAt(i) }
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        TombolUtama(
                            teks = if (filterSibuk) "Menyimpan…" else "Simpan Pengaturan",
                            aktif = !filterSibuk && filterDimuat,
                        ) {
                            scope.launch {
                                filterSibuk = true
                                val isi = org.json.JSONObject()
                                    .put("enabled", filterAktif)
                                    .put("words", org.json.JSONArray(filterKata.toList()))
                                repo.saveSetting("chat_filter", isi)
                                    .onSuccess {
                                        sukses(
                                            if (filterAktif) "Filter kata Chat Global aktif " +
                                                "(${filterKata.size} kata tambahan)."
                                            else "Filter kata Chat Global dimatikan — daftar bawaan tetap berlaku.",
                                        )
                                    }
                                    .onFailure { galat(it.message ?: "Gagal menyimpan pengaturan") }
                                filterSibuk = false
                            }
                        }
                        Spacer(Modifier.height(9.dp))
                        Text(
                            "Berlaku untuk semua room Chat Global seketika setelah disimpan. " +
                                "Pengaturan ini bisa diubah admin dan Developer.",
                            color = KyoraMutedForeground, fontSize = 9.5.sp, lineHeight = 13.sp,
                        )
                    }
                }
            } else if (pilihUser == null) {
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(KyoraCard)
                            .border(1.dp, KyoraPrimary.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                            .padding(16.dp),
                    ) {
                        Text(
                            if (mode == "admin") "Pilih pengguna dulu" else "Pilih pengguna yang mau diblokir",
                            color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Ketuk satu baris di daftar bawah. Setelah itu pengaturan " +
                                if (mode == "admin") "nama dan jabatan admin muncul di sini."
                                else "alasan blokir muncul di sini.",
                            color = KyoraMutedForeground, fontSize = 10.5.sp, lineHeight = 15.sp,
                        )
                    }
                }
            } else {
                /* ----------------------------------------- langkah 2: pengaturan aksi ---- */
                item {
                    val target = pilihUser!!
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(KyoraCard)
                            .border(
                                1.dp,
                                (if (mode == "blokir") KyoraRose else KyoraPrimary).copy(alpha = 0.35f),
                                RoundedCornerShape(22.dp),
                            )
                            .padding(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(
                                target.avatarUrl, target.name, size = 34.dp,
                                frameStyle = target.avatarFrame.ifBlank { null },
                            )
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    target.displayName,
                                    color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                Text(
                                    infoAkun(target),
                                    color = KyoraMutedForeground, fontSize = 10.sp, maxLines = 1,
                                )
                            }
                            Text(
                                "Ganti",
                                color = KyoraPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { resetForm() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }

                        Spacer(Modifier.height(13.dp))

                        if (mode == "admin") {
                            Text(
                                "Pengaturan admin",
                                color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(8.dp))
                            KyoraField(judulAdmin, { judulAdmin = it }, "title / jabatan (mis. Moderator)")
                            Spacer(Modifier.height(11.dp))
                            TombolUtama(
                                teks = when {
                                    sibuk -> "Memproses…"
                                    ownerAsli -> "Angkat jadi Admin"
                                    else -> "Ajukan ke Developer"
                                },
                                aktif = !sibuk,
                            ) {
                                val judul = judulAdmin.trim().ifBlank { "Admin" }
                                scope.launch {
                                    sibuk = true
                                    // Hanya title yang diatur dari sini — nama akun tidak diubah.
                                    repo.addAdmin(
                                        email = target.email,
                                        tag = judul,
                                        userId = target.id,
                                    )
                                        .onSuccess { hasil ->
                                            if (hasil.pending) {
                                                sukses(hasil.pesan.ifBlank { "Menunggu persetujuan Developer." })
                                            } else {
                                                sukses("Admin baru: ${target.displayName} · $judul")
                                            }
                                            resetForm()
                                            muat()
                                        }
                                        .onFailure { galat(it.message ?: "Gagal") }
                                    sibuk = false
                                }
                            }
                            Spacer(Modifier.height(9.dp))
                            Text(
                                if (ownerAsli) "Developer utama: perubahan langsung berlaku."
                                else "Kamu admin — permintaan ini dikirim ke Developer utama untuk disetujui.",
                                color = KyoraMutedForeground, fontSize = 9.5.sp, lineHeight = 13.sp,
                            )
                        } else {
                            Text(
                                "Alasan blokir",
                                color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(8.dp))
                            KyoraField(alasan, { alasan = it }, "wajib diisi — terlihat oleh pengguna")
                            Spacer(Modifier.height(11.dp))
                            TombolUtama(
                                teks = when {
                                    sibuk -> "Memproses…"
                                    konfirmasiBlokir -> "Tekan lagi: blokir permanen"
                                    ownerAsli -> "Blokir Permanen"
                                    else -> "Ajukan Blokir"
                                },
                                aktif = !sibuk && alasan.isNotBlank(),
                                bahaya = true,
                            ) {
                                if (!konfirmasiBlokir) {
                                    konfirmasiBlokir = true
                                    return@TombolUtama
                                }
                                scope.launch {
                                    sibuk = true
                                    repo.banUser(target.id, alasan.trim(), untilMs = 0L)
                                        .onSuccess { hasil ->
                                            if (hasil.pending) {
                                                sukses(hasil.pesan.ifBlank { "Menunggu persetujuan Developer." })
                                            } else {
                                                sukses("Diblokir: ${target.displayName}")
                                            }
                                            resetForm()
                                            muat()
                                        }
                                        .onFailure { galat(it.message ?: "Gagal") }
                                    sibuk = false
                                }
                            }
                            Spacer(Modifier.height(9.dp))
                            Text(
                                if (ownerAsli) "Blokir permanen — hanya bisa dicabut lewat panel Developer."
                                else "Kamu admin — permintaan blokir dikirim ke Developer utama untuk disetujui.",
                                color = KyoraMutedForeground, fontSize = 9.5.sp, lineHeight = 13.sp,
                            )
                        }
                    }
                }
            }

            /* ------------------------------------------------------------ notifikasi ---- */
            note?.let { t -> item { PanelNote(t, noteTipe) } }

            /* ------------------------------------------- status menunggu persetujuan ---- */
            if (menunggu.isNotEmpty()) {
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(KyoraCard)
                            .border(1.dp, KyoraPrimary.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                            .padding(14.dp),
                    ) {
                        Text(
                            "Menunggu persetujuan Developer",
                            color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Permintaan di bawah belum berlaku sampai Developer utama menyetujuinya.",
                            color = KyoraMutedForeground, fontSize = 9.5.sp, lineHeight = 13.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        menunggu.forEach { r ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KyoraPrimary.copy(alpha = 0.08f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        r.targetName.ifBlank { "Pengguna" },
                                        color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                    Text(
                                        r.ringkas,
                                        color = KyoraMutedForeground, fontSize = 9.5.sp, maxLines = 1,
                                    )
                                }
                                Text(
                                    "MENUNGGU",
                                    color = KyoraPrimary, fontSize = 8.sp, fontWeight = FontWeight.Black,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(KyoraPrimary.copy(alpha = 0.14f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Batalkan",
                                    color = KyoraRose, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(enabled = !sibuk) {
                                            scope.launch {
                                                sibuk = true
                                                repo.cancelStaffRequest(r.id)
                                                    .onSuccess { info("Permintaan dibatalkan."); muat() }
                                                    .onFailure { galat(it.message ?: "Gagal") }
                                                sibuk = false
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            /* ----------------------------------------------------------- daftar orang ---- */
            // Daftar pengguna hanya relevan untuk mode Admin/Blokir — di mode Filter Kata
            // ia disembunyikan supaya panelnya fokus ke pengaturan saringan.
            if (mode != "filter") {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(KyoraCard)
                        .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(KyoraIcons.Person, null, tint = KyoraMutedForeground, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(7.dp))
                        BasicTextField(
                            value = cari,
                            onValueChange = { cari = it },
                            singleLine = true,
                            textStyle = TextStyle(color = KyoraForeground, fontSize = 11.5.sp),
                            cursorBrush = SolidColor(KyoraPrimary),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (cari.isBlank()) {
                                    Text("Cari nama, username, atau ID…", color = KyoraMutedForeground, fontSize = 11.sp)
                                }
                                inner()
                            },
                        )
                    }
                }
            }

            if (loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.dp)
                    }
                }
            } else {
                item {
                    Text(
                        "${hasil.size} pengguna",
                        color = KyoraMutedForeground, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                hasil.forEach { u ->
                    item(key = u.id) {
                        BarisPengguna(
                            u = u,
                            bolehDisentuh = bolehDisentuh(u),
                            mode = mode,
                            dipilih = pilihUser?.id == u.id,
                            onTap = { pilih(u) },
                        )
                    }
                }
            }
            }
        }
    }
}

/** ID tampilan pengganti email — tidak pernah membocorkan alamat email. */
private fun infoAkun(u: AppUser): String = when {
    u.username.isNotBlank() -> "@${u.username}"
    u.publicId.isNotBlank() -> "ID ${u.publicId}"
    else -> "Pengguna Kyora"
}

/** Tab aksi bergaya pil di dalam satu wadah — pengganti dua kartu besar. */
@Composable
private fun TabPilihan(
    ikon: ImageVector,
    judul: String,
    aktif: Boolean,
    bahaya: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (!aktif) {
                    SolidColor(Color.Transparent)
                } else if (bahaya) {
                    SolidColor(KyoraRose)
                } else {
                    KyoraPrimaryBrush
                }
            )
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            ikon, null,
            tint = if (aktif) Color.White else KyoraMutedForeground,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            judul,
            color = if (aktif) Color.White else KyoraMutedForeground,
            fontSize = 12.sp,
            fontWeight = if (aktif) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}

/** Kolom teks bergaya Kyora. */
@Composable
private fun KyoraField(
    nilai: String,
    onUbah: (String) -> Unit,
    hint: String,
) {
    BasicTextField(
        value = nilai,
        onValueChange = onUbah,
        singleLine = true,
        textStyle = TextStyle(color = KyoraForeground, fontSize = 12.sp),
        cursorBrush = SolidColor(KyoraPrimary),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(com.kyora.app.ui.theme.KyoraSecondary)
            .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        decorationBox = { inner ->
            if (nilai.isBlank()) Text(hint, color = KyoraMutedForeground, fontSize = 11.sp)
            inner()
        },
    )
}

/** Tombol aksi utama (ungu) / bahaya (merah lembut). */
@Composable
private fun TombolUtama(
    teks: String,
    aktif: Boolean,
    bahaya: Boolean = false,
    onClick: () -> Unit,
) {
    val warna = if (bahaya) KyoraRose else KyoraPrimary
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (!aktif) {
                    SolidColor(warna.copy(alpha = 0.3f))
                } else if (bahaya) {
                    SolidColor(warna)
                } else {
                    KyoraPrimaryBrush
                }
            )
            .clickable(enabled = aktif) { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(teks, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Baris pengguna dalam daftar — ringkas; email tidak pernah ditampilkan. */
@Composable
private fun BarisPengguna(
    u: AppUser,
    bolehDisentuh: Boolean,
    mode: String,
    dipilih: Boolean,
    onTap: () -> Unit,
) {
    val warnaAksi = if (mode == "blokir") KyoraRose else KyoraPrimary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (dipilih) KyoraPrimary.copy(alpha = 0.22f) else KyoraCard)
            .border(
                1.dp,
                KyoraPrimary.copy(alpha = if (dipilih) 0.8f else 0.16f),
                RoundedCornerShape(18.dp),
            )
            .clickable { onTap() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        UserAvatar(u.avatarUrl, u.name, size = 44.dp, frameStyle = u.avatarFrame.ifBlank { null })
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    u.displayName,
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (u.isOwner || u.isDeveloper) {
                    Spacer(Modifier.width(6.dp))
                    PillKecil("DEV", KyoraPrimary)
                } else if (u.role == UserRole.ADMIN) {
                    Spacer(Modifier.width(6.dp))
                    PillKecil("ADMIN", KyoraPrimary.copy(alpha = 0.75f))
                }
            }
            Text(infoAkun(u), color = KyoraMutedForeground, fontSize = 10.5.sp, maxLines = 1)
        }
        if (bolehDisentuh) {
            Spacer(Modifier.width(8.dp))
            Text(
                if (dipilih) "Dipilih" else if (mode == "blokir") "Blokir" else "Pilih",
                color = warnaAksi,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(warnaAksi.copy(alpha = 0.14f))
                    .border(1.dp, warnaAksi.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 11.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun PillKecil(teks: String, warna: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(warna.copy(alpha = 0.15f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(teks, color = warna, fontSize = 8.sp, fontWeight = FontWeight.Black)
    }
}

/** Catatan di dalam panel: info / sukses / galat. */
@Composable
private fun PanelNote(teks: String, tipe: String) {
    val (bg, tepi, warna) = when (tipe) {
        "sukses" -> Triple(Color(0xFF16302A), Color(0xFF2E7D5B), Color(0xFF7BE3AE))
        "galat" -> Triple(KyoraRose.copy(alpha = 0.10f), KyoraRose.copy(alpha = 0.5f), KyoraRose)
        else -> Triple(KyoraCard, KyoraBorder.copy(alpha = 0.6f), KyoraMutedForeground)
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, tepi, RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Text(teks, color = warna, fontSize = 11.sp, lineHeight = 15.sp)
    }
}
