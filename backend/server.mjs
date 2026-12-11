/**
 * ============================================================================================
 *  Kyora · Backend REST di depan Supabase
 * ============================================================================================
 *
 *  Kenapa perlu backend terpisah?
 *  Supabase berbicara protokol Postgres (bukan HTTP), dan connection string-nya adalah
 *  kredensial penuh. Kalau aplikasi Android menyambung langsung, kredensial itu ikut terkirim
 *  di dalam APK — siapa pun bisa membongkarnya dan menghapus seluruh database. Jadi aplikasi
 *  hanya bicara ke server kecil ini, dan server inilah yang memegang connection string.
 *
 *  Jalankan:
 *      npm install
 *      DATABASE_URL="postgresql://postgres.<project-ref>:<password>@aws-0-<region>.pooler.supabase.com:5432/postgres" \
 *      KYORA_API_TOKEN="token-rahasia-kamu" \
 *      node server.mjs
 *
 *  Deploy: Render / Railway / Fly.io / VPS. (Butuh koneksi TCP ke Postgres, jadi bukan
 *  Cloudflare Workers standar.) Langkah lengkap ada di docs/SETUP.md.
 *
 *  Semua respons JSON: { "data": ... } atau { "error": "..." }.
 */

import http from "node:http";
import { Pool } from "pg";
// Data sosial yang ringan (inbox/chat pribadi, pertemanan, Afinitas, kehadiran) bisa disimpan
// di Turso (libSQL) — dipakai hanya bila TURSO_DATABASE_URL diisi. Lihat backend/turso.mjs.
import {
  tursoAktif,
  simpanPengguna as simpanPenggunaTurso,
  pengguna as penggunaTurso,
  inboxDaftar as inboxDaftarTurso,
  inboxThread as inboxThreadTurso,
  inboxTandaiBaca as inboxTandaiBacaTurso,
  inboxHapus as inboxHapusTurso,
  inboxHapusThread as inboxHapusThreadTurso,
  inboxThreadsPemilik as inboxThreadsPemilikTurso,
  chatTerakhir as chatTerakhirTurso,
  inboxTulis as inboxTulisTurso,
  satu as satuTurso,
} from "./turso.mjs";

const PORT = Number(process.env.PORT || 8787);
const DATABASE_URL = process.env.DATABASE_URL || "";
const API_TOKEN = process.env.KYORA_API_TOKEN || "";

/** OAuth Client ID tipe Web — dipakai memeriksa klaim `aud` ID token Google. */
const GOOGLE_CLIENT_ID = process.env.KYORA_GOOGLE_CLIENT_ID ||
  "836836326925-q767ho4qqb306mnlhj13kshl0nm1p493.apps.googleusercontent.com";

/** `1` (bawaan): identitas wajib dibuktikan ID token Google. `0` = mode kompatibilitas lama. */
const REQUIRE_GOOGLE = (process.env.KYORA_REQUIRE_GOOGLE || "1") !== "0";

/** HANYA untuk pengujian lokal. Jangan pernah disetel di server sungguhan. */
const TEST_MODE = process.env.KYORA_TEST_MODE === "1";

/**
 * Penyedia katalog anime.
 *
 * Ini yang membuat aplikasi tidak perlu menyimpan apa pun tentang sumbernya: APK hanya tahu
 * alamat backend ini, lalu backend yang menambahkan nama sumber + kunci API.
 */
const CATALOG_BASE = process.env.KYORA_CATALOG_BASE || "https://velydocs.ai.studio";
const CATALOG_PATH = process.env.KYORA_CATALOG_PATH || "/gxyenn/api/anime";
// API katalog sekarang PRIVAT: kunci wajib. Disimpan hanya di env server (`KYORA_CATALOG_KEY`),
// tidak pernah di APK. `KYORA_CATALOG_SOURCE` sudah tidak dipakai — parameter `source` justru
// membuat penyedia membalas 404 sejak API diprivatkan.
const CATALOG_KEY = process.env.KYORA_CATALOG_KEY || "";

/** Email yang otomatis mendapat peran admin. Samakan dengan AccountConfig.ADMIN_EMAILS di app. */
const ADMIN_EMAILS = new Set(
  (process.env.KYORA_ADMIN_EMAILS || "gxyenndev@gmail.com")
    .split(",")
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean),
);

/**
 * Kunci pengaturan yang boleh disimpan lewat `/settings`. Menolak kunci lain mencegah data
 * sampah masuk ke tabel `app_settings`.
 */
const SETTING_KEYS = new Set(["maintenance", "broadcast", "social", "update"]);

/** Repo publik tempat APK dirilis — dipakai memeriksa versi terbaru. */
const RELEASE_REPO = process.env.KYORA_RELEASE_REPO || "Gxyenn/Kyora-app";

/** Token GitHub opsional: menaikkan kuota dari 60/jam menjadi 5.000/jam. */
const GITHUB_TOKEN = process.env.KYORA_GITHUB_TOKEN || "";

/** Jeda minimal penyegaran info rilis — juga menahan pemakaian kuota GitHub. */
const RELEASE_REFRESH_MS = 15 * 60 * 1000;

/** `1.2.3` → `10203`. Skema ini harus sama dengan versionCode di app/build.gradle.kts. */
const versionCodeOf = (version) =>
  version.split(".").reduce((acc, part, i) => {
    const n = parseInt(part, 10) || 0;
    return acc + n * (i === 0 ? 10000 : i === 1 ? 100 : 1);
  }, 0);

/**
 * Jalur utama: API GitHub (paling akurat — termasuk daftar aset dan catatan rilis).
 * Mengembalikan null bila ditolak, supaya pemanggil bisa memakai jalur cadangan.
 */
async function releaseFromApi() {
  try {
    const res = await fetch(`https://api.github.com/repos/${RELEASE_REPO}/releases/latest`, {
      headers: {
        accept: "application/vnd.github+json",
        "user-agent": "Kyora/1.0",
        ...(GITHUB_TOKEN ? { authorization: `Bearer ${GITHUB_TOKEN}` } : {}),
      },
      signal: AbortSignal.timeout(10000),
    });
    if (!res.ok) return null;
    const rel = await res.json();
    const version = String(rel.tag_name || "").replace(/^v/i, "");
    const asset = (rel.assets || []).find((a) => String(a.name || "").toLowerCase().endsWith(".apk"));
    if (!version || !asset) return null;
    return {
      version,
      versionCode: versionCodeOf(version),
      url: asset.browser_download_url,
      notes: String(rel.body || "").slice(0, 2000),
      publishedAt: Date.parse(rel.published_at) || Date.now(),
      mandatory: true,
    };
  } catch {
    return null;
  }
}

/**
 * Jalur cadangan TANPA kuota API GitHub: tag dibaca dari pengalihan halaman rilis, lalu alamat
 * berkasnya dibentuk dari tag itu dan keberadaannya diperiksa lewat HEAD.
 */
async function releaseFromRedirect(previous) {
  try {
    const res = await fetch(`https://github.com/${RELEASE_REPO}/releases/latest`, {
      redirect: "manual",
      headers: { "user-agent": "Kyora/1.0" },
      signal: AbortSignal.timeout(10000),
    });
    const location = res.headers.get("location") || "";
    const tag = (location.split("/tag/")[1] || "").split(/[?#]/)[0];
    if (!tag) return null;

    const version = tag.replace(/^v/i, "");
    const url = `https://github.com/${RELEASE_REPO}/releases/download/${tag}/Kyora-${version}.apk`;
    const head = await fetch(url, {
      method: "HEAD",
      redirect: "manual",
      headers: { "user-agent": "Kyora/1.0" },
      signal: AbortSignal.timeout(10000),
    });
    if (head.status >= 400) return null;

    return {
      version,
      versionCode: versionCodeOf(version),
      url,
      notes: previous && previous.version === version && previous.notes
        ? previous.notes
        : `Rilis ${version} — perbaikan dan peningkatan.`,
      publishedAt: Date.now(),
      mandatory: true,
    };
  } catch {
    return null;
  }
}

/** Rilis terbaru: API dulu, lalu jalur cadangan. */
async function fetchLatestRelease(previous) {
  return (await releaseFromApi()) ?? (await releaseFromRedirect(previous));
}

/** Segarkan info rilis kalau nilainya sudah lebih tua dari RELEASE_REFRESH_MS. */
async function refreshReleaseIfStale() {
  const { rows } = await pool.query("SELECT value, updated_at FROM app_settings WHERE key = 'update'");
  const updatedAt = rows[0]?.updated_at ? new Date(rows[0].updated_at).getTime() : 0;
  if (Number.isFinite(updatedAt) && Date.now() - updatedAt < RELEASE_REFRESH_MS) return;

  const previous = {
    version: String(rows[0]?.value?.version || ""),
    notes: String(rows[0]?.value?.notes || ""),
  };
  const value = await fetchLatestRelease(previous);
  if (!value) return;
  await pool.query(
    `INSERT INTO app_settings (key, value, updated_at) VALUES ('update', $1, now())
       ON CONFLICT (key) DO UPDATE SET value = excluded.value, updated_at = now()`,
    [value],
  );
}

if (!DATABASE_URL) {
  console.error("DATABASE_URL belum diisi. Lihat docs/SETUP.md.");
  process.exit(1);
}

const pool = new Pool({
  connectionString: DATABASE_URL,
  // Supabase Cloud memakai sertifikat yang ditandatangani CA-nya sendiri; mode umum
  // `sslmode=verify-full` dengan CA bawaan Node tetap aman. Kalau CA tidak tersedia,
  // longgarkan menjadi `{ rejectUnauthorized: false }` (tetap terenkripsi).
  ssl: DATABASE_URL.includes("sslmode=disable") ? false : { rejectUnauthorized: false },
  max: 5,
});

/* ------------------------------------------------------------------------------- utilitas ---- */

const json = (res, code, payload) => {
  const body = JSON.stringify(payload);
  res.writeHead(code, {
    "content-type": "application/json; charset=utf-8",
    "content-length": Buffer.byteLength(body),
  });
  res.end(body);
};

const fail = (res, code, message) => json(res, code, { error: message });

/**
 * Ubah galat database/server menjadi satu kalimat Indonesia yang layak ditampilkan.
 *
 * Pesan mentah Postgres (mis. `column users.avatar_changed_at does not exist`) atau badan JSON
 * PostgREST tidak boleh pernah sampai ke layar pengguna — dulu persis itu yang tampil di Edit
 * Profil. Pemetaan ini yang menjaga UI tetap ramah.
 */
function pesanGalatRamah(err) {
  const kode = String(err?.code ?? "");
  // 42703 = kolom tidak ada, 42P01 = tabel tidak ada, 42883 = fungsi belum ada:
  // semuanya berarti skema database tertinggal dari versi aplikasi.
  if (kode === "42703" || kode === "42P01" || kode === "42883" || kode === "PGRST202") {
    return "Fitur ini belum siap di server. Coba lagi beberapa saat lagi.";
  }
  if (kode === "23505" || kode === "23514" || kode === "23P01") {
    return "Data ini sudah dipakai. Coba nilai lain.";
  }
  if (kode === "23503") {
    return "Data yang dirujuk tidak ditemukan. Muat ulang lalu coba lagi.";
  }
  if (kode === "57014") return "Server terlalu sibuk. Coba lagi sebentar lagi.";
  if (kode.startsWith("08") || kode === "53300") {
    return "Server sedang sibuk. Coba lagi sebentar lagi.";
  }
  return "Terjadi kesalahan di server. Coba lagi sebentar lagi.";
}

const readBody = (req) =>
  new Promise((resolve, reject) => {
    let raw = "";
    req.on("data", (chunk) => {
      raw += chunk;
      if (raw.length > 512 * 1024) {
        reject(new Error("Body terlalu besar"));
        req.destroy();
      }
    });
    req.on("end", () => {
      try {
        resolve(raw ? JSON.parse(raw) : {});
      } catch {
        reject(new Error("JSON tidak valid"));
      }
    });
    req.on("error", reject);
  });

/** Peran akhir: admin ditentukan email, tidak bisa dinaikkan pengguna sendiri. */
const resolveRole = (email, serverRole) => {
  if (email && ADMIN_EMAILS.has(String(email).trim().toLowerCase())) return "admin";
  return serverRole === "admin" ? "admin" : "member";
};

/** Daftar email yang berhak jadi admin karena diatur di server (bukan klaim klien). */
const OWNER_EMAILS = new Set(
  (process.env.KYORA_OWNER_EMAILS || "gxyenndev@gmail.com")
    .split(",")
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean),
);

/** Email yang otomatis berperan admin karena diatur di server. */
const isPrivilegedEmail = (email) => {
  const e = String(email || "").trim().toLowerCase();
  return !!e && (OWNER_EMAILS.has(e) || ADMIN_EMAILS.has(e));
};

/**
 * Pemeriksaan wewenang ala Panel Admin: Developer (pemilik atau akses panel) ATAU admin biasa.
 * Semua ditentukan database, bukan klaim klien.
 */
async function berwewenangAdmin(who) {
  if (!who) return false;
  if (isPrivilegedEmail(who.email)) return true;
  const { rows } = await pool.query(
    "SELECT role, email, is_developer FROM users WHERE id = $1",
    [who.sub],
  );
  const r = rows[0];
  if (!r) return false;
  return r.role === "admin" || isDeveloperRow(r);
}

/* -------------------------------------------------------------------------- saringan kata ---- */

/**
 * Kata kasar yang tidak diizinkan di komentar. Sama persis dengan daftar di Edge Function, supaya
 * kedua backend berperilaku identik.
 */
const KATA_KASAR = [
  "anjing", "anjg", "anjir", "anjay", "ajg", "bangsat", "bgst", "bajingan", "kontol", "kntl",
  "memek", "mmk", "ngentot", "ngentd", "entot", "pepek", "titit", "pukimak", "kimak", "jancok",
  "jancuk", "kampret", "keparat", "goblok", "gblk", "tolol", "idiot", "bego", "dungu", "sialan",
  "monyet", "babi", "taik", "brengsek", "setan",
  "fuck", "fck", "fuk", "shit", "bitch", "bastard", "asshole", "dickhead", "motherfucker",
  "pussy", "cunt", "whore", "slut", "nigger",
];

/** Kata pendek: hanya dicocokkan sebagai kata utuh supaya tidak salah tangkap. */
const KATA_KASAR_PENDEK = ["asu", "tai", "cok", "anj", "telk", "sex"];

/** Buang pemisah, kecilkan huruf, padatkan huruf berulang: "An-jiiing!" → "anjing". */
const padatkan = (s) => String(s).toLowerCase().replace(/[^a-z0-9]/g, "").replace(/(.)\1{2,}/g, "$1");

/** Kata kasar yang ditemukan, atau null bila bersih. */
function cariKataKasar(text) {
  const padat = padatkan(text);
  for (const kata of KATA_KASAR) if (padat.includes(kata)) return kata;
  const kataAsli = String(text).toLowerCase().split(/[^a-z0-9]+/).filter(Boolean);
  for (const kata of KATA_KASAR_PENDEK) if (kataAsli.includes(kata)) return kata;
  return null;
}

/** Jeda antar komentar dari satu pengguna (detik). */
const JEDA_KOMENTAR_DETIK = 12;

/** Batas komentar per episode: pengguna biasa 5, Premium/admin/Developer 15. */
const BATAS_KOMENTAR_GRATIS = 5;
const BATAS_KOMENTAR_PREMIUM = 15;

/**
 * Jeda antar pergantian **nama tampilan, foto profil, dan background**: sekali per 24 jam per
 * kolom, dihitung server (bukan hanya di aplikasi).
 */
const JEDA_GANTI_PROFIL_MS = 24 * 60 * 60 * 1000;

/** Nama lama — dipakai kode yang sudah ada; nilainya kini 24 jam. */
const JEDA_GANTI_NAMA_MS = JEDA_GANTI_PROFIL_MS;

/** Jeda antar pesan chat (detik). */
const JEDA_CHAT_DETIK = 2;

/** Sesi permanen: tidak kedaluwarsa sendiri, hanya berakhir saat pengguna Keluar (sama dengan Edge Function). */
const SESI_TAK_KEDALUWARSA = new Date("2099-01-01T00:00:00Z");

/** Cache token sesi (1 menit) supaya tidak menambah query tiap permintaan. */
const sesiCache = new Map();

/* ----------------------------------------------------------------------------- identitas ---- */

/** Cache hasil verifikasi per ID token — satu token berlaku ±1 jam, jadi Google hanya sekali dihubungi. */
const verifiedTokens = new Map();

/**
 * Verifikasi ID token Google lewat `tokeninfo`.
 *
 * Google yang memvalidasi tanda tangan, `iss`, dan masa berlaku. Yang kita periksa sendiri:
 * `aud` harus Client ID Web aplikasi ini, dan `email_verified` harus benar. Hasilnya `sub`,
 * `email`, dan `name` di bawah ini tidak bisa dipalsukan klien.
 */
async function verifyGoogleIdToken(idToken) {
  const cached = verifiedTokens.get(idToken);
  if (cached && cached.expMs > Date.now()) return cached;

  try {
    const res = await fetch(
      `https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(idToken)}`,
      { signal: AbortSignal.timeout(8000) },
    );
    if (!res.ok) return null;
    const d = await res.json();

    if (String(d.aud || "") !== GOOGLE_CLIENT_ID) return null;
    if (d.email_verified !== true && d.email_verified !== "true") return null;
    const expMs = Number(d.exp) * 1000;
    if (!Number.isFinite(expMs) || expMs <= Date.now()) return null;
    if (!d.sub || !d.email) return null;

    const identity = {
      sub: String(d.sub),
      email: String(d.email),
      name: String(d.name || ""),
      avatar: String(d.picture || ""),
    };
    if (verifiedTokens.size > 500) verifiedTokens.clear();
    verifiedTokens.set(idToken, { ...identity, expMs });
    return identity;
  } catch {
    return null;
  }
}

/**
 * Identitas pemanggil, atau `null` bila tidak terbukti.
 *
 * Bila header ID token ada tetapi tidak sah, permintaan **ditolak** — tidak pernah jatuh ke
 * jalur yang lebih lemah.
 */
async function identify(req, legacySub, legacyEmail, legacyName) {
  // 1. Token sesi Kyora (permanen) — jalur utama.
  const sesi = req.headers["x-kyora-session"] || "";
  if (sesi) {
    const dariSesi = await identityFromSession(sesi);
    if (dariSesi) return dariSesi;
  }
  // 2. ID token Google — dipakai saat login dan oleh versi aplikasi lama.
  const idToken = req.headers["x-google-id-token"] || "";
  if (idToken) return await verifyGoogleIdToken(idToken);

  if (TEST_MODE) {
    const raw = req.headers["x-kyora-test-actor"] || "";
    if (raw) {
      const [sub, email, name] = String(raw).split("|");
      if (sub && email) return { sub, email, name: name || "", avatar: "" };
    }
  }

  if (!REQUIRE_GOOGLE && legacySub) {
    return { sub: String(legacySub), email: String(legacyEmail || ""), name: String(legacyName || ""), avatar: "" };
  }

  return null;
}

/**
 * Kolom epoch sudah dalam milidetik (lihat `(extract(epoch ...) * 1000)::int8`), dan driver
 * `pg` mengembalikan INT8 sebagai string. Jadi cukup diubah ke Number — JANGAN dibungkus
 * `new Date(...)`: `new Date("1790351234123")` dianggap tanggal tak valid dan menghasilkan
 * NaN, yang lalu terserialisasi menjadi `null`.
 */
const ms = (value) => {
  if (value === null || value === undefined || value === "") return 0;
  const n = Number(value);
  return Number.isFinite(n) ? n : 0;
};

/** Jalankan beberapa query dalam satu transaksi. */
async function withTx(fn) {
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const out = await fn(client);
    await client.query("COMMIT");
    return out;
  } catch (err) {
    await client.query("ROLLBACK").catch(() => {});
    throw err;
  } finally {
    client.release();
  }
}

const USER_COLUMNS = `id, email, name, avatar_url, username, role, tag, is_developer,
                     dev_tag_style, admin_tag_style, avatar_frame, google_avatar,
                     leader_level_rank, leader_donor_rank,
                     (extract(epoch from created_at) * 1000)::int8 AS created_at,
                     (extract(epoch from name_changed_at) * 1000)::int8 AS name_change_available_at`;

const userPayload = (u, role) => [
  u.id, u.email, u.name || "", u.avatar_url || "", u.username || "", role,
];

/**
 * Foto profil: jangan ditimpa foto akun Google setiap kali masuk.
 *
 * Dulu `avatar_url` selalu ditulis dari akun Google pada tiap login, sehingga foto yang
 * diunggah pengguna hilang begitu aplikasi dibuka ulang atau data aplikasi dihapus.
 * Sekarang foto yang tersimpan dipertahankan selama berbeda dari foto Google — artinya
 * pengguna pernah memilih fotonya sendiri.
 *
 * Yang dianggap "foto Google" hanya foto dari ID token. `legacy.avatar` bisa berisi foto
 * yang BARU SAJA dipilih pengguna (lewat PUT /profile), jadi tidak boleh dipakai sebagai
 * pembanding — kalau dipakai, foto baru dianggap "bukan foto Google" dan nilai lama
 * dipertahankan, sehingga perubahan foto seolah dibatalkan.
 */
async function pilihAvatar(me, legacyAvatar, avatarSet) {
  const bawaanGoogle = String(me.avatar || "").trim();
  // Pilihan pengguna sendiri selalu dihormati — termasuk saat ia sengaja mengembalikan
  // foto ke akun Google lewat tombol "hapus foto".
  if (avatarSet) return legacyAvatar || bawaanGoogle;
  const { rows } = await pool.query(
    "SELECT avatar_url FROM users WHERE id = $1",
    [me.sub],
  );
  const lama = String(rows[0]?.avatar_url ?? "").trim();
  if (lama && lama !== bawaanGoogle) return lama;
  return legacyAvatar || bawaanGoogle;
}

/**
 * Simpan / segarkan profil pengguna, tahan terhadap tiga kemungkinan keadaan:
 *
 *   1. subject sudah ada              → perbarui barisnya (jalur normal).
 *   2. subject baru, email sudah ada  → baris lama diadopsi subject baru (id ikut dipindah,
 *      anak-anaknya mengikuti lewat `ON UPDATE CASCADE`).
 *   3. benar-benar baru               → INSERT.
 *
 * Versi pertama hanya memakai `ON CONFLICT (id)`, sehingga kasus 2 meledak dengan
 * `duplicate key ... users_email_key`.
 */
async function upsertUserPg(u) {
  // ── PERAN TIDAK PERNAH DIAMBIL DARI KLIEN ────────────────────────────────────────────────
  // Sebelumnya `role` ikut dibaca dari isi permintaan, jadi siapa pun bisa mengirim
  // {"role":"admin"} lalu menjadi admin. Sekarang hanya dua sumber yang sah: daftar email yang
  // diatur di server, dan peran yang sudah tersimpan di database.
  const previousRole = await withTx(async (c) => {
    const byId = await c.query("SELECT role FROM users WHERE id = $1", [u.id]);
    if (byId.rows[0]) return String(byId.rows[0].role || "");
    const byEmail = await c.query("SELECT role FROM users WHERE email = $1", [u.email]);
    return String(byEmail.rows[0]?.role || "");
  });
  const role = isPrivilegedEmail(u.email)
    ? "admin"
    : previousRole === "admin"
    ? "admin"
    : "member";

  return withTx(async (c) => {
    const byId = await c.query("SELECT id FROM users WHERE id = $1", [u.id]);
    if (byId.rows[0]) {
      const { rows } = await c.query(
        `UPDATE users
            SET email = $2,
                name = CASE WHEN $5 <> '' THEN $5 ELSE COALESCE(NULLIF(username, ''), $3) END,
                avatar_url = $4,
                username = CASE WHEN $5 <> '' THEN $5 ELSE username END,
                role = $6
          WHERE id = $1
      RETURNING ${USER_COLUMNS}`,
        userPayload(u, role),
      );
      return rows[0];
    }

    const byEmail = await c.query("SELECT id FROM users WHERE email = $1", [u.email]);
    if (byEmail.rows[0]) {
      const { rows } = await c.query(
        `UPDATE users
            SET id = $1,
                name = CASE WHEN $5 <> '' THEN $5 ELSE COALESCE(NULLIF(username, ''), $3) END,
                avatar_url = $4,
                username = CASE WHEN $5 <> '' THEN $5 ELSE username END,
                role = $6
          WHERE email = $2
      RETURNING ${USER_COLUMNS}`,
        userPayload(u, role),
      );
      return rows[0];
    }

    const { rows } = await c.query(
      `INSERT INTO users (id, email, name, avatar_url, username, role)
            VALUES ($1, $2, CASE WHEN $5 <> '' THEN $5 ELSE $3 END, $4, $5, $6)
      RETURNING ${USER_COLUMNS}`,
      userPayload(u, role),
    );
    return rows[0];
  });
}

/**
 * Profil disimpan ke Postgres, lalu **disalin ringan** ke Turso (bila aktif) supaya nama/foto
 * pengirim pesan di inbox selalu segar. Penyalinan tidak menahan respons: kegagalan Turso tidak
 * boleh menggagalkan login.
 */
async function upsertUser(u) {
  const row = await upsertUserPg(u);
  if (tursoAktif && row?.id) {
    simpanPenggunaTurso({ ...row, is_developer: isDeveloperRow(row) }).catch(() => {});
  }
  return row;
}

/** Identitas dari token sesi Kyora, atau null bila tidak ada / kedaluwarsa. */
async function identityFromSession(token) {
  const cached = sesiCache.get(token);
  if (cached && cached.expMs > Date.now()) return cached.id;
  try {
    const { rows } = await pool.query(
      "SELECT user_id, email, expires_at FROM sessions WHERE token = $1",
      [token],
    );
    const baris = rows[0];
    if (!baris) return null;
    const sampai = new Date(baris.expires_at).getTime();
    if (!Number.isFinite(sampai) || sampai <= Date.now()) return null;
    const { rows: profil } = await pool.query(
      "SELECT name, avatar_url FROM users WHERE id = $1",
      [baris.user_id],
    );
    const id = {
      sub: baris.user_id,
      email: baris.email || "",
      name: profil[0]?.name || "",
      avatar: profil[0]?.avatar_url || "",
    };
    if (sesiCache.size > 500) sesiCache.clear();
    sesiCache.set(token, { id, expMs: sampai });
    return id;
  } catch {
    return null;
  }
}

/** Pemilik asli selalu punya akses panel; admin lain bila diberi `is_developer`. */
const isDeveloperRow = (r) =>
  OWNER_EMAILS.has(String(r?.email || "").trim().toLowerCase()) || r?.is_developer === true;

/**
 * Batas komentar per episode untuk identitas ini.
 *
 * Premium (masa aktif `premium_until` masih berjalan), admin, dan Developer utama mendapat 15;
 * selain itu 5. Sama persis dengan Edge Function dan aplikasi Android.
 */
async function batasKomentarUntuk(who) {
  return (await akunBerhakPremium(who)) ? BATAS_KOMENTAR_PREMIUM : BATAS_KOMENTAR_GRATIS;
}

/**
 * Apakah identitas ini berhak atas fitur Premium: masa aktif `premium_until` masih berjalan,
 * ATAU admin, ATAU Developer utama. Satu aturan untuk batas komentar dan background profil —
 * sama persis dengan Edge Function dan `KyoraRepo.punyaAksesPremium()` di aplikasi.
 */
async function akunBerhakPremium(who) {
  if (!who) return false;
  if (isPrivilegedEmail(who.email)) return true;
  const { rows } = await pool.query(
    "SELECT role, email, is_developer, premium_until FROM users WHERE id = $1",
    [who.sub],
  );
  const r = rows[0];
  if (!r) return false;
  const premium = r.premium_until ? new Date(r.premium_until).getTime() > Date.now() : false;
  return premium || r.role === "admin" || isDeveloperRow(r);
}

/** Pesan penolakan bila akun non-Premium mencoba memasang/mengubah background profil. */
const PESAN_BACKGROUND_PREMIUM = "Background profil khusus Premium. Buka Premium untuk memasangnya.";

/** Sisa jeda (ms) sebuah kolom `*_changed_at`; 0 berarti boleh diganti sekarang. */
const sisaJedaProfil = (nilai, sekarang = Date.now()) => {
  const at = nilai ? new Date(nilai).getTime() : 0;
  if (!Number.isFinite(at) || at <= 0) return 0;
  return Math.max(0, at + JEDA_GANTI_PROFIL_MS - sekarang);
};

/* ------------------------------------------------------------- kolom jeda ganti profil ---- */

/**
 * Pastikan kolom jeda ganti profil ada di tabel `users`.
 *
 * Migrasi SQL bisa saja belum dijalankan di database (kasus yang benar-benar terjadi: Edit Profil
 * menampilkan galat mentah `column users.avatar_changed_at does not exist`). Backend sekarang
 * menambal sendiri dengan `ADD COLUMN IF NOT EXISTS` — idempotent, aman dijalankan berulang — dan
 * kalau DDL ditolak (mis. peran database tidak punya hak ALTER), kegagalannya hanya dicatat di log
 * agar rute lain tetap jalan.
 */
let kolomProfilSiap = false;
async function pastikanKolomProfil(paksa = false) {
  if (kolomProfilSiap && !paksa) return;
  try {
    await pool.query(
      `ALTER TABLE public.users
         ADD COLUMN IF NOT EXISTS name_changed_at TIMESTAMPTZ,
         ADD COLUMN IF NOT EXISTS avatar_changed_at TIMESTAMPTZ,
         ADD COLUMN IF NOT EXISTS background_changed_at TIMESTAMPTZ`,
    );
    kolomProfilSiap = true;
  } catch (err) {
    console.error("[kyora] gagal menambahkan kolom jeda profil:", err.message);
  }
}

/**
 * Jalankan kueri yang menyentuh kolom jeda profil; bila Postgres bilang kolomnya tidak ada
 * (kode 42703), tambal kolomnya lalu **coba sekali lagi**.
 */
async function denganKolomProfil(fn) {
  try {
    return await fn();
  } catch (err) {
    if (err?.code !== "42703") throw err;
    console.error("[kyora] kolom profil hilang, menambal lalu mengulang:", err.message);
    await pastikanKolomProfil(true);
    return await fn();
  }
}

/** Kalimat jeda: "X jam Y menit" (atau "Y menit" bila kurang dari sejam). */
const teksSisaJeda = (ms) => {
  const jam = Math.floor(ms / 3_600_000);
  const menit = Math.floor((ms % 3_600_000) / 60_000);
  return jam > 0 ? `${jam} jam ${menit} menit` : `${Math.max(1, menit)} menit`;
};

/** Siapa yang boleh membuka panel Developer. */
async function bolehPanel(who) {
  if (OWNER_EMAILS.has(String(who.email).trim().toLowerCase())) return true;
  const { rows } = await pool.query("SELECT email, is_developer FROM users WHERE id = $1", [who.sub]);
  return isDeveloperRow(rows[0]);
}

/* ---------------------------------------------------------------------------------- ban ---- */

/** Cache singkat hasil pemeriksaan ban (20 detik) agar tidak menambah query tiap permintaan. */
const banCache = new Map();
const BAN_CACHE_MS = 20_000;

/** Ban yang sedang berlaku untuk identitas ini, atau null. */
async function activeBan(who) {
  const kunci = who.sub || who.email;
  const tersimpan = banCache.get(kunci);
  if (tersimpan && Date.now() - tersimpan.at < BAN_CACHE_MS) return tersimpan.ban;

  let hasil = null;
  try {
    const { rows } = await pool.query(
      `SELECT user_id, email, name, reason, until_ms, banned_by FROM bans
        WHERE user_id = $1 OR lower(email) = lower($2) LIMIT 1`,
      [who.sub, who.email || ""],
    );
    const baris = rows[0];
    if (baris) {
      const sampai = Number(baris.until_ms || 0);
      if (sampai === 0 || sampai > Date.now()) {
        hasil = {
          user_id: baris.user_id,
          email: baris.email || "",
          name: baris.name || "",
          reason: baris.reason || "",
          until_ms: sampai,
          banned_by: baris.banned_by || "",
        };
      }
    }
  } catch {
    // Tabel belum ada / query gagal → jangan blokir siapa pun.
    hasil = null;
  }
  banCache.set(kunci, { ban: hasil, at: Date.now() });
  return hasil;
}

/** Bersihkan cache setelah daftar pemblokiran diubah, supaya efeknya langsung terasa. */
const lupakanCacheBan = () => banCache.clear();

/* --------------------------------------------------------------------------------- rute ---- */

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, `http://localhost:${PORT}`);
  const path = url.pathname.replace(/\/+$/, "") || "/";
  const method = req.method || "GET";
  const q = url.searchParams;

  // Cek token sederhana. Selalu aktif kalau KYORA_API_TOKEN diisi.
  if (API_TOKEN && req.headers["x-kyora-token"] !== API_TOKEN) {
    return fail(res, 401, "Token tidak valid");
  }

  // Penegakan pemblokiran, terpusat supaya semua rute ikut terlindungi. Rute /ban-status
  // dikecualikan karena itulah yang dipakai aplikasi untuk menampilkan alasannya.
  if (path !== "/ban-status") {
    const siapa = await identify(req, null, null, null);
    if (siapa) {
      const ban = await activeBan(siapa);
      if (ban) {
        return json(res, 403, {
          error: "Akun ini diblokir",
          banned: true,
          reason: ban.reason,
          until_ms: ban.until_ms,
          banned_by: ban.banned_by,
        });
      }
    }
  }

  try {
    /* ------------------------------------------------------------------------ health ---- */
    if (path === "/health") {
      const { rows } = await pool.query("SELECT now() AS now");
      return json(res, 200, { data: { ok: true, now: rows[0].now } });
    }

    /* ----------------------------------------------------------------------- profil ---- */
    /**
     * Identitas yang sedang masuk menurut server.
     *
     * Aplikasi memakai ini untuk menyamakan salinan lokal dengan server — termasuk tag, status
     * Developer, gaya pita, dan bingkai foto. Tanpa endpoint ini, status Developer/admin bisa
     * tampak "hilang" setelah login walau database sudah benar.
     */
    if (path === "/me" && method === "GET") {
      const me = await identify(req, null, null, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      const { rows } = await pool.query(
        `SELECT ${USER_COLUMNS} FROM users WHERE id = $1`,
        [me.sub],
      );
      const row = rows[0];
      if (!row) return json(res, 200, { data: null });
      row.role = resolveRole(row.email, row.role);
      row.is_developer = isDeveloperRow(row);
      return json(res, 200, { data: row });
    }

    if (path === "/profile" && method === "GET") {
      const sub = q.get("sub") || "";
      if (!sub) return fail(res, 400, "Parameter sub wajib");
      const { rows } = await pool.query(
        `SELECT ${USER_COLUMNS} FROM users WHERE id = $1`,
        [sub],
      );
      if (!rows[0]) return json(res, 200, { data: null });
      const row = rows[0];
      // Privasi: email hanya dikirim bila peminta melihat akunnya sendiri atau ia Developer.
      // Dulu endpoint ini membagikan email siapa pun tanpa perlu login.
      const peminta = await identify(req, null, null, null);
      const sendiri = peminta && peminta.sub === String(row.id);
      const berwewenang = await berwewenangAdmin(peminta);
      if (!sendiri && !berwewenang) row.email = "";
      row.role = resolveRole(row.email, row.role);
      row.is_developer = isDeveloperRow(row);
      return json(res, 200, { data: row });
    }

    if (path === "/profile" && method === "PUT") {
      const b = await readBody(req);
      // `id` dan `email` diambil dari ID token, bukan dari isi permintaan.
      const me = await identify(req, b.id || b.sub, b.email, b.name);
      if (!me) return fail(res, 401, "Login Google diperlukan");

      // Jeda ganti profil: nama, foto, dan background masing-masing **sekali per 24 jam**
      // per kolom. Hanya kolom yang benar-benar berubah yang memakai jatah — mengirim ulang
      // nilai yang sama (mis. aplikasi menyinkronkan profil) tidak dihitung.
      const namaDiminta = String(b.username || "").trim();
      // Kolom jeda mungkin belum ada bila migrasi belum dijalankan — pastikan dulu, dan
      // ulangi sekali kalau Postgres tetap menjawab 42703.
      await pastikanKolomProfil();
      const { rows: sekarang } = await denganKolomProfil(() =>
        pool.query(
          `SELECT username, name_changed_at, avatar_url, avatar_changed_at,
                  background_url, background_changed_at
             FROM users WHERE id = $1`,
          [me.sub],
        ),
      );
      const lama = sekarang[0] || {};
      // Background profil khusus Premium/admin/Developer. Diperiksa SEBELUM jeda 24 jam
      // dicatat supaya penolakan tidak menghabiskan jatah. Menghapus (URL kosong) tetap boleh
      // supaya akun yang Premium-nya habis bisa membersihkan banner lamanya.
      const berhakBg = b.background_url !== undefined ? await akunBerhakPremium(me) : true;
      if (b.background_url !== undefined && String(b.background_url ?? "") !== "" &&
          String(b.background_url) !== String(lama.background_url || "") && !berhakBg) {
        return fail(res, 403, PESAN_BACKGROUND_PREMIUM);
      }
      const namaSekarang = String(lama.username || "");
      if (namaDiminta && namaDiminta !== namaSekarang) {
        const sisa = sisaJedaProfil(lama.name_changed_at);
        if (sisa > 0) {
          return fail(
            res,
            429,
            `Nama hanya bisa diganti 1× per 24 jam. Coba lagi dalam ${teksSisaJeda(sisa)}.`,
          );
        }
        await denganKolomProfil(() =>
          pool.query("UPDATE users SET name_changed_at = now() WHERE id = $1", [me.sub]),
        );
      }

      // Foto profil: pakai yang tersimpan di server, bukan foto Google dari token —
      // kalau tidak, foto yang sudah diunggah pengguna hilang tiap kali login ulang.
      const avatarBaru = await pilihAvatar(me, b.avatar_url, b.avatar_set === true);
      const avatarBerubah = String(avatarBaru || "") !== String(lama.avatar_url || "");
      if (avatarBerubah) {
        const sisa = sisaJedaProfil(lama.avatar_changed_at);
        if (sisa > 0) {
          return fail(
            res,
            429,
            `Foto profil hanya bisa diganti 1× per 24 jam. Coba lagi dalam ${teksSisaJeda(sisa)}.`,
          );
        }
        await denganKolomProfil(() =>
          pool.query("UPDATE users SET avatar_changed_at = now() WHERE id = $1", [me.sub]),
        );
      }

      const backgroundBaru = b.background_url !== undefined
        ? String(b.background_url ?? "")
        : undefined;
      const backgroundBerubah = backgroundBaru !== undefined &&
        backgroundBaru !== String(lama.background_url || "");
      if (backgroundBerubah && backgroundBaru === "" && !berhakBg) {
        // Akun tanpa hak yang menghapus background lamanya: tanpa jeda 24 jam, dan tidak
        // memulai jeda baru (background itu tidak seharusnya ada).
        await denganKolomProfil(() =>
          pool.query("UPDATE users SET background_url = '' WHERE id = $1", [me.sub]),
        );
      } else if (backgroundBerubah) {
        const sisa = sisaJedaProfil(lama.background_changed_at);
        if (sisa > 0) {
          return fail(
            res,
            429,
            `Background hanya bisa diganti 1× per 24 jam. Coba lagi dalam ${teksSisaJeda(sisa)}.`,
          );
        }
        await denganKolomProfil(() =>
          pool.query(
            "UPDATE users SET background_url = $2, background_changed_at = now() WHERE id = $1",
            [me.sub, backgroundBaru],
          ),
        );
      }

      const row = await upsertUser({
        id: me.sub,
        email: me.email,
        name: b.name || me.name,
        avatar_url: avatarBaru,
        username: b.username,
      });
      return json(res, 200, { data: row });
    }

    /* --------------------------------------------------------------------- bookmark ---- */
    if (path === "/bookmarks" && method === "GET") {
      const me = await identify(req, q.get("sub"), null, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      const sub = me.sub;
      const { rows } = await pool.query(
        `SELECT anime_slug AS slug, title, poster, type, quality, status, score,
                episode, total_episodes, episode_slug, source
           FROM bookmarks WHERE user_id = $1 ORDER BY created_at DESC`,
        [sub],
      );
      return json(res, 200, { data: rows });
    }

    if (path === "/bookmarks" && method === "POST") {
      const b = await readBody(req);
      const a = b.anime || {};
      const me = await identify(req, b.sub, b.email, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      if (!a.slug) return fail(res, 400, "anime.slug wajib");
      await pool.query(
        `INSERT INTO bookmarks (user_id, anime_slug, title, poster, type, quality, status,
                                score, episode, total_episodes, episode_slug, source)
              VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12)
         ON CONFLICT (user_id, anime_slug) DO NOTHING`,
        [
          me.sub, a.slug, a.title || "", a.poster || "", a.type || "", a.quality || "",
          a.status || "", a.score || "", a.episode || "", a.total_episodes || "",
          a.episode_slug || "", a.source || "",
        ],
      );
      return json(res, 200, { data: { ok: true } });
    }

    if (path === "/bookmarks" && method === "DELETE") {
      const b = await readBody(req);
      const me = await identify(req, b.sub, b.email, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      if (!b.slug) return fail(res, 400, "slug wajib");
      await pool.query("DELETE FROM bookmarks WHERE user_id = $1 AND anime_slug = $2", [me.sub, b.slug]);
      return json(res, 200, { data: { ok: true } });
    }

    /* ---------------------------------------------------------------------- riwayat ---- */
    if (path === "/history" && method === "GET") {
      const me = await identify(req, q.get("sub"), null, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      const sub = me.sub;
      const limit = Math.min(Number(q.get("limit") || 200) || 200, 500);
      const { rows } = await pool.query(
        `SELECT episode_slug, anime_slug, anime_title, episode_title, poster,
                position_ms::float8 AS position_ms, duration_ms::float8 AS duration_ms,
                (extract(epoch from updated_at) * 1000)::int8 AS updated_at
           FROM history WHERE user_id = $1
          ORDER BY updated_at DESC LIMIT $2`,
        [sub, limit],
      );
      return json(res, 200, { data: rows });
    }

    if (path === "/history" && method === "POST") {
      const b = await readBody(req);
      const e = b.entry || {};
      const me = await identify(req, b.sub, b.email, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      if (!e.episode_slug) return fail(res, 400, "entry.episode_slug wajib");
      await pool.query(
        `INSERT INTO history (user_id, episode_slug, anime_slug, anime_title, episode_title,
                              poster, position_ms, duration_ms, updated_at)
              VALUES ($1,$2,$3,$4,$5,$6,$7,$8, to_timestamp($9/1000.0))
         ON CONFLICT (user_id, episode_slug) DO UPDATE
                 SET position_ms = excluded.position_ms,
                     duration_ms = excluded.duration_ms,
                     updated_at = excluded.updated_at`,
        [
          me.sub, e.episode_slug, e.anime_slug || "", e.anime_title || "", e.episode_title || "",
          e.poster || "", e.position_ms || 0, e.duration_ms || 0,
          e.updated_at || Date.now(),
        ],
      );
      return json(res, 200, { data: { ok: true } });
    }

    if (path === "/history" && method === "DELETE") {
      const b = await readBody(req);
      const me = await identify(req, b.sub, b.email, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      await pool.query("DELETE FROM history WHERE user_id = $1", [me.sub]);
      return json(res, 200, { data: { ok: true } });
    }

    /* --------------------------------------------------------------------- komentar ---- */
    if (path === "/comments" && method === "GET") {
      const episode = q.get("episode") || "";
      if (!episode) return fail(res, 400, "Parameter episode wajib");
      const { rows } = await pool.query(
        // `::text`, bukan `::string` — `string` adalah alias khusus Supabase dan tidak ada
        // di PostgreSQL (Supabase). Cast tetap perlu supaya UUID datang sebagai teks biasa.
        `SELECT c.id, c.episode_slug, c.anime_slug, c.parent_id::text AS parent_id, c.body,
                (extract(epoch from c.created_at) * 1000)::int8 AS created_at,
                (extract(epoch from c.updated_at) * 1000)::int8 AS updated_at,
                COALESCE(u.id, '')          AS author_id,
                COALESCE(NULLIF(u.username, ''), u.name, 'Pengguna') AS author_name,
                COALESCE(u.avatar_url, '')  AS author_avatar,
                COALESCE(u.role, 'member')  AS author_role,
                COALESCE(u.email, '')       AS author_email
           FROM episode_comments c
           LEFT JOIN users u ON u.id = c.user_id
          WHERE c.episode_slug = $1
          ORDER BY c.created_at ASC`,
        [episode],
      );

      const toComment = (r) => ({
        id: r.id,
        episode_slug: r.episode_slug,
        anime_slug: r.anime_slug,
        parent_id: r.parent_id,
        body: r.body,
        created_at: ms(r.created_at),
        updated_at: ms(r.updated_at),
        author: {
          id: r.author_id,
          name: r.author_name,
          avatar_url: r.author_avatar,
          // Email dipakai HANYA untuk menentukan peran di sini — tidak pernah ikut keluar di
          // respons publik (objek author di bawah tidak memuat email).
          role: resolveRole(r.author_email, r.author_role),
        },
        replies: [],
      });

      const byId = new Map();
      const roots = [];
      for (const r of rows) byId.set(r.id, toComment(r));
      for (const r of rows) {
        const node = byId.get(r.id);
        const parent = r.parent_id ? byId.get(r.parent_id) : null;
        if (parent) parent.replies.push(node);
        else roots.push(node);
      }
      return json(res, 200, { data: roots });
    }

    if (path === "/comments" && method === "POST") {
      const b = await readBody(req);
      const author = b.author || {};
      const body = String(b.body || "").trim();
      if (!b.episode_slug || !body) return fail(res, 400, "episode_slug dan body wajib");
      if (body.length > 2000) return fail(res, 400, "Komentar terlalu panjang (maks 2000)");

      // Penulis ditentukan ID token, bukan `author.id` kiriman klien.
      const me = await identify(req, author.id, author.email, author.name);
      if (!me) return fail(res, 401, "Login Google diperlukan");

      // Batas komentar per episode (5 biasa / 15 Premium-admin-Developer). Dihitung dari
      // komentar milik sendiri di episode yang sama — termasuk balasan.
      const batasKomentar = await batasKomentarUntuk(me);
      const { rows: jumlahKomentar } = await pool.query(
        "SELECT count(*)::int AS n FROM episode_comments WHERE user_id = $1 AND episode_slug = $2",
        [me.sub, b.episode_slug],
      );
      if ((jumlahKomentar[0]?.n || 0) >= batasKomentar) {
        return fail(
          res,
          429,
          `Batas ${batasKomentar} komentar per episode. Premium: ${BATAS_KOMENTAR_PREMIUM} komentar.`,
        );
      }

      // Jeda antar komentar — dijaga di server supaya tidak bisa dilewati dengan mengubah APK.
      const { rows: terakhir } = await pool.query(
        "SELECT created_at FROM episode_comments WHERE user_id = $1 ORDER BY created_at DESC LIMIT 1",
        [me.sub],
      );
      if (terakhir[0]) {
        const selisih = (Date.now() - ms(terakhir[0].created_at)) / 1000;
        if (selisih < JEDA_KOMENTAR_DETIK) {
          const sisa = Math.ceil(JEDA_KOMENTAR_DETIK - selisih);
          return fail(res, 429, `Sabar ya — beri jeda ${sisa} detik sebelum mengirim komentar lagi.`);
        }
      }

      // Kata kasar ditolak, bukan disensor — supaya jelas dan tidak terkesan dibiarkan.
      if (cariKataKasar(body)) {
        return fail(res, 400, "Komentar memuat kata yang tidak boleh dipakai. Tolong tulis dengan cara lain.");
      }

      // Pastikan penulis ada di tabel users (komentar pertama sebelum sinkron profil).
      const saved = await upsertUser({
        id: me.sub,
        email: me.email,
        name: author.name || me.name,
        avatar_url: author.avatar_url || me.avatar,
      });
      const role = resolveRole(me.email, saved?.role);

      const parentId = b.parent_id ? String(b.parent_id) : null;
      const { rows } = await pool.query(
        `INSERT INTO episode_comments (episode_slug, anime_slug, user_id, parent_id, body)
              VALUES ($1,$2,$3,$4,$5)
           RETURNING id, episode_slug, anime_slug, parent_id::text AS parent_id, body,
                     (extract(epoch from created_at) * 1000)::int8 AS created_at,
                     (extract(epoch from updated_at) * 1000)::int8 AS updated_at`,
        [b.episode_slug, b.anime_slug || "", me.sub, parentId, body],
      );
      const r = rows[0];

      // Catatan (perbaikan #3): notifikasi "komentarmu dibalas" TIDAK lagi disimpan ke tabel
      // `inbox`. Isinya cuma memberi tahu, jadi sekarang disimpan di perangkat oleh aplikasi
      // (`NotifikasiLokal` di sisi Android) — server cukup mengirim push `jenis: "komentar"`.
      // Baris `kind = 'reply'` yang lama tidak dihapus, hanya tidak ditambah lagi.
      //
      // Tabel `inbox` tetap dipakai untuk pesan yang benar-benar perlu dibalas: percakapan
      // pribadi (`kind = 'chat'`) dan masukan pengguna (`kind = 'feedback'`).

      return json(res, 200, {
        data: {
          ...r,
          created_at: ms(r.created_at),
          updated_at: ms(r.updated_at),
          author: {
            id: me.sub,
            name: saved?.name || "Pengguna",
            avatar_url: saved?.avatar_url || "",
            role,
          },
          replies: [],
        },
      });
    }

    if (path === "/comments" && method === "DELETE") {
      const b = await readBody(req);
      if (!b.id) return fail(res, 400, "id wajib");

      // Pemilik komentar boleh menghapus miliknya; admin boleh menghapus apa pun.
      // PENTING: yang diperiksa perannya adalah **yang menghapus**, dan identitasnya datang
      // dari ID token — bukan dari `b.sub` kiriman klien.
      const me = await identify(req, b.sub, b.email, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      const { rows: commentRows } = await pool.query(
        "SELECT user_id FROM episode_comments WHERE id = $1",
        [b.id],
      );
      if (!commentRows[0]) return fail(res, 404, "Komentar tidak ditemukan");

      const { rows: actorRows } = await pool.query(
        "SELECT COALESCE(role, 'member') AS role FROM users WHERE id = $1",
        [me.sub],
      );
      const isOwner = commentRows[0].user_id === me.sub;
      const isAdmin = isPrivilegedEmail(me.email) || actorRows[0]?.role === "admin";
      if (!isOwner && !isAdmin) return fail(res, 403, "Tidak boleh menghapus komentar ini");

      await pool.query("DELETE FROM episode_comments WHERE id = $1", [b.id]);
      return json(res, 200, { data: { ok: true } });
    }

    /* ---------------------------------------------------------------------------- sesi ---- */

    if (path === "/session" && method === "POST") {
      const idToken = req.headers["x-google-id-token"] || "";
      const dariToken = idToken
        ? await verifyGoogleIdToken(idToken)
        : (TEST_MODE ? await identify(req, null, null, null) : null);
      if (!dariToken) return fail(res, 401, "ID token Google tidak sah atau sudah kedaluwarsa");

      const token = (crypto.randomUUID() + crypto.randomUUID()).replace(/-/g, "");
      const expires = SESI_TAK_KEDALUWARSA;
      await pool.query(
        "INSERT INTO sessions (token, user_id, email, expires_at) VALUES ($1,$2,$3,$4)",
        [token, dariToken.sub, String(dariToken.email).toLowerCase(), expires],
      );
      // Sesi perangkat lain TIDAK dihapus: login di HP kedua tidak boleh mengeluarkan HP pertama.
      return json(res, 200, { data: { token, expires_at: expires.getTime() } });
    }

    if (path === "/session" && method === "DELETE") {
      const sesi = req.headers["x-kyora-session"] || "";
      if (sesi) {
        await pool.query("DELETE FROM sessions WHERE token = $1", [sesi]);
        sesiCache.delete(sesi);
      }
      return json(res, 200, { data: { ok: true } });
    }

    /* ------------------------------------------------------------------------------- ban ---- */

    if (path === "/ban-status" && method === "GET") {
      const who = await identify(req, q.get("sub"), q.get("email"), null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      const ban = await activeBan(who);
      return json(res, 200, {
        data: ban
          ? { banned: true, reason: ban.reason, until_ms: ban.until_ms, banned_by: ban.banned_by }
          : { banned: false, reason: "", until_ms: 0, banned_by: "" },
      });
    }

    if (path === "/bans" && method === "GET") {
      const who = await identify(req, q.get("sub"), q.get("email"), null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      if (!(await bolehPanel(who))) {
        return fail(res, 403, "Hanya Developer yang boleh melihat daftar pemblokiran");
      }
      const { rows } = await pool.query("SELECT * FROM bans ORDER BY created_at DESC LIMIT 500");
      return json(res, 200, {
        data: rows.map((r) => ({
          user_id: r.user_id,
          email: r.email || "",
          name: r.name || "",
          reason: r.reason || "",
          until_ms: Number(r.until_ms || 0),
          banned_by: r.banned_by || "",
          created_at: ms(new Date(r.created_at).getTime()),
          active: Number(r.until_ms || 0) === 0 || Number(r.until_ms || 0) > Date.now(),
        })),
      });
    }

    if (path === "/bans" && method === "POST") {
      const b = await readBody(req);
      const who = await identify(req, b.sub, b.email, null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      if (!(await bolehPanel(who))) {
        return fail(res, 403, "Hanya Developer yang boleh memblokir pengguna");
      }
      const userId = String(b.user_id || "").trim();
      const reason = String(b.reason || "").trim();
      if (!userId) return fail(res, 400, "user_id wajib");
      if (!reason) return fail(res, 400, "Alasan pemblokiran wajib diisi");

      const { rows: target } = await pool.query(
        "SELECT id, email, name FROM users WHERE id = $1",
        [userId],
      );
      if (!target[0]) return fail(res, 404, "Pengguna tidak ditemukan");

      const until = Number(b.until_ms || 0) || 0;
      await pool.query(
        `INSERT INTO bans (user_id, email, name, reason, until_ms, banned_by)
              VALUES ($1,$2,$3,$4,$5,$6)
         ON CONFLICT (user_id) DO UPDATE
                 SET email = excluded.email, name = excluded.name, reason = excluded.reason,
                     until_ms = excluded.until_ms, banned_by = excluded.banned_by`,
        [userId, String(target[0].email || "").toLowerCase(), target[0].name || "", reason, until, who.email],
      );
      lupakanCacheBan();
      return json(res, 200, { data: { ok: true, user_id: userId, until_ms: until, reason } });
    }

    if (path === "/bans" && method === "DELETE") {
      const b = await readBody(req);
      const who = await identify(req, b.sub, b.email, null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      if (!(await bolehPanel(who))) {
        return fail(res, 403, "Hanya Developer yang boleh mencabut pemblokiran");
      }
      const userId = String(b.user_id || "").trim();
      if (!userId) return fail(res, 400, "user_id wajib");
      await pool.query("DELETE FROM bans WHERE user_id = $1", [userId]);
      lupakanCacheBan();
      return json(res, 200, { data: { ok: true, user_id: userId } });
    }

    /* --------------------------------------------------------------------------- pengguna ---- */
    if (path === "/users" && method === "GET") {
      const who = await identify(req, q.get("sub"), q.get("email"), null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      if (!(await bolehPanel(who))) {
        return fail(res, 403, "Hanya Developer yang boleh melihat daftar pengguna");
      }
      const cari = String(q.get("q") || "").trim().toLowerCase();
      const { rows } = await pool.query(
        "SELECT id, email, name, avatar_url, role, tag, is_developer FROM users ORDER BY created_at DESC LIMIT 500",
      );
      const daftar = rows
        .map((r) => ({
          id: r.id,
          email: r.email || "",
          name: r.name || String(r.email || "").split("@")[0],
          avatar_url: r.avatar_url || "",
          role: resolveRole(r.email, r.role),
          is_owner: OWNER_EMAILS.has(String(r.email || "").trim().toLowerCase()),
          tag: r.tag || "",
          is_developer: isDeveloperRow(r),
        }))
        .filter((u) => !cari || u.name.toLowerCase().includes(cari) || u.email.toLowerCase().includes(cari));
      return json(res, 200, { data: daftar });
    }

    /* ------------------------------------------------------------------------ kotak masuk ---- */

    const mapInbox = (r) => ({
      id: r.id,
      kind: r.kind || "system",
      title: r.title || "",
      body: r.body || "",
      ref_id: r.ref_id || "",
      ref_slug: r.ref_slug || "",
      from_id: r.from_id || "",
      from_name: r.from_name || "",
      from_avatar: r.from_avatar || "",
      reply_id: r.reply_id || "",
      reply_preview: r.reply_preview || "",
      from_role: r.from_role || "",
      from_email: r.from_email || "",
      from_tag: r.from_tag || "",
      is_read: !!r.is_read,
      created_at: ms(r.created_at),
    });

    /** Sub pemilik pertama yang punya baris di `users` — tujuan chat dari pengguna biasa. */
    async function ownerIdentity() {
      const { rows } = await pool.query(
        "SELECT id, name, avatar_url, email FROM users WHERE role = 'admin' ORDER BY created_at ASC LIMIT 50",
      );
      for (const r of rows) {
        if (OWNER_EMAILS.has(String(r.email || "").trim().toLowerCase())) {
          return { sub: r.id, name: r.name || "Gxyenn", avatar: r.avatar_url || "" };
        }
      }
      return null;
    }

    /** Kunci percakapan: pasangan id terurut, jadi kedua arah memakai kunci yang sama. */
    const threadKey = (a, b) => (a < b ? `${a}|${b}` : `${b}|${a}`);

    if (path === "/inbox" && method === "GET") {
      const me = await identify(req, q.get("sub"), q.get("email"), null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      const limit = Math.min(Number(q.get("limit") || 100) || 100, 200);
      // Turso (bila dikonfigurasi): inbox dibaca dari libSQL. Bentuk JSON-nya sama persis,
      // jadi aplikasi tidak tahu backend mana yang dipakai.
      if (tursoAktif) {
        const { items, unread } = await inboxDaftarTurso(me.sub, limit);
        return json(res, 200, { data: { items: items.map(mapInbox), unread } });
      }
      // Nama & foto pengirim diambil dari tabel pengguna (salinan di baris pesan bisa basi).
      const { rows } = await pool.query(
        `SELECT i.*,
                COALESCE(NULLIF(u.name, ''), u.email, i.from_name) AS nama_asli,
                COALESCE(NULLIF(u.avatar_url, ''), i.from_avatar)   AS avatar_asli,
                COALESCE(u.role, i.from_role)                        AS peran_asli,
                COALESCE(u.email, '')                                AS email_asli,
                COALESCE(u.tag, '')                                  AS tag_asli
           FROM inbox i LEFT JOIN users u ON u.id = i.from_id
          WHERE i.user_id = $1 ORDER BY i.created_at DESC LIMIT $2`,
        [me.sub, limit],
      );
      for (const r of rows) {
        r.from_name = r.nama_asli || r.from_name;
        r.from_avatar = r.avatar_asli || "";
        r.from_role = r.peran_asli || r.from_role;
        r.from_email = r.email_asli;
        r.from_tag = r.tag_asli;
      }
      const { rows: belum } = await pool.query(
        "SELECT count(*)::int AS n FROM inbox WHERE user_id = $1 AND is_read = false",
        [me.sub],
      );
      return json(res, 200, { data: { items: rows.map(mapInbox), unread: belum[0].n } });
    }

    if (path === "/inbox/thread" && method === "GET") {
      const me = await identify(req, q.get("sub"), q.get("email"), null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      const lawan = String(q.get("with") || "");
      if (!lawan) return fail(res, 400, "Parameter with wajib");
      if (tursoAktif) {
        const rows = await inboxThreadTurso(threadKey(me.sub, lawan));
        return json(res, 200, { data: rows.map(mapInbox) });
      }
      const { rows } = await pool.query(
        `SELECT i.*,
                COALESCE(NULLIF(u.name, ''), u.email, i.from_name) AS nama_asli,
                COALESCE(NULLIF(u.avatar_url, ''), i.from_avatar)   AS avatar_asli,
                COALESCE(u.role, i.from_role)                        AS peran_asli,
                COALESCE(u.email, '')                                AS email_asli,
                COALESCE(u.tag, '')                                  AS tag_asli
           FROM inbox i LEFT JOIN users u ON u.id = i.from_id
          WHERE i.thread_key = $1 ORDER BY i.created_at ASC LIMIT 200`,
        [threadKey(me.sub, lawan)],
      );
      for (const r of rows) {
        r.from_name = r.nama_asli || r.from_name;
        r.from_avatar = r.avatar_asli || "";
        r.from_role = r.peran_asli || r.from_role;
        r.from_email = r.email_asli;
        r.from_tag = r.tag_asli;
      }
      return json(res, 200, { data: rows.map(mapInbox) });
    }

    if (path === "/inbox/threads" && method === "GET") {
      const me = await identify(req, q.get("sub"), q.get("email"), null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      if (!OWNER_EMAILS.has(String(me.email).trim().toLowerCase())) {
        return fail(res, 403, "Hanya Developer yang boleh melihat daftar percakapan");
      }
      // Hanya percakapan yang melibatkan pemilik — jangan sampai obrolan antar pengguna lain
      // ikut terlihat di panel pemilik. Termasuk feedback (kind='feedback').
      if (tursoAktif) {
        const rows = await inboxThreadsPemilikTurso(me.sub);
        const peta = new Map();
        for (const r of rows) {
          const lawan = String(r.from_id && r.from_id !== me.sub ? r.from_id : r.user_id);
          if (!lawan || lawan === me.sub) continue;
          const ada = peta.get(lawan);
          if (!ada) {
            peta.set(lawan, {
              id: lawan,
              name: r.nama_lawan || "Pengguna",
              avatar_url: r.avatar_lawan || "",
              email: r.email_lawan || "",
              role: resolveRole(r.email_lawan, r.peran_lawan),
              tag: r.tag_lawan || "",
              last: r.body || "",
              last_at: ms(r.created_at),
              unread: r.user_id === me.sub && !r.is_read ? 1 : 0,
            });
          } else if (r.user_id === me.sub && !r.is_read) {
            ada.unread += 1;
          }
        }
        return json(res, 200, { data: [...peta.values()].sort((a, b) => b.last_at - a.last_at) });
      }
      const { rows } = await pool.query(
        `SELECT i.user_id, i.from_id, i.body, i.created_at, i.is_read, i.kind,
                COALESCE(NULLIF(u.name, ''), u.email) AS nama_lawan,
                COALESCE(u.avatar_url, '')            AS avatar_lawan,
                COALESCE(u.email, '')                 AS email_lawan,
                COALESCE(u.role, 'member')            AS peran_lawan,
                COALESCE(u.tag, '')                   AS tag_lawan
           FROM inbox i
           LEFT JOIN users u ON u.id = CASE WHEN i.from_id <> $1 THEN i.from_id ELSE i.user_id END
          WHERE i.kind IN ('chat', 'feedback') AND (i.user_id = $1 OR i.from_id = $1)
          ORDER BY i.created_at DESC LIMIT 500`,
        [me.sub],
      );
      const peta = new Map();
      for (const r of rows) {
        const lawan = String(r.from_id && r.from_id !== me.sub ? r.from_id : r.user_id);
        if (!lawan || lawan === me.sub) continue;
        const ada = peta.get(lawan);
        if (!ada) {
          peta.set(lawan, {
            id: lawan,
            name: r.nama_lawan || "Pengguna",
            avatar_url: r.avatar_lawan || "",
            email: r.email_lawan || "",
            role: resolveRole(r.email_lawan, r.peran_lawan),
            tag: r.tag_lawan || "",
            last: r.body || "",
            last_at: ms(r.created_at),
            unread: r.user_id === me.sub && !r.is_read ? 1 : 0,
          });
        } else if (r.user_id === me.sub && !r.is_read) {
          ada.unread += 1;
        }
      }
      return json(res, 200, { data: [...peta.values()].sort((a, b) => b.last_at - a.last_at) });
    }

    if (path === "/inbox/read" && method === "POST") {
      const b = await readBody(req);
      const me = await identify(req, b.sub, b.email, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      if (tursoAktif) {
        const ids = Array.isArray(b.ids) ? b.ids.map(String) : [];
        await inboxTandaiBacaTurso(me.sub, b.all ? null : ids);
        return json(res, 200, { data: { ok: true } });
      }
      if (b.all) {
        await pool.query("UPDATE inbox SET is_read = true WHERE user_id = $1 AND is_read = false", [me.sub]);
      } else {
        const ids = Array.isArray(b.ids) ? b.ids.map(String) : [];
        if (ids.length) {
          await pool.query(
            "UPDATE inbox SET is_read = true WHERE user_id = $1 AND id = ANY($2::uuid[])",
            [me.sub, ids],
          );
        }
      }
      return json(res, 200, { data: { ok: true } });
    }

    if (path === "/inbox" && method === "DELETE") {
      const b = await readBody(req);
      const me = await identify(req, b.sub, b.email, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      if (!b.id) return fail(res, 400, "id wajib");
      const milikPemilik = OWNER_EMAILS.has(String(me.email).trim().toLowerCase());
      if (tursoAktif) {
        await inboxHapusTurso(me.sub, b.id, milikPemilik);
        return json(res, 200, { data: { ok: true } });
      }
      await pool.query(
        milikPemilik
          ? "DELETE FROM inbox WHERE id = $1"
          : "DELETE FROM inbox WHERE id = $1 AND user_id = $2",
        milikPemilik ? [b.id] : [b.id, me.sub],
      );
      return json(res, 200, { data: { ok: true } });
    }

    if (path === "/inbox/peer" && method === "GET") {
      const me = await identify(req, q.get("sub"), q.get("email"), null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      const id = String(q.get("id") || "");
      if (!id) return fail(res, 400, "Parameter id wajib");
      if (tursoAktif) {
        const r = await penggunaTurso(id);
        if (!r) return fail(res, 404, "Pengguna tidak ditemukan");
        return json(res, 200, {
          data: {
            id: r.id,
            email: r.email || "",
            name: r.name || r.email || "Pengguna",
            avatar_url: r.avatar_url || "",
            role: resolveRole(r.email, r.role),
            tag: r.tag || "",
          },
        });
      }
      const { rows } = await pool.query(
        "SELECT id, email, name, avatar_url, role, tag FROM users WHERE id = $1",
        [id],
      );
      if (!rows[0]) return fail(res, 404, "Pengguna tidak ditemukan");
      return json(res, 200, {
        data: {
          id: rows[0].id,
          email: rows[0].email || "",
          name: rows[0].name || rows[0].email || "Pengguna",
          avatar_url: rows[0].avatar_url || "",
          role: resolveRole(rows[0].email, rows[0].role),
          tag: rows[0].tag || "",
        },
      });
    }

    /** Hapus seluruh percakapan dengan seseorang (hilang di kedua sisi). */
    if (path === "/inbox/thread" && method === "DELETE") {
      const b = await readBody(req);
      const me = await identify(req, b.sub, b.email, null);
      if (!me) return fail(res, 401, "Login Google diperlukan");
      const lawan = String(b.with || "");
      if (!lawan) return fail(res, 400, "Parameter with wajib");
      if (tursoAktif) {
        await inboxHapusThreadTurso(threadKey(me.sub, lawan));
        return json(res, 200, { data: { ok: true, with: lawan } });
      }
      await pool.query("DELETE FROM inbox WHERE thread_key = $1", [threadKey(me.sub, lawan)]);
      return json(res, 200, { data: { ok: true, with: lawan } });
    }

    if (path === "/inbox/chat" && method === "POST") {
      const b = await readBody(req);
      const me = await identify(req, b.sub, b.email, b.name);
      if (!me) return fail(res, 401, "Login Google diperlukan");

      const text = String(b.body || "").trim();
      if (!text) return fail(res, 400, "Pesan tidak boleh kosong");
      const batas = text.startsWith("http") ? 2000 : 1000;
      if (text.length > batas) return fail(res, 400, `Pesan terlalu panjang (maks ${batas})`);

      // Jeda anti-spam (ditegakkan server).
      const waktuTerakhirChat = tursoAktif
        ? await chatTerakhirTurso(me.sub)
        : (await pool.query(
          "SELECT created_at FROM inbox WHERE from_id = $1 AND kind = 'chat' ORDER BY created_at DESC LIMIT 1",
          [me.sub],
        )).rows[0]?.created_at;
      if (waktuTerakhirChat) {
        const sisa = JEDA_CHAT_DETIK - (Date.now() - ms(waktuTerakhirChat)) / 1000;
        if (sisa > 0) {
          return fail(res, 429, `Sabar ya — tunggu ${Math.ceil(sisa)} detik sebelum mengirim pesan lagi.`);
        }
      }

      const akuPemilik = OWNER_EMAILS.has(String(me.email).trim().toLowerCase());
      let kepada = String(b.to || "");
      if (akuPemilik) {
        if (!kepada) return fail(res, 400, "Parameter to wajib untuk pemilik");
      } else {
        const pemilik = await ownerIdentity();
        if (!pemilik) return fail(res, 503, "Pemilik aplikasi belum dikenal server");
        kepada = pemilik.sub;
      }
      if (kepada === me.sub) return fail(res, 400, "Tidak bisa mengirim pesan ke diri sendiri");

      const aku = tursoAktif
        ? await penggunaTurso(me.sub)
        : (await pool.query("SELECT name, avatar_url, role FROM users WHERE id = $1", [me.sub])).rows[0];
      if (tursoAktif) {
        await inboxTulisTurso({
          user_id: kepada,
          kind: "chat",
          thread_key: threadKey(me.sub, kepada),
          title: aku?.name || "Pesan",
          body: text,
          from_id: me.sub,
          from_name: aku?.name || "Pengguna",
          from_avatar: aku?.avatar_url || "",
          reply_id: String(b.reply_id || ""),
          reply_preview: String(b.reply_preview || "").slice(0, 160),
          from_role: aku?.role || "member",
        });
        return json(res, 200, { data: { ok: true } });
      }
      await pool.query(
        `INSERT INTO inbox (user_id, kind, thread_key, title, body, from_id, from_name, from_avatar,
                            reply_id, reply_preview, from_role)
              VALUES ($1,'chat',$2,$3,$4,$5,$6,$7,$8,$9,$10)`,
        [
          kepada,
          threadKey(me.sub, kepada),
          aku?.name || "Pesan",
          text,
          me.sub,
          aku?.name || "Pengguna",
          aku?.avatar_url || "",
          String(b.reply_id || ""),
          String(b.reply_preview || "").slice(0, 160),
          aku?.role || "member",
        ],
      );
      return json(res, 200, { data: { ok: true } });
    }

    /* ---------------------------------------------------------------------- feedback ---- */
    // Masukan dari user → masuk inbox owner sebagai kind="feedback" (bukan chat).
    // User tidak pernah lihat chat dengan owner. Owner lihat di Chat Manager dengan label khusus.
    if (path === "/feedback" && method === "POST") {
      const b = await readBody(req);
      const me = await identify(req, b.sub, b.email, b.name);
      if (!me) return fail(res, 401, "Login Google diperlukan");

      const body = String(b.body || "").trim();
      if (!body) return fail(res, 400, "Isi masukan tidak boleh kosong");
      if (body.length > 5000) return fail(res, 400, "Masukan terlalu panjang (maks 5000)");

      // Jeda anti-spam feedback: 30 detik per user
      const terakhirFeedback = tursoAktif
        ? [await satuTurso(
          "SELECT created_at FROM inbox WHERE from_id = ? AND kind = 'feedback' ORDER BY created_at DESC LIMIT 1",
          [me.sub],
        )]
        : (await pool.query(
          "SELECT created_at FROM inbox WHERE from_id = $1 AND kind = 'feedback' ORDER BY created_at DESC LIMIT 1",
          [me.sub],
        )).rows;
      if (terakhirFeedback[0]) {
        const sisa = 30 - (Date.now() - ms(terakhirFeedback[0].created_at)) / 1000;
        if (sisa > 0) {
          return fail(res, 429, `Sabar ya — tunggu ${Math.ceil(sisa)} detik sebelum kirim masukan lagi.`);
        }
      }

      // Gambar (array URL) - disimpan di body sebagai marker, bisa diparsing di sisi owner
      const images = Array.isArray(b.images) ? b.images.filter((u) => typeof u === "string" && u.startsWith("http")) : [];
      const bodyWithImages = images.length > 0 ? `${body}\n\n[Gambar: ${images.length}]\n${images.join("\n")}` : body;

      // Cari owner (pemilik pertama)
      const pemilik = await ownerIdentity();
      if (!pemilik) return fail(res, 503, "Pemilik aplikasi belum dikenal server");

      const akuFb = tursoAktif
        ? [await penggunaTurso(me.sub)]
        : (await pool.query("SELECT name, avatar_url, role FROM users WHERE id = $1", [me.sub])).rows;
      const aku = akuFb;

      if (tursoAktif) {
        await inboxTulisTurso({
          user_id: pemilik.sub,
          kind: "feedback",
          // thread_key kosong karena ini bukan percakapan dua arah
          thread_key: "",
          title: `Masukan: ${String(b.kategori || "Lainnya")}`,
          body: bodyWithImages,
          from_id: me.sub,
          from_name: aku[0]?.name || "Pengguna",
          from_avatar: aku[0]?.avatar_url || "",
          from_role: aku[0]?.role || "member",
        });
        return json(res, 200, { data: { ok: true } });
      }

      // Masukkan ke inbox owner dengan kind="feedback"
      // thread_key kosong karena ini bukan percakapan dua arah
      await pool.query(
        `INSERT INTO inbox (user_id, kind, title, body, from_id, from_name, from_avatar, from_role, from_email)
              VALUES ($1,'feedback',$2,$3,$4,$5,$6,$7,$8)`,
        [
          pemilik.sub,
          `Masukan: ${String(b.kategori || "Lainnya")}`,
          bodyWithImages,
          me.sub,
          aku[0]?.name || "Pengguna",
          aku[0]?.avatar_url || "",
          aku[0]?.role || "member",
          me.email || "",
        ],
      );

      return json(res, 200, { data: { ok: true } });
    }

    /* --------------------------------------------------------------- pengaturan jauh ---- */
    // Dibaca tanpa login: perawatan dan pengumuman harus diketahui sebelum pengguna masuk.
    if (path === "/settings" && method === "GET") {
      // Info rilis disegarkan sendiri supaya pembaruan terdeteksi tanpa perlu ada yang menekan
      // tombol — dan dibatasi waktunya supaya kuota GitHub tidak terbuang.
      await refreshReleaseIfStale().catch(() => {});
      const { rows } = await pool.query("SELECT key, value FROM app_settings");
      const out = {};
      for (const r of rows) out[r.key] = r.value;
      return json(res, 200, { data: out });
    }

    if (path === "/settings" && method === "PUT") {
      const b = await readBody(req);
      const who = await identify(req, b.sub, b.email, null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      if (!OWNER_EMAILS.has(String(who.email).trim().toLowerCase())) {
        return fail(res, 403, "Hanya Developer yang boleh mengubah pengaturan");
      }
      const key = String(b.key || "");
      if (!SETTING_KEYS.has(key)) return fail(res, 400, "Kunci pengaturan tidak dikenal");
      const value = b.value || {};
      await pool.query(
        `INSERT INTO app_settings (key, value, updated_at) VALUES ($1, $2, now())
           ON CONFLICT (key) DO UPDATE SET value = excluded.value, updated_at = now()`,
        [key, value],
      );
      const { rows } = await pool.query("SELECT key, value FROM app_settings WHERE key = $1", [key]);
      return json(res, 200, { data: rows[0] || { key, value } });
    }

    /* ------------------------------------------------------------------------- admin ---- */
    if (path === "/admins" && method === "GET") {
      // Keamanan: daftar admin memuat email — dulu endpoint ini TERBUKA TANPA LOGIN, jadi
      // siapa pun bisa memanen email semua admin. Sekarang wajib Developer/admin.
      const b = await readBody(req).catch(() => ({}));
      const who = await identify(req, q.get("sub") || b.sub, q.get("email") || b.email, null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      if (!(await berwewenangAdmin(who))) {
        return fail(res, 403, "Hanya Developer atau Admin yang boleh melihat daftar admin");
      }
      const { rows } = await pool.query(
        `SELECT id, email, name, avatar_url, role, added_by, tag, is_developer
           FROM users WHERE role = 'admin' ORDER BY created_at ASC`,
      );
      return json(res, 200, {
        data: rows.map((r) => ({
          id: r.id,
          email: r.email,
          name: r.name || "",
          avatar_url: r.avatar_url || "",
          addedBy: r.added_by || null,
          isOwner: OWNER_EMAILS.has(String(r.email || "").trim().toLowerCase()),
          tag: r.tag || "",
          isDeveloper: isDeveloperRow(r),
        })),
      });
    }

    if (path === "/admins" && method === "POST") {
      const b = await readBody(req);
      const who = await identify(req, b.sub, b.email, null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      if (!OWNER_EMAILS.has(String(who.email).trim().toLowerCase())) {
        return fail(res, 403, "Hanya Developer yang boleh menambah admin");
      }
      const emailInput = String(b.email || "").trim().toLowerCase();
      const userId = String(b.user_id || "").trim();
      const target = userId
        ? await pool.query("SELECT id, email FROM users WHERE id = $1", [userId])
        : await pool.query("SELECT id, email FROM users WHERE lower(email) = lower($1)", [emailInput]);
      if (!target.rows[0]) return fail(res, 404, "Pengguna itu belum pernah masuk ke Kyora");
      const email = String(target.rows[0].email || "").toLowerCase();
      if (OWNER_EMAILS.has(email)) return json(res, 200, { data: { ok: true, email } });

      const tag = String(b.tag || "").trim().slice(0, 24);
      let isDev = null;
      if (typeof b.is_developer === "boolean") {
        if (!OWNER_EMAILS.has(String(who.email).trim().toLowerCase())) {
          return fail(res, 403, "Hanya pemilik asli yang boleh mengatur akses panel Developer");
        }
        isDev = b.is_developer;
      }
      await pool.query(
        `UPDATE users SET role = 'admin', added_by = $2, tag = $3
           ${isDev === null ? "" : ", is_developer = $4"}
         WHERE id = $1`,
        isDev === null
          ? [target.rows[0].id, who.email, tag]
          : [target.rows[0].id, who.email, tag, isDev],
      );
      return json(res, 200, { data: { ok: true, email, tag, is_developer: isDev === true } });
    }

    if (path === "/admins" && method === "DELETE") {
      const b = await readBody(req);
      const who = await identify(req, b.sub, b.email, null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      if (!OWNER_EMAILS.has(String(who.email).trim().toLowerCase())) {
        return fail(res, 403, "Hanya Developer yang boleh mencabut admin");
      }
      const email = String(b.email || "").trim().toLowerCase();
      if (OWNER_EMAILS.has(email)) return fail(res, 400, "Pemilik aplikasi tidak bisa dicabut");

      const changed = await pool.query(
        `UPDATE users SET role = 'member', added_by = NULL, tag = '', is_developer = false
          WHERE lower(email) = lower($1) RETURNING id`,
        [email],
      );
      if (!changed.rows[0]) return fail(res, 404, "Admin tidak ditemukan");
      return json(res, 200, { data: { ok: true, email } });
    }

    /* ------------------------------------------------------------------------ rilis ---- */
    if (path === "/update/check" && method === "POST") {
      const b = await readBody(req);
      const who = await identify(req, b.sub, b.email, null);
      if (!who) return fail(res, 401, "Login Google diperlukan");
      if (!OWNER_EMAILS.has(String(who.email).trim().toLowerCase())) {
        return fail(res, 403, "Hanya Developer yang boleh menyegarkan info rilis");
      }
      const value = await fetchLatestRelease();
      if (!value) return fail(res, 502, "Rilis terbaru belum memuat berkas APK");
      await pool.query(
        `INSERT INTO app_settings (key, value, updated_at) VALUES ('update', $1, now())
           ON CONFLICT (key) DO UPDATE SET value = excluded.value, updated_at = now()`,
        [value],
      );
      return json(res, 200, { data: value });
    }

    /* -------------------------------------------------------------------- katalog ---- */
    // Meneruskan /anime/* ke penyedia katalog. Aplikasi memanggil rute ini untuk semua data
    // anime (daftar, pencarian, genre, jadwal, detail, episode).
    //
    // Kunci katalog hanya datang dari server dan dikirim lewat header `X-API-Key`.
    // `source` tidak pernah ditambahkan (penyebab 404) dan `key`/`apikey` dari klien dibuang.
    if (path.startsWith("/anime/") && method === "GET") {
      if (!CATALOG_KEY) {
        return fail(
          res,
          503,
          "Katalog belum dikonfigurasi di server: env KYORA_CATALOG_KEY kosong",
        );
      }
      const sub = path.slice("/anime/".length);
      const target = new URL(`${CATALOG_BASE}${CATALOG_PATH}/${sub}`);
      for (const [k, v] of q.entries()) {
        if (k === "source" || k === "key" || k === "apikey") continue;
        target.searchParams.append(k, v);
      }

      try {
        const upstream = await fetch(target, {
          headers: {
            accept: "application/json",
            "user-agent": "Kyora/1.0 (Android)",
            "X-API-Key": CATALOG_KEY,
          },
          signal: AbortSignal.timeout(30000),
        });
        const text = await upstream.text();
        res.writeHead(upstream.status, {
          "content-type": "application/json; charset=utf-8",
          "content-length": Buffer.byteLength(text),
        });
        return res.end(text);
      } catch (err) {
        // Jangan bocorkan alamat penyedia ke klien; cukup laporkan bahwa katalog tak terjangkau.
        console.error("[kyora] katalog gagal:", err.message);
        return fail(res, 502, "Katalog sedang tidak bisa dihubungi");
      }
    }

    return fail(res, 404, `Rute tidak dikenal: ${method} ${path}`);
  } catch (err) {
    // Detail teknis (pesan Postgres, kode SQL, potongan JSON PostgREST) hanya masuk log server.
    // Aplikasi selalu menerima kalimat Indonesia yang aman ditampilkan.
    console.error("[kyora]", method, path, err?.code ? `${err.code}: ${err.message}` : err);
    return fail(res, 500, pesanGalatRamah(err));
  }
});

/**
 * Ringkasan target database untuk log start-up — host + nama database saja.
 *
 * Sengaja TIDAK menyertakan user/password: log sering ikut terkirim ke dashboard hosting,
 * dan password tidak pernah boleh muncul di sana. Ini juga berguna untuk memastikan backend
 * benar-benar menunjuk ke database yang dimaksud (mis. pooler Supabase, bukan koneksi lama).
 */
function describeTarget(url) {
  try {
    const u = new URL(url);
    return `${u.hostname}:${u.port || 5432}${u.pathname}`;
  } catch {
    return "(connection string tidak bisa dibaca)";
  }
}

server.listen(PORT, () => {
  // Tambal kolom jeda profil sejak awal — jangan menunggu sampai pengguna menekan Simpan.
  pastikanKolomProfil().catch(() => {});
  console.log(`Kyora backend berjalan di :${PORT}`);
  console.log(`  database : ${describeTarget(DATABASE_URL)}`);
  console.log(`  katalog  : via backend (sumber disembunyikan dari aplikasi)`);
  console.log(`  admin    : ${[...ADMIN_EMAILS].join(", ")}`);
  console.log(`  token    : ${API_TOKEN ? "aktif" : "nonaktif (KYORA_API_TOKEN kosong)"}`);
  console.log(`  identitas: ${REQUIRE_GOOGLE ? "wajib ID token Google" : "mode kompatibilitas (tanpa token)"}`);
});
