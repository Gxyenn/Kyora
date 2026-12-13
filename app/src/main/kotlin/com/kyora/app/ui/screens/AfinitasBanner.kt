package com.kyora.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.kyora.app.ui.components.kodeBingkaiUntuk
import com.kyora.app.ui.components.bingkaiAvatarAktif
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyora.app.ui.components.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AffinityEntry
import com.kyora.app.data.AffinityKind
import com.kyora.app.data.AffinityState
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val PINK_AFINITAS = Color(0xFFFF6B9D)
private const val DURASI_AFINITAS_MS = 3_600

/** Batas simpul yang masih rapi di tata letak lingkaran; selebihnya memakai [PetaAfinitasPenuh]. */
private const val MAKS_NODE_LINGKARAN = 5

/** Warna tiap jenis hubungan: dipakai di banner, ikon, dan layar Afinitas. */
internal val AffinityKind.warna: Color
    get() = when (this) {
        AffinityKind.PARTNER -> Color(0xFFFF6B9D)
        AffinityKind.FRIEND -> Color(0xFFFFB347)
        AffinityKind.SIBLING -> Color(0xFF6BA8FF)
        AffinityKind.TRUSTED -> Color(0xFF9AA6FF)
    }

/** Ikon tiap jenis hubungan: hati (pasangan), bunga (sahabat), grup (saudara), centang (kepercayaan). */
@Composable
internal fun IkonRelasi(kind: AffinityKind, ukuran: Dp, tint: Color = kind.warna) {
    when (kind) {
        AffinityKind.FRIEND -> IkonBunga(ukuran, tint)
        AffinityKind.PARTNER -> Icon(KyoraIcons.Favorite, null, tint = tint, modifier = Modifier.size(ukuran))
        AffinityKind.SIBLING -> Icon(KyoraIcons.Groups, null, tint = tint, modifier = Modifier.size(ukuran))
        AffinityKind.TRUSTED -> Icon(KyoraIcons.Verified, null, tint = tint, modifier = Modifier.size(ukuran))
    }
}

/**
 * Bunga lima kelopak, digambar langsung supaya tidak butuh aset ikon baru.
 *
 * Lima kelopak bulat mengelilingi inti hangat — bentuk bunga yang langsung terbaca
 * walau di ukuran kecil (10–20 dp), dipakai untuk afinitas "Sahabat".
 */
@Composable
private fun IkonBunga(ukuran: Dp, warna: Color) {
    Canvas(Modifier.size(ukuran)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        val jarak = r * 0.44f
        val kelopakR = r * 0.36f
        for (i in 0 until 5) {
            val a = (i * 72.0 - 90.0) * PI / 180.0
            drawCircle(
                color = warna,
                radius = kelopakR,
                center = Offset(c.x + cos(a).toFloat() * jarak, c.y + sin(a).toFloat() * jarak),
            )
        }
        // Inti bunga hangat supaya jelas terbaca sebagai bunga.
        drawCircle(color = Color(0xFFFFF1A8), radius = r * 0.24f, center = c)
        drawCircle(color = warna.copy(alpha = 0.28f), radius = r * 0.24f, center = c)
    }
}

internal class NodeRelasi(
    val nama: String,
    val avatar: String?,
    val bingkai: String?,
    val kind: AffinityKind,
    val kosong: Boolean,
    val userId: String = "",
)

internal fun AffinityEntry.keNode() =
    NodeRelasi(name, avatarUrl, avatarFrame.ifBlank { null }, kind, kosong = false, userId = userId)

/** Simpul kosong untuk satu jenis hubungan: ajakan visual bahwa jenis ini masih bisa diisi. */
internal fun nodeKosong(kind: AffinityKind) = NodeRelasi(kind.label, null, null, kind, kosong = true)

/**
 * Sudut (derajat) tiap simpul di sekeliling profil.
 *
 * Aturannya disengaja: **pasangan spesial selalu di ATAS** (sudut -90°), sedangkan hubungan
 * lain menyebar di **kanan, bawah, dan kiri** — tidak lagi berputar penuh mengelilingi profil
 * sehingga simpul tidak saling menimpa atau menutupi foto di tengah.
 */
private fun sudutNode(nodes: List<NodeRelasi>): List<Float> {
    if (nodes.isEmpty()) return emptyList()
    val indeksPasangan = nodes.indexOfFirst { it.kind == AffinityKind.PARTNER }
    val lain = nodes.indices.filter { it != indeksPasangan }
    val hasil = MutableList(nodes.size) { 0f }
    if (indeksPasangan >= 0) hasil[indeksPasangan] = -90f
    val n = lain.size
    lain.forEachIndexed { urutan, i ->
        hasil[i] = when (n) {
            0 -> 0f
            1 -> 0f // satu orang: di kanan
            // Dua atau lebih: kanan (0°) → bawah (90°) → kiri (180°), tanpa menyentuh sisi atas.
            else -> 180f * urutan / (n - 1)
        }
    }
    return hasil
}

/**
 * Banner Afinitas di Explore, senada dengan banner Leaderboard: profil kita di tengah, tersambung
 * garis ke orang-orang yang punya hubungan dengan kita. Tiap simpul punya lencana jenis hubungannya
 * (hati = pasangan, bunga = sahabat, dst). Bila belum ada hubungan, simpul kosong menunjukkan
 * jenis yang bisa diajukan. Mengetuk banner membuka layar Afinitas.
 */
@Composable
internal fun BannerAfinitas(refreshKey: Int, onBuka: () -> Unit) {
    val repo = KyoraApplication.repo
    val user = repo.currentUser
    var state by remember { mutableStateOf<AffinityState?>(null) }
    LaunchedEffect(user?.id, refreshKey) {
        if (user == null) state = null
        else repo.cloud.affinityState().onSuccess { state = it }
    }
    KartuAfinitas(state = state, onBuka = onBuka)
}

/**
 * Kartu peta Afinitas: dipakai banner Explore ([onBuka] membuka layar Afinitas) dan bagian atas
 * layar Afinitas itu sendiri (tanpa [onBuka], simpul orang bisa diketuk lewat [onKlikNode]).
 * Isinya sama dengan bagian Afinitas di profil: ikon jenis hubungan, siapa orangnya, dan jumlahnya.
 */
@Composable
internal fun KartuAfinitas(
    state: AffinityState?,
    onBuka: (() -> Unit)? = null,
    onKlikNode: ((String) -> Unit)? = null,
    jarakSamping: Dp = 16.dp,
) {
    val user = KyoraApplication.repo.currentUser
    val aktif = state?.active.orEmpty().sortedBy { it.kind.ordinal }
    val nodes: List<NodeRelasi> = when {
        user != null && state == null -> emptyList()
        aktif.isEmpty() -> AffinityKind.entries.map { nodeKosong(it) }
        else -> aktif.map { it.keNode() }
    }
    val keterangan = when {
        user == null -> "Masuk untuk melihat afinitasmu"
        state != null && aktif.isEmpty() ->
            if (onBuka != null) "Ketuk untuk mengajak pasangan, sahabat, dan lainnya"
            else "Ajak teman jadi pasangan, sahabat, atau saudara"
        else -> null
    }

    val bentuk = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .padding(horizontal = jarakSamping)
            .fillMaxWidth()
            .clip(bentuk)
            .background(
                Brush.verticalGradient(
                    listOf(PINK_AFINITAS.copy(alpha = 0.24f), PINK_AFINITAS.copy(alpha = 0.06f), KyoraCard),
                ),
            )
            .kilauBanner(PINK_AFINITAS)
            .then(if (onBuka != null) Modifier.kyoraClickable(onClick = onBuka) else Modifier)
            .padding(top = 14.dp, bottom = 10.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(KyoraIcons.Favorite, contentDescription = null, tint = PINK_AFINITAS, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "AFINITAS",
                color = KyoraForeground,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                softWrap = false,
            )
            if (aktif.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "${aktif.size} HUBUNGAN",
                    color = PINK_AFINITAS,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(PINK_AFINITAS.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (onBuka != null) {
                Text(
                    "Lihat semua ›",
                    color = KyoraMutedForeground,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                )
            }
        }
        BarisChipJenis(aktif, masukJumlah = state?.incoming?.size ?: 0)
        Spacer(Modifier.height(4.dp))
        PetaAfinitas(
            pusatNama = user?.displayName ?: "Kamu",
            pusat = {
                if (user != null) {
                    UserAvatar(user, size = 62.dp)
                } else {
                    Box(
                        Modifier.size(62.dp).clip(CircleShape).background(KyoraMutedForeground.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(KyoraIcons.Person, null, tint = KyoraMutedForeground, modifier = Modifier.size(28.dp))
                    }
                }
            },
            nodes = nodes,
            keterangan = keterangan,
            pusatBerbingkai = user != null &&
                bingkaiAvatarAktif(kodeBingkaiUntuk(user.id, user.avatarFrame)) != null,
            onKlikNode = onKlikNode,
        )
    }
}

/**
 * Baris chip ikon per jenis hubungan beserta jumlahnya (hati, bunga, grup, centang). Dipakai
 * banner Explore, layar Afinitas, dan profil supaya tampilannya selalu sama. Tidak tampil bila
 * belum ada hubungan; [masukJumlah] menandai permintaan yang menunggu jawaban.
 */
@Composable
internal fun BarisChipJenis(hubungan: List<AffinityEntry>, masukJumlah: Int = 0) {
    val perJenis = AffinityKind.entries
        .map { jenis -> jenis to hubungan.count { it.kind == jenis } }
        .filter { it.second > 0 }
    if (perJenis.isEmpty() && masukJumlah <= 0) return
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        perJenis.forEach { (jenis, jumlah) ->
            val bentukChip = RoundedCornerShape(50)
            Row(
                Modifier
                    .clip(bentukChip)
                    .background(jenis.warna.copy(alpha = 0.16f))
                    .border(1.dp, jenis.warna.copy(alpha = 0.45f), bentukChip)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IkonRelasi(jenis, 14.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    "$jumlah",
                    color = jenis.warna,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        if (masukJumlah > 0) {
            Spacer(Modifier.weight(1f))
            Text(
                "$masukJumlah permintaan baru",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(PINK_AFINITAS)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Peta relasi: [pusat] (avatar berukuran 62 dp) di tengah, [nodes] di sekelilingnya dengan garis
 * penghubung. Dipakai banner Explore dan profil pengguna. [onKlikNode] (bila diberikan) membuat
 * simpul berisi orang bisa diketuk.
 */
@Composable
internal fun PetaAfinitas(
    pusatNama: String,
    pusat: @Composable () -> Unit,
    nodes: List<NodeRelasi>,
    keterangan: String?,
    tinggi: Dp? = null,
    pusatBerbingkai: Boolean = false,
    onKlikNode: ((String) -> Unit)? = null,
) {
    val waktu by rememberInfiniteTransition(label = "afinitas").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DURASI_AFINITAS_MS, easing = LinearEasing)),
        label = "waktuAfinitas",
    )
    // Lebih dari 5 simpul tidak muat di lingkaran: pakai tata letak penuh per jenis (semua slot terlihat).
    if (nodes.size > MAKS_NODE_LINGKARAN) {
        PetaAfinitasPenuh(pusatNama, pusat, nodes, pusatBerbingkai, waktu, onKlikNode)
        return
    }
    // Tinggi peta menyesuaikan isi: ruang atas hanya dipakai bila ada pasangan (selalu di atas),
    // ruang bawah hanya bila ada simpul yang menyebar ke bawah. Banner jadi tidak terlalu besar
    // saat isinya sedikit dan tidak bertabrakan saat isinya banyak.
    // Bingkai avatar menjulur keluar foto, jadi simpul atas/bawah dan nama diberi jarak lebih.
    val ry = if (pusatBerbingkai) 102.dp else 84.dp
    val sudut = sudutNode(nodes)
    val adaAtas = sudut.any { it < -45f }
    val adaBawah = sudut.any { it > 20f && it < 160f }
    val pusatY = if (adaAtas) ry + 28.dp else 50.dp
    // Nama di bawah foto berbingkai turun ±15 dp lebih jauh dari foto biasa (bingkai menjulur),
    // jadi ruang bawahnya diperlebar; kalau tidak, nama terpotong atau tertimpa tombol di bawah peta.
    val ruangBawah = when {
        adaBawah -> ry + 40.dp
        pusatBerbingkai -> 76.dp
        else -> 56.dp
    }
    val ruangKeterangan = if (keterangan != null) 20.dp else 4.dp
    val tinggiFinal = tinggi ?: (pusatY + ruangBawah + ruangKeterangan)
    BoxWithConstraints(Modifier.fillMaxWidth().height(tinggiFinal)) {
        val lebar = maxWidth
        // Jarak horizontal dibatasi supaya di layar lebar simpul tidak terlempar terlalu jauh.
        val rx = minOf(lebar / 2 - 40.dp, 150.dp)
        val dx = sudut.map { rx * cos(it * PI.toFloat() / 180f) }
        val dy = sudut.map { ry * sin(it * PI.toFloat() / 180f) }

        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, pusatY.toPx())
            val denyut = sin(waktu * 2f * PI.toFloat()) * 0.5f + 0.5f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(PINK_AFINITAS.copy(alpha = 0.18f + 0.22f * denyut), Color.Transparent),
                    center = c,
                    radius = 56.dp.toPx(),
                ),
                radius = 56.dp.toPx(),
                center = c,
            )
            nodes.forEachIndexed { i, n ->
                val p = Offset(c.x + dx[i].toPx(), c.y + dy[i].toPx())
                drawLine(
                    color = n.kind.warna.copy(alpha = if (n.kosong) 0.30f else 0.60f),
                    start = c,
                    end = p,
                    strokeWidth = 1.6.dp.toPx(),
                    pathEffect = if (n.kosong) PathEffect.dashPathEffect(floatArrayOf(12f, 10f)) else null,
                )
                if (!n.kosong) {
                    // Titik cahaya yang mengalir dari profil ke tiap orang.
                    val t = (waktu + i * 0.17f) % 1f
                    drawCircle(
                        n.kind.warna,
                        radius = 2.6.dp.toPx(),
                        center = Offset(c.x + (p.x - c.x) * t, c.y + (p.y - c.y) * t),
                    )
                }
            }
            // Cincin pink hanya untuk foto tanpa bingkai; bingkai sendiri sudah jadi cincinnya.
            if (!pusatBerbingkai) rotate(degrees = waktu * 360f, pivot = c) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            PINK_AFINITAS,
                            PINK_AFINITAS.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.95f),
                            PINK_AFINITAS.copy(alpha = 0.18f),
                            PINK_AFINITAS,
                        ),
                        center = c,
                    ),
                    radius = 36.dp.toPx(),
                    center = c,
                    style = Stroke(2.5.dp.toPx()),
                )
            }
        }

        // Profil sendiri di tengah.
        Column(
            Modifier.width(90.dp).offset(x = lebar / 2 - 45.dp, y = pusatY - 31.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Tempatnya selalu seukuran foto (62 dp); bingkai meluber rata ke segala arah
            // sehingga foto tetap tepat di titik temu garis.
            Box(
                Modifier.size(62.dp).wrapContentSize(unbounded = true),
                contentAlignment = Alignment.Center,
            ) { pusat() }
            Text(
                pusatNama,
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = if (pusatBerbingkai) 15.dp else 5.dp).fillMaxWidth(),
            )
        }

        // Orang-orang yang tersambung.
        nodes.forEachIndexed { i, n ->
            SimpulRelasi(
                n,
                onKlikNode,
                Modifier
                    .width(62.dp)
                    .offset(x = lebar / 2 + dx[i] - 31.dp, y = pusatY + dy[i] - 20.dp),
            )
        }

        if (keterangan != null) {
            Text(
                keterangan,
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }
    }
}

/** Satu simpul orang (foto + lencana jenis + nama) atau slot kosong (lingkaran redup berikon jenis). Lebar diatur pemanggil. */
@Composable
private fun SimpulRelasi(n: NodeRelasi, onKlikNode: ((String) -> Unit)?, modifier: Modifier = Modifier) {
    Column(
        modifier.then(
            if (!n.kosong && onKlikNode != null) Modifier.clickable { onKlikNode(n.userId) } else Modifier,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
            if (n.kosong) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(n.kind.warna.copy(alpha = 0.10f))
                        .border(1.dp, n.kind.warna.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { IkonRelasi(n.kind, 18.dp, n.kind.warna.copy(alpha = 0.8f)) }
            } else {
                // Tanpa unbounded, kotak 42 dp menggencet bingkai sehingga tidak pas dengan foto.
                Box(Modifier.wrapContentSize(unbounded = true)) {
                    UserAvatar(n.avatar, n.nama, size = 36.dp, frameStyle = n.bingkai)
                }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(KyoraCard)
                        .border(1.dp, n.kind.warna, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { IkonRelasi(n.kind, 10.dp) }
            }
        }
        Text(
            n.nama,
            color = if (n.kosong) KyoraMutedForeground else KyoraForeground,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp).fillMaxWidth(),
        )
    }
}

private fun slotKosong(kind: AffinityKind) = NodeRelasi("Kosong", null, null, kind, kosong = true)

/**
 * Tata letak penuh untuk banyak hubungan: pasangan di atas, profil di tengah, lalu satu baris per
 * jenis (Sahabat, Saudara, Orang kepercayaan) dengan **semua slot** terlihat. Slot yang belum terisi
 * tampil sebagai lingkaran redup berikon jenisnya, jadi 5 saudara / 5 sahabat / 5 kepercayaan selalu utuh
 * dan tidak ada yang disembunyikan.
 */
@Composable
private fun PetaAfinitasPenuh(
    pusatNama: String,
    pusat: @Composable () -> Unit,
    nodes: List<NodeRelasi>,
    pusatBerbingkai: Boolean,
    waktu: Float,
    onKlikNode: ((String) -> Unit)?,
) {
    val pink = AffinityKind.PARTNER.warna
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Pasangan (1 slot) tepat di atas profil, tersambung garis pendek.
        SimpulRelasi(
            nodes.firstOrNull { it.kind == AffinityKind.PARTNER } ?: slotKosong(AffinityKind.PARTNER),
            onKlikNode,
            Modifier.width(72.dp),
        )
        Box(Modifier.width(2.dp).height(12.dp).background(pink.copy(alpha = 0.5f)))

        // Profil sendiri dengan pendar dan cincin berputar, sama seperti di tata letak lingkaran.
        Box(
            Modifier.size(62.dp).wrapContentSize(unbounded = true),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(120.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val denyut = sin(waktu * 2f * PI.toFloat()) * 0.5f + 0.5f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(PINK_AFINITAS.copy(alpha = 0.18f + 0.22f * denyut), Color.Transparent),
                        center = c,
                        radius = 56.dp.toPx(),
                    ),
                    radius = 56.dp.toPx(),
                    center = c,
                )
                if (!pusatBerbingkai) rotate(degrees = waktu * 360f, pivot = c) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                PINK_AFINITAS,
                                PINK_AFINITAS.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.95f),
                                PINK_AFINITAS.copy(alpha = 0.18f),
                                PINK_AFINITAS,
                            ),
                            center = c,
                        ),
                        radius = 36.dp.toPx(),
                        center = c,
                        style = Stroke(2.5.dp.toPx()),
                    )
                }
            }
            pusat()
        }
        Text(
            pusatNama,
            color = KyoraForeground,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = if (pusatBerbingkai) 15.dp else 5.dp),
        )

        // Satu baris per jenis, selalu 5 slot.
        listOf(AffinityKind.FRIEND, AffinityKind.SIBLING, AffinityKind.TRUSTED).forEach { jenis ->
            val anggota = nodes.filter { it.kind == jenis }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).height(1.dp).background(jenis.warna.copy(alpha = 0.30f)))
                Row(
                    Modifier
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(jenis.warna.copy(alpha = 0.16f))
                        .border(1.dp, jenis.warna.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IkonRelasi(jenis, 14.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "${jenis.label.uppercase()} ${anggota.size}/${jenis.limit}",
                        color = jenis.warna,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Box(Modifier.weight(1f).height(1.dp).background(jenis.warna.copy(alpha = 0.30f)))
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                repeat(jenis.limit) { i ->
                    SimpulRelasi(anggota.getOrNull(i) ?: slotKosong(jenis), onKlikNode, Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
