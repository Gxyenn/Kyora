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

/**
 * OAuth Client ID tipe **Web** dari Google Cloud Console — dipakai memeriksa klaim `aud`
 * sebuah ID token. Nilainya memang publik (ikut tertanam di APK), jadi aman dijadikan
 * nilai bawaan di sini.
 */
const GOOGLE_CLIENT_ID = Deno.env.get("KYORA_GOOGLE_CLIENT_ID") ??
  "836836326925-q767ho4qqb306mnlhj13kshl0nm1p493.apps.googleusercontent.com";

/**
 * `1` (bawaan): identitas wajib dibuktikan dengan ID token Google yang sah.
 * `0`          : mode kompatibilitas darurat untuk APK lama — identitas dipercaya dari isi
 *                permintaan (perilaku lama). Jangan dipakai dalam keadaan normal.
 */
const REQUIRE_GOOGLE = (Deno.env.get("KYORA_REQUIRE_GOOGLE") ?? "1") !== "0";

/**
 * HANYA untuk pengujian lokal (`tools/backend-smoke-test.sh`). Bila menyala, header
 * `x-kyora-test-actor: <sub>|<email>` diterima sebagai identitas tanpa ID token Google.
 * **Jangan pernah** disetel di Supabase.
 */
const TEST_MODE = Deno.env.get("KYORA_TEST_MODE") === "1";

const ADMIN_EMAILS = new Set(
  (Deno.env.get("KYORA_ADMIN_EMAILS") ?? "gxyenndev@gmail.com,gxyenn5@gmail.com")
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
  (Deno.env.get("KYORA_OWNER_EMAILS") ?? "gxyenndev@gmail.com,gxyenn5@gmail.com")
    .split(",")
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean),
);

/** Repo **publik** tempat APK dirilis — dipakai untuk memeriksa versi terbaru. */
const RELEASE_REPO = Deno.env.get("KYORA_RELEASE_REPO") ?? "Gxyenn/Kyora-app";

/**
 * Token GitHub **opsional** untuk membaca rilis.
 *
 * Tanpa token, kuota GitHub hanya 60 permintaan/jam **per alamat IP** — dan alamat IP Edge
 * Function dipakai bersama banyak project, jadi kuota itu bisa habis kapan saja. Kalau diisi
 * (token publik, tanpa izin tulis), kuotanya 5.000/jam.
 *
 * Karena kuota tetap bisa habis, pembacaan rilis punya jalur cadangan yang **sama sekali tidak
 * memakai API GitHub** — lihat [releaseFromRedirect].
 */
const GITHUB_TOKEN = Deno.env.get("KYORA_GITHUB_TOKEN") ?? "";

/** Kunci pengaturan yang boleh disimpan. Menolak kunci lain mencegah data sampah masuk. */
const SETTING_KEYS = new Set(["maintenance", "broadcast", "social", "update"]);

/**
 * Seberapa sering info rilis boleh diambil ulang dari GitHub saat `GET /settings`.
 *
 * Dipakai agar pembaruan terdeteksi **sendiri** setelah APK baru terbit: tanpa ini, satu-satunya
 * pemicu adalah tombol manual di panel pemilik, sehingga pengguna tidak pernah ditawari pembaruan.
 *
 * Batas waktunya juga melindungi kuota GitHub: berapa pun banyaknya permintaan dari aplikasi,
 * GitHub dihubungi paling banyak sekali per [RELEASE_REFRESH_MS].
 */
const RELEASE_REFRESH_MS = 15 * 60 * 1000;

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

/** Email yang berhak menjadi admin karena diatur di sisi server (bukan karena klaim klien). */
const isPrivilegedEmail = (email: string | null | undefined): boolean => {
  const e = String(email ?? "").trim().toLowerCase();
  return !!e && (OWNER_EMAILS.has(e) || ADMIN_EMAILS.has(e));
};

/* -------------------------------------------------------------------------- identitas ---- */

/** Identitas pengguna yang **sudah terbukti** — diambil dari ID token, bukan dari isi permintaan. */
interface Identity {
  sub: string;
  email: string;
  name: string;
  avatar: string;
}

/**
 * Cache hasil verifikasi per ID token. Satu token berlaku ±1 jam, jadi Google hanya dihubungi
 * sekali per token — bukan sekali per permintaan.
 */
const verifiedTokens = new Map<string, Identity & { expMs: number }>();

/**
 * Verifikasi ID token Google.
 *
 * Token diperiksa langsung ke Google (`tokeninfo`), sehingga tanda tangan RS256, masa berlaku,
 * dan penerbitnya (iss) divalidasi oleh Google sendiri. Yang masih harus kita periksa sendiri:
 *
 *   • `aud` harus sama dengan Client ID Web aplikasi ini — mencegah token milik aplikasi lain
 *     dipakai untuk masuk,
 *   • `email_verified` harus benar — email belum tentu terverifikasi,
 *   • `exp` belum lewat.
 *
 * Hasilnya: `sub`, `email`, dan `name` di bawah ini **tidak bisa dipalsukan klien**.
 */
async function verifyGoogleIdToken(idToken: string): Promise<Identity | null> {
  const cached = verifiedTokens.get(idToken);
  if (cached && cached.expMs > Date.now()) return cached;

  try {
    const res = await fetch(`https://oauth2.googleapis.com/tokeninfo?id_token=${enc(idToken)}`);
    if (!res.ok) return null;
    // deno-lint-ignore no-explicit-any
    const d: any = await res.json();

    if (String(d.aud ?? "") !== GOOGLE_CLIENT_ID) return null;
    if (d.email_verified !== true && d.email_verified !== "true") return null;
    const expMs = Number(d.exp) * 1000;
    if (!Number.isFinite(expMs) || expMs <= Date.now()) return null;
    if (!d.sub || !d.email) return null;

    const identity: Identity = {
      sub: String(d.sub),
      email: String(d.email),
      name: String(d.name ?? ""),
      avatar: String(d.picture ?? ""),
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
 * Urutannya:
 *   1. header `x-google-id-token` → diverifikasi (satu-satunya jalur yang sah di produksi),
 *   2. header `x-kyora-test-actor` → **hanya** saat `KYORA_TEST_MODE=1` (pengujian lokal),
 *   3. mode kompatibilitas saat `KYORA_REQUIRE_GOOGLE=0`.
 *
 * Kalau header ID token ada tetapi tidak sah, permintaan **ditolak** — tidak pernah jatuh ke
 * jalur yang lebih lemah.
 */
async function identify(
  req: Request,
  legacySub?: string | null,
  legacyEmail?: string | null,
  legacyName?: string | null,
): Promise<Identity | null> {
  const idToken = req.headers.get("x-google-id-token") ?? "";
  if (idToken) return await verifyGoogleIdToken(idToken);

  if (TEST_MODE) {
    const raw = req.headers.get("x-kyora-test-actor") ?? "";
    if (raw) {
      const [sub, email, name] = raw.split("|");
      if (sub && email) return { sub, email, name: name ?? "", avatar: "" };
    }
  }

  if (!REQUIRE_GOOGLE && legacySub) {
    return { sub: String(legacySub), email: String(legacyEmail ?? ""), name: String(legacyName ?? ""), avatar: "" };
  }

  return null;
}

/** Sama seperti [identify], tetapi sekaligus menyentuh tabel `users` supaya barisnya ada. */
async function identifyAndSave(req: Request, legacy?: { sub?: string | null; email?: string | null; name?: string | null; avatar?: string | null }): Promise<{ id: Identity; row: any } | null> {
  const id = await identify(req, legacy?.sub, legacy?.email, legacy?.name);
  if (!id) return null;
  const saved = await upsertUser({
    id: id.sub,
    email: id.email,
    name: legacy?.name || id.name || id.email.split("@")[0],
    avatar_url: legacy?.avatar || id.avatar,
  });
  return { id, row: saved };
}

/* --------------------------------------------------------------------------------- rilis ---- */

/**
 * Baca rilis terbaru dari repo publik, lalu kembalikan nilainya untuk disimpan di pengaturan.
 *
 * `versionCode` diturunkan dari tag: 1.0 → 10000, 1.2.3 → 10203. Skema ini harus sama dengan
 * `major*10000 + minor*100 + patch` di `app/build.gradle.kts`; kalau berbeda, aplikasi akan
 * mengira ada pembaruan terus-menerus.
 */
/** `1.2.3` → `10203`. Skema ini harus sama dengan `versionCode` di `app/build.gradle.kts`. */
const versionCodeOf = (version: string): number => {
  const parts = version.split(".").map((n) => parseInt(n, 10) || 0);
  return (parts[0] ?? 0) * 10000 + (parts[1] ?? 0) * 100 + (parts[2] ?? 0);
};

/**
 * Jalur utama: API GitHub (paling akurat — termasuk asset dan catatan rilis).
 * Mengembalikan `null` bila ditolak (mis. kuota habis atau GitHub sedang bermasalah), supaya
 * pemanggil bisa memakai jalur cadangan.
 */
// deno-lint-ignore no-explicit-any
async function releaseFromApi(): Promise<any | null> {
  try {
    const res = await fetch(`https://api.github.com/repos/${RELEASE_REPO}/releases/latest`, {
      headers: {
        accept: "application/vnd.github+json",
        "user-agent": "Kyora/1.0",
        ...(GITHUB_TOKEN ? { authorization: `Bearer ${GITHUB_TOKEN}` } : {}),
      },
    });
    if (!res.ok) return null;

    // deno-lint-ignore no-explicit-any
    const rel: any = await res.json();
    const version = String(rel.tag_name ?? "").replace(/^v/i, "");
    // deno-lint-ignore no-explicit-any
    const asset = (rel.assets ?? []).find((a: any) =>
      String(a.name ?? "").toLowerCase().endsWith(".apk")
    );
    if (!version || !asset) return null;

    return {
      version,
      versionCode: versionCodeOf(version),
      url: asset.browser_download_url,
      notes: String(rel.body ?? "").slice(0, 2000),
      publishedAt: Date.parse(rel.published_at) || Date.now(),
      mandatory: true,
    };
  } catch {
    return null;
  }
}

/**
 * Jalur cadangan **tanpa kuota API GitHub**.
 *
 * Halaman `github.com/<repo>/releases/latest` mengalihkan ke alamat tag rilis terbaru
 * (mis. `.../releases/tag/v1.1`), dan alamat berkasnya berbentuk
 * `.../releases/download/v1.1/Kyora-1.1.apk` — keduanya di github.com, bukan api.github.com,
 * jadi tidak terhitung kuota 60/jam.
 *
 * Catatan rilis tidak tersedia di jalur ini, jadi catatan lama dipakai ulang bila versinya sama.
 */
// deno-lint-ignore no-explicit-any
async function releaseFromRedirect(
  previous?: { version: string; notes: string },
): Promise<any | null> {
  try {
    const res = await fetch(`https://github.com/${RELEASE_REPO}/releases/latest`, {
      redirect: "manual",
      headers: { "user-agent": "Kyora/1.0" },
    });
    const location = res.headers.get("location") ?? "";
    const tagRaw = location.split("/tag/")[1] ?? "";
    const tag = tagRaw.split(/[?#]/)[0];
    if (!tag) return null;

    const version = tag.replace(/^v/i, "");
    const url = `https://github.com/${RELEASE_REPO}/releases/download/${tag}/Kyora-${version}.apk`;

    // Pastikan berkasnya benar-benar ada (masih di github.com, tetap tanpa kuota API).
    const head = await fetch(url, {
      method: "HEAD",
      redirect: "manual",
      headers: { "user-agent": "Kyora/1.0" },
    });
    if (head.status >= 400) return null;

    return {
      version,
      versionCode: versionCodeOf(version),
      url,
      // Catatan hanya dipertahankan kalau versinya memang sama; kalau versi baru, catatan lama
      // akan menyesatkan.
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
// deno-lint-ignore no-explicit-any
async function fetchLatestRelease(
  previous?: { version: string; notes: string },
): Promise<any | null> {
  return (await releaseFromApi()) ?? (await releaseFromRedirect(previous));
}

/**
 * Segarkan info rilis kalau nilainya sudah lebih tua dari [RELEASE_REFRESH_MS].
 * Dipanggil dari `GET /settings`, jadi aplikasi selalu melihat rilis terbaru tanpa diminta.
 */
async function refreshReleaseIfStale(): Promise<void> {
  const found = await rows("app_settings?select=value,updated_at&key=eq.update");
  const updatedAt = found[0]?.updated_at ? Date.parse(found[0].updated_at) : 0;
  if (Number.isFinite(updatedAt) && Date.now() - updatedAt < RELEASE_REFRESH_MS) return;

  // Kalau jalur cadangan yang dipakai, catatan rilis lama dipakai ulang hanya bila versinya sama.
  const previous = {
    version: String(found[0]?.value?.version ?? ""),
    notes: String(found[0]?.value?.notes ?? ""),
  };
  const value = await fetchLatestRelease(previous);
  if (!value) return;
  await rows("app_settings?on_conflict=key", {
    method: "POST",
    headers: MERGE,
    body: JSON.stringify({ key: "update", value, updated_at: new Date().toISOString() }),
  });
}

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
  const email = String(u.email ?? "").trim();
  const id = String(u.id ?? "");

  // ── PERAN TIDAK PERNAH DIAMBIL DARI KLIEN ────────────────────────────────────────────────
  // Sebelumnya `role` ikut dibaca dari isi permintaan, sehingga siapa pun bisa mengirim
  // `{"role":"admin"}` lalu menjadi admin. Sekarang hanya dua sumber yang sah:
  //   1. daftar email di KYORA_OWNER_EMAILS / KYORA_ADMIN_EMAILS (diatur di server), dan
  //   2. peran yang **sudah tersimpan di database** (mis. hasil pengangkatan lewat /admins).
  const byId = await rows(`users?select=id,role&id=eq.${enc(id)}`);
  const byEmail = byId.length ? [] : await rows(`users?select=id,role&email=eq.${enc(email)}`);
  // deno-lint-ignore no-explicit-any
  const previousRole = String((byId[0] ?? byEmail[0])?.role ?? "");
  const role = isPrivilegedEmail(email) ? "admin" : previousRole === "admin" ? "admin" : "member";

  // `username` hanya dikirim kalau tidak kosong, supaya nilai lama tidak tertimpa string kosong.
  // deno-lint-ignore no-explicit-any
  const patch: any = {
    email,
    name: u.name ?? "",
    avatar_url: u.avatar_url ?? "",
    role,
  };
  if (u.username) patch.username = u.username;

  if (byId.length) {
    await rows(`users?id=eq.${enc(u.id)}`, {
      method: "PATCH",
      headers: REPR,
      body: JSON.stringify(patch),
    });
  } else if (byEmail.length) {
    await rows(`users?email=eq.${enc(email)}`, {
      method: "PATCH",
      headers: REPR,
      body: JSON.stringify({ ...patch, id }),
    });
  } else {
    await rows("users", {
      method: "POST",
      headers: REPR,
      body: JSON.stringify({ ...patch, id }),
    });
  }

  const saved = await rows(`users?select=*&id=eq.${enc(id)}`);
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
      // `id` dan `email` sengaja DIABAIKAN dari isi permintaan: keduanya diambil dari ID token.
      const me = await identifyAndSave(req, {
        sub: payload.id ?? payload.sub,
        email: payload.email,
        name: payload.name,
        avatar: payload.avatar_url,
      });
      if (!me) return fail(401, "Login Google diperlukan");
      // `username` satu-satunya yang memang milik pengguna dan boleh diubah bebas.
      const saved = payload.username
        ? await upsertUser({ id: me.id.sub, email: me.id.email, name: payload.name ?? me.row?.name ?? "", avatar_url: payload.avatar_url ?? me.row?.avatar_url ?? "", username: payload.username })
        : me.row;
      return ok(saved ? mapUser(saved) : null);
    }

    /* ---------------------------------------------------------------------- bookmark ---- */
    if (path === "/bookmarks" && method === "GET") {
      const me = await identify(req, q.get("sub"));
      if (!me) return fail(401, "Login Google diperlukan");
      const sub = me.sub;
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
      const me = await identify(req, payload.sub);
      if (!me) return fail(401, "Login Google diperlukan");
      if (!a.slug) return fail(400, "anime.slug wajib");
      await rows("bookmarks?on_conflict=user_id,anime_slug", {
        method: "POST",
        headers: MERGE,
        body: JSON.stringify({
          user_id: me.sub,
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
      const me = await identify(req, payload.sub);
      if (!me) return fail(401, "Login Google diperlukan");
      if (!payload.slug) return fail(400, "slug wajib");
      await rows(`bookmarks?user_id=eq.${enc(me.sub)}&anime_slug=eq.${enc(payload.slug)}`, {
        method: "DELETE",
      });
      return ok({ ok: true });
    }

    /* ----------------------------------------------------------------------- riwayat ---- */
    if (path === "/history" && method === "GET") {
      const me = await identify(req, q.get("sub"));
      if (!me) return fail(401, "Login Google diperlukan");
      const sub = me.sub;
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
      const me = await identify(req, payload.sub);
      if (!me) return fail(401, "Login Google diperlukan");
      if (!e.episode_slug) return fail(400, "entry.episode_slug wajib");
      await rows("history?on_conflict=user_id,episode_slug", {
        method: "POST",
        headers: MERGE,
        body: JSON.stringify({
          user_id: me.sub,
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
      const me = await identify(req, payload.sub);
      if (!me) return fail(401, "Login Google diperlukan");
      await rows(`history?user_id=eq.${enc(me.sub)}`, { method: "DELETE" });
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

      // Penulis ditentukan oleh ID token, bukan oleh `author.id` kiriman klien — jadi komentar
      // tidak bisa lagi ditulis atas nama orang lain.
      const me = await identifyAndSave(req, {
        sub: author.id,
        email: author.email,
        name: author.name,
        avatar: author.avatar_url,
      });
      if (!me) return fail(401, "Login Google diperlukan");

      const inserted = await rows("episode_comments", {
        method: "POST",
        headers: REPR,
        body: JSON.stringify({
          episode_slug: payload.episode_slug,
          anime_slug: payload.anime_slug ?? "",
          user_id: me.id.sub,
          parent_id: payload.parent_id || null,
          body: text,
        }),
      });
      const created = mapComment(inserted[0]);
      created.author = {
        id: me.id.sub,
        name: me.row?.name || "Pengguna",
        avatar_url: me.row?.avatar_url ?? "",
        role: resolveRole(me.id.email, me.row?.role),
      };
      return ok(created);
    }

    if (path === "/comments" && method === "DELETE") {
      const payload = await readBody();
      if (!payload.id) return fail(400, "id wajib");

      // Yang diperiksa adalah **yang menghapus**, dan identitasnya datang dari ID token.
      const who = await identify(req, payload.sub, payload.email);
      if (!who) return fail(401, "Login Google diperlukan");

      const target = await rows(`episode_comments?select=user_id&id=eq.${enc(payload.id)}`);
      if (!target.length) return fail(404, "Komentar tidak ditemukan");

      const actorRow = await rows(`users?select=role&id=eq.${enc(who.sub)}`);
      const isOwner = target[0].user_id === who.sub;
      const isAdmin = isPrivilegedEmail(who.email) || actorRow[0]?.role === "admin";
      if (!isOwner && !isAdmin) return fail(403, "Tidak boleh menghapus komentar ini");

      await rows(`episode_comments?id=eq.${enc(payload.id)}`, { method: "DELETE" });
      return ok({ ok: true });
    }

    /* -------------------------------------------------------------------- pengaturan ---- */
    // Dibaca TANPA login: pengumuman dan mode perawatan harus bisa diketahui sebelum masuk,
    // karena keduanya bisa memblokir aplikasi. Isinya bukan rahasia.
    if (path === "/settings" && method === "GET") {
      // Info rilis disegarkan sendiri (paling sering sekali per 15 menit) supaya pengguna
      // ditawari pembaruan begitu APK baru terbit — tanpa perlu ada yang menekan tombol.
      await refreshReleaseIfStale().catch(() => {});
      const found = await rows("app_settings?select=key,value");
      const out: Record<string, unknown> = {};
      // deno-lint-ignore no-explicit-any
      for (const r of found as any[]) out[r.key] = r.value;
      return ok(out);
    }

    // Hanya pemilik yang boleh mengubah.
    if (path === "/settings" && method === "PUT") {
      const payload = await readBody();
      const who = await identify(req, payload.sub, payload.email);
      if (!who) return fail(401, "Login Google diperlukan");
      if (!OWNER_EMAILS.has(who.email.trim().toLowerCase())) {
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
      const who = await identify(req, payload.sub, payload.email);
      if (!who) return fail(401, "Login Google diperlukan");
      if (!OWNER_EMAILS.has(who.email.trim().toLowerCase())) {
        return fail(403, "Hanya pemilik aplikasi yang boleh menambah admin");
      }
      const targetEmail = String(payload.email ?? "").trim().toLowerCase();
      if (!targetEmail) return fail(400, "email wajib");
      if (OWNER_EMAILS.has(targetEmail)) return ok({ ok: true, email: targetEmail });
      const target = await rows(`users?select=id&email=eq.${enc(targetEmail)}`);
      if (!target.length) return fail(404, "Email itu belum pernah masuk ke Kyora");
      await rows(`users?email=eq.${enc(targetEmail)}`, {
        method: "PATCH",
        headers: REPR,
        body: JSON.stringify({ role: "admin", added_by: who.email }),
      });
      return ok({ ok: true, email: targetEmail });
    }

    if (path === "/admins" && method === "DELETE") {
      const payload = await readBody();
      const who = await identify(req, payload.sub, payload.email);
      if (!who) return fail(401, "Login Google diperlukan");
      if (!OWNER_EMAILS.has(who.email.trim().toLowerCase())) {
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
      const who = await identify(req, payload.sub, payload.email);
      if (!who) return fail(401, "Login Google diperlukan");
      if (!OWNER_EMAILS.has(who.email.trim().toLowerCase())) {
        return fail(403, "Hanya pemilik aplikasi yang boleh menyegarkan info rilis");
      }
      try {
        const value = await fetchLatestRelease();
        if (!value) return fail(502, "Rilis terbaru belum memuat berkas APK");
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
