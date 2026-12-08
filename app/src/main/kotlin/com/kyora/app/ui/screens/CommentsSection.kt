// `BringIntoViewRequester` (dipakai untuk menggulir ke komentar yang disorot) masih ditandai
// eksperimental di Compose Foundation. Opt-in ini disengaja: API-nya stabil dipakai dan
// tidak ada penggantinya untuk kebutuhan "gulir ke elemen ini".
@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.kyora.app.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Comment
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.KyoraFaceAvatar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.UserNameWithRole
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kyoraFieldStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kyora.app.ui.theme.kacaCair

/**
 * Komentar per episode.
 *
 * Aturan tampilannya, dan alasan di baliknya:
 *
 *  1. **Komentar terbaru di paling atas.** Orang membuka komentar untuk melihat yang baru.
 *  2. **Balasan tersembunyi** sampai diketuk, jadi daftar tetap ringkas.
 *  3. **Garis penghubung milik masing-masing induk.** Setiap balasan disambung oleh garis yang
 *     berasal dari **komentar yang dibalas**, bukan dari akar utas. Jadi komentar B yang dibalas
 *     oleh induknya akan tersambung ke B, dan balasan berikutnya tersambung ke komentar yang
 *     benar-benar dibalas — bukan semua mengarah ke komentar pertama.
 *  4. **Membalas tetap di UI ini.** Menekan "Balas" tidak membuka kotak baru; yang muncul hanya
 *     penanda kecil "Membalas <nama>" di atas kotak tulis, dan itu bisa dibatalkan dengan tombol ×.
 *  5. **Setelah mengirim balasan, cabangnya tetap terbuka** dan tampilan otomatis bergulir ke
 *     komentar yang dibalas, disertai sorotan singkat supaya jelas ke mana balasan itu menempel.
 */
@Composable
fun CommentsSection(
    episodeSlug: String,
    animeSlug: String?,
    onRequireLogin: () -> Unit,
    /** Membuka kartu profil penulis komentar (ketuk nama atau fotonya). */
    onOpenProfile: (String) -> Unit = {},
    /** Komentar yang harus dibuka & disorot — dipakai saat datang dari notifikasi. */
    focusCommentId: String? = null,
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
    var confirmDelete by remember { mutableStateOf<Comment?>(null) }

    // Cabang yang dibuka. Diletakkan di level ini (bukan di dalam tiap kartu) supaya tetap
    // terbuka setelah daftar dimuat ulang — inilah yang membuat balasan tidak "menghilang"
    // sesaat setelah dikirim.
    val terbuka = remember { mutableStateMapOf<String, Boolean>() }
    var sorot by remember { mutableStateOf<String?>(null) }
    var fokusSelesai by remember { mutableStateOf(false) }

    val requester = remember { BringIntoViewRequester() }
    // Perbaikan #2 — menulis balasan tanpa menggulir ke atas.
    // Kotak tulis ada di ATAS daftar komentar, sedangkan tombol Balas ada di komentar mana pun.
    // Dulu pengguna harus menggulir sendiri ke atas untuk menemukan kolomnya. Sekarang satu ketukan
    // pada Balas langsung membawa kotak tulis ke layar dan menaruh kursor di dalamnya.
    val fokusTulis = remember { FocusRequester() }
    val gulirTulis = remember { BringIntoViewRequester() }
    var mintaFokus by remember { mutableStateOf(0) }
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
            .onSuccess { comments = it }
            .onFailure {
                comments = emptyList()
                error = "Komentar belum bisa dimuat. Coba lagi nanti."
            }
        loading = false
    }

    LaunchedEffect(episodeSlug, me?.id) { refresh() }

    // Pembaruan berkala: komentar orang lain muncul sendiri. Dijeda saat pengguna sedang menulis.
    LaunchedEffect(episodeSlug, me?.id) {
        while (true) {
            delay(10_000)
            if (draft.isBlank() && !sending) refresh()
        }
    }

    // Hitung mundur jeda kirim (server juga menghitungnya sendiri).
    var cooldown by remember { mutableStateOf(repo.commentCooldownRemaining()) }
    LaunchedEffect(cooldown, comments.size) {
        while (true) {
            cooldown = repo.commentCooldownRemaining()
            if (cooldown <= 0) break
            delay(1000)
        }
    }

    // ── Membuka & menyorot komentar tujuan (dari notifikasi, atau setelah membalas) ──────────
    suspend fun bukaDanSorot(id: String) {
        // Buka semua cabang yang memuat komentar ini supaya benar-benar terlihat.
        val jalur = jalurKe(comments, id)
        jalur.dropLast(1).forEach { terbuka[it] = true }
        sorot = id
    }

    LaunchedEffect(focusCommentId, comments) {
        val target = focusCommentId ?: return@LaunchedEffect
        if (fokusSelesai || comments.isEmpty()) return@LaunchedEffect
        if (cariKomentar(comments, target) == null) return@LaunchedEffect
        bukaDanSorot(target)
        fokusSelesai = true
    }

    // Setelah sorotan dipasang, gulirkan ke sana lalu hilangkan sorotannya.
    LaunchedEffect(sorot) {
        if (sorot == null) return@LaunchedEffect
        delay(260) // beri waktu tata letak selesai dan cabangnya terbuka
        runCatching { requester.bringIntoView() }
        delay(1800)
        sorot = null
    }

    // Perbaikan #2 — kotak tulis datang menghampiri, bukan pengguna yang mendatangi.
    // Urutannya sengaja: gulir dulu (supaya kotak benar-benar terlihat), baru minta fokus —
    // meminta fokus pada elemen yang masih di luar layar membuat animasi gulir tersendat.
    LaunchedEffect(mintaFokus) {
        if (mintaFokus == 0) return@LaunchedEffect
        delay(120) // beri waktu penanda "Membalas …" muncul dan menambah tinggi kotak
        runCatching { gulirTulis.bringIntoView() }
        delay(240) // tunggu gulir (dan keyboard) selesai sebelum kursor ditempatkan
        runCatching { fokusTulis.requestFocus() }
    }

    // Tanpa kartu pembungkus besar: komentar tampil langsung di atas latar halaman, seperti daftar
    // pada umumnya. Pembungkus lebar itu dulu membuat seluruh kolom terasa seperti satu kotak
    // raksasa dan menyembunyikan batas antar komentar.
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(KyoraPrimary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.ChatBubble,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    "Komentar",
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                )
                Text(
                    "Bahas episode ini bersama yang lain",
                    color = KyoraMutedForeground,
                    fontSize = 9.5.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    loading -> "memuat…"
                    comments.isNotEmpty() -> "${countAll(comments)}"
                    else -> "—"
                },
                color = KyoraPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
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
                frameStyle = com.kyora.app.ui.components.kodeBingkaiUntuk(
                    me.id,
                    me.avatarFrame,
                ),
                tag = me.tag,
                publicId = me.publicId,
                isOwner = com.kyora.app.data.AccountConfig.isOwner(me.email),
                devTagStyle = me.devTagStyle,
                adminTagStyle = me.adminTagStyle,
                value = draft,
                onValueChange = { draft = it },
                hint = when {
                    cooldown > 0 -> "Tunggu $cooldown detik sebelum berkomentar lagi…"
                    replyTo != null -> "Tulis balasan untuk ${replyTo!!.author.name}…"
                    else -> "Tulis komentar untuk episode ini…"
                },
                sending = sending,
                cooldown = cooldown,
                // Perbaikan #2: kotak tulis ini yang digulirkan & difokuskan saat menekan Balas.
                modifier = Modifier.bringIntoViewRequester(gulirTulis),
                focusRequester = fokusTulis,
                // Penanda balasan hidup di dalam kotak tulis yang sama — bukan kotak baru.
                replyToName = replyTo?.author?.name,
                onCancelReply = { replyTo = null },
                onSend = {
                    val body = draft.trim()
                    val target = replyTo
                    if (body.isNotEmpty() && !sending) {
                        sending = true
                        scope.launch {
                            repo.postComment(episodeSlug, animeSlug, body, target?.id)
                                .onSuccess {
                                    draft = ""
                                    replyTo = null
                                    // Cabang tujuan dibuka supaya balasan barunya terlihat, lalu
                                    // tampilan bergulir ke komentar yang dibalas.
                                    if (target != null) terbuka[target.id] = true
                                    refresh()
                                    if (target != null) bukaDanSorot(target.id)
                                }
                                .onFailure { error = it.message }
                            sending = false
                        }
                    }
                },
            )
        }

        Spacer(Modifier.height(16.dp))

        // Catatan: komentar Developer yang disematkan **bukan lagi kartu terpisah di sini**.
        // Server mengirimnya sebagai komentar nyata milik Developer (`pinned = true`, teratas),
        // jadi ia memakai profil aslinya, bisa dibalas, dan tidak terasa seperti popup.

        when {
            error != null && comments.isEmpty() -> CommentNote(
                title = "Komentar belum tersedia",
                subtitle = error!!,
            )

            // Skeleton berbentuk komentar (avatar bulat + nama + dua baris isi) — bukan spinner —
            // supaya tinggi bagian ini sudah mirip saat komentar asli tiba.
            loading && comments.isEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(KyoraCard.copy(alpha = 0.5f))
                            .padding(12.dp),
                    ) {
                        com.kyora.app.ui.components.KyoraSkeleton(
                            Modifier.size(34.dp),
                            radius = 50.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            com.kyora.app.ui.components.KyoraSkeleton(
                                Modifier.size(width = 90.dp, height = 11.dp),
                                radius = 5.dp,
                            )
                            Spacer(Modifier.height(8.dp))
                            com.kyora.app.ui.components.KyoraSkeleton(
                                Modifier.fillMaxWidth().height(10.dp),
                                radius = 5.dp,
                            )
                            Spacer(Modifier.height(5.dp))
                            com.kyora.app.ui.components.KyoraSkeleton(
                                Modifier.fillMaxWidth(0.6f).height(10.dp),
                                radius = 5.dp,
                            )
                        }
                    }
                }
            }

            comments.isEmpty() -> CommentNote(
                title = "Belum ada komentar",
                subtitle = "Jadi yang pertama membahas episode ini.",
            )

            else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                comments.forEach { comment ->
                    CommentThread(
                        onOpenProfile = onOpenProfile,
                        comment = comment,
                        viewerId = me?.id,
                        isAdminViewer = me?.role == UserRole.ADMIN,
                        terbuka = terbuka,
                        sorot = sorot,
                        requester = requester,
                        // Perbaikan #2: menyiapkan balasan sekaligus meminta kotak tulis naik ke
                        // layar dan siap diketik (tanpa perlu menggulir manual ke atas).
                        onReply = { target -> replyTo = target; mintaFokus++ },
                        onJumpTo = { id -> scope.launch { bukaDanSorot(id) } },
                        onDelete = { c -> confirmDelete = c },
                    )
                }
            }
        }
    }

    // ── popup konfirmasi hapus ─────────────────────────────────────────────────────────────────
    confirmDelete?.let { target ->
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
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
                            "Komentar ini beserta ${countAll(listOf(target))} balasannya akan dihapus permanen."
                        },
                        color = KyoraRose,
                        fontSize = 11.sp,
                    )
                }
            },
            bahaya = true,
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = target.id
                        confirmDelete = null
                        scope.launch { repo.deleteComment(id).onSuccess { refresh() } }
                    },
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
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
 * Satu komentar beserta seluruh cabang balasannya.
 *
 * Garis penghubung digambar oleh **induk yang memiliki balasan itu** (lihat [ReplyTree]), bukan
 * oleh akar utas. Karena itu garisnya selalu menunjuk ke komentar yang benar-benar dibalas,
 * sedalam apa pun percakapannya.
 */
@Composable
private fun CommentThread(
    onOpenProfile: (String) -> Unit,
    comment: Comment,
    viewerId: String?,
    isAdminViewer: Boolean,
    terbuka: MutableMap<String, Boolean>,
    sorot: String?,
    requester: BringIntoViewRequester,
    onReply: (Comment) -> Unit,
    onJumpTo: (String) -> Unit,
    onDelete: (Comment) -> Unit,
) {
    val jumlah = hitungBalasan(comment)
    val expanded = terbuka[comment.id] == true

    Column(Modifier.fillMaxWidth()) {
        CommentItem(
            comment = comment,
            onOpenProfile = { onOpenProfile(comment.author.id) },
            canDelete = comment.author.id == viewerId || isAdminViewer,
            onReply = { onReply(comment) },
            onDelete = { onDelete(comment) },
            sorot = comment.id == sorot,
            requester = if (comment.id == sorot) requester else null,
        )

        if (comment.replies.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            ReplyToggle(
                expanded = expanded,
                count = jumlah,
                onClick = { terbuka[comment.id] = !expanded },
                indent = 0,
            )

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220, easing = EaseOutCubic)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(170)) + fadeOut(tween(130)),
            ) {
                ReplyTree(
                    onOpenProfile = onOpenProfile,
                    parent = comment,
                    depth = 0,
                    viewerId = viewerId,
                    isAdminViewer = isAdminViewer,
                    terbuka = terbuka,
                    sorot = sorot,
                    requester = requester,
                    onReply = onReply,
                    onJumpTo = onJumpTo,
                    onDelete = onDelete,
                )
            }
        }
    }
}

/**
 * Cabang balasan milik [parent].
 *
 * Setiap anak disambung dengan **sikunya sendiri**: garis tegak turun dari tepat di bawah avatar
 * [parent], lalu membelok mendatar ke avatar anak. Garis tegak berhenti di anak terakhir sehingga
 * tidak terlihat seperti masih ada lanjutan yang tersembunyi.
 *
 * Warna garis makin lembut pada lapisan yang lebih dalam, jadi mata bisa membedakan lapisannya
 * tanpa perlu banyak lekukan.
 */
@Composable
private fun ReplyTree(
    onOpenProfile: (String) -> Unit,
    parent: Comment,
    depth: Int,
    viewerId: String?,
    isAdminViewer: Boolean,
    terbuka: MutableMap<String, Boolean>,
    sorot: String?,
    requester: BringIntoViewRequester,
    onReply: (Comment) -> Unit,
    onJumpTo: (String) -> Unit,
    onDelete: (Comment) -> Unit,
) {
    if (parent.replies.isEmpty()) return

    val menjorok = depth < 2
    val warna = if (depth % 2 == 0) KyoraPrimary else KyoraAccent
    val alfa = (0.42f - depth * 0.09f).coerceAtLeast(0.2f)

    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = if (menjorok) 17.dp else 0.dp),
    ) {
        parent.replies.forEachIndexed { index, reply ->
            val terakhir = index == parent.replies.lastIndex
            val anakTerbuka = terbuka[reply.id] == true
            val jumlahAnak = hitungBalasan(reply)

            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                if (menjorok) {
                    Box(
                        Modifier
                            .width(17.dp)
                            .fillMaxHeight()
                            .drawBehind {
                                val x = 1.dp.toPx()
                                val y = 14.dp.toPx()      // tengah avatar balasan
                                val r = 6.dp.toPx()       // jari-jari belokan
                                val tebal = 2.dp.toPx()

                                val path = Path().apply {
                                    moveTo(x, 0f)
                                    // garis tegak; pada anak terakhir berhenti di belokan
                                    lineTo(x, y - r)
                                    quadraticBezierTo(x, y, x + r, y)
                                    lineTo(size.width, y)
                                }
                                drawPath(path, warna.copy(alpha = alfa), style = androidx.compose.ui.graphics.drawscope.Stroke(width = tebal))

                                // Titik kecil di ujung: penegas "balasan ini menempel ke sini".
                                drawCircle(
                                    color = warna.copy(alpha = (alfa + 0.25f).coerceAtMost(0.9f)),
                                    radius = 2.2.dp.toPx(),
                                    center = Offset(size.width, y),
                                )
                                // Bayangan tipis di bawah bila masih ada lanjutan (biar terasa nyambung).
                                if (!terakhir) {
                                    drawLine(
                                        color = warna.copy(alpha = alfa * 0.7f),
                                        start = Offset(x, y),
                                        end = Offset(x, size.height),
                                        strokeWidth = tebal,
                                    )
                                }
                            },
                    )
                }

                Column(Modifier.weight(1f)) {
                    CommentItem(
                        onOpenProfile = { onOpenProfile(reply.author.id) },
                        comment = reply,
                        canDelete = reply.author.id == viewerId || isAdminViewer,
                        // Menekan "Balas" pada balasan akan menempel ke **balasan ini**.
                        onReply = { onReply(reply) },
                        onDelete = { onDelete(reply) },
                        compact = depth > 0,
                        replyToName = parent.author.name,
                        onJumpTo = onJumpTo,
                        sorot = reply.id == sorot,
                        requester = if (reply.id == sorot) requester else null,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )

                    if (jumlahAnak > 0) {
                        ReplyToggle(
                            expanded = anakTerbuka,
                            count = jumlahAnak,
                            onClick = { terbuka[reply.id] = !anakTerbuka },
                            indent = if (menjorok) 16 else 0,
                        )
                        AnimatedVisibility(
                            visible = anakTerbuka,
                            enter = expandVertically(tween(200, easing = EaseOutCubic)) + fadeIn(tween(160)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(120)),
                        ) {
                            ReplyTree(
                                onOpenProfile = onOpenProfile,
                                parent = reply,
                                depth = depth + 1,
                                viewerId = viewerId,
                                isAdminViewer = isAdminViewer,
                                terbuka = terbuka,
                                sorot = sorot,
                                requester = requester,
                                onReply = onReply,
                                onJumpTo = onJumpTo,
                                onDelete = onDelete,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

/**
 * Satu kartu komentar.
 *
 * @param replyToName kalau bukan null, komentar ini adalah balasan dan menyebut siapa yang dibalas.
 * @param onJumpTo dipakai oleh chip "Membalas <nama>": menekannya akan menggulir ke komentar yang
 *   dibalas dan menyorotnya — jadi asal sebuah balasan bisa dilacak sekali ketuk.
 */
@Composable
private fun CommentItem(
    comment: Comment,
    /** Membuka kartu profil penulis. */
    onOpenProfile: () -> Unit = {},
    canDelete: Boolean,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    compact: Boolean = false,
    replyToName: String? = null,
    onJumpTo: ((String) -> Unit)? = null,
    sorot: Boolean = false,
    requester: BringIntoViewRequester? = null,
    modifier: Modifier = Modifier,
) {
    val avatarSize = if (compact) 28.dp else 34.dp

    // Sorotan: kartu berdenyut lembut beberapa saat setelah digulir ke sini.
    val denyut by rememberInfiniteTransition(label = "sorotKomentar").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "denyutSorot",
    )
    val alfaSorot by animateFloatAsState(
        targetValue = if (sorot) 0.16f + 0.12f * denyut else 0f,
        animationSpec = tween(260),
        label = "alfaSorot",
    )

    // Perbaikan #1 — kartu komentar TIDAK memotong isinya.
    // Sebelumnya di sini ada `.clip(RoundedCornerShape(12.dp))`. Pemotongan itu membuat bingkai
    // foto besar (terutama bingkai Developer yang sayapnya tumbuh sampai ~1,2x ukuran foto)
    // terpangkas begitu muncul di komentar. Sekarang latar sorotannya digambar langsung dengan
    // bentuk bersudut, jadi tampilannya sama tapi tidak ada lagi yang terpotong.
    Column(
        modifier
            .fillMaxWidth()
            .background(KyoraPrimary.copy(alpha = alfaSorot), RoundedCornerShape(12.dp))
            .then(
                if (requester != null) {
                    Modifier
                        .bringIntoViewRequester(requester)
                        .padding(horizontal = 4.dp)
                } else {
                    Modifier.padding(horizontal = 4.dp)
                },
            )
            .padding(vertical = 4.dp),
    ) {
        // fillMaxWidth penting: tanpa itu lebar baris ditentukan isi, dan nama komentar bisa
        // tidak punya ruang untuk digambar.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            // Nama dan foto bisa diketuk: membuka kartu profil + tombol Chat. Ini yang membuat
            // "siapa orang ini?" bisa dijawab tanpa keluar dari halaman episode.
            Box(Modifier.clickable { onOpenProfile() }) {
                UserAvatar(
                    comment.author.avatarUrl,
                    comment.author.displayName,
                    avatarSize,
                    // Bingkai peringkat menang atas bingkai pilihan selama penulisnya di top 3.
                    frameStyle = com.kyora.app.ui.components.kodeBingkaiUntuk(
                        comment.author.id,
                        comment.author.avatarFrame,
                    ),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                // Centang biru hanya untuk admin; label dari Developer ditampilkan di kanan nama.
                Box(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenProfile() },
                ) {
                    UserNameWithRole(
                        name = comment.author.displayName,
                        role = comment.author.role,
                        // Label kustom apa adanya; lencana DEVELOPER khusus pemilik asli.
                        tag = comment.author.tag,
                        fontSize = if (compact) 11.5f else 12f,
                        isOwner = comment.author.isOwner,
                        devTagStyle = comment.author.devTagStyle,
                        adminTagStyle = comment.author.adminTagStyle,
                        publicId = comment.author.publicId,
                        userId = comment.author.id,
                        levelRank = comment.author.levelRank,
                        donorRank = comment.author.donorRank,
                    )
                }

                // Penanda sematan: komentar ini milik Developer dan selalu di paling atas,
                // tetapi tetap komentar biasa — bisa dibalas seperti komentar lain.
                if (comment.pinned) {
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            KyoraIcons.Person,
                            contentDescription = null,
                            tint = KyoraPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(9.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "Disematkan",
                            color = KyoraPrimary.copy(alpha = 0.85f),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                        )
                    }
                }

                if (replyToName != null) {
                    Spacer(Modifier.height(3.dp))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(KyoraPrimary.copy(alpha = 0.10f))
                            .clickable(enabled = onJumpTo != null && comment.parentId != null) {
                                comment.parentId?.let { onJumpTo?.invoke(it) }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            KyoraIcons.Reply,
                            contentDescription = null,
                            tint = KyoraPrimary,
                            modifier = Modifier.size(10.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "ke $replyToName",
                            color = KyoraPrimary,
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
private fun ReplyToggle(expanded: Boolean, count: Int, onClick: () -> Unit, indent: Int = 0) {
    Row(
        Modifier
            .padding(start = (44 + indent).dp)
            .clip(RoundedCornerShape(8.dp))
            .background(KyoraPrimary.copy(alpha = 0.07f))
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

/**
 * Kotak tulis.
 *
 * [replyToName] bukan null berarti pengguna sedang membalas: muncul **penanda kecil** di atas
 * kolom tulis (bukan kotak baru) dengan tombol × untuk membatalkan.
 */
@Composable
private fun Composer(
    avatar: String?,
    name: String,
    role: UserRole,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    sending: Boolean,
    /** Sisa jeda sebelum boleh mengirim lagi; saat > 0 angkanya tampil di tombol kirim. */
    cooldown: Int = 0,
    replyToName: String? = null,
    onCancelReply: (() -> Unit)? = null,
    frameStyle: String? = null,
    tag: String = "",
    publicId: String = "",
    isOwner: Boolean = false,
    devTagStyle: String = "",
    adminTagStyle: String = "",
    onSend: () -> Unit,
    /** Perbaikan #2 — dipasangi `bringIntoViewRequester` supaya kotak ini bisa dipanggil naik. */
    modifier: Modifier = Modifier,
    /** Perbaikan #2 — penanda fokus kursor, diisi saat pengguna menekan Balas. */
    focusRequester: FocusRequester? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            // Saat keyboard muncul, kotak tulis ikut terangkat — sebelumnya kolom ini tertutup
            // keyboard sehingga yang sedang diketik tidak terlihat.
            .imePadding()
            .clip(RoundedCornerShape(14.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .padding(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            // Penanda balasan: kecil, jelas, dan bisa ditutup.
            AnimatedVisibility(
                visible = replyToName != null,
                enter = expandVertically(tween(180, easing = EaseOutCubic)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(140)) + fadeOut(tween(110)),
            ) {
                Row(
                    Modifier
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(KyoraPrimary.copy(alpha = 0.12f))
                        .padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.Reply,
                        contentDescription = null,
                        tint = KyoraPrimary,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "Membalas ${replyToName ?: ""}",
                        color = KyoraPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(4.dp))
                    // Tombol tutup: membatalkan mode balas.
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable { onCancelReply?.invoke() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            KyoraIcons.Close,
                            contentDescription = "Batal membalas",
                            tint = KyoraRose,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth()) {
                if (value.isEmpty()) {
                    Text(hint, color = KyoraMutedForeground, fontSize = 12.sp, maxLines = 2)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = kyoraFieldStyle(KyoraForeground, 12.sp, 17.sp),
                    cursorBrush = SolidColor(KyoraPrimary),
                    maxLines = 6,
                    // Perbaikan #2: kursor langsung siap di kotak tulis saat Balas ditekan.
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (focusRequester != null) Modifier.focusRequester(focusRequester)
                            else Modifier,
                        ),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                // Tombol kirim menampilkan sisa jeda (mis. "12s") saat masih dalam hitungan mundur,
                // jadi jelas berapa lama lagi harus menunggu — bukan sekadar mati tanpa keterangan.
                val bisa = value.isNotBlank() && !sending && cooldown <= 0
                Row(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (bisa) KyoraPrimary else KyoraBorder.copy(alpha = 0.5f))
                        .clickable(enabled = bisa) { onSend() }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when {
                        sending -> CircularProgressIndicator(
                            color = KyoraForeground,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(13.dp),
                        )
                        cooldown > 0 -> Icon(
                            KyoraIcons.History,
                            contentDescription = null,
                            tint = KyoraMutedForeground,
                            modifier = Modifier.size(14.dp),
                        )
                        else -> Icon(
                            KyoraIcons.Send,
                            contentDescription = "Kirim",
                            tint = if (value.isBlank()) KyoraMutedForeground else KyoraForeground,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            cooldown > 0 -> "${cooldown}s"
                            replyToName != null -> "Balas"
                            else -> "Kirim"
                        },
                        color = if (bisa) KyoraForeground else KyoraMutedForeground,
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
            .background(com.kyora.app.ui.theme.KacaBrush)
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
            .kacaCair(RoundedCornerShape(14.dp), elevasi = 14.dp)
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

/** Jumlah seluruh balasan (termasuk balasan dari balasan) di bawah satu komentar. */
private fun hitungBalasan(c: Comment): Int = c.replies.sumOf { 1 + hitungBalasan(it) }

/** Jumlah seluruh komentar termasuk balasan (sedalam apa pun). */
private fun countAll(list: List<Comment>): Int = list.sumOf { 1 + hitungBalasan(it) }

// Catatan: `Comment.replies` boleh berisi balasan lagi (bukan hanya satu tingkat). Backend
// menyusunnya sebagai pohon bebas; `mapComment` membuat array `replies` kosong untuk setiap
// komentar, jadi balasan berlapis langsung terbentuk tanpa perubahan skema.

/** Cari komentar berdasarkan id, sedalam apa pun. */
private fun cariKomentar(list: List<Comment>, id: String): Comment? {
    for (c in list) {
        if (c.id == id) return c
        cariKomentar(c.replies, id)?.let { return it }
    }
    return null
}

/**
 * Jalur dari akar sampai sebuah komentar: `[akar, …, id]`.
 *
 * Dipakai untuk membuka **semua cabang** yang memuat komentar tujuan, sehingga balasan berlapis
 * pun ikut terbentang saat datang dari notifikasi.
 */
private fun jalurKe(list: List<Comment>, id: String): List<String> {
    for (c in list) {
        if (c.id == id) return listOf(c.id)
        val dalam = jalurKe(c.replies, id)
        if (dalam.isNotEmpty()) return listOf(c.id) + dalam
    }
    return emptyList()
}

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
