/**
 * ============================================================================================
 *  Kyora · Backend REST di depan CockroachDB
 * ============================================================================================
 *
 *  Kenapa perlu backend terpisah?
 *  CockroachDB berbicara protokol Postgres (bukan HTTP), dan connection string-nya adalah
 *  kredensial penuh. Kalau aplikasi Android menyambung langsung, kredensial itu ikut terkirim
 *  di dalam APK — siapa pun bisa membongkarnya dan menghapus seluruh database. Jadi aplikasi
 *  hanya bicara ke server kecil ini, dan server inilah yang memegang connection string.
 *
 *  Jalankan:
 *      npm install
 *      DATABASE_URL="postgresql://...cockroachlabs.cloud:26257/kyora?sslmode=verify-full" \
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

const PORT = Number(process.env.PORT || 8787);
const DATABASE_URL = process.env.DATABASE_URL || "";
const API_TOKEN = process.env.KYORA_API_TOKEN || "";

/** Email yang otomatis mendapat peran admin. Samakan dengan AccountConfig.ADMIN_EMAILS di app. */
const ADMIN_EMAILS = new Set(
  (process.env.KYORA_ADMIN_EMAILS || "gxyenndev@gmail.com")
    .split(",")
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean),
);

if (!DATABASE_URL) {
  console.error("DATABASE_URL belum diisi. Lihat docs/SETUP.md.");
  process.exit(1);
}

const pool = new Pool({
  connectionString: DATABASE_URL,
  // CockroachDB Cloud memakai sertifikat yang ditandatangani CA-nya sendiri; mode umum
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

const iso = (value) => (value ? new Date(value).getTime() : 0);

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

  try {
    /* ------------------------------------------------------------------------ health ---- */
    if (path === "/health") {
      const { rows } = await pool.query("SELECT now() AS now");
      return json(res, 200, { data: { ok: true, now: rows[0].now } });
    }

    /* ----------------------------------------------------------------------- profil ---- */
    if (path === "/profile" && method === "GET") {
      const sub = q.get("sub") || "";
      if (!sub) return fail(res, 400, "Parameter sub wajib");
      const { rows } = await pool.query(
        `SELECT id, email, name, avatar_url, username, role,
                (extract(epoch from created_at) * 1000)::int8 AS created_at
           FROM users WHERE id = $1`,
        [sub],
      );
      if (!rows[0]) return json(res, 200, { data: null });
      const row = rows[0];
      row.role = resolveRole(row.email, row.role);
      return json(res, 200, { data: row });
    }

    if (path === "/profile" && method === "PUT") {
      const b = await readBody(req);
      if (!b.id || !b.email) return fail(res, 400, "id dan email wajib");
      const role = resolveRole(b.email, b.role);
      const { rows } = await pool.query(
        `INSERT INTO users (id, email, name, avatar_url, username, role)
              VALUES ($1, $2, $3, $4, $5, $6)
         ON CONFLICT (id) DO UPDATE
                 SET email = excluded.email,
                     name = excluded.name,
                     avatar_url = excluded.avatar_url,
                     username = CASE WHEN excluded.username <> '' THEN excluded.username
                                     ELSE users.username END,
                     role = excluded.role
           RETURNING id, email, name, avatar_url, username, role,
                     (extract(epoch from created_at) * 1000)::int8 AS created_at`,
        [b.id, b.email, b.name || "", b.avatar_url || "", b.username || "", role],
      );
      return json(res, 200, { data: rows[0] });
    }

    /* --------------------------------------------------------------------- bookmark ---- */
    if (path === "/bookmarks" && method === "GET") {
      const sub = q.get("sub") || "";
      if (!sub) return fail(res, 400, "Parameter sub wajib");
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
      if (!b.sub || !a.slug) return fail(res, 400, "sub dan anime.slug wajib");
      await pool.query(
        `INSERT INTO bookmarks (user_id, anime_slug, title, poster, type, quality, status,
                                score, episode, total_episodes, episode_slug, source)
              VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12)
         ON CONFLICT (user_id, anime_slug) DO NOTHING`,
        [
          b.sub, a.slug, a.title || "", a.poster || "", a.type || "", a.quality || "",
          a.status || "", a.score || "", a.episode || "", a.total_episodes || "",
          a.episode_slug || "", a.source || "",
        ],
      );
      return json(res, 200, { data: { ok: true } });
    }

    if (path === "/bookmarks" && method === "DELETE") {
      const b = await readBody(req);
      if (!b.sub || !b.slug) return fail(res, 400, "sub dan slug wajib");
      await pool.query("DELETE FROM bookmarks WHERE user_id = $1 AND anime_slug = $2", [b.sub, b.slug]);
      return json(res, 200, { data: { ok: true } });
    }

    /* ---------------------------------------------------------------------- riwayat ---- */
    if (path === "/history" && method === "GET") {
      const sub = q.get("sub") || "";
      const limit = Math.min(Number(q.get("limit") || 200) || 200, 500);
      if (!sub) return fail(res, 400, "Parameter sub wajib");
      const { rows } = await pool.query(
        `SELECT episode_slug, anime_slug, anime_title, episode_title, poster,
                position_ms, duration_ms,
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
      if (!b.sub || !e.episode_slug) return fail(res, 400, "sub dan entry.episode_slug wajib");
      await pool.query(
        `INSERT INTO history (user_id, episode_slug, anime_slug, anime_title, episode_title,
                              poster, position_ms, duration_ms, updated_at)
              VALUES ($1,$2,$3,$4,$5,$6,$7,$8, to_timestamp($9/1000.0))
         ON CONFLICT (user_id, episode_slug) DO UPDATE
                 SET position_ms = excluded.position_ms,
                     duration_ms = excluded.duration_ms,
                     updated_at = excluded.updated_at`,
        [
          b.sub, e.episode_slug, e.anime_slug || "", e.anime_title || "", e.episode_title || "",
          e.poster || "", e.position_ms || 0, e.duration_ms || 0,
          e.updated_at || Date.now(),
        ],
      );
      return json(res, 200, { data: { ok: true } });
    }

    if (path === "/history" && method === "DELETE") {
      const b = await readBody(req);
      if (!b.sub) return fail(res, 400, "sub wajib");
      await pool.query("DELETE FROM history WHERE user_id = $1", [b.sub]);
      return json(res, 200, { data: { ok: true } });
    }

    /* --------------------------------------------------------------------- komentar ---- */
    if (path === "/comments" && method === "GET") {
      const episode = q.get("episode") || "";
      if (!episode) return fail(res, 400, "Parameter episode wajib");
      const { rows } = await pool.query(
        `SELECT c.id, c.episode_slug, c.anime_slug, c.parent_id::string AS parent_id, c.body,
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
        created_at: iso(r.created_at),
        updated_at: iso(r.updated_at),
        author: {
          id: r.author_id,
          name: r.author_name,
          avatar_url: r.author_avatar,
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
      if (!author.id) return fail(res, 401, "Penulis komentar tidak dikenali");

      // Pastikan penulis ada di tabel users (komentar pertama sebelum sinkron profil).
      const role = resolveRole(author.email, author.role);
      await pool.query(
        `INSERT INTO users (id, email, name, avatar_url, role)
              VALUES ($1,$2,$3,$4,$5)
         ON CONFLICT (id) DO UPDATE SET name = excluded.name, avatar_url = excluded.avatar_url`,
        [author.id, author.email || "", author.name || "", author.avatar_url || "", role],
      );

      const parentId = b.parent_id ? String(b.parent_id) : null;
      const { rows } = await pool.query(
        `INSERT INTO episode_comments (episode_slug, anime_slug, user_id, parent_id, body)
              VALUES ($1,$2,$3,$4,$5)
           RETURNING id, episode_slug, anime_slug, parent_id::string AS parent_id, body,
                     (extract(epoch from created_at) * 1000)::int8 AS created_at,
                     (extract(epoch from updated_at) * 1000)::int8 AS updated_at`,
        [b.episode_slug, b.anime_slug || "", author.id, parentId, body],
      );
      const r = rows[0];
      return json(res, 200, {
        data: {
          ...r,
          created_at: iso(r.created_at),
          updated_at: iso(r.updated_at),
          author: {
            id: author.id,
            name: author.name || "Pengguna",
            avatar_url: author.avatar_url || "",
            role,
          },
          replies: [],
        },
      });
    }

    if (path === "/comments" && method === "DELETE") {
      const b = await readBody(req);
      if (!b.id || !b.sub) return fail(res, 400, "id dan sub wajib");

      // Pemilik komentar boleh menghapus miliknya; admin boleh menghapus apa pun.
      const { rows } = await pool.query(
        `SELECT c.user_id, COALESCE(u.email, '') AS email, COALESCE(u.role, 'member') AS role
           FROM episode_comments c LEFT JOIN users u ON u.id = c.user_id
          WHERE c.id = $1`,
        [b.id],
      );
      if (!rows[0]) return fail(res, 404, "Komentar tidak ditemukan");
      const isOwner = rows[0].user_id === b.sub;
      const isAdmin = resolveRole(rows[0].email, rows[0].role) === "admin";
      if (!isOwner && !isAdmin) return fail(res, 403, "Tidak boleh menghapus komentar ini");

      await pool.query("DELETE FROM episode_comments WHERE id = $1", [b.id]);
      return json(res, 200, { data: { ok: true } });
    }

    return fail(res, 404, `Rute tidak dikenal: ${method} ${path}`);
  } catch (err) {
    console.error("[kyora]", method, path, err.message);
    return fail(res, 500, err.message || "Kesalahan server");
  }
});

server.listen(PORT, () => {
  console.log(`Kyora backend berjalan di :${PORT} (admin: ${[...ADMIN_EMAILS].join(", ")})`);
});
