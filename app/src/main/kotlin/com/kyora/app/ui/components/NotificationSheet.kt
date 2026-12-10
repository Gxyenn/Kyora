package com.kyora.app.ui.components

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.ChatPartner
import com.kyora.app.data.InboxItem
import com.kyora.app.data.InboxState
import com.kyora.app.data.censorImageBody
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose

/**
 * Panel notifikasi.
 *
 * Dua jenis isi, dipisah jelas supaya tidak tertukar:
 *
 *  1. **Balasan komentar** — siapa membalas komentar kita di episode mana. Mengetuknya membuka
 *     halaman episode itu.
 *  2. **Permintaan & Afinitas** — permintaan teman, permintaan afinitas, atau perubahan hubungan.
 *     Mengetuknya membuka halaman Afinitas (atau Chat Manager untuk permintaan teman).
 *
 * Pesan chat pribadi tidak lagi bercampur di sini — percakapan punya tempatnya sendiri di
 * **Chat Manager** (ikon chat di beranda). Pemberitahuan Afinitas disimpan lokal di perangkat.
 */
@Composable
fun NotificationSheet(
    state: InboxState,
    onDismiss: () -> Unit,
    onOpenReply: (InboxItem) -> Unit,
    onOpenAffinity: (InboxItem) -> Unit = {},
    onReadAll: () -> Unit,
    /** Membuka Chat Manager dari dalam panel — percakapan tidak lagi ditampilkan di sini. */
    onOpenChatManager: () -> Unit = {},
    onDelete: (InboxItem) -> Unit,
) {
    KyoraSheet(onDismiss = onDismiss, latarKyora = true) {
        SheetHeader(
            title = "Notifikasi",
            subtitle = when {
                state.unread > 0 -> "${state.unread} belum dibaca"
                state.items.isEmpty() -> "Belum ada apa-apa"
                else -> "Semua sudah dibaca"
            },
            icon = KyoraIcons.Notif,
        )

        if (state.items.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 26.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        KyoraIcons.Notif,
                        contentDescription = null,
                        tint = KyoraMutedForeground.copy(alpha = 0.5f),
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Belum ada notifikasi", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Balasan komentar, permintaan teman, dan kabar Afinitas akan muncul di sini.",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                    )
                }
            }
            return@KyoraSheet
        }

        if (state.unread > 0) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onReadAll) {
                    Text("Tandai semua dibaca", color = KyoraPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        SectionLabel("Komentar")
        val balasan = state.replies
        if (balasan.isEmpty()) {
            Text(
                "Belum ada balasan komentar. Setiap kali komentarmu dibalas, kabarnya muncul di sini.",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
        } else {
            balasan.forEach { item ->
                ReplyRow(
                    item = item,
                    onClick = { onOpenReply(item) },
                    onDelete = { onDelete(item) },
                )
            }
        }

        if (state.permintaan.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            SectionLabel("Permintaan & Afinitas")
            state.permintaan.forEach { item ->
                AffinityNoticeRow(
                    item = item,
                    onClick = { onOpenAffinity(item) },
                    onDelete = { onDelete(item) },
                )
            }
        }

        // Pintu masuk ke percakapan: satu baris, bukan daftar campuran. Dengan begitu lonceng
        // tetap khusus komentar, sementara chat tetap bisa dijangkau dari sini.
        Spacer(Modifier.height(10.dp))
        ChatManagerEntry(
            unread = com.kyora.app.KyoraApplication.repo.unread.chat,
            onClick = onOpenChatManager,
        )

        Spacer(Modifier.height(10.dp))
        Text(
            "Pesan muncul otomatis — daftar ini diperbarui berkala setiap beberapa detik.",
            color = KyoraMutedForeground.copy(alpha = 0.8f),
            fontSize = 9.5.sp,
        )
    }
}

@Composable
private fun AffinityNoticeRow(item: InboxItem, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .background(com.kyora.app.ui.theme.KyoraCard, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(item.fromAvatar, item.fromName, size = 34.dp, frameStyle = item.fromAvatarFrame.ifBlank { null })
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title.ifBlank { "Kabar Afinitas" }, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(item.body, color = KyoraMutedForeground, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(waktuRingkas(item.createdAt), color = KyoraMutedForeground, fontSize = 9.5.sp)
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KyoraIcons.Close, contentDescription = "Hapus notifikasi", tint = KyoraMutedForeground, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = KyoraMutedForeground,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/** Pintasan ke Chat Manager, lengkap dengan jumlah pesan chat yang belum dibaca. */
@Composable
private fun ChatManagerEntry(unread: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(com.kyora.app.ui.theme.KyoraCard)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            com.kyora.app.ui.icons.KyoraIcons.ChatBubble,
            contentDescription = null,
            tint = KyoraPrimary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Buka Chat", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Percakapan pribadi & Chat Global",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
        }
        if (unread > 0) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KyoraRose)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(if (unread > 99) "99+" else "$unread", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
            }
        } else {
            Icon(
                com.kyora.app.ui.icons.KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = KyoraMutedForeground,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Satu percakapan pada daftar (dipertahankan untuk keperluan lain). Animasinya halus. */
@Composable
private fun ChatRow(item: InboxItem, unread: Boolean, onClick: () -> Unit) {
    var muncul by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { muncul = true }
    val alpha by animateFloatAsState(
        targetValue = if (muncul) 1f else 0f,
        animationSpec = tween(260, easing = EaseOutCubic),
        label = "chatRowFade",
    )

    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            // Perbaikan #1: latar digambar dengan bentuk (tanpa `clip`) supaya foto berbingkai —
            // termasuk bingkai Developer yang besar — tidak terpangkas.
            .background(if (unread) KyoraPrimary.copy(alpha = 0.10f) else com.kyora.app.ui.theme.KacaIsi, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            // Perbaikan #1: `clip` dihilangkan supaya bingkai foto baris ini tidak terpotong lagi.
            // Latar sorotannya tetap bersudut karena bentuknya ikut digambar (lihat `.background`
            // di atas baris ini).
            .padding(11.dp)
            .then(Modifier.scale(1f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            UserAvatar(item.fromAvatar, item.fromName, size = 38.dp, frameStyle = item.fromAvatarFrame.ifBlank { null })
            // Tanda biru kecil: milik pemilik aplikasi.
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraAccent),
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.fromName,
                    color = KyoraForeground,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(6.dp))
                Text("DEVELOPER", color = KyoraAccent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text(waktuRingkas(item.createdAt), color = KyoraMutedForeground, fontSize = 9.5.sp)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                censorImageBody(item.body),
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(15.dp))
    }
}

/** Satu pemberitahuan balasan komentar. */
@Composable
private fun ReplyRow(item: InboxItem, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            // Perbaikan #1: `potong = false` — baris kaca ini memuat foto berbingkai, jadi
            // isinya dibiarkan tumbuh keluar tanpa terpotong (latarnya tetap bersudut).
            .background(com.kyora.app.ui.theme.KyoraCard, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(item.fromAvatar, item.fromName, size = 34.dp, frameStyle = item.fromAvatarFrame.ifBlank { null })
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${item.fromName} membalas komentarmu",
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                censorImageBody(item.body),
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(KyoraIcons.ChatBubble, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    "Buka episode",
                    color = KyoraPrimary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                Text(waktuRingkas(item.createdAt), color = KyoraMutedForeground, fontSize = 9.5.sp)
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KyoraIcons.Close, contentDescription = "Hapus notifikasi", tint = KyoraMutedForeground, modifier = Modifier.size(14.dp))
        }
    }
}

/** Waktu ringkas: "baru saja", "5 mnt", "2 jam", "3 hr". */
internal fun waktuRingkas(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val selisih = (System.currentTimeMillis() - epochMs) / 1000
    return when {
        selisih < 60 -> "baru saja"
        selisih < 3_600 -> "${selisih / 60} mnt"
        selisih < 86_400 -> "${selisih / 3_600} jam"
        else -> "${selisih / 86_400} hr"
    }
}

/** Ringkasan untuk daftar percakapan pemilik. */
fun ChatPartner.toInboxLike(): InboxItem = InboxItem(
    id = id,
    kind = "chat",
    title = name,
    body = last,
    refId = id,
    refSlug = "",
    fromId = id,
    fromName = name,
    fromAvatar = avatarUrl,
    isRead = unread == 0,
    createdAt = lastAt,
)
