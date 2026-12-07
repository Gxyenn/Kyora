package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AccountConfig
import com.kyora.app.data.AppUser
import com.kyora.app.data.UserRole
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.kyoraFieldStyle
import kotlinx.coroutines.delay

/**
 * Pemilih pengguna di dalam sheet bawah.
 *
 * Dipakai panel Developer untuk dua hal yang sama-sama butuh "pilih satu akun": mengangkat admin
 * dan memblokir pengguna. Sebelumnya pemilihan itu harus dilakukan di daftar panjang di dalam
 * panel, yang sulit dipakai saat penggunanya banyak.
 *
 * Isinya:
 *  • **Pencarian** nama atau email — pencariannya dilakukan di server, jadi tetap ringan.
 *  • **Muat lagi**: daftar ditampilkan bertahap (20 per halaman) supaya tidak berat.
 *  • Tanda peran: DEVELOPER (pemilik/berakses panel), ADMIN, atau label khusus seperti "Moderator".
 */
@Composable
fun UserPickerSheet(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onPick: (AppUser) -> Unit,
    /** Email yang disembunyikan dari daftar (mis. yang sudah menjadi admin). */
    excludeEmails: Set<String> = emptySet(),
) {
    val repo = KyoraApplication.repo
    val pengguna = remember { mutableStateListOf<AppUser>() }
    var cari by remember { mutableStateOf("") }
    var memuat by remember { mutableStateOf(false) }
    var jumlahTampil by remember { mutableIntStateOf(20) }

    LaunchedEffect(cari) {
        memuat = true
        // Jeda kecil supaya tidak memanggil server pada setiap ketukan huruf.
        delay(320)
        repo.users(cari.trim())
            .onSuccess { list -> pengguna.clear(); pengguna.addAll(list.filter { it.email.lowercase() !in excludeEmails }); jumlahTampil = 20 }
            .onFailure { pengguna.clear() }
        memuat = false
    }

    KyoraSheet(onDismiss = onDismiss) {
        SheetHeader(title = title, subtitle = subtitle, icon = KyoraIcons.Person)

        // Kolom pencarian.
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraInput)
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(KyoraIcons.Search, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (cari.isBlank()) {
                    Text("Cari nama atau Gmail…", color = KyoraMutedForeground, fontSize = 12.5.sp)
                }
                BasicTextField(
                    value = cari,
                    onValueChange = { cari = it },
                    singleLine = true,
                    textStyle = kyoraFieldStyle(KyoraForeground, 12.5.sp),
                    cursorBrush = SolidColor(KyoraPrimary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (memuat) {
                CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
            }
        }

        Spacer(Modifier.height(12.dp))

        if (pengguna.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().padding(vertical = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (memuat) "Memuat…" else "Tidak ada akun yang cocok.",
                    color = KyoraMutedForeground,
                    fontSize = 11.5.sp,
                )
            }
            return@KyoraSheet
        }

        val tampil = pengguna.take(jumlahTampil)

        LazyColumn(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(tampil, key = { it.id }) { u ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPick(u) }
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    UserAvatar(
                        u.avatarUrl,
                        u.name,
                        size = 34.dp,
                        frameStyle = com.kyora.app.ui.components.kodeBingkaiUntuk(
                            u.id,
                            u.avatarFrame,
                            u.levelRank,
                            u.donorRank,
                        ),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            u.name,
                            color = KyoraForeground,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            // Nama memakai lebar penuh; label ditaruh di baris berikutnya supaya
                            // nama yang panjang tidak menghimpit label sampai vertikal.
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val label = when {
                            u.isOwner -> "DEVELOPER"
                            u.tag.isNotBlank() -> u.tag.uppercase()
                            u.role == UserRole.ADMIN -> "ADMIN"
                            u.isDeveloper -> "PANEL"
                            else -> null
                        }
                        label?.let {
                            Spacer(Modifier.height(3.dp))
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (u.isOwner || u.isDeveloper) KyoraAccent.copy(alpha = 0.16f)
                                        else KyoraPrimary.copy(alpha = 0.16f),
                                    )
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    it,
                                    color = if (u.isOwner || u.isDeveloper) KyoraAccent else KyoraPrimary,
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(u.email, color = KyoraMutedForeground, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(15.dp))
                }
            }
        }

        // Muat lagi: daftar memang banyak, jadi dibuka bertahap.
        val sisa = pengguna.size - tampil.size
        if (sisa > 0) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = { jumlahTampil += 20 }) {
                    Text(
                        "Muat lagi ($sisa akun tersisa)",
                        color = KyoraPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "Menampilkan ${tampil.size} dari ${pengguna.size} akun yang pernah masuk ke Kyora.",
            color = KyoraMutedForeground.copy(alpha = 0.85f),
            fontSize = 9.5.sp,
        )
        if (!AccountConfig.isOwner(repo.currentUser?.email)) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Hanya pemilik asli yang boleh mengubah akses panel Developer.",
                color = KyoraMutedForeground.copy(alpha = 0.85f),
                fontSize = 9.5.sp,
            )
        }
    }
}

/** Label kecil untuk menampilkan tag seorang pengguna. */
@Composable
fun TagBadge(tag: String, developer: Boolean = false) {
    if (tag.isBlank() && !developer) return
    val warna = if (developer) KyoraAccent else KyoraPrimary
    Box(
        Modifier
            .clip(CircleShape)
            .background(warna.copy(alpha = 0.16f))
            .padding(horizontal = 7.dp, vertical = 1.dp),
    ) {
        Text(
            (if (tag.isBlank()) "PANEL" else tag.uppercase()),
            color = warna,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Black,
        )
    }
}
