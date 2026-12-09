package com.kyora.app.data

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * **Kotak notifikasi lokal** — kabar balasan komentar dan peristiwa Afinitas disimpan **di perangkat saja**.
 *
 * Sebelumnya setiap balasan komentar ditulis sebagai satu baris di tabel `inbox` (database).
 * Isinya cuma memberi tahu ("si A membalas komentarmu"), jadi tidak perlu ikut dihitung server,
 * tidak perlu disinkronkan antar perangkat, dan tidak perlu menyisakan data lama di database.
 * Kabar komentar disimpan di `SharedPreferences`; pemberitahuan alur Afinitas juga hanya berupa
 * salinan lokal. Data permintaan dan hubungan Afinitas tetap tersimpan di server sebagai data inti.
 *
 * Yang **tetap** di database hanya pesan yang benar-benar berisi dan perlu dibalas: percakapan
 * pribadi (`kind = chat`) dan masukan pengguna (`kind = feedback`). Keduanya tetap dibaca lewat
 * `/inbox` seperti biasa — berkas ini hanya menangani kabar satu arah.
 *
 * Konsekuensinya disengaja: karena daftarnya lokal, notifikasi lama tidak ikut berpindah saat
 * aplikasi dipasang ulang. Kabar ini sifatnya sekilas, bukan arsip.
 */
object NotifikasiLokal {

    /** Berkas preferensi terpisah dari `kyora_store` supaya isinya bisa dibersihkan sendiri. */
    const val NAMA_PREFS = "kyora_notifikasi_lokal"

    /** Kunci daftar notifikasi (JSON array, yang terbaru di depan). */
    private const val KUNCI = "items"

    /**
     * Kunci catatan "notifikasi lama mana yang sudah dipindahkan" (JSON array berisi id).
     *
     * Diperlukan karena baris lama **tetap ada** di database (sengaja tidak dihapus): pencarian
     * `/inbox` masih mengembalikannya. Tanpa catatan ini, notifikasi yang sudah dihapus pengguna
     * akan **muncul lagi** dari server pada penyegaran berikutnya. Dengan catatan ini, sebuah baris
     * lama hanya dipindahkan sekali seumur pemasangan aplikasi.
     */
    private const val KUNCI_IMPOR = "impor_ids"

    /** Batas jumlah id yang diingat, supaya berkas preferensi tidak tumbuh tanpa henti. */
    private const val MAKS_IMPOR = 200

    /** Kunci penanda bahwa pemindahan sisa data lama sudah tuntas (sekali per pemasangan). */
    private const val KUNCI_IMPOR_SELESAI = "impor_selesai"

    /** Batas jumlah notifikasi yang disimpan supaya berkas tidak tumbuh tanpa henti. */
    const val MAKS = 80

    /**
     * Kunci catatan id permintaan (afinitas/teman) yang **sudah pernah** diberitahukan.
     *
     * Tanpa catatan ini, permintaan yang notifikasinya sudah dihapus pengguna akan muncul lagi
     * setiap kali daftar permintaan dibaca ulang dari server.
     */
    private const val KUNCI_PERMINTAAN = "permintaan_ids"

    /** Batas id permintaan yang diingat. */
    private const val MAKS_PERMINTAAN = 300

    /** Baca daftar dari penyimpanan. Selalu aman dipanggil (tidak pernah melempar). */
    fun muat(prefs: SharedPreferences): List<InboxItem> = runCatching {
        val mentah = prefs.getString(KUNCI, null) ?: return emptyList()
        val arr = JSONArray(mentah)
        (0 until arr.length())
            .mapNotNull { arr.optJSONObject(it)?.let(::dariJson) }
            .sortedByDescending { it.createdAt }
    }.getOrDefault(emptyList())

    /** Tulis daftar ke penyimpanan (maksimal [MAKS] item teratas). */
    fun simpan(prefs: SharedPreferences, items: List<InboxItem>) {
        val arr = JSONArray()
        items.take(MAKS).forEach { arr.put(keJson(it)) }
        prefs.edit().putString(KUNCI, arr.toString()).apply()
    }

    /**
     * Tambahkan **satu** kabar balasan komentar ke depan daftar.
     *
     * Id-nya buatan sendiri (`lokal-…`) karena barisnya memang tidak pernah dikirim ke database —
     * awalan itu yang membedakannya dari notifikasi lama yang sempat tersimpan di server.
     */
    fun tambah(
        prefs: SharedPreferences,
        judul: String,
        isi: String,
        slugEpisode: String,
        komentarId: String,
        dariId: String,
        dariNama: String,
        dariAvatar: String,
        dariPeran: String,
        dariFrame: String,
        waktu: Long = System.currentTimeMillis(),
    ): List<InboxItem> {
        // Balasan yang sama (dari push maupun dari pengecekan berkala) cukup dicatat sekali.
        // Yang sudah pernah dicatat — termasuk yang sudah dihapus pengguna — tidak muncul lagi.
        val kunciBalasan = "reply:$komentarId"
        if (komentarId.isNotBlank()) {
            val sudah = muatPermintaan(prefs)
            if (kunciBalasan in sudah) return muat(prefs)
            simpanPermintaan(prefs, sudah + kunciBalasan)
        }
        val item = InboxItem(
            id = "lokal-${System.currentTimeMillis()}-${(1000..9999).random()}",
            kind = "reply",
            title = judul,
            body = isi,
            refId = komentarId,
            refSlug = slugEpisode,
            fromId = dariId,
            fromName = dariNama.ifBlank { "Pengguna" },
            fromAvatar = dariAvatar.takeIf { it.isNotBlank() },
            isRead = false,
            createdAt = waktu,
            fromRole = dariPeran,
            fromAvatarFrame = dariFrame,
        )
        // Buang duplikat: push yang sama bisa datang dua kali (mis. dikirim ulang oleh FCM).
        val baru = listOf(item) + muat(prefs).filterNot {
            it.refId == komentarId && komentarId.isNotBlank()
        }
        val hasil = baru.sortedByDescending { it.createdAt }.take(MAKS)
        simpan(prefs, hasil)
        return hasil
    }

    /** Catat peristiwa Afinitas dari push hanya di perangkat, dengan id stabil untuk deduplikasi. */
    fun tambahAfinitas(
        prefs: SharedPreferences,
        eventId: String,
        judul: String,
        isi: String,
        relationId: String,
        aksi: String,
        dariId: String,
        dariNama: String,
        dariAvatar: String,
        dariPeran: String,
        dariFrame: String,
    ): List<InboxItem> {
        val localId = "lokal-afinitas-${eventId.ifBlank { System.currentTimeMillis().toString() }}"
        val item = InboxItem(
            id = localId,
            kind = "affinity",
            title = judul,
            body = isi,
            refId = relationId,
            refSlug = aksi,
            fromId = dariId,
            fromName = dariNama.ifBlank { "Pengguna" },
            fromAvatar = dariAvatar.takeIf { it.isNotBlank() },
            isRead = false,
            createdAt = System.currentTimeMillis(),
            fromRole = dariPeran,
            fromAvatarFrame = dariFrame,
        )
        val hasil = (listOf(item) + muat(prefs).filterNot { it.id == localId })
            .sortedByDescending { it.createdAt }
            .take(MAKS)
        simpan(prefs, hasil)
        return hasil
    }

    /**
     * Catat **permintaan masuk** (afinitas atau teman) sebagai notifikasi lokal.
     *
     * [kind] berisi `"affinity"` atau `"friend"` — jenisnya dipakai panel notifikasi untuk
     * menaruh barisnya di bagian yang tepat. [eventId] adalah id permintaan dari server, jadi
     * permintaan yang sama tidak pernah tercatat dua kali walau daftar dibaca berulang.
     *
     * Mengembalikan daftar terbaru, atau `null` bila permintaan ini sudah pernah diberitahukan
     * (supaya pemanggil tidak perlu menyimpan ulang apa pun).
     */
    fun tambahPermintaan(
        prefs: SharedPreferences,
        kind: String,
        eventId: String,
        judul: String,
        isi: String,
        refId: String,
        dariId: String,
        dariNama: String,
        dariAvatar: String,
        dariPeran: String,
        dariFrame: String,
    ): List<InboxItem>? {
        if (eventId.isBlank()) return null
        val kunci = "$kind:$eventId"
        val sudah = muatPermintaan(prefs)
        if (kunci in sudah) return null
        val item = InboxItem(
            id = "lokal-$kind-$eventId",
            kind = kind,
            title = judul,
            body = isi,
            refId = refId,
            refSlug = "",
            fromId = dariId,
            fromName = dariNama.ifBlank { "Pengguna" },
            fromAvatar = dariAvatar.takeIf { it.isNotBlank() },
            isRead = false,
            createdAt = System.currentTimeMillis(),
            fromRole = dariPeran,
            fromAvatarFrame = dariFrame,
        )
        val hasil = (listOf(item) + muat(prefs).filterNot { it.id == item.id })
            .sortedByDescending { it.createdAt }
            .take(MAKS)
        simpan(prefs, hasil)
        simpanPermintaan(prefs, sudah + kunci)
        return hasil
    }

    private fun muatPermintaan(prefs: SharedPreferences): Set<String> = runCatching {
        val mentah = prefs.getString(KUNCI_PERMINTAAN, null) ?: return emptySet()
        val arr = JSONArray(mentah)
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { id -> id.isNotBlank() } }.toSet()
    }.getOrDefault(emptySet())

    private fun simpanPermintaan(prefs: SharedPreferences, id: Set<String>) {
        val arr = JSONArray()
        id.toList().takeLast(MAKS_PERMINTAAN).forEach { arr.put(it) }
        prefs.edit().putString(KUNCI_PERMINTAAN, arr.toString()).apply()
    }

    /**
     * Pindahkan notifikasi balasan **lama** (yang dulu tersimpan di database) ke daftar lokal.
     *
     * Dipanggil sekali saat `/inbox` pertama kali dibaca setelah pembaruan, supaya notifikasi
     * yang sudah ada tidak mendadak hilang dari lonceng. Setelah diimpor, server tidak lagi
     * menulis baris baru, jadi daftar ini yang jadi sumber tunggalnya.
     */
    fun imporLama(prefs: SharedPreferences, lama: List<InboxItem>): List<InboxItem> {
        if (lama.isEmpty()) return muat(prefs)
        val ada = muat(prefs)
        val idAda = ada.map { it.id }.toSet()
        val sudahDiimpor = muatImpor(prefs)
        val baru = lama.filter { it.id !in idAda && it.id !in sudahDiimpor }
        if (baru.isEmpty()) return ada
        simpanImpor(prefs, sudahDiimpor + baru.map { it.id })
        val hasil = (ada + baru).sortedByDescending { it.createdAt }.take(MAKS)
        simpan(prefs, hasil)
        return hasil
    }

    /**
     * Benar bila pemindahan sisa notifikasi lama sudah tidak perlu diulang.
     *
     * Dipakai agar aplikasi berhenti menanyakan kotak masuk server berkali-kali hanya untuk
     * mencari baris yang barangkali belum dipindahkan. Setelah penanda ini menyala, isi lonceng
     * sepenuhnya datang dari daftar lokal.
     */
    fun imporSelesai(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KUNCI_IMPOR_SELESAI, false)

    /** Menyalakan penanda [imporSelesai] setelah sisa data lama berhasil dibaca. */
    fun tandaiImporSelesai(prefs: SharedPreferences) {
        prefs.edit().putBoolean(KUNCI_IMPOR_SELESAI, true).apply()
    }

    private fun muatImpor(prefs: SharedPreferences): Set<String> = runCatching {
        val mentah = prefs.getString(KUNCI_IMPOR, null) ?: return emptySet()
        val arr = JSONArray(mentah)
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { id -> id.isNotBlank() } }.toSet()
    }.getOrDefault(emptySet())

    private fun simpanImpor(prefs: SharedPreferences, id: Set<String>) {
        val arr = JSONArray()
        // Yang tersimpan hanya [MAKS_IMPOR] id terakhir; daftarnya hanya untuk mencegah pengulangan,
        // jadi tidak masalah bila akhirnya terpotong.
        id.toList().takeLast(MAKS_IMPOR).forEach { arr.put(it) }
        prefs.edit().putString(KUNCI_IMPOR, arr.toString()).apply()
    }

    /** Tandai satu notifikasi sudah dibaca. */
    fun tandaiDibaca(prefs: SharedPreferences, id: String): List<InboxItem> = ubah(prefs) { daftar ->
        daftar.map { if (it.id == id) it.copy(isRead = true) else it }
    }

    /** Tandai semua notifikasi sudah dibaca (dipakai tombol "tandai semua"). */
    fun tandaiSemuaDibaca(prefs: SharedPreferences): List<InboxItem> = ubah(prefs) { daftar ->
        daftar.map { it.copy(isRead = true) }
    }

    /** Hapus satu notifikasi dari daftar lokal. */
    fun hapus(prefs: SharedPreferences, id: String): List<InboxItem> = ubah(prefs) { daftar ->
        daftar.filterNot { it.id == id }
    }

    /** Jumlah notifikasi yang belum dibaca — angka di lonceng beranda. */
    fun belumDibaca(items: List<InboxItem>): Int = items.count { !it.isRead }

    private fun ubah(
        prefs: SharedPreferences,
        aksi: (List<InboxItem>) -> List<InboxItem>,
    ): List<InboxItem> {
        val hasil = aksi(muat(prefs))
        simpan(prefs, hasil)
        return hasil
    }

    /* -------------------------------------------------------------- simpan/muat JSON ---- */

    private fun keJson(i: InboxItem): JSONObject = JSONObject()
        .put("id", i.id)
        .put("kind", i.kind)
        .put("title", i.title)
        .put("body", i.body)
        .put("ref_id", i.refId)
        .put("ref_slug", i.refSlug)
        .put("from_id", i.fromId)
        .put("from_name", i.fromName)
        .put("from_avatar", i.fromAvatar ?: "")
        .put("from_role", i.fromRole)
        .put("from_frame", i.fromAvatarFrame)
        .put("is_read", i.isRead)
        .put("created_at", i.createdAt)

    private fun dariJson(o: JSONObject): InboxItem = InboxItem(
        id = o.optString("id"),
        kind = o.optString("kind").ifBlank { "reply" },
        title = o.optString("title"),
        body = o.optString("body"),
        refId = o.optString("ref_id"),
        refSlug = o.optString("ref_slug"),
        fromId = o.optString("from_id"),
        fromName = o.optString("from_name").ifBlank { "Pengguna" },
        fromAvatar = o.optString("from_avatar").takeIf { it.isNotBlank() },
        isRead = o.optBoolean("is_read", false),
        createdAt = o.optLong("created_at", 0L),
        fromRole = o.optString("from_role"),
        fromAvatarFrame = o.optString("from_frame"),
    )
}
