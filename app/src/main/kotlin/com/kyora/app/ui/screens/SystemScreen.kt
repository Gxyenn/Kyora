package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.InboxItem
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.kyora.app.ui.theme.kacaCair

/**
 * **System** — pusat masukan pengguna.
 *
 * Setiap masukan tampil sebagai pesan dari "System", bukan dari akun pengirim. Isinya tetap
 * memuat teks masukan beserta informasi pengirim (nama, username, ID, email, peran/label),
 * sehingga Developer tahu siapa yang mengirim tanpa harus membuka profil satu per satu.
 *
 * Percakapan pribadi dengan pengguna tetap ada di Chat Manager; masukan sengaja dipisah ke sini
 * supaya daftar DM tidak penuh oleh laporan sistem.
 */
@Composable
fun SystemScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    var items by remember { mutableStateOf<List<InboxItem>>(emptyList()) }
    var memuat by remember { mutableStateOf(true) }
    var galat by remember { mutableStateOf<String?>(null) }

    suspend fun muat() {
        repo.cloud.systemFeedback()
            .onSuccess { items = it }
            .onFailure { galat = it.message }
        memuat = false
    }

    LaunchedEffect(Unit) {
        muat()
        // Membuka System berarti semua masukan sudah dibaca.
        runCatching { repo.cloud.markSystemFeedbackRead() }
        while (true) {
            kotlinx.coroutines.delay(8_000)
            muat()
            runCatching { repo.cloud.markSystemFeedbackRead() }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
    ) {
        KyoraTopBar(
            title = "System",
            subtitle = "Pusat masukan pengguna",
            onBack = onBack,
        )

        when {
            memuat -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Memuat…", color = KyoraMutedForeground, fontSize = 12.sp)
            }

            galat != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(galat!!, color = KyoraRose, fontSize = 12.sp)
            }

            items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        KyoraIcons.Campaign,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Belum ada masukan",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                    )
                }
            }

            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items, key = { it.id }) { item -> SystemCard(item) }
            }
        }
    }
}

@Composable
private fun SystemCard(item: InboxItem) {
    val peran = when {
        item.fromTag.isNotBlank() -> item.fromTag
        item.fromRole == UserRole.ADMIN.wire -> "Admin"
        else -> "Pengguna"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .kacaCair(RoundedCornerShape(14.dp), elevasi = 14.dp)
            .padding(12.dp),
    ) {
        // Kepala pesan: selalu "System", bukan nama pengirim.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(com.kyora.app.ui.theme.KyoraTagIsi),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.Campaign,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "System",
                        color = KyoraForeground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "FEEDBACK",
                        color = KyoraPrimary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(com.kyora.app.ui.theme.KyoraTagIsi)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
                Text(
                    item.title.ifBlank { "Masukan" },
                    color = KyoraMutedForeground,
                    fontSize = 9.5.sp,
                )
            }
            Text(
                tanggal(item.createdAt),
                color = KyoraMutedForeground,
                fontSize = 9.sp,
            )
        }

        Spacer(Modifier.height(9.dp))
        Text(
            item.body,
            color = KyoraForeground.copy(alpha = 0.92f),
            fontSize = 11.5.sp,
            lineHeight = 17.sp,
        )

        Spacer(Modifier.height(10.dp))
        // Informasi pengirim — bagian yang membuat Developer tahu ini masukan siapa.
        Row(
            Modifier
                .fillMaxWidth()
                // Perbaikan #1: baris pengirim ini memuat foto (berbingkai bila ada) — tidak dipotong.
                .background(KyoraBorder.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserAvatar(item.fromAvatar, item.fromName, size = 26.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.fromName,
                        color = KyoraForeground,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        peran,
                        color = KyoraMutedForeground,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                val info = buildList {
                    if (item.fromEmail.isNotBlank()) add(item.fromEmail)
                    if (item.fromId.isNotBlank()) add("ID ${item.fromId.takeLast(10)}")
                }.joinToString(" · ")
                if (info.isNotBlank()) {
                    Text(
                        info,
                        color = KyoraMutedForeground,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun tanggal(ms: Long): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")).format(Date(ms))
}
