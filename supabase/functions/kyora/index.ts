/**
 * ============================================================================================
 *  Kyora · Supabase Edge Function
 * ============================================================================================
 *
 *  Ini pengganti backend Node di `backend/`. Fungsinya sama persis, tetapi berjalan **di dalam
 *  project Supabase kamu sendiri** — jadi tidak perlu akun hosting tambahan (Render/Railway),
 *  tidak ada server yang "tidur", dan kredensial database tidak perlu diisi manual: Supabase
 *  otomatis menyuntikkan `SUPABASE_URL` dan `SUPABASE_SERVICE_ROLE_KEY`.
 *
 *  Kenapa server ini tetap perlu ada (tidak bisa ditiadakan)?
 *    1. Password database tidak mungkin dirahasiakan di dalam APK.
 *    2. Keputusan yang tidak boleh dipercaya klien: siapa admin (dari email, bukan klaim klien),
 *       siapa yang boleh menghapus komentar, penggabungan riwayat, penyusunan pohon komentar.
 *    3. Proxy katalog: supaya alamat penyedia, nama sumber, dan kunci API tidak ikut ke APK.
 *
 *  Akses database lewat REST (PostgREST) memakai service role key — bukan koneksi TCP, sehingga
 *  tidak terpengaruh masalah IPv6 pada `db.<ref>.supabase.co`.
 *
 *  ── Cara deploy (pilih salah satu) ──────────────────────────────────────────────────────────
 *  A. Dashboard (tanpa akun/alat tambahan):
 *       Supabase → Edge Functions → Deploy a new function → nama: `kyora`
 *       → tempel seluruh berkas ini → Deploy
 *       → lalu MATIKAN "Enforce JWT Verification" pada fungsi itu
 *         (aplikasi tidak memakai JWT Supabase; ia memakai header `x-kyora-token` bila diisi).
 *
 *  B. CLI:
 *       supabase functions deploy kyora --no-verify-jwt
 *
 *  Setelah itu, isi `AccountConfig.CLOUD_BASE_URL` di aplikasi dengan:
 *       https://<project-ref>.supabase.co/functions/v1/kyora
 *
 *  Variabel lingkungan opsional (Edge Functions → Secrets):
 *       KYORA_API_TOKEN        token yang harus dikirim aplikasi (opsional)
 *       KYORA_ADMIN_EMAILS     daftar email admin, dipisah koma
 *       KYORA_CATALOG_*        BASE / PATH / SOURCE / KEY penyedia katalog
 *
 *  ── Menguji tanpa deploy ───────────────────────────────────────────────────────────────────
 *  Berkas ini bisa dijalankan lokal dengan Deno, asalkan ada PostgREST yang menghadap database
 *  Supabase (Supabase sendiri memakai PostgREST sebagai REST API-nya):
 *
 *       KYORA_REST_BASE=http://127.0.0.1:3000 \
 *       SUPABASE_URL=http://127.0.0.1:3000 \
 *       SUPABASE_SERVICE_ROLE_KEY=<jwt dengan role postgres> \
 *       deno run --allow-net --allow-env supabase/functions/kyora/index.ts
 *
 *  `KYORA_REST_BASE` ada khusus untuk keperluan ini; di Supabase nilai bawaannya sudah benar.
 *  Seluruh 12 uji di `tools/backend-smoke-test.sh` dipakai untuk memverifikasinya.
 * ============================================================================================
 */

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";

/**
 * Basis endpoint REST.
 *
 * Di Supabase selalu `<SUPABASE_URL>/rest/v1`. Bisa ditimpa lewat `KYORA_REST_BASE` supaya
 * berkas ini juga bisa diuji di luar Supabase (mis. terhadap PostgREST lokal) tanpa mengubah
 * kodenya.
 */
const REST_BASE = Deno.env.get("KYORA_REST_BASE") ?? `${SUPABASE_URL}/rest/v1`;

/** Nama fungsi ini, dipakai untuk membuang prefiks `/functions/v1/<slug>` dari path. */
const FUNCTION_SLUG = Deno.env.get("KYORA_FUNCTION_SLUG") ?? "kyora";

const API_TOKEN = Deno.env.get("KYORA_API_TOKEN") ?? "";

const ADMIN_EMAILS = new Set(
  (Deno.env.get("KYORA_ADMIN_EMAILS") ?? "gxyenndev@gmail.com")
    .split(",")
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean),
);

/**
 * Email **pemilik**. Hanya email ini yang boleh:
 *   • mengangkat / mencabut admin lain,
 *   • mengubah pengumuman, mode perawatan, tautan sosial, dan info rilis.
 *
 * Admin yang diangkat pemilik memakai centang biru yang sama, tapi **tidak** mendapat wewenang
 * itu — lihat `added_by` di backend/schema.sql.
 */
const OWNER_EMAILS = new Set(
  (Deno.env.get("KYORA_OWNER_EMAILS") ?? "gxyenndev@gmail.com")
    .split(",")
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean),
);

/** Repo **publik** tempat APK dirilis — dipakai untuk memeriksa versi terbaru. */
const RELEASE_REPO = Deno.env.get("KYORA_RELEASE_REPO") ?? "Gxyenn/Kyora-app";

/** Kunci pengaturan yang boleh disimpan. Menolak kunci lain mencegah data sampah masuk. */
const SETTING_KEYS = new Set(["maintenance", "broadcast", "social", "update"]);

const CATALOG_BASE = Deno.env.get("KYORA_CATALOG_BASE") ?? "https://velydocs.ai.studio";
const CATALOG_PATH = Deno.env.get("KYORA_CATALOG_PATH") ?? "/gxyenn/api/anime";
const CATALOG_SOURCE = Deno.env.get("KYORA_CATALOG_SOURCE") ?? "kuramanime";
const CATALOG_KEY = Deno.env.get("KYORA_CATALOG_KEY") ?? "";

const PORT = Number(Deno.env.get("PORT") ?? 8787);

/* ------------------------------------------------------------------------------- utilitas ---- */

const enc = encodeURIComponent;

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { "content-type": "application/json; charset=utf-8" },
  });

const ok = (data: unknown) => json({ data });
const fail = (status: number, message: string) => json({ error: message }, status);

/** Timestamptz → epoch milidetik. Aplikasi memakai angka, bukan string ISO. */
const ms = (value: string | null | undefined): number => {
  if (!value) return 0;
  const t = Date.parse(value);
  return Number.isFinite(t) ? t : 0;
};

const resolveRole = (email: string | undefined, serverRole: string | undefined): "admin" | "member" =>
  email && ADMIN_EMAILS.has(email.trim().toLowerCase())
    ? "admin"
    : serverRole === "admin"
    ? "admin"
    : "member";

/* --------------------------------------------------------------------------------- REST ----- */

/**
 * Panggil PostgREST memakai service role key.
 *
 * Service role melewati Row Level Security, sama seperti role `postgres` yang dipakai backend
 * Node — jadi tabel tetap boleh tertutup rapat dari anon (lihat `backend/schema.sql`).
 */
async function rest(path: string, init: RequestInit = {}): Promise<Response> {
  return await fetch(`${REST_BASE}/${path}`, {
    ...init,
    headers: {
      apikey: SERVICE_KEY,
      Authorization: `Bearer ${SERVICE_KEY}`,
      "Content-Type": "application/json",
      ...((init.headers as Record<string, string>) ?? {}),
    },
  });
}

const REPR = { Prefer: "return=representation" };
const MERGE = { Prefer: "resolution=merge-duplicates,return=representation" };

// deno-lint-ignore no-explicit-any
async function rows<T = any>(path: string, init?: RequestInit): Promise<T[]> {
  const res = await rest(path, init);
  const text = await res.text();
  if (!res.ok) throw new Error(text || `HTTP ${res.status}`);
  return text ? (JSON.parse(text) as T[]) : [];
}

/* ------------------------------------------------------------------------------ pemeran ---- */

/** Ambil baris pengguna dari `sub` (Google subject) yang dikirim aplikasi. */
// deno-lint-ignore no-explicit-any
async function actor(sub: string | null | undefined): Promise<any | null> {
  if (!sub) return null;
  const found = await rows(`users?select=id,email,name,role,added_by&id=eq.${enc(sub)}`);
  return found[0] ?? null;
}

// deno-lint-ignore no-explicit-any
const actorIsAdmin = (a: any) => !!a && resolveRole(a.email, a.role) === "admin";
// deno-lint-ignore no-explicit-any
const actorIsOwner = (a: any) =>
  !!a && OWNER_EMAILS.has(String(a.email ?? "").trim().toLowerCase());

/* ---------------------------------------------------------------------------------- user ---- */

// deno-lint-ignore no-explicit-any
const mapUser = (r: any) => ({
  id: r.id,
  email: r.email,
  name: r.name ?? "",
  avatar_url: r.avatar_url ?? "",
  username: r.username ?? "",
  role: resolveRole(r.email, r.role),
  created_at: ms(r.created_at),
});

/**
 * Simpan / segarkan profil, tahan terhadap tiga keadaan:
 *   1. subject sudah ada             → PATCH barisnya (jalur normal).
 *   2. subject baru, email sudah ada → baris lama diadopsi subject baru. `id` ikut berpindah dan
 *      anak-anaknya (bookmark, riwayat, komentar) mengikuti lewat `ON UPDATE CASCADE`.
 *   3. benar-benar baru              → INSERT.
 */
// deno-lint-ignore no-explicit-any
async function upsertUser(u: any) {
  const role = resolveRole(u.email, u.role);
  // `username` hanya dikirim kalau tidak kosong, supaya nilai lama tidak tertimpa string kosong.
  // deno-lint-ignore no-explicit-any
  const patch: any = {
    email: u.email ?? "",
    name: u.name ?? "",
    avatar_url: u.avatar_url ?? "",
    role,
  };
  if (u.username) patch.username = u.username;

  const byId = await rows(`users?select=id&id=eq.${enc(u.id)}`);
  if (byId.length) {
    await rows(`users?id=eq.${enc(u.id)}`, {
      method: "PATCH",
      headers: REPR,
      body: JSON.stringify(patch),
    });
  } else {
    const byEmail = await rows(`users?select=id&email=eq.${enc(u.email ?? "")}`);
    if (byEmail.length) {
      await rows(`users?email=eq.${enc(u.email ?? "")}`, {
        method: "PATCH",
        headers: REPR,
        body: JSON.stringify({ ...patch, id: u.id }),
      });
    } else {
      await rows("users", {
        method: "POST",
        headers: REPR,
        body: JSON.stringify({ ...patch, id: u.id }),
      });
    }
  }

  const saved = await rows(`users?select=*&id=eq.${enc(u.id)}`);
  return saved[0];
}

/* ------------------------------------------------------------------------------ komentar ---- */

// deno-lint-ignore no-explicit-any
const mapComment = (r: any) => ({
  id: r.id,
  episode_slug: r.episode_slug,
  anime_slug: r.anime_slug ?? "",
  parent_id: r.parent_id ?? null,
  body: r.body,
  created_at: ms(r.created_at),
  updated_at: r.updated_at ? ms(r.updated_at) : 0,
  author: {
    id: r.author?.id ?? "",
    name: r.author?.name || "Pengguna",
    avatar_url: r.author?.avatar_url ?? "",
    role: resolveRole(r.author?.email, r.author?.role),
  },
  replies: [] as unknown[],
});

/* ------------------------------------------------------------------------------- handler ---- */

Deno.serve({ port: PORT }, async (req: Request): Promise<Response> => {
  const url = new URL(req.url);

  // Rapikan path supaya sama seperti backend Node, sehingga aplikasi tidak perlu tahu bedanya.
  //
  // Bentuk path berbeda-beda tergantung runtime:
  //   • di Supabase, `/functions/v1` SUDAH dibuang sebelum fungsi dipanggil → `/kyora/health`
  //   • saat dijalankan lokal (Deno polos / di belakang proksi) → `/functions/v1/kyora/health`
  // Keduanya harus menghasilkan `/health`.
  const path = (() => {
    let p = url.pathname.replace(/^\/functions\/v1/, "");
    const slug = `/${FUNCTION_SLUG}`;
    if (p === slug) return "/";
    if (p.startsWith(`${slug}/`)) p = p.slice(slug.length);
    return p.replace(/\/+$/, "") || "/";
  })();
  const method = req.method.toUpperCase();
  const q = url.searchParams;

  if (API_TOKEN && req.headers.get("x-kyora-token") !== API_TOKEN) {
    return fail(401, "Token tidak valid");
  }

  // deno-lint-ignore no-explicit-any
  const readBody = async (): Promise<any> => {
    try {
      const text = await req.text();
      return text ? JSON.parse(text) : {};
    } catch {
      throw new Error("JSON tidak valid");
    }
  };

  try {
    if (!SUPABASE_URL || !SERVICE_KEY) {
      return fail(500, "SUPABASE_URL / SERVICE_ROLE_KEY tidak tersedia");
    }


    /* ------------------------------------------------------------------------ health ---- */
    if (path === "/health") {
      await rows("users?select=id&limit=1");
      return ok({ ok: true, now: new Date().toISOString() });
    }

    /* ------------------------------------------------------------------------ profil ---- */
    if (path === "/profile" && method === "GET") {
      const sub = q.get("sub") ?? "";
      if (!sub) return fail(400, "Parameter sub wajib");
      const found = await rows(`users?select=*&id=eq.${enc(sub)}`);
      return ok(found[0] ? mapUser(found[0]) : null);
    }

    if (path === "/profile" && method === "PUT") {
      const payload = await readBody();
      if (!payload.id || !payload.email) return fail(400, "id dan email wajib");
      const saved = await upsertUser(payload);
      return ok(saved ? mapUser(saved) : null);
    }

    /* ---------------------------------------------------------------------- bookmark ---- */
    if (path === "/bookmarks" && method === "GET") {
      const sub = q.get("sub") ?? "";
      if (!sub) return fail(400, "Parameter sub wajib");
      const found = await rows(
        `bookmarks?user_id=eq.${enc(sub)}&select=anime_slug,title,poster,type,quality,status,` +
          `score,episode,total_episodes,episode_slug,source&order=created_at.desc`,
      );
      // `slug` adalah nama yang dibaca aplikasi.
      // deno-lint-ignore no-explicit-any
      return ok(found.map((r: any) => ({ ...r, slug: r.anime_slug })));
    }

    if (path === "/bookmarks" && method === "POST") {
      const payload = await readBody();
      const a = payload.anime ?? {};
      if (!payload.sub || !a.slug) return fail(400, "sub dan anime.slug wajib");
      await rows("bookmarks?on_conflict=user_id,anime_slug", {
        method: "POST",
        headers: MERGE,
        body: JSON.stringify({
          user_id: payload.sub,
          anime_slug: a.slug,
          title: a.title ?? "",
          poster: a.poster ?? "",
          type: a.type ?? "",
          quality: a.quality ?? "",
          status: a.status ?? "",
          score: a.score ?? "",
          episode: a.episode ?? "",
          total_episodes: a.total_episodes ?? "",
          episode_slug: a.episode_slug ?? "",
          source: a.source ?? "",
        }),
      });
      return ok({ ok: true });
    }

    if (path === "/bookmarks" && method === "DELETE") {
      const payload = await readBody();
      if (!payload.sub || !payload.slug) return fail(400, "sub dan slug wajib");
      await rows(`bookmarks?user_id=eq.${enc(payload.sub)}&anime_slug=eq.${enc(payload.slug)}`, {
        method: "DELETE",
      });
      return ok({ ok: true });
    }

    /* ----------------------------------------------------------------------- riwayat ---- */
    if (path === "/history" && method === "GET") {
      const sub = q.get("sub") ?? "";
      if (!sub) return fail(400, "Parameter sub wajib");
      const limit = Math.min(Number(q.get("limit") ?? 200) || 200, 500);
      const found = await rows(
        `history?user_id=eq.${enc(sub)}&select=episode_slug,anime_slug,anime_title,` +
          `episode_title,poster,position_ms,duration_ms,updated_at` +
          `&order=updated_at.desc&limit=${limit}`,
      );
      // deno-lint-ignore no-explicit-any
      return ok(found.map((r: any) => ({ ...r, updated_at: ms(r.updated_at) })));
    }

    if (path === "/history" && method === "POST") {
      const payload = await readBody();
      const e = payload.entry ?? {};
      if (!payload.sub || !e.episode_slug) return fail(400, "sub dan entry.episode_slug wajib");
      await rows("history?on_conflict=user_id,episode_slug", {
        method: "POST",
        headers: MERGE,
        body: JSON.stringify({
          user_id: payload.sub,
          episode_slug: e.episode_slug,
          anime_slug: e.anime_slug ?? "",
          anime_title: e.anime_title ?? "",
          episode_title: e.episode_title ?? "",
          poster: e.poster ?? "",
          position_ms: Number(e.position_ms) || 0,
          duration_ms: Number(e.duration_ms) || 0,
          // Aplikasi mengirim epoch milidetik; kolomnya timestamptz.
          updated_at: new Date(Number(e.updated_at) || Date.now()).toISOString(),
        }),
      });
      return ok({ ok: true });
    }

    if (path === "/history" && method === "DELETE") {
      const payload = await readBody();
      if (!payload.sub) return fail(400, "sub wajib");
      await rows(`history?user_id=eq.${enc(payload.sub)}`, { method: "DELETE" });
      return ok({ ok: true });
    }

    /* ---------------------------------------------------------------------- komentar ---- */
    if (path === "/comments" && method === "GET") {
      const episode = q.get("episode") ?? "";
      if (!episode) return fail(400, "Parameter episode wajib");
      const found = await rows(
        `episode_comments?episode_slug=eq.${enc(episode)}` +
          `&select=id,episode_slug,anime_slug,parent_id,body,created_at,updated_at,` +
          `author:users(id,name,avatar_url,role,email)&order=created_at.asc`,
      );

      // Susun pohon satu tingkat: komentar induk + balasannya.
      // deno-lint-ignore no-explicit-any
      const byId = new Map<string, any>();
      // deno-lint-ignore no-explicit-any
      const roots: any[] = [];
      // deno-lint-ignore no-explicit-any
      for (const r of found as any[]) byId.set(r.id, mapComment(r));
      // deno-lint-ignore no-explicit-any
      for (const r of found as any[]) {
        const node = byId.get(r.id);
        const parent = r.parent_id ? byId.get(r.parent_id) : null;
        if (parent) parent.replies.push(node);
        else roots.push(node);
      }
      return ok(roots);
    }

    if (path === "/comments" && method === "POST") {
      const payload = await readBody();
      const author = payload.author ?? {};
      const text = String(payload.body ?? "").trim();
      if (!payload.episode_slug || !text) return fail(400, "episode_slug dan body wajib");
      if (text.length > 2000) return fail(400, "Komentar terlalu panjang (maks 2000)");
      if (!author.id) return fail(401, "Penulis komentar tidak dikenali");

      // Pastikan penulis ada (komentar pertama sebelum profil tersinkron).
      await upsertUser({
        id: author.id,
        email: author.email ?? "",
        name: author.name ?? "",
        avatar_url: author.avatar_url ?? "",
        role: author.role,
      });

      const inserted = await rows("episode_comments", {
        method: "POST",
        headers: REPR,
        body: JSON.stringify({
          episode_slug: payload.episode_slug,
          anime_slug: payload.anime_slug ?? "",
          user_id: author.id,
          parent_id: payload.parent_id || null,
          body: text,
        }),
      });
      const created = mapComment(inserted[0]);
      created.author = {
        id: author.id,
        name: author.name || "Pengguna",
        avatar_url: author.avatar_url ?? "",
        role: resolveRole(author.email, author.role),
      };
      return ok(created);
    }

    if (path === "/comments" && method === "DELETE") {
      const payload = await readBody();
      if (!payload.id || !payload.sub) return fail(400, "id dan sub wajib");

      const target = await rows(`episode_comments?select=user_id&id=eq.${enc(payload.id)}`);
      if (!target.length) return fail(404, "Komentar tidak ditemukan");

      // Yang diperiksa perannya adalah **yang menghapus**, bukan penulis komentar.
      const actor = await rows(`users?select=email,role&id=eq.${enc(payload.sub)}`);
      const isOwner = target[0].user_id === payload.sub;
      const isAdmin = actor[0] ? resolveRole(actor[0].email, actor[0].role) === "admin" : false;
      if (!isOwner && !isAdmin) return fail(403, "Tidak boleh menghapus komentar ini");

      await rows(`episode_comments?id=eq.${enc(payload.id)}`, { method: "DELETE" });
      return ok({ ok: true });
    }

    /* -------------------------------------------------------------------- pengaturan ---- */
    // Dibaca TANPA login: pengumuman dan mode perawatan harus bisa diketahui sebelum masuk,
    // karena keduanya bisa memblokir aplikasi. Isinya bukan rahasia.
    if (path === "/settings" && method === "GET") {
      const found = await rows("app_settings?select=key,value");
      const out: Record<string, unknown> = {};
      // deno-lint-ignore no-explicit-any
      for (const r of found as any[]) out[r.key] = r.value;
      return ok(out);
    }

    // Hanya pemilik yang boleh mengubah.
    if (path === "/settings" && method === "PUT") {
      const payload = await readBody();
      const me = await actor(payload.sub);
      if (!actorIsOwner(me)) {
        return fail(403, "Hanya pemilik aplikasi yang boleh mengubah pengaturan");
      }
      const key = String(payload.key ?? "");
      if (!SETTING_KEYS.has(key)) return fail(400, "Kunci pengaturan tidak dikenal");
      const value = payload.value ?? {};
      await rows("app_settings?on_conflict=key", {
        method: "POST",
        headers: MERGE,
        body: JSON.stringify({ key, value, updated_at: new Date().toISOString() }),
      });
      const saved = await rows(`app_settings?select=key,value&key=eq.${enc(key)}`);
      return ok(saved[0] ?? { key, value });
    }

    /* ------------------------------------------------------------------------- admin ---- */
    if (path === "/admins" && method === "GET") {
      const found = await rows(
        "users?select=id,email,name,avatar_url,role,added_by&role=eq.admin&order=created_at.asc",
      );
      // deno-lint-ignore no-explicit-any
      return ok((found as any[]).map((r) => ({
        id: r.id,
        email: r.email,
        name: r.name ?? "",
        avatar_url: r.avatar_url ?? "",
        addedBy: r.added_by ?? null,
        isOwner: OWNER_EMAILS.has(String(r.email ?? "").trim().toLowerCase()),
      })));
    }

    if (path === "/admins" && method === "POST") {
      const payload = await readBody();
      const me = await actor(payload.sub);
      if (!actorIsOwner(me)) {
        return fail(403, "Hanya pemilik aplikasi yang boleh menambah admin");
      }
      const email = String(payload.email ?? "").trim().toLowerCase();
      if (!email) return fail(400, "email wajib");
      const target = await rows(`users?select=id&email=eq.${enc(email)}`);
      if (!target.length) return fail(404, "Email itu belum pernah masuk ke Kyora");
      await rows(`users?email=eq.${enc(email)}`, {
        method: "PATCH",
        headers: REPR,
        body: JSON.stringify({ role: "admin", added_by: me.email }),
      });
      return ok({ ok: true, email });
    }

    if (path === "/admins" && method === "DELETE") {
      const payload = await readBody();
      const me = await actor(payload.sub);
      if (!actorIsOwner(me)) {
        return fail(403, "Hanya pemilik aplikasi yang boleh mencabut admin");
      }
      const email = String(payload.email ?? "").trim().toLowerCase();
      if (OWNER_EMAILS.has(email)) return fail(400, "Pemilik aplikasi tidak bisa dicabut");
      const changed = await rows(`users?email=eq.${enc(email)}`, {
        method: "PATCH",
        headers: REPR,
        body: JSON.stringify({ role: "member", added_by: null }),
      });
      if (!changed.length) return fail(404, "Admin tidak ditemukan");
      return ok({ ok: true, email });
    }

    /* ------------------------------------------------------------------------ rilis ---- */
    // Ambil rilis terbaru dari repo publik lalu simpan ke pengaturan `update`.
    if (path === "/update/check" && method === "POST") {
      const payload = await readBody();
      const me = await actor(payload.sub);
      if (!actorIsOwner(me)) {
        return fail(403, "Hanya pemilik aplikasi yang boleh menyegarkan info rilis");
      }
      try {
        const res = await fetch(`https://api.github.com/repos/${RELEASE_REPO}/releases/latest`, {
          headers: { accept: "application/vnd.github+json", "user-agent": "Kyora/1.0" },
        });
        if (!res.ok) return fail(502, `GitHub membalas ${res.status}`);
        // deno-lint-ignore no-explicit-any
        const rel: any = await res.json();
        const tag = String(rel.tag_name ?? "").replace(/^v/i, "");
        // deno-lint-ignore no-explicit-any
        const asset = (rel.assets ?? []).find((a: any) =>
          String(a.name ?? "").toLowerCase().endsWith(".apk")
        );
        if (!tag || !asset) return fail(502, "Rilis terbaru belum memuat berkas APK");

        // versionCode diturunkan dari nama versi: 1.2.3 → 10203, sehingga bisa dibandingkan
        // secara angka (1.10 lebih baru dari 1.9).
        const parts = tag.split(".").map((n) => parseInt(n, 10) || 0);
        const versionCode = (parts[0] ?? 0) * 10000 + (parts[1] ?? 0) * 100 + (parts[2] ?? 0);

        const value = {
          version: tag,
          versionCode,
          url: asset.browser_download_url,
          notes: String(rel.body ?? "").slice(0, 2000),
          publishedAt: Date.parse(rel.published_at) || Date.now(),
          mandatory: true,
        };
        await rows("app_settings?on_conflict=key", {
          method: "POST",
          headers: MERGE,
          body: JSON.stringify({ key: "update", value, updated_at: new Date().toISOString() }),
        });
        return ok(value);
      } catch (err) {
        return fail(502, `Gagal menghubungi GitHub: ${(err as Error).message}`);
      }
    }

    /* ----------------------------------------------------------------------- katalog ---- */
    // Meneruskan /anime/* ke penyedia. Klien tidak boleh menimpa `source`/`key`.
    if (path.startsWith("/anime/") && method === "GET") {
      const sub = path.slice("/anime/".length);
      const target = new URL(`${CATALOG_BASE}${CATALOG_PATH}/${sub}`);
      for (const [k, v] of q.entries()) {
        if (k === "source" || k === "key") continue;
        target.searchParams.append(k, v);
      }
      target.searchParams.set("source", CATALOG_SOURCE);
      if (CATALOG_KEY) target.searchParams.set("key", CATALOG_KEY);

      try {
        const upstream = await fetch(target, {
          headers: { accept: "application/json", "user-agent": "Kyora/1.0 (Android)" },
        });
        const text = await upstream.text();
        return new Response(text, {
          status: upstream.status,
          headers: { "content-type": "application/json; charset=utf-8" },
        });
      } catch (err) {
        // Jangan bocorkan alamat penyedia ke klien.
        console.error("[kyora] katalog gagal:", (err as Error).message);
        return fail(502, "Katalog sedang tidak bisa dihubungi");
      }
    }

    return fail(404, `Rute tidak dikenal: ${method} ${path}`);
  } catch (err) {
    console.error("[kyora]", method, path, (err as Error).message);
    return fail(500, (err as Error).message || "Kesalahan server");
  }
});
