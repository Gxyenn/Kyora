/**
 * ============================================================================================
 *  Kyora · Turso (libSQL) untuk data sosial yang ringan
 * ============================================================================================
 *
 *  Kenapa Turso?
 *  Tabel "sosial" (inbox/chat pribadi, pertemanan, Afinitas, kehadiran) dibaca dan ditulis jauh
 *  lebih sering daripada tabel berat (katalog, riwayat, komentar panjang, media). Kalau semuanya
 *  menumpuk di satu database Postgres, koneksi pool cepat penuh dan query berat ikut melambat.
 *  Turso adalah SQLite terkelola yang sangat cepat untuk baris-baris kecil semacam ini.
 *
 *  **Yang pindah:** inbox (pesan pribadi/feedback), friendships, affinity_relationships,
 *  presence (kehadiran) + salinan ringan profil (`social_users`) yang dipakai untuk menampilkan
 *  nama/foto pengirim.
 *
 *  **Yang TIDAK pindah:** tabel berat/media — komentar episode, riwayat tonton, bookmark,
 *  settings, lencana, transaksi, dsb. Semuanya tetap di Postgres.
 *
 *  Modul ini **tidak mengubah bentuk HTTP atau JSON** apa pun: semua fungsi di sini mengembalikan
 *  baris dengan nama kolom yang sama seperti query Postgres sebelumnya, jadi aplikasi Android
 *  tidak perlu diubah sama sekali.
 *
 *  Kalau `TURSO_DATABASE_URL` tidak diisi, [tursoAktif] bernilai `false` dan server memakai
 *  Postgres seperti biasa — tidak ada yang rusak pada pemasangan lama.
 */

import { createClient } from "@libsql/client";

const TURSO_URL = String(process.env.TURSO_DATABASE_URL || "").trim();
const TURSO_TOKEN = String(process.env.TURSO_AUTH_TOKEN || "").trim();

/** `true` bila Turso dikonfigurasi — satu-satunya sakelar pemilihan backend data sosial. */
export const tursoAktif = TURSO_URL.length > 0;

/** Klien tunggal untuk seluruh proses (libSQL membuka koneksi sendiri di belakangnya). */
export const turso = tursoAktif
  ? createClient({ url: TURSO_URL, authToken: TURSO_TOKEN || undefined })
  : null;

/**
 * Skema ringan. Semua pernyataan idempoten (`IF NOT EXISTS`) sehingga aman dijalankan setiap
 * server menyala — tidak perlu langkah migrasi terpisah hanya untuk membuat tabel.
 *
 * Waktu disimpan sebagai **INTEGER milidetik epoch** (bukan teks ISO) supaya tidak ada
 * perbedaan zona waktu dan JSON-nya persis sama dengan versi Postgres (`::int8` ms).
 */
const SKEMA = [
  `CREATE TABLE IF NOT EXISTS social_users (
     id           TEXT PRIMARY KEY,
     email        TEXT NOT NULL DEFAULT '',
     name         TEXT NOT NULL DEFAULT '',
     avatar_url   TEXT NOT NULL DEFAULT '',
     role         TEXT NOT NULL DEFAULT 'member',
     tag          TEXT NOT NULL DEFAULT '',
     is_developer INTEGER NOT NULL DEFAULT 0,
     last_seen_at INTEGER NOT NULL DEFAULT 0
   )`,

  `CREATE TABLE IF NOT EXISTS inbox (
     id            TEXT PRIMARY KEY,
     user_id       TEXT NOT NULL,
     kind          TEXT NOT NULL DEFAULT 'system',
     thread_key    TEXT NOT NULL DEFAULT '',
     title         TEXT NOT NULL DEFAULT '',
     body          TEXT NOT NULL DEFAULT '',
     ref_id        TEXT NOT NULL DEFAULT '',
     ref_slug      TEXT NOT NULL DEFAULT '',
     from_id       TEXT NOT NULL DEFAULT '',
     from_name     TEXT NOT NULL DEFAULT '',
     from_avatar   TEXT NOT NULL DEFAULT '',
     is_read       INTEGER NOT NULL DEFAULT 0,
     reply_id      TEXT NOT NULL DEFAULT '',
     reply_preview TEXT NOT NULL DEFAULT '',
     from_role     TEXT NOT NULL DEFAULT '',
     created_at    INTEGER NOT NULL
   )`,
  `CREATE INDEX IF NOT EXISTS inbox_user_idx   ON inbox (user_id, created_at DESC)`,
  `CREATE INDEX IF NOT EXISTS inbox_thread_idx ON inbox (thread_key, created_at)`,

  `CREATE TABLE IF NOT EXISTS friendships (
     id           TEXT PRIMARY KEY,
     requester_id TEXT NOT NULL,
     addressee_id TEXT NOT NULL,
     status       TEXT NOT NULL DEFAULT 'pending',
     created_at   INTEGER NOT NULL,
     updated_at   INTEGER NOT NULL,
     closed_at    INTEGER NOT NULL DEFAULT 0
   )`,
  `CREATE INDEX IF NOT EXISTS friendships_requester_idx ON friendships (requester_id, status, created_at DESC)`,
  `CREATE INDEX IF NOT EXISTS friendships_addressee_idx ON friendships (addressee_id, status, created_at DESC)`,

  `CREATE TABLE IF NOT EXISTS affinity_relationships (
     id           TEXT PRIMARY KEY,
     from_user_id TEXT NOT NULL,
     to_user_id   TEXT NOT NULL,
     kind         TEXT NOT NULL,
     status       TEXT NOT NULL DEFAULT 'pending',
     created_at   INTEGER NOT NULL,
     updated_at   INTEGER NOT NULL,
     closed_at    INTEGER NOT NULL DEFAULT 0
   )`,
  `CREATE INDEX IF NOT EXISTS affinity_from_idx ON affinity_relationships (from_user_id, status, created_at DESC)`,
  `CREATE INDEX IF NOT EXISTS affinity_to_idx   ON affinity_relationships (to_user_id, status, created_at DESC)`,

  `CREATE TABLE IF NOT EXISTS presence (
     user_id      TEXT PRIMARY KEY,
     last_seen_at INTEGER NOT NULL DEFAULT 0
   )`,
];

let janjiSiap = null;

/** Siapkan skema sekali per proses. Dipanggil otomatis oleh setiap fungsi di bawah. */
export function siapkanTurso() {
  if (!turso) return Promise.resolve(false);
  janjiSiap ||= (async () => {
    for (const sql of SKEMA) await turso.execute(sql);
    return true;
  })().catch((err) => {
    janjiSiap = null; // coba lagi di permintaan berikutnya
    throw err;
  });
  return janjiSiap;
}

/** Baris libSQL → objek biasa (INTEGER besar dikembalikan sebagai BigInt oleh driver). */
function biasa(row) {
  const out = {};
  for (const kunci of Object.keys(row)) {
    const nilai = row[kunci];
    out[kunci] = typeof nilai === "bigint" ? Number(nilai) : nilai;
  }
  return out;
}

/** Semua baris hasil query. */
export async function semua(sql, args = []) {
  await siapkanTurso();
  const hasil = await turso.execute({ sql, args });
  return hasil.rows.map(biasa);
}

/** Satu baris pertama (atau null). */
export async function satu(sql, args = []) {
  const rows = await semua(sql, args);
  return rows[0] ?? null;
}

/** Jalankan tulis (INSERT/UPDATE/DELETE) tanpa mengembalikan baris. */
export async function jalankan(sql, args = []) {
  await siapkanTurso();
  const hasil = await turso.execute({ sql, args });
  return { changes: Number(hasil.rowsAffected || 0) };
}

/** Jalankan beberapa pernyataan sekaligus (satu round-trip, bukan transaksi lintas-pernyataan). */
export async function jalankanBanyak(daftar) {
  await siapkanTurso();
  if (!daftar.length) return 0;
  await turso.batch(daftar.map((d) => ({ sql: d.sql, args: d.args || [] })), "write");
  return daftar.length;
}

/** `true` bila Turso menyala DAN skemanya siap dipakai. */
export async function siap() {
  if (!tursoAktif) return false;
  await siapkanTurso();
  return true;
}

/* ------------------------------------------------------------------ salinan profil ringan ---- */

/**
 * Simpan/segarkan salinan ringan profil di Turso.
 *
 * Dipanggil setiap kali profil di-upsert (login, ganti nama/foto), supaya nama & foto pengirim
 * pesan selalu segar tanpa perlu JOIN ke Postgres.
 */
export async function simpanPengguna(u) {
  if (!tursoAktif || !u?.id) return;
  await jalankan(
    `INSERT INTO social_users (id, email, name, avatar_url, role, tag, is_developer, last_seen_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(id) DO UPDATE SET
          email        = excluded.email,
          name         = excluded.name,
          avatar_url   = excluded.avatar_url,
          role         = excluded.role,
          tag          = excluded.tag,
          is_developer = excluded.is_developer,
          last_seen_at = MAX(social_users.last_seen_at, excluded.last_seen_at)`,
    [
      String(u.id),
      String(u.email ?? ""),
      String(u.name ?? ""),
      String(u.avatar_url ?? ""),
      String(u.role ?? "member"),
      String(u.tag ?? ""),
      u.is_developer ? 1 : 0,
      Number(u.last_seen_at ?? 0) || 0,
    ],
  );
}

/** Satu profil ringan (untuk `/inbox/peer`). */
export async function pengguna(id) {
  return satu(
    "SELECT id, email, name, avatar_url, role, tag FROM social_users WHERE id = ? LIMIT 1",
    [String(id)],
  );
}

/* ------------------------------------------------------------------------ kehadiran ---- */

/** Catat kehadiran (ms epoch). `last_seen_at` di `social_users` ikut diperbarui. */
export async function pingHadir(userId, at = Date.now()) {
  if (!tursoAktif || !userId) return;
  await jalankan(
    `INSERT INTO presence (user_id, last_seen_at) VALUES (?, ?)
     ON CONFLICT(user_id) DO UPDATE SET last_seen_at = excluded.last_seen_at`,
    [String(userId), Number(at)],
  );
  await jalankan("UPDATE social_users SET last_seen_at = ? WHERE id = ?", [Number(at), String(userId)]);
}

/** Kehadiran beberapa pengguna sekaligus → Map(id → ms). */
export async function kehadiran(ids) {
  const daftar = (ids || []).map(String).filter(Boolean);
  if (!tursoAktif || !daftar.length) return new Map();
  const tanda = daftar.map(() => "?").join(",");
  const rows = await semua(
    `SELECT user_id, last_seen_at FROM presence WHERE user_id IN (${tanda})`,
    daftar,
  );
  return new Map(rows.map((r) => [String(r.user_id), Number(r.last_seen_at) || 0]));
}

/* ----------------------------------------------------------------------------- inbox ---- */

const KOLOM_INBOX = `i.*,
  COALESCE(NULLIF(u.name, ''), u.email, i.from_name) AS nama_asli,
  COALESCE(NULLIF(u.avatar_url, ''), i.from_avatar)  AS avatar_asli,
  COALESCE(NULLIF(u.role, ''), i.from_role)          AS peran_asli,
  COALESCE(u.email, '')                              AS email_asli,
  COALESCE(u.tag, '')                                AS tag_asli`;

/** Rapikan baris inbox: nama/foto/peran pengirim diambil dari salinan profil terbaru. */
function rapikanInbox(r) {
  return {
    ...r,
    from_name: r.nama_asli || r.from_name || "",
    from_avatar: r.avatar_asli || "",
    from_role: r.peran_asli || r.from_role || "",
    from_email: r.email_asli || "",
    from_tag: r.tag_asli || "",
    is_read: !!r.is_read,
    created_at: Number(r.created_at) || 0,
  };
}

/** Kotak masuk satu pengguna (terbaru dulu) + jumlah yang belum dibaca. */
export async function inboxDaftar(userId, limit = 100) {
  const rows = await semua(
    `SELECT ${KOLOM_INBOX} FROM inbox i
       LEFT JOIN social_users u ON u.id = i.from_id
      WHERE i.user_id = ? ORDER BY i.created_at DESC LIMIT ?`,
    [String(userId), Number(limit) || 100],
  );
  const belum = await satu(
    "SELECT count(*) AS n FROM inbox WHERE user_id = ? AND is_read = 0",
    [String(userId)],
  );
  return { items: rows.map(rapikanInbox), unread: Number(belum?.n || 0) };
}

/** Seluruh pesan satu percakapan (urut lama → baru). */
export async function inboxThread(threadKey) {
  const rows = await semua(
    `SELECT ${KOLOM_INBOX} FROM inbox i
       LEFT JOIN social_users u ON u.id = i.from_id
      WHERE i.thread_key = ? ORDER BY i.created_at ASC LIMIT 200`,
    [String(threadKey)],
  );
  return rows.map(rapikanInbox);
}

/** Tandai pesan dibaca (semua, atau id tertentu). */
export async function inboxTandaiBaca(userId, ids) {
  if (ids === null) {
    await jalankan("UPDATE inbox SET is_read = 1 WHERE user_id = ? AND is_read = 0", [String(userId)]);
    return;
  }
  const daftar = (ids || []).map(String).filter(Boolean);
  if (!daftar.length) return;
  const tanda = daftar.map(() => "?").join(",");
  await jalankan(`UPDATE inbox SET is_read = 1 WHERE user_id = ? AND id IN (${tanda})`, [
    String(userId),
    ...daftar,
  ]);
}

/** Hapus satu pesan (pemilik boleh menghapus milik siapa pun). */
export async function inboxHapus(userId, id, milikPemilik = false) {
  if (milikPemilik) {
    await jalankan("DELETE FROM inbox WHERE id = ?", [String(id)]);
  } else {
    await jalankan("DELETE FROM inbox WHERE id = ? AND user_id = ?", [String(id), String(userId)]);
  }
}

/** Hapus seluruh percakapan (dua arah). */
export async function inboxHapusThread(threadKey) {
  await jalankan("DELETE FROM inbox WHERE thread_key = ?", [String(threadKey)]);
}

/** Waktu pesan chat terakhir dari satu pengirim (ms) — dasar jeda anti-spam. */
export async function chatTerakhir(userId) {
  const r = await satu(
    "SELECT created_at FROM inbox WHERE from_id = ? AND kind = 'chat' ORDER BY created_at DESC LIMIT 1",
    [String(userId)],
  );
  return Number(r?.created_at || 0);
}

/** Tulis satu pesan (chat pribadi / feedback). `id` opsional; dibuat di sini bila kosong. */
export async function inboxTulis(pesan) {
  const id = String(pesan.id || crypto.randomUUID());
  const now = Number(pesan.created_at || Date.now());
  await jalankan(
    `INSERT INTO inbox (id, user_id, kind, thread_key, title, body, ref_id, ref_slug,
                        from_id, from_name, from_avatar, is_read, reply_id, reply_preview,
                        from_role, created_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
    [
      id,
      String(pesan.user_id || ""),
      String(pesan.kind || "chat"),
      String(pesan.thread_key || ""),
      String(pesan.title || ""),
      String(pesan.body || ""),
      String(pesan.ref_id || ""),
      String(pesan.ref_slug || ""),
      String(pesan.from_id || ""),
      String(pesan.from_name || ""),
      String(pesan.from_avatar || ""),
      pesan.is_read ? 1 : 0,
      String(pesan.reply_id || ""),
      String(pesan.reply_preview || ""),
      String(pesan.from_role || ""),
      now,
    ],
  );
  return id;
}

/**
 * Daftar percakapan yang melibatkan pemilik (dipakai panel Chat Manager pemilik).
 * Bentuk hasilnya sama dengan versi Postgres: satu baris per lawan bicara.
 */
export async function inboxThreadsPemilik(ownerId) {
  const rows = await semua(
    `SELECT i.user_id, i.from_id, i.body, i.created_at, i.is_read, i.kind,
            COALESCE(NULLIF(u.name, ''), u.email) AS nama_lawan,
            COALESCE(u.avatar_url, '')           AS avatar_lawan,
            COALESCE(u.email, '')                AS email_lawan,
            COALESCE(NULLIF(u.role, ''), 'member') AS peran_lawan,
            COALESCE(u.tag, '')                  AS tag_lawan
       FROM inbox i
       LEFT JOIN social_users u
              ON u.id = CASE WHEN i.from_id <> ? THEN i.from_id ELSE i.user_id END
      WHERE i.kind IN ('chat', 'feedback') AND (i.user_id = ? OR i.from_id = ?)
      ORDER BY i.created_at DESC LIMIT 500`,
    [String(ownerId), String(ownerId), String(ownerId)],
  );
  return rows;
}

/* --------------------------------------------------------------- pertemanan & afinitas ---- */

/** Baris pertemanan yang melibatkan satu pengguna (untuk migrasi & rute sosial). */
export async function friendshipsMilik(userId) {
  return semua(
    `SELECT * FROM friendships WHERE requester_id = ? OR addressee_id = ?
      ORDER BY created_at DESC`,
    [String(userId), String(userId)],
  );
}

/** Simpan/ubah satu baris pertemanan (upsert berdasarkan id). */
export async function simpanPertemanan(r) {
  await jalankan(
    `INSERT INTO friendships (id, requester_id, addressee_id, status, created_at, updated_at, closed_at)
          VALUES (?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(id) DO UPDATE SET status = excluded.status,
                                   updated_at = excluded.updated_at,
                                   closed_at = excluded.closed_at`,
    [
      String(r.id),
      String(r.requester_id || ""),
      String(r.addressee_id || ""),
      String(r.status || "pending"),
      Number(r.created_at || Date.now()),
      Number(r.updated_at || Date.now()),
      Number(r.closed_at || 0),
    ],
  );
}

/** Baris Afinitas yang melibatkan satu pengguna (untuk migrasi & rute sosial). */
export async function afinitasMilik(userId) {
  return semua(
    `SELECT * FROM affinity_relationships WHERE from_user_id = ? OR to_user_id = ?
      ORDER BY created_at DESC`,
    [String(userId), String(userId)],
  );
}

/** Simpan/ubah satu baris Afinitas (upsert berdasarkan id). */
export async function simpanAfinitas(r) {
  await jalankan(
    `INSERT INTO affinity_relationships
            (id, from_user_id, to_user_id, kind, status, created_at, updated_at, closed_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(id) DO UPDATE SET kind = excluded.kind,
                                   status = excluded.status,
                                   updated_at = excluded.updated_at,
                                   closed_at = excluded.closed_at`,
    [
      String(r.id),
      String(r.from_user_id || ""),
      String(r.to_user_id || ""),
      String(r.kind || "friend"),
      String(r.status || "pending"),
      Number(r.created_at || Date.now()),
      Number(r.updated_at || Date.now()),
      Number(r.closed_at || 0),
    ],
  );
}

/** Buang baris yang usang (dipakai migrasi untuk menyamakan isi). */
export async function kosongkan(tabel) {
  const sah = new Set([
    "inbox",
    "friendships",
    "affinity_relationships",
    "presence",
    "social_users",
  ]);
  if (!sah.has(tabel)) throw new Error(`Tabel tidak dikenal: ${tabel}`);
  await jalankan(`DELETE FROM ${tabel}`);
}
