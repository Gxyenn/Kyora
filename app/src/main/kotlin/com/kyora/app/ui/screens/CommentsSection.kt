package com.kyora.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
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
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Komentar per episode.
 *
 * Tiga hal yang sengaja dibuat jelas, karena versi sebelumnya membingungkan:
 *
 *  1. **Komentar terbaru ada di paling atas.** Orang membuka komentar untuk melihat yang baru,
 *     bukan menggulir ke bawah dulu. Balasan di dalam satu utas tetap urut waktu (atas → bawah)
 *     supaya percakapannya terbaca alami.
 *  2. **Balasan tidak pernah bisa tertukar.** Setiap balasan duduk di dalam kotak tersendiri
 *     dengan garis aksen di kiri, dan di kepalanya tertulis "Membalas <nama>" — jadi asal
 *     balasannya selalu kelihatan, bahkan saat komentar induknya panjang.
 *  3. **Satu tingkat balasan.** Tidak ada sarang tak terbatas yang membuat daftar tak terbaca.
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
    // Komentar yang menunggu konfirmasi hapus. Menghapus tanpa bertanya terlalu mudah salah ketuk.
    var confirmDelete by remember { mutableStateOf<Comment?>(null) }

    val me = repo.currentUser
    val configured = repo.cloud.configured

    suspend fun refresh() {
        loading = true
        error = null
        if (!configured) {
            error = "Komentar belum aktif untuk versi ini"
            loading = false
            return
        }
        repo.cloud.comments(episodeSlug, me?.id)
            .onSuccess { comments = it.sortedByDescending { c -> c.createdAt } }
            .onFailure {
                comments = emptyList()
                error = "Komentar belum bisa dimuat. Coba lagi nanti."
            }
        loading = false
    }

    LaunchedEffect(episodeSlug, me?.id) { refresh() }

    // Pembaruan berkala: komentar orang lain muncul sendiri tanpa perlu keluar-masuk halaman.
    // Dijeda saat pengguna sedang menulis atau mengirim, supaya isian tidak terasa "berkedip".
    LaunchedEffect(episodeSlug, me?.id) {
        while (true) {
            delay(15_000)
            if (draft.isBlank() && replyDraft.isBlank() && !sending) refresh()
        }
    }

    // Hitung mundur jeda kirim komentar (server juga menghitungnya sendiri).
    var cooldown by remember { mutableStateOf(repo.commentCooldownRemaining()) }
    LaunchedEffect(cooldown, comments.size) {
        while (true) {
            cooldown = repo.commentCooldownRemaining()
            if (cooldown <= 0) break
            delay(1000)
        }
    }

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(KyoraIcons.Forum, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Komentar", color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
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

        if (me == null) {
            LoginPrompt(onClick = onRequireLogin)
        } else {
            Composer(
                avatar = me.avatarUrl,
                name = me.displayName,
                role = me.role,
                value = draft,
                onValueChange = { draft = it },
                hint = if (cooldown > 0) {
                    "Tunggu $cooldown detik sebelum berkomentar lagi…"
                } else {
                    "Tulis komentar untuk episode ini…"
                },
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

        when {
            error != null && comments.isEmpty() -> CommentNote(
                title = "Komentar belum tersedia",
                subtitle = error!!,
            )

            loading && comments.isEmpty() -> Box(
                Modifier.fillMaxWidth().padding(vertical = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
            }

            comments.isEmpty() -> CommentNote(
                title = "Belum ada komentar",
                subtitle = "Jadi yang pertama membahas episode ini.",
            )

            else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                comments.forEach { comment ->
                    CommentThread(
                        comment = comment,
                        viewerId = me?.id,
                        isAdminViewer = me?.role == UserRole.ADMIN,
                        replyTarget = replyTo,
                        replyDraft = replyDraft,
                        // `target` = komentar yang benar-benar dibalas. Menekan "Balas" pada sebuah
                        // balasan akan menempel ke **balasan itu**, bukan ke induk utasnya — jadi
                        // garis penghubungnya menunjuk ke orang yang tepat.
                        onReplyClick = { target, rootId ->
                            if (replyTo?.id == target.id) {
                                replyTo = null
                            } else {
                                replyTo = target
                                replyDraft = if (target.id == rootId) "" else "@${target.author.name} "
                            }
                        },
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
                        onDelete = { c -> confirmDelete = c },
                    )
                }
            }
        }
    }

    // ── popup konfirmasi hapus ─────────────────────────────────────────────────────────────────
    confirmDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = KyoraCard,
            title = {
                Text(
                    "Hapus komentar ini?",
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column {
                    Text(
                        "\"" + target.body.take(110) + if (target.body.length > 110) "…\"" else "\"",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (target.replies.isEmpty()) {
                            "Komentar ini akan dihapus permanen."
                        } else {
                            "Komentar ini beserta ${target.replies.size} balasannya akan dihapus permanen."
                        },
                        color = KyoraRose,
                        fontSize = 11.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = target.id
                        confirmDelete = null
                        scope.launch { repo.deleteComment(id).onSuccess { refresh() } }
                    },
                ) {
                    Text("Hapus", color = KyoraRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }
}

/* ---------------------------------------------------------------------------------- satu utas ---- */

/**
 * Satu komentar beserta balasannya.
 *
 * Balasan dibungkus kotak sendiri dengan garis aksen di kiri, dan setiap balasan menyebut siapa
 * yang dibalas. Dengan begitu tidak ada lagi kebingungan "ini balasan dari komentar mana".
 */
@Composable
private fun CommentThread(
    comment: Comment,
    viewerId: String?,
    isAdminViewer: Boolean,
    replyTarget: Comment?,
    replyDraft: String,
    onReplyClick: (Comment, String) -> Unit,
    onReplyDraft: (String) -> Unit,
    onReplySend: () -> Unit,
    onDelete: (Comment) -> Unit,
) {
    // Balasan TERSEMBUNYI saat pertama dibuka: daftar tetap ringkas, dan yang ingin membaca
    // percakapannya mengetuk "Lihat N balasan".
    var showReplies by remember(comment.id) { mutableStateOf(false) }

    // Semua id di utas ini (induk + seluruh turunannya). Dipakai untuk tahu apakah kotak balasan
    // perlu ditampilkan di sini — balasan bisa menempel pada komentar mana pun di utas.
    val threadIds = remember(comment) { kumpulkanId(comment) }

    Column(Modifier.fillMaxWidth()) {
        CommentItem(
            comment = comment,
            canDelete = comment.author.id == viewerId || isAdminViewer,
            onReply = { onReplyClick(comment, comment.id) },
            onDelete = { onDelete(comment) },
        )

        if (comment.replies.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            ReplyToggle(
                expanded = showReplies,
                count = hitungBalasan(comment),
                onClick = { showReplies = !showReplies },
            )

            AnimatedVisibility(
                visible = showReplies,
                enter = expandVertically(tween(220, easing = EaseOutCubic)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(170)) + fadeOut(tween(130)),
            ) {
                ReplyTree(
                    parent = comment,
                    depth = 0,
                    viewerId = viewerId,
                    isAdminViewer = isAdminViewer,
                    onReplyClick = onReplyClick,
                    onDelete = onDelete,
                )
            }
        }

        AnimatedVisibility(
            visible = replyTarget != null && replyTarget.id in threadIds,
            enter = expandVertically(tween(220, easing = EaseOutCubic)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(170)) + fadeOut(tween(130)),
        ) {
            val repo = KyoraApplication.repo
            val me = repo.currentUser
            if (me != null && replyTarget != null) {
                Column(Modifier.padding(top = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            KyoraIcons.Reply,
                            contentDescription = null,
                            tint = KyoraPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "Membalas ${replyTarget.author.name}",
                            color = KyoraPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "Batal",
                            color = KyoraMutedForeground,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .clickable { onReplyClick(replyTarget, replyTarget.id) }
                                .padding(4.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Composer(
                        avatar = me.avatarUrl,
                        name = me.displayName,
                        role = me.role,
                        value = replyDraft,
                        onValueChange = onReplyDraft,
                        hint = "Balas ${replyTarget.author.name}…",
                        sending = false,
                        onSend = onReplySend,
                    )
                }
            }
        }
    }
}

/**
 * Pohon balasan.
 *
 * Setiap lapisan menggambar **garisnya sendiri** tepat di bawah avatar komentar induknya, lalu
 * setiap balasan disambung siku mendatar setinggi avatarnya. Karena garisnya milik masing-masing
 * induk (bukan satu garis panjang dari akar), balasan berlapis tidak lagi terlihat "semua menuju
 * komentar pertama" — garisnya menunjuk ke orang yang benar-benar dibalas.
 *
 * Kedalaman indentasi dibatasi 2 lapisan; lebih dalam dari itu balasan tetap tampil rapi dengan
 * penanda "Membalas <nama>" tanpa menjorok terus ke kanan.
 */
@Composable
private fun ReplyTree(
    parent: Comment,
    depth: Int,
    viewerId: String?,
    isAdminViewer: Boolean,
    onReplyClick: (Comment, String) -> Unit,
    onDelete: (Comment) -> Unit,
) {
    if (parent.replies.isEmpty()) return
    val menjorok = depth < 2

    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = if (menjorok) 17.dp else 0.dp),
    ) {
        parent.replies.forEach { reply ->
            var anakTerbuka by remember(reply.id) { mutableStateOf(false) }
            val jumlahAnak = hitungBalasan(reply)

            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                if (menjorok) {
                    // Garis tegak milik induk + siku mendatar menuju avatar balasan ini.
                    Box(
                        Modifier
                            .width(16.dp)
                            .fillMaxHeight()
                            .drawBehind {
                                val x = 1.dp.toPx()
                                val y = 14.dp.toPx()
                                val garis = KyoraPrimary.copy(alpha = 0.38f)
                                val tebal = 2.dp.toPx()
                                // garis tegak: dari atas sampai setinggi siku
                                drawLine(garis, start = Offset(x, 0f), end = Offset(x, y), strokeWidth = tebal)
                                // siku mendatar: dari garis tegak ke avatar balasan
                                drawLine(garis, start = Offset(x, y), end = Offset(size.width, y), strokeWidth = tebal)
                                // lanjutan garis ke bawah bila induk masih punya balasan lain
                                drawLine(garis, start = Offset(x, y), end = Offset(x, size.height), strokeWidth = tebal)
                            },
                    )
                }

                Column(Modifier.weight(1f)) {
                    CommentItem(
                        comment = reply,
                        canDelete = reply.author.id == viewerId || isAdminViewer,
                        onReply = { onReplyClick(reply, parent.id) },
                        onDelete = { onDelete(reply) },
                        compact = depth > 0,
                        // Menyebut siapa yang dibalas: ini yang membuat utas tidak membingungkan.
                        replyToName = parent.author.name,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )

                    if (jumlahAnak > 0) {
                        ReplyToggle(
                            expanded = anakTerbuka,
                            count = jumlahAnak,
                            onClick = { anakTerbuka = !anakTerbuka },
                        )
                        AnimatedVisibility(
                            visible = anakTerbuka,
                            enter = expandVertically(tween(200, easing = EaseOutCubic)) + fadeIn(tween(160)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(120)),
                        ) {
                            ReplyTree(
                                parent = reply,
                                depth = depth + 1,
                                viewerId = viewerId,
                                isAdminViewer = isAdminViewer,
                                onReplyClick = onReplyClick,
                                onDelete = onDelete,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

/** Semua id di dalam satu utas (induk + turunannya, sedalam apa pun). */
private fun kumpulkanId(akar: Comment): Set<String> {
    val hasil = mutableSetOf(akar.id)
    fun turun(c: Comment) {
        c.replies.forEach { hasil.add(it.id); turun(it) }
    }
    turun(akar)
    return hasil
}

/** Jumlah seluruh balasan (termasuk balasan dari balasan) di bawah satu komentar. */
private fun hitungBalasan(c: Comment): Int =
    c.replies.sumOf { 1 + hitungBalasan(it) }

/**
 * Satu kartu komentar.
 *
 * @param replyToName kalau bukan null, komentar ini adalah balasan dan menyebut siapa yang dibalas.
 */
@Composable
private fun CommentItem(
    comment: Comment,
    canDelete: Boolean,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    compact: Boolean = false,
    replyToName: String? = null,
    modifier: Modifier = Modifier,
) {
    val avatarSize = if (compact) 28.dp else 34.dp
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

                // Penanda "membalas siapa" — inilah yang menghilangkan kebingungan.
                if (replyToName != null) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            KyoraIcons.Reply,
                            contentDescription = null,
                            tint = KyoraPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Membalas $replyToName",
                            color = KyoraPrimary.copy(alpha = 0.85f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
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
            modifier = Modifier.padding(start = avatarSize + 10.dp),
        )
        Spacer(Modifier.height(4.dp))
        Row(Modifier.padding(start = avatarSize + 10.dp), verticalAlignment = Alignment.CenterVertically) {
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
        Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(horizontal = 4.dp, vertical = 3.dp),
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
            .padding(start = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = KyoraPrimary,
            modifier = Modifier.size(13.dp).rotate(if (expanded) 90f else 0f),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            if (expanded) "Sembunyikan $count balasan" else "Lihat $count balasan",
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
                        .background(if (value.isBlank() || sending) KyoraBorder.copy(alpha = 0.5f) else KyoraPrimary)
                        .clickable(enabled = value.isNotBlank() && !sending) { onSend() }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (sending) {
                        CircularProgressIndicator(color = KyoraForeground, strokeWidth = 2.dp, modifier = Modifier.size(13.dp))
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

private fun countAll(list: List<Comment>): Int = list.sumOf { 1 + it.replies.size }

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
