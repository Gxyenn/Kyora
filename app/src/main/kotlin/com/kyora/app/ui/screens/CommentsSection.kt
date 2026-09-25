package com.kyora.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Comment
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.AdminTag
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.UserNameWithRole
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.launch

/**
 * Komentar per episode.
 *
 * Disusun supaya alurnya jelas tanpa perlu dijelaskan:
 *
 *  - **Satu tingkat balasan saja.** Komentar induk, lalu balasannya menjorok ke kanan dengan
 *    garis tipis sebagai penghubung. Tidak ada sarang tak terbatas yang membingungkan.
 *  - **Balasan bisa disembunyikan.** "Lihat 3 balasan" / "Sembunyikan" — jadi daftar panjang
 *    tetap ringkas.
 *  - **Penulis komentar punya tombol balas; komentar sendiri (atau admin) punya tombol hapus.**
 *  - **Admin ditandai centang biru + label ADMIN.** Member biasa tidak punya tanda apa pun.
 *
 * Data disimpan di Supabase lewat [com.kyora.app.data.KyoraCloud]. Kalau backend belum
 * dikonfigurasi, bagian ini menampilkan pesan yang jujur — bukan komentar palsu.
 */
@Composable
fun CommentsSection(
    episodeSlug: String,
    animeSlug: String?,
    onRequireLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()

    var comments by remember { mutableStateOf<List<Comment>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var replyTo by remember { mutableStateOf<Comment?>(null) }
    var replyDraft by remember { mutableStateOf("") }

    val me = repo.currentUser
    val configured = repo.cloud.configured

    suspend fun refresh() {
        loading = true
        error = null
        if (!configured) {
            // Jangan pakai istilah teknis ("backend") di antarmuka pengguna.
            error = "Komentar belum aktif untuk versi ini"
            loading = false
            return
        }
        // Ditangani sebagai Result, bukan `getOrDefault`, supaya kegagalan tidak menyamar
        // sebagai "belum ada komentar" — dan pesan mentah seperti "HTTP 404" tidak pernah
        // tampil ke pengguna.
        repo.cloud.comments(episodeSlug, me?.id)
            .onSuccess { comments = it }
            .onFailure {
                comments = emptyList()
                error = "Komentar belum bisa dimuat. Coba lagi nanti."
            }
        loading = false
    }

    LaunchedEffect(episodeSlug, me?.id) { refresh() }

    Column(modifier.fillMaxWidth()) {
        // ---------------------------------------------------------------- header ----
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                KyoraIcons.Forum,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Komentar",
                color = KyoraForeground,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    loading -> "memuat…"
                    comments.isNotEmpty() -> "${countAll(comments)} komentar"
                    else -> "belum ada"
                },
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
        }
        Spacer(Modifier.height(12.dp))

        // ------------------------------------------------------------- composer ----
        if (me == null) {
            LoginPrompt(onClick = onRequireLogin)
        } else {
            Composer(
                avatar = me.avatarUrl,
                name = me.displayName,
                role = me.role,
                value = draft,
                onValueChange = { draft = it },
                hint = "Tulis komentar untuk episode ini…",
                sending = sending,
                onSend = {
                    val body = draft.trim()
                    if (body.isNotEmpty() && !sending) {
                        sending = true
                        scope.launch {
                            repo.postComment(episodeSlug, animeSlug, body)
                                .onSuccess { draft = ""; refresh() }
                                .onFailure { error = it.message }
                            sending = false
                        }
                    }
                },
            )
        }

        Spacer(Modifier.height(16.dp))

        // ----------------------------------------------------------------- isi ----
        when {
            error != null && comments.isEmpty() -> CommentNote(
                title = "Komentar belum tersedia",
                subtitle = error!!,
            )

            loading && comments.isEmpty() -> Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 22.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp)) }

            comments.isEmpty() -> CommentNote(
                title = "Belum ada komentar",
                subtitle = "Jadi yang pertama membahas episode ini.",
            )

            else -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                comments.forEach { comment ->
                    CommentThread(
                        comment = comment,
                        viewerId = me?.id,
                        isAdminViewer = me?.role == UserRole.ADMIN,
                        replyTarget = replyTo,
                        replyDraft = replyDraft,
                        onReplyClick = { c -> replyTo = if (replyTo?.id == c.id) null else c; replyDraft = "" },
                        onReplyDraft = { replyDraft = it },
                        onReplySend = {
                            val parent = replyTo
                            val body = replyDraft.trim()
                            if (parent != null && body.isNotEmpty()) {
                                scope.launch {
                                    repo.postComment(episodeSlug, animeSlug, body, parent.id)
                                        .onSuccess { replyTo = null; replyDraft = ""; refresh() }
                                        .onFailure { error = it.message }
                                }
                            }
                        },
                        onDelete = { c ->
                            scope.launch {
                                repo.deleteComment(c.id).onSuccess { refresh() }
                            }
                        },
                    )
                }
            }
        }
    }
}

/* ---------------------------------------------------------------------------------- item ---- */

@Composable
private fun CommentThread(
    comment: Comment,
    viewerId: String?,
    isAdminViewer: Boolean,
    replyTarget: Comment?,
    replyDraft: String,
    onReplyClick: (Comment) -> Unit,
    onReplyDraft: (String) -> Unit,
    onReplySend: () -> Unit,
    onDelete: (Comment) -> Unit,
) {
    var showReplies by remember(comment.id) { mutableStateOf(true) }

    Column(Modifier.fillMaxWidth()) {
        CommentItem(
            comment = comment,
            canDelete = comment.author.id == viewerId || isAdminViewer,
            onReply = { onReplyClick(comment) },
            onDelete = { onDelete(comment) },
        )

        if (comment.replies.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            ReplyToggle(
                expanded = showReplies,
                count = comment.replies.size,
                onClick = { showReplies = !showReplies },
            )
            AnimatedVisibility(visible = showReplies) {
                Column(
                    Modifier
                        .padding(start = 14.dp, top = 10.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    comment.replies.forEach { reply ->
                        Row(Modifier.fillMaxWidth()) {
                            // Garis penghubung tipis, penanda visual bahwa ini balasan.
                            Box(
                                Modifier
                                    .padding(end = 10.dp)
                                    .width(2.dp)
                                    .height(if (reply.replies.isEmpty()) 42.dp else 54.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(KyoraBorder)
                            )
                            CommentItem(
                                comment = reply,
                                canDelete = reply.author.id == viewerId || isAdminViewer,
                                onReply = { onReplyClick(comment) },
                                onDelete = { onDelete(reply) },
                                compact = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Kotak balasan muncul tepat di bawah komentar yang sedang dibalas.
        AnimatedVisibility(visible = replyTarget?.id == comment.id) {
            val repo = KyoraApplication.repo
            val me = repo.currentUser
            if (me != null) {
                Column(Modifier.padding(start = 14.dp, top = 10.dp)) {
                    Composer(
                        avatar = me.avatarUrl,
                        name = me.displayName,
                        role = me.role,
                        value = replyDraft,
                        onValueChange = onReplyDraft,
                        hint = "Balas ${comment.author.name}…",
                        sending = false,
                        onSend = onReplySend,
                        autoFocus = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentItem(
    comment: Comment,
    canDelete: Boolean,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val avatarSize = if (compact) 30.dp else 36.dp
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            UserAvatar(comment.author.avatarUrl, comment.author.name, avatarSize)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserNameWithRole(
                        name = comment.author.name,
                        role = comment.author.role,
                        fontSize = if (compact) 11.5f else 12f,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (comment.author.role == UserRole.ADMIN) {
                        Spacer(Modifier.width(6.dp))
                        AdminTag()
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = timeAgo(comment.createdAt) + if (comment.isEdited) " · diedit" else "",
                    color = KyoraMutedForeground,
                    fontSize = 9.5.sp,
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = comment.body,
            color = KyoraForeground,
            fontSize = if (compact) 12.sp else 12.5.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(start = (avatarSize + 10.dp)),
        )
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.padding(start = (avatarSize + 10.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionLabel("Balas", KyoraIcons.Reply, onClick = onReply)
            if (canDelete) {
                Spacer(Modifier.width(14.dp))
                ActionLabel("Hapus", KyoraIcons.DeleteSweep, onClick = onDelete, danger = true)
            }
        }
    }
}

@Composable
private fun ActionLabel(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    danger: Boolean = false,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (danger) KyoraMutedForeground else KyoraPrimary,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            color = if (danger) KyoraMutedForeground else KyoraPrimary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ReplyToggle(expanded: Boolean, count: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(start = 46.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = KyoraPrimary,
            modifier = Modifier
                .size(13.dp)
                .rotate(if (expanded) 90f else 0f),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            if (expanded) "Sembunyikan balasan" else "Lihat $count balasan",
            color = KyoraPrimary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/* ----------------------------------------------------------------------------- composer ---- */

@Composable
private fun Composer(
    avatar: String?,
    name: String,
    role: UserRole,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    sending: Boolean,
    onSend: () -> Unit,
    autoFocus: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        UserAvatar(avatar, name, 30.dp)
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserNameWithRole(name, role, fontSize = 11f)
                Spacer(Modifier.width(6.dp))
                if (role == UserRole.ADMIN) AdminTag()
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth()) {
                if (value.isEmpty()) {
                    Text(hint, color = KyoraMutedForeground, fontSize = 12.sp, maxLines = 2)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = TextStyle(color = KyoraForeground, fontSize = 12.sp, lineHeight = 17.sp),
                    cursorBrush = SolidColor(KyoraPrimary),
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (value.isBlank() || sending) KyoraBorder.copy(alpha = 0.5f)
                            else KyoraPrimary
                        )
                        .clickable(enabled = value.isNotBlank() && !sending) { onSend() }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (sending) {
                        CircularProgressIndicator(
                            color = KyoraForeground,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(13.dp),
                        )
                    } else {
                        Icon(
                            KyoraIcons.Send,
                            contentDescription = "Kirim",
                            tint = if (value.isBlank()) KyoraMutedForeground else KyoraForeground,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Kirim",
                        color = if (value.isBlank()) KyoraMutedForeground else KyoraForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginPrompt(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(KyoraIcons.Lock, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("Masuk untuk berkomentar", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                "Komentar disimpan di akun Google-mu.",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun CommentNote(title: String, subtitle: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text(
            subtitle,
            color = KyoraMutedForeground,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/* ------------------------------------------------------------------------------- helper ---- */

private fun countAll(list: List<Comment>): Int =
    list.sumOf { 1 + it.replies.size }

/** Waktu relatif sederhana, bahasa Indonesia. */
internal fun timeAgo(epochMs: Long): String {
    if (epochMs <= 0L) return "baru saja"
    val diff = System.currentTimeMillis() - epochMs
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour
    return when {
        diff < minute -> "baru saja"
        diff < hour -> "${diff / minute} menit lalu"
        diff < day -> "${diff / hour} jam lalu"
        diff < 30 * day -> "${diff / day} hari lalu"
        else -> {
            val fmt = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("id", "ID"))
            fmt.format(java.util.Date(epochMs))
        }
    }
}
