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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AppUser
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
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.launch
import com.kyora.app.ui.theme.kacaCair

/**
 * **Panel Admin** — ringkas, moderen, satu tujuan.
 *
 * Dua aksi: **angkat admin** dan **blokir pengguna**. Daftar pengguna ada di bawahnya sebagai
 * sasaran aksi (ketuk satu baris → masuk ke form aksi). Admin/Developer tidak bisa disentuh
 * (dijaga server juga).
 */
@Composable
fun PanelAdminScreen(
    onBack: () -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val pengguna = remember { mutableStateListOf<AppUser>() }
    var cari by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf<String?>(null) }
    var noteTipe by remember { mutableStateOf("info") } // "info" | "sukses" | "galat"

    var mode by remember { mutableStateOf("admin") } // "admin" | "blokir"
    // Konfirmasi dua langkah untuk blokir permanen. Tindakan ini tidak bisa dibatalkan dari
    // aplikasi, jadi tidak boleh terjadi karena satu ketukan tidak sengaja.
    var konfirmasiBlokir by remember { mutableStateOf(false) }
    var konfirmasiCabut by remember { mutableStateOf(false) }
    var pilihUser by remember { mutableStateOf<AppUser?>(null) }
    var emailManual by remember { mutableStateOf("") }
    var alasan by remember { mutableStateOf("") }
    var sibuk by remember { mutableStateOf(false) }

    fun info(t: String) { note = t; noteTipe = "info" }
    fun sukses(t: String) { note = t; noteTipe = "sukses" }
    fun galat(t: String) { note = t; noteTipe = "galat" }

    fun muat() {
        scope.launch {
            loading = true
            repo.users()
                .onSuccess { list -> pengguna.clear(); pengguna.addAll(list) }
                .onFailure { galat(it.message ?: "Gagal memuat pengguna") }
            loading = false
        }
    }
    LaunchedEffect(Unit) { muat() }

    fun bolehDisentuh(u: AppUser) =
        u.role != UserRole.ADMIN && !u.isDeveloper && !u.isOwner && u.id != repo.currentUser?.id

    val hasil = pengguna.filter { u ->
        val q = cari.trim()
        q.isBlank() || u.displayName.contains(q, true) || u.email.contains(q, true)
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
            /* --------------------------------------------------------- 2 aksi utama ---- */
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AksiUtama(
                        ikon = KyoraIcons.AdminPanelSettings,
                        judul = "Tambah Admin",
                        aktif = mode == "admin",
                        modifier = Modifier.weight(1f),
                    ) { mode = "admin"; pilihUser = null; alasan = "" }
                    AksiUtama(
                        ikon = KyoraIcons.Person,
                        judul = "Blokir User",
                        aktif = mode == "blokir",
                        modifier = Modifier.weight(1f),
                    ) { mode = "blokir"; pilihUser = null; emailManual = "" }
                }
            }

            /* -------------------------------------------------------------- panel ---- */
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(KyoraCard)
                        .border(1.dp, KyoraPrimary.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
                        .padding(16.dp),
                ) {
                    when (mode) {
                        "admin" -> {
                            Text("Angkat admin baru", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Pilih dari daftar di bawah, atau ketik emailnya.",
                                color = KyoraMutedForeground, fontSize = 10.5.sp,
                            )
                            Spacer(Modifier.height(11.dp))
                            KyoraField(emailManual, { emailManual = it }, "email pengguna")
                            pilihUser?.let { p ->
                                Spacer(Modifier.height(9.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    UserAvatar(p.avatarUrl, p.name, size = 28.dp, frameStyle = p.avatarFrame.ifBlank { null })
                                    Spacer(Modifier.width(8.dp))
                                    Text(p.displayName, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text("batal", color = KyoraPrimary, fontSize = 10.5.sp, modifier = Modifier.clickable { pilihUser = null; konfirmasiCabut = false })
                                }
                            }
                            // Cabut admin: aksi ini sebelumnya TIDAK ADA di panel, padahal
                            // server sudah menyediakan DELETE /admins. Dua langkah, karena
                            // mengurangi akses orang lain tidak boleh terjadi karena salah tekan.
                            Spacer(Modifier.height(11.dp))
                            TombolUtama(
                                teks = if (sibuk) "Memproses…" else "Cabut admin",
                                aktif = !sibuk && (pilihUser != null || emailManual.contains("@")),
                                bahaya = true,
                            ) {
                                // Membuka dialog Ya/Tidak; pencabutan dijalankan dari dialog.
                                konfirmasiCabut = true
                            }

                            Spacer(Modifier.height(11.dp))
                            TombolUtama(
                                teks = if (sibuk) "Memproses…" else "Angkat jadi Admin",
                                aktif = !sibuk && (pilihUser != null || emailManual.contains("@")),
                            ) {
                                val target = pilihUser
                                scope.launch {
                                    sibuk = true
                                    val hasilAksi = if (target != null) {
                                        repo.addAdmin(target.email, tag = "Admin")
                                    } else {
                                        repo.addAdmin(emailManual.trim(), tag = "Admin")
                                    }
                                    hasilAksi
                                        .onSuccess {
                                            sukses("Admin baru: " + (target?.displayName ?: emailManual.trim()))
                                            pilihUser = null; emailManual = ""
                                            muat()
                                        }
                                        .onFailure { galat(it.message ?: "Gagal") }
                                    sibuk = false
                                }
                            }
                        }
                        else -> {
                            Text("Blokir pengguna", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Pilih pengguna di daftar bawah, tulis alasannya, lalu blokir.",
                                color = KyoraMutedForeground, fontSize = 10.5.sp,
                            )
                            pilihUser?.let { p ->
                                Spacer(Modifier.height(11.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    UserAvatar(p.avatarUrl, p.name, size = 28.dp, frameStyle = p.avatarFrame.ifBlank { null })
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(p.displayName, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text(p.email, color = KyoraMutedForeground, fontSize = 9.5.sp, maxLines = 1)
                                    }
                                    Text("batal", color = KyoraPrimary, fontSize = 10.5.sp, modifier = Modifier.clickable { pilihUser = null; alasan = ""; konfirmasiBlokir = false })
                                }
                                Spacer(Modifier.height(9.dp))
                                KyoraField(alasan, { alasan = it }, "alasan blokir (wajib)")
                                Spacer(Modifier.height(11.dp))
                                TombolUtama(
                                    teks = when {
                                        sibuk -> "Memproses…"
                                        konfirmasiBlokir -> "Tekan lagi: blokir permanen"
                                        else -> "Blokir Permanen"
                                    },
                                    aktif = !sibuk && alasan.isNotBlank(),
                                    bahaya = true,
                                ) {
                                    val target = pilihUser ?: return@TombolUtama
                                    // Ketukan pertama hanya meminta penegasan.
                                    if (!konfirmasiBlokir) {
                                        konfirmasiBlokir = true
                                        return@TombolUtama
                                    }
                                    scope.launch {
                                        sibuk = true
                                        repo.banUser(target.id, alasan.trim(), untilMs = 0L)
                                            .onSuccess {
                                                sukses("Diblokir: ${target.displayName}")
                                                pilihUser = null; alasan = ""
                                                konfirmasiBlokir = false
                                            }
                                            .onFailure { galat(it.message ?: "Gagal") }
                                        sibuk = false
                                    }
                                }
                            } ?: run {
                                Spacer(Modifier.height(9.dp))
                                Text(
                                    "Belum ada pengguna dipilih. Ketuk \"Blokir\" di daftar bawah.",
                                    color = KyoraMutedForeground, fontSize = 10.5.sp,
                                )
                            }
                        }
                    }
                }
            }

            /* ------------------------------------------------------------ notifikasi ---- */
            note?.let { t -> item { PanelNote(t, noteTipe) } }

            /* ----------------------------------------------------------- daftar orang ---- */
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
                                if (cari.isBlank()) Text("Cari nama atau email…", color = KyoraMutedForeground, fontSize = 11.sp)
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
                            onTap = {
                                if (bolehDisentuh(u)) {
                                    pilihUser = if (pilihUser?.id == u.id) null else u
                                    alasan = ""
                                } else {
                                    info("Admin, Developer, dan akunmu sendiri tidak bisa diatur dari sini.")
                                }
                            },
                        )
                    }
                }
            }
        }

    // Dialog konfirmasi pencabutan admin. Diletakkan di luar LazyColumn supaya tidak ikut
    // dibongkar saat daftar digulir — kalau diletakkan di dalam item, dialog bisa hilang
    // tiba-tiba ketika pengguna menggulir.
    if (konfirmasiCabut) {
        val email = pilihUser?.email ?: emailManual.trim()
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { konfirmasiCabut = false },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            title = {
                Text(
                    "Cabut admin $email?",
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    "Akun ini tidak lagi bisa membuka panel admin.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            },
            bahaya = true,
            confirmButton = {
                TextButton(onClick = {
                    konfirmasiCabut = false
                    scope.launch {
                        sibuk = true
                        repo.removeAdmin(email)
                            .onSuccess {
                                sukses("Admin dicabut: $email")
                                pilihUser = null; emailManual = ""
                                muat()
                            }
                            .onFailure { galat(it.message ?: "Gagal") }
                        sibuk = false
                    }
                }) {
                    Text("Ya, cabut", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { konfirmasiCabut = false }) {
                    Text("Tidak", color = KyoraMutedForeground)
                }
            },
        )
    }
    }
}

/** Kartu pilihan aksi besar di atas panel. */
@Composable
private fun AksiUtama(
    ikon: ImageVector,
    judul: String,
    aktif: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                // PENTING: kedua cabang HARUS bertipe Brush. `KyoraCard` bertipe Color, dan
                // `Color as Brush` selalu melempar ClassCastException saat runtime (kompilator
                // hanya memberi peringatan) -> panel admin force-close begitu dibuka. Bungkus
                // warnanya dengan SolidColor agar tetap sebuah Brush yang sah.
                if (aktif) com.kyora.app.ui.theme.KyoraPrimaryBrush else SolidColor(KyoraCard)
            )
            .border(
                1.dp,
                if (aktif) KyoraPrimary.copy(alpha = 0.65f) else com.kyora.app.ui.theme.KacaGaris,
                RoundedCornerShape(20.dp),
            )
            .clickable { onClick() }
            .padding(vertical = 17.dp),
    ) {
        Icon(
            ikon, null,
            tint = if (aktif) Color.White else KyoraPrimary,
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.height(6.dp))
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
            .background(if (aktif) warna else warna.copy(alpha = 0.3f))
            .clickable(enabled = aktif) { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(teks, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Baris pengguna dalam daftar — ringkas; aksi mengikuti mode yang dipilih di atas. */
@Composable
private fun BarisPengguna(
    u: AppUser,
    bolehDisentuh: Boolean,
    mode: String,
    dipilih: Boolean,
    onTap: () -> Unit,
) {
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
            Text(u.email, color = KyoraMutedForeground, fontSize = 10.5.sp, maxLines = 1)
        }
        if (bolehDisentuh) {
            Spacer(Modifier.width(8.dp))
            val warnaAksi = if (mode == "blokir") KyoraRose else KyoraPrimary
            Text(
                if (mode == "blokir") "Blokir" else "Jadikan Admin",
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
