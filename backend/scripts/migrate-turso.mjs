/**
 * Salin data sosial yang ringan dari Postgres (Supabase) ke Turso (libSQL).
 *
 *   node scripts/migrate-turso.mjs            # salin sungguhan
 *   node scripts/migrate-turso.mjs --dry-run  # hanya hitung baris, tidak menulis
 *
 * Yang disalin: salinan profil ringan (`social_users`), `inbox`, `friendships`,
 * `affinity_relationships`, dan `presence` (dari `users.last_seen_at`).
 *
 * Yang TIDAK disalin (sengaja): tabel berat/media — komentar episode, riwayat tonton, bookmark,
 * komentar suka, pengaturan aplikasi, transaksi Premium, token perangkat, dsb.
 *
 * Sifatnya **idempoten**: setiap baris ditulis dengan INSERT … ON CONFLICT (upsert) memakai id
 * yang sama, jadi menjalankannya berkali-kali tidak menggandakan data. Tambahkan `--bersih` bila
 * ingin mengosongkan tabel Turso lebih dulu (berguna saat menyusun ulang dari nol).
 *
 * Kredensial dibaca dari backend/.env (lihat backend/.env.example), tidak pernah dari argumen:
 *   DATABASE_URL          — Postgres sumber
 *   TURSO_DATABASE_URL    — libSQL tujuan
 *   TURSO_AUTH_TOKEN      — token Turso (kosong untuk berkas lokal)
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { Client } from "pg";
import {
  tursoAktif,
  siapkanTurso,
  simpanPengguna,
  inboxTulis,
  simpanPertemanan,
  simpanAfinitas,
  pingHadir,
  kosongkan,
  jalankanBanyak,
} from "../turso.mjs";

const here = path.dirname(fileURLToPath(import.meta.url));
const backendDir = path.resolve(here, "..");

/** Parser .env sederhana — sama seperti scripts/migrate.mjs. */
function loadEnvFile(file) {
  if (!fs.existsSync(file)) return {};
  const out = {};
  for (const raw of fs.readFileSync(file, "utf8").split("\n")) {
    const line = raw.trim();
    if (!line || line.startsWith("#")) continue;
    const eq = line.indexOf("=");
    if (eq < 0) continue;
    out[line.slice(0, eq).trim()] = line.slice(eq + 1).trim();
  }
  return out;
}

const args = new Set(process.argv.slice(2));
const DRY = args.has("--dry-run") || args.has("--dry");
const BERSIH = args.has("--bersih") || args.has("--clean");

const env = { ...loadEnvFile(path.join(backendDir, ".env")), ...process.env };
const pgUrl = env.DATABASE_URL;
if (!pgUrl) {
  console.error("DATABASE_URL kosong. Isi backend/.env dulu (lihat .env.example).");
  process.exit(1);
}
if (!tursoAktif) {
  console.error(
    "TURSO_DATABASE_URL kosong. Isi backend/.env (lihat .env.example), lalu jalankan lagi.",
  );
  process.exit(1);
}

// Supabase Cloud memakai TLS; biarkan driver memakai TLS tanpa CA khusus.
const cleanUrl = pgUrl.replace(/([?&])sslmode=[^&]*/g, "$1").replace(/[?&]$/, "");
const pg = new Client({ connectionString: cleanUrl, ssl: { rejectUnauthorized: false } });

/** Epoch ms dari kolom timestamptz (null → 0). */
const keMs = (v) => {
  if (!v) return 0;
  const t = new Date(v).getTime();
  return Number.isFinite(t) ? t : 0;
};

async function ambil(sql) {
  const { rows } = await pg.query(sql);
  return rows;
}

async function main() {
  await pg.connect();
  await siapkanTurso();

  const pengguna = await ambil(
    `SELECT id, email, name, avatar_url, role, tag, is_developer,
            (extract(epoch from COALESCE(last_seen_at, to_timestamp(0))) * 1000)::int8 AS last_seen_ms
       FROM users`,
  );
  const inbox = await ambil(
    `SELECT id, user_id, kind, thread_key, title, body, ref_id, ref_slug,
            from_id, from_name, from_avatar, is_read, reply_id, reply_preview, from_role,
            (extract(epoch from created_at) * 1000)::int8 AS created_ms
       FROM inbox`,
  );
  let pertemanan = [];
  try {
    pertemanan = await ambil(
      `SELECT id, requester_id, addressee_id, status,
              (extract(epoch from created_at) * 1000)::int8 AS created_ms,
              (extract(epoch from updated_at) * 1000)::int8 AS updated_ms,
              (extract(epoch from closed_at) * 1000)::int8 AS closed_ms
         FROM friendships`,
    );
  } catch (e) {
    console.warn("Lewati friendships:", e.message);
  }
  let afinitas = [];
  try {
    afinitas = await ambil(
      `SELECT id, from_user_id, to_user_id, kind, status,
              (extract(epoch from created_at) * 1000)::int8 AS created_ms,
              (extract(epoch from updated_at) * 1000)::int8 AS updated_ms,
              (extract(epoch from closed_at) * 1000)::int8 AS closed_ms
         FROM affinity_relationships`,
    );
  } catch (e) {
    console.warn("Lewati affinity_relationships:", e.message);
  }

  console.log("Sumber Postgres:");
  console.log(`  users (salinan ringan) : ${pengguna.length}`);
  console.log(`  inbox                  : ${inbox.length}`);
  console.log(`  friendships            : ${pertemanan.length}`);
  console.log(`  affinity_relationships : ${afinitas.length}`);

  if (DRY) {
    console.log("\n--dry-run: tidak ada yang ditulis ke Turso.");
    return;
  }

  if (BERSIH) {
    for (const tabel of ["presence", "affinity_relationships", "friendships", "inbox", "social_users"]) {
      await kosongkan(tabel);
      console.log(`  dikosongkan: ${tabel}`);
    }
  }

  let n = 0;
  for (const u of pengguna) {
    await simpanPengguna({
      id: u.id,
      email: u.email ?? "",
      name: u.name ?? "",
      avatar_url: u.avatar_url ?? "",
      role: u.role ?? "member",
      tag: u.tag ?? "",
      is_developer: u.is_developer === true,
      last_seen_at: Number(u.last_seen_ms) || 0,
    });
    // Kehadiran disimpan di tabelnya sendiri supaya bisa di-query cepat per pengguna.
    await pingHadir(u.id, Number(u.last_seen_ms) || 0);
    if (++n % 100 === 0) console.log(`  pengguna: ${n}/${pengguna.length}`);
  }

  // Inbox ditulis lewat jalankanBanyak agar tidak satu round-trip per baris.
  const potongan = 200;
  for (let i = 0; i < inbox.length; i += potongan) {
    const bagian = inbox.slice(i, i + potongan);
    const daftar = bagian.map((r) => ({
      sql: `INSERT INTO inbox (id, user_id, kind, thread_key, title, body, ref_id, ref_slug,
                               from_id, from_name, from_avatar, is_read, reply_id, reply_preview,
                               from_role, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
              user_id = excluded.user_id, kind = excluded.kind,
              thread_key = excluded.thread_key, title = excluded.title, body = excluded.body,
              ref_id = excluded.ref_id, ref_slug = excluded.ref_slug,
              from_id = excluded.from_id, from_name = excluded.from_name,
              from_avatar = excluded.from_avatar, is_read = excluded.is_read,
              reply_id = excluded.reply_id, reply_preview = excluded.reply_preview,
              from_role = excluded.from_role, created_at = excluded.created_at`,
      args: [
        String(r.id),
        String(r.user_id ?? ""),
        String(r.kind ?? "system"),
        String(r.thread_key ?? ""),
        String(r.title ?? ""),
        String(r.body ?? ""),
        String(r.ref_id ?? ""),
        String(r.ref_slug ?? ""),
        String(r.from_id ?? ""),
        String(r.from_name ?? ""),
        String(r.from_avatar ?? ""),
        r.is_read ? 1 : 0,
        String(r.reply_id ?? ""),
        String(r.reply_preview ?? ""),
        String(r.from_role ?? ""),
        Number(r.created_ms) || 0,
      ],
    }));
    await jalankanBanyak(daftar);
    console.log(`  inbox: ${Math.min(i + potongan, inbox.length)}/${inbox.length}`);
  }

  for (const r of pertemanan) {
    await simpanPertemanan({
      id: r.id,
      requester_id: r.requester_id,
      addressee_id: r.addressee_id,
      status: r.status,
      created_at: keMs(r.created_ms),
      updated_at: keMs(r.updated_ms),
      closed_at: keMs(r.closed_ms),
    });
  }
  for (const r of afinitas) {
    await simpanAfinitas({
      id: r.id,
      from_user_id: r.from_user_id,
      to_user_id: r.to_user_id,
      kind: r.kind,
      status: r.status,
      created_at: keMs(r.created_ms),
      updated_at: keMs(r.updated_ms),
      closed_at: keMs(r.closed_ms),
    });
  }

  console.log(
    `\nSelesai. ${pengguna.length} pengguna, ${inbox.length} pesan inbox, ` +
      `${pertemanan.length} pertemanan, ${afinitas.length} Afinitas disalin ke Turso.`,
  );
}

main()
  .catch((err) => {
    console.error("GAGAL:", err.message);
    process.exitCode = 1;
  })
  .finally(async () => {
    await pg.end().catch(() => {});
  });
