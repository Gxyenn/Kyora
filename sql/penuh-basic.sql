-- ============================================================================================
--  Kyora · SQL PENUH + DATA DASAR (basic)
-- ============================================================================================
--  BERKAS HASIL GABUNGAN — JANGAN DIEDIT TANGAN.
--  Sumber: backend/schema.sql + backend/migrations/*.sql sesuai urutan vps/migrasi.sh,
--  ditambah data dasar yang memang dipakai aplikasi (app_settings, room Chat Global, paket).
--
--  Cara pakai (database Kosong):
--      psql -v ON_ERROR_STOP=1 -1 -f sql/penuh-basic.sql
--  Di VPS, jalankan lewat panel: Database & Backup -> Run SQL, atau:
--      ./vps/sql-jalan.sh
--
--  Berkas ini mencatat dirinya ke kyora_infra.migrasi, sehingga vps/migrasi.sh tahu bahwa
--  skema dasar sudah terpasang dan tidak menjalankan ulang migrasi lama (yang bisa menomori
--  ulang public_id pengguna).
--
--  Tidak ada perintah DROP TABLE / DELETE. Aman untuk database kosong; untuk database yang
--  sudah berisi data, gunakan sql-jalan.sh yang melewati baseline ini.
-- ============================================================================================

-- Peran Supabase dibuat bila belum ada, supaya REVOKE/GRANT di bawah tidak gagal di Postgres
-- kosong. Di VPS, peran ini biasanya sudah dibuat oleh vps/init/00-roles.sh.
DO $peran$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
    CREATE ROLE anon NOLOGIN;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
    CREATE ROLE authenticated NOLOGIN;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN
    CREATE ROLE service_role NOLOGIN BYPASSRLS;
  END IF;
END
$peran$;

GRANT USAGE ON SCHEMA public TO anon, authenticated, service_role;

-- Pencatat berkas SQL yang sudah diterapkan (dipakai vps/sql-jalan.sh).
CREATE TABLE IF NOT EXISTS public.skema_terpasang (
    nama            TEXT PRIMARY KEY,
    checksum        TEXT NOT NULL DEFAULT '',
    keterangan      TEXT NOT NULL DEFAULT '',
    diterapkan_pada TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE SCHEMA IF NOT EXISTS kyora_infra;
CREATE TABLE IF NOT EXISTS kyora_infra.migrasi (
    nama  TEXT PRIMARY KEY,
    waktu TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ============================================================================================
--  BAGIAN 1 — SKEMA DASAR
-- ============================================================================================
-- ============================================================================================
--  Kyora · Skema PostgreSQL
-- ============================================================================================
--  Di VPS diterapkan otomatis oleh vps/migrasi.sh.
--  Semua pernyataan idempoten, aman dijalankan ulang.
--
--  ────────────────────────────────────────────────────────────────────────────────────────────
--  KENAPA ADA BAGIAN "KUNCI AKSES" DI BAWAH
--  ────────────────────────────────────────────────────────────────────────────────────────────
--  PostgREST memaparkan seluruh tabel di schema `public` lewat REST API (PostgREST)
--  yang bisa diakses siapa pun yang memegang **anon key** — dan anon key itu memang dirancang
--  untuk disebar ke klien. Artinya, tanpa pengaman, tabel Kyora bisa dibaca/ditulis orang lain
--  langsung lewat REST, menembus backend.
--
--  Karena itu:
--    1. Row Level Security (RLS) diaktifkan di semua tabel.
--    2. TIDAK ada policy yang dibuat → default-nya MENOLAK semua akses dari anon/authenticated.
--    3. Hak akses anon & authenticated dicabut dari tabel-tabel ini.
--
--  Aplikasi Kyora hanya boleh bicara ke backend Node (backend/server.mjs) yang memakai
--  connection string (role `postgres`, pemilik tabel) — dan pemilik tabel otomatis melewati RLS.
-- ============================================================================================

-- --------------------------------------------------------------------------------- pengguna ----
-- `id` = Google subject (`sub`), stabil dan tidak berubah walau email berubah.
CREATE TABLE IF NOT EXISTS public.users (
    id          TEXT PRIMARY KEY,
    email       TEXT NOT NULL UNIQUE,
    name        TEXT NOT NULL DEFAULT '',
    avatar_url  TEXT NOT NULL DEFAULT '',
    username    TEXT NOT NULL DEFAULT '',
    role        TEXT NOT NULL DEFAULT 'member' CHECK (role IN ('admin', 'member')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- --------------------------------------------------------------------------------- bookmark ----
-- ON UPDATE CASCADE: kalau subject Google sebuah akun berpindah (lihat upsertUser di
-- server.mjs), seluruh bookmark-nya ikut pindah, bukan gagal karena constraint.
CREATE TABLE IF NOT EXISTS public.bookmarks (
    user_id         TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
    anime_slug      TEXT NOT NULL,
    title           TEXT NOT NULL DEFAULT '',
    poster          TEXT NOT NULL DEFAULT '',
    type            TEXT NOT NULL DEFAULT '',
    quality         TEXT NOT NULL DEFAULT '',
    status          TEXT NOT NULL DEFAULT '',
    score           TEXT NOT NULL DEFAULT '',
    episode         TEXT NOT NULL DEFAULT '',
    total_episodes  TEXT NOT NULL DEFAULT '',
    episode_slug    TEXT NOT NULL DEFAULT '',
    source          TEXT NOT NULL DEFAULT '',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, anime_slug)
);
CREATE INDEX IF NOT EXISTS bookmarks_user_idx ON public.bookmarks (user_id, created_at DESC);

-- ---------------------------------------------------------------------------------- riwayat ----
CREATE TABLE IF NOT EXISTS public.history (
    user_id        TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
    episode_slug   TEXT NOT NULL,
    anime_slug     TEXT NOT NULL DEFAULT '',
    anime_title    TEXT NOT NULL DEFAULT '',
    episode_title  TEXT NOT NULL DEFAULT '',
    poster         TEXT NOT NULL DEFAULT '',
    position_ms    BIGINT NOT NULL DEFAULT 0,
    duration_ms    BIGINT NOT NULL DEFAULT 0,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, episode_slug)
);
CREATE INDEX IF NOT EXISTS history_user_idx ON public.history (user_id, updated_at DESC);

-- --------------------------------------------------------------------------------- komentar ----
-- Balasan hanya satu tingkat: `parent_id` menunjuk komentar induk (NULL = komentar utama).
CREATE TABLE IF NOT EXISTS public.episode_comments (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    episode_slug  TEXT NOT NULL,
    anime_slug    TEXT NOT NULL DEFAULT '',
    user_id       TEXT REFERENCES public.users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    parent_id     UUID REFERENCES public.episode_comments(id) ON DELETE CASCADE,
    body          TEXT NOT NULL CHECK (char_length(body) BETWEEN 1 AND 2000),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS comments_episode_idx ON public.episode_comments (episode_slug, created_at DESC);
CREATE INDEX IF NOT EXISTS comments_parent_idx ON public.episode_comments (parent_id);

-- ============================================================================================
--  KUNCI AKSES: matikan jalur REST publik sebelum ada yang sempat memakainya.
-- ============================================================================================

ALTER TABLE public.users            ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.bookmarks        ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.history          ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.episode_comments ENABLE ROW LEVEL SECURITY;

-- Tidak ada CREATE POLICY sama sekali → anon & authenticated tidak punya jalan masuk.
-- Bersihkan policy lama kalau berkas ini dijalankan ulang setelah eksperimen.
DROP POLICY IF EXISTS kyora_public_all ON public.users;
DROP POLICY IF EXISTS kyora_public_all ON public.bookmarks;
DROP POLICY IF EXISTS kyora_public_all ON public.history;
DROP POLICY IF EXISTS kyora_public_all ON public.episode_comments;

REVOKE ALL ON public.users            FROM anon, authenticated;
REVOKE ALL ON public.bookmarks        FROM anon, authenticated;
REVOKE ALL ON public.history          FROM anon, authenticated;
REVOKE ALL ON public.episode_comments FROM anon, authenticated;

-- Sequence/identity tidak dipakai (semua PK eksplisit), tetapi tetap dijaga kalau nanti ada.
REVOKE ALL ON ALL SEQUENCES IN SCHEMA public FROM anon, authenticated;

-- ----------------------------------------------------------------------------------- admin ----
-- Admin ditentukan oleh daftar email di backend (ADMIN_EMAILS di server.mjs); backend juga
-- otomatis menaikkan role saat profil di-upsert. Baris berikut hanya untuk memperbaiki data lama:
--
--     UPDATE public.users SET role = 'admin' WHERE email = 'gxyenndev@gmail.com';

-- ============================================================================================
--  PENGATURAN APLIKASI
-- ============================================================================================
--  Berisi hal-hal yang diubah pemilik (Gxyenn) dari dalam aplikasi dan dibaca semua pengguna:
--  pengumuman, mode perawatan, tautan sosial, dan info versi terbaru.
--
--  Bentuk `value` (JSON):
--    maintenance : {"enabled": true, "title": "...", "message": "...", "until": 1790000000000}
--    broadcast   : {"enabled": true, "title": "...", "message": "...", "link": "https://...",
--                   "linkLabel": "Buka", "delaySeconds": 3}
--    social      : {"github": "...", "instagram": "...", "youtube": "...", "whatsapp": "..."}
--    update      : {"version": "1.1", "versionCode": 2, "url": "https://...apk",
--                   "notes": "...", "mandatory": true}
CREATE TABLE IF NOT EXISTS public.app_settings (
    key        TEXT PRIMARY KEY,
    value      JSONB NOT NULL DEFAULT '{}'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE public.app_settings ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS kyora_public_all ON public.app_settings;
REVOKE ALL ON public.app_settings FROM anon, authenticated;

-- Nilai awal supaya sisi aplikasi selalu menerima bentuk yang pasti.
INSERT INTO public.app_settings (key, value) VALUES
    ('maintenance', '{"enabled": false}'::jsonb),
    ('broadcast',   '{"enabled": false}'::jsonb),
    ('social',      '{}'::jsonb),
    ('update',      '{"version": "1.0", "versionCode": 1, "mandatory": false}'::jsonb),
    -- Tautan halaman Saweria untuk tombol Donate. Webhook Saweria sudah dicabut (2026-12),
    -- jadi tidak ada stream key/secret webhook yang perlu diisi di sini.
    ('donation',    '{"saweria_url": "https://saweria.co/Gxyenn"}'::jsonb)
ON CONFLICT (key) DO NOTHING;

-- ---------------------------------------------------------------------------- hierarki admin ----
-- `added_by` mencatat siapa yang mengangkat admin tersebut.
--
-- Bedanya penting: pemilik (gxyenndev@gmail.com, tanpa `added_by`) boleh mengangkat dan mencabut
-- admin. Admin yang diangkat pemilik **tidak** boleh mengangkat admin lain — jadi penyalahgunaan
-- wewenang tidak bisa menyebar.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS added_by TEXT;

-- Waktu terakhir nama tampilan (username) diubah.
--
-- Dipakai untuk **jeda 1 jam antar pergantian nama**. Ditegakkan di server, bukan hanya di
-- aplikasi: kalau hanya di aplikasi, jeda itu bisa dilewati dengan mengirim permintaan langsung.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS name_changed_at TIMESTAMPTZ;

-- Waktu terakhir **foto profil** dan **background kartu profil** diubah.
--
-- Sama seperti nama: masing-masing hanya boleh diganti **sekali per 24 jam per kolom**. Satu
-- kolom per field (bukan satu penanda gabungan) supaya mengganti background tidak ikut memakan
-- jatah foto, dan sebaliknya. Ditegakkan server; aplikasi hanya menampilkan sisa jedanya.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS avatar_changed_at     TIMESTAMPTZ;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS background_changed_at TIMESTAMPTZ;

-- Pemilik selalu admin, tidak bisa dicabut lewat aplikasi.
UPDATE public.users SET role = 'admin' WHERE email = 'gxyenndev@gmail.com';

-- --------------------------------------------------------------------------- pemeriksaan ------
-- Verifikasi setelah migrasi (harus rls = true semua):
--
--     SELECT relname AS tabel, relrowsecurity AS rls
--       FROM pg_class WHERE relname IN
--            ('users','bookmarks','history','episode_comments','app_settings') ORDER BY relname;

-- --------------------------------------------------------------------------- pemeriksaan ------
-- Verifikasi setelah migrasi (harus rls = true untuk keempat tabel):
--
--     SELECT relname AS tabel, relrowsecurity AS rls
--       FROM pg_class WHERE relname IN
--            ('users','bookmarks','history','episode_comments') ORDER BY relname;

-- ------------------------------------------------------------------------------------ inbox ----
-- Kotak masuk per pengguna: balasan komentar dan **chat dengan pemilik**.
--
-- Kenapa satu tabel untuk dua hal: keduanya sama-sama "pesan yang ditujukan ke satu orang", dan
-- keduanya ditampilkan di panel notifikasi yang sama. Bedanya hanya `kind` dan apakah `thread_key`
-- diisi:
--
--   • kind = 'reply' → pemberitahuan bahwa komentar kita dibalas. `thread_key` kosong karena
--     balasannya hidup di dalam halaman episode, bukan percakapan pribadi.
--   • kind = 'chat'  → percakapan pribadi pengguna ↔ pemilik. `thread_key` memuat pasangan id
--     yang diurutkan (`<id-kecil>|<id-besar>`), jadi kedua arah percakapan berada di kunci yang
--     sama dan bisa diambil sebagai satu percakapan utuh.
--
-- `from_id` disimpan supaya aplikasi tahu siapa lawan bicaranya tanpa perlu memanggil backend
-- berkali-kali. Penulis pesan (dari sisi backend) selalu ditentukan ID token, bukan kiriman klien.
CREATE TABLE IF NOT EXISTS public.inbox (
  id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id     text        NOT NULL,
  kind        text        NOT NULL DEFAULT 'system',
  thread_key  text        NOT NULL DEFAULT '',
  title       text        NOT NULL DEFAULT '',
  body        text        NOT NULL DEFAULT '',
  ref_id      text        NOT NULL DEFAULT '',
  ref_slug    text        NOT NULL DEFAULT '',
  from_id     text        NOT NULL DEFAULT '',
  from_name   text        NOT NULL DEFAULT '',
  from_avatar text        NOT NULL DEFAULT '',
  is_read     boolean     NOT NULL DEFAULT false,
  -- Balasan pesan: id pesan yang dibalas + cuplikannya. Cuplikan disimpan supaya aplikasi bisa
  -- menampilkan kutipannya tanpa perlu meminta pesan lama (yang mungkin sudah dihapus).
  reply_id    text        NOT NULL DEFAULT '',
  reply_preview text      NOT NULL DEFAULT '',
  -- Peran pengirim saat pesan dibuat ('admin'/'member'). Disimpan supaya aplikasi bisa
  -- menampilkan centang biru tanpa perlu memanggil backend lagi.
  from_role   text        NOT NULL DEFAULT '',
  created_at  timestamptz NOT NULL DEFAULT now()
);

-- Kolom yang ditambahkan setelah tabel ini pertama kali dibuat. `CREATE TABLE IF NOT EXISTS`
-- di atas TIDAK menambahkan kolom ke tabel yang sudah ada, jadi perubahan bentuk tabel harus
-- ditulis sebagai ALTER seperti ini.
ALTER TABLE public.inbox ADD COLUMN IF NOT EXISTS reply_id      TEXT NOT NULL DEFAULT '';
ALTER TABLE public.inbox ADD COLUMN IF NOT EXISTS reply_preview TEXT NOT NULL DEFAULT '';
ALTER TABLE public.inbox ADD COLUMN IF NOT EXISTS from_role     TEXT NOT NULL DEFAULT '';

CREATE INDEX IF NOT EXISTS inbox_user_idx   ON public.inbox (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS inbox_thread_idx ON public.inbox (thread_key, created_at);

ALTER TABLE public.inbox ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS kyora_public_all ON public.inbox;
REVOKE ALL ON public.inbox FROM anon, authenticated;

-- --------------------------------------------------------------------------------- sessions ----
-- Token sesi jangka panjang (30 hari) untuk aplikasi.
--
-- Kenapa perlu: ID token Google hanya berlaku ±1 jam, sedangkan sesi aplikasi bertahan berhari-hari.
-- Sebelumnya aplikasi mengirim ID token yang sudah kedaluwarsa, dan backend menolaknya dengan
-- "Login Google diperlukan" — padahal pengguna jelas sudah login. Sekarang, sekali setelah login,
-- aplikasi menukar ID token itu dengan **token sesi** milik Kyora sendiri yang berlaku 30 hari,
-- sehingga tidak ada lagi permintaan yang gagal hanya karena token Google sudah tua.
CREATE TABLE IF NOT EXISTS public.sessions (
  token      text        PRIMARY KEY,
  user_id    text        NOT NULL,
  email      text        NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  expires_at timestamptz NOT NULL
);

CREATE INDEX IF NOT EXISTS sessions_user_idx ON public.sessions (user_id);

ALTER TABLE public.sessions ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.sessions FROM anon, authenticated;

-- Menandai akun admin yang boleh membuka panel Developer, plus label/tag tampilannya.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS tag          TEXT NOT NULL DEFAULT '';
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS is_developer BOOLEAN NOT NULL DEFAULT false;

-- ------------------------------------------------------------------------------------- bans ----
-- Daftar pemblokiran (ban) yang diatur Developer.
--
-- `until_ms = 0` berarti permanen. Alasan wajib diisi supaya pengguna yang diblokir tahu sebabnya
-- ketika popup pemblokiran muncul di aplikasinya.
CREATE TABLE IF NOT EXISTS public.bans (
  user_id   text        PRIMARY KEY,
  email     text        NOT NULL DEFAULT '',
  name      text        NOT NULL DEFAULT '',
  reason    text        NOT NULL DEFAULT '',
  until_ms  bigint      NOT NULL DEFAULT 0,
  banned_by text        NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.bans ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.bans FROM anon, authenticated;

-- Pemilik selalu admin (dan sekarang ada dua akun pemilik).
UPDATE public.users SET role = 'admin' WHERE email IN ('gxyenndev@gmail.com', 'gxyenn5@gmail.com');

-- Verifikasi: harus rls = true semuanya.
--
--     SELECT relname AS tabel, relrowsecurity AS rls
--       FROM pg_class WHERE relname IN
--            ('users','bookmarks','history','episode_comments','app_settings','inbox')
--       ORDER BY relname;


-- ============================================================================================
--  Kyora v2 — migrasi
--  Chat antar-pengguna, Chat Global (room + channel pengumuman), sesi permanen,
--  dan kolom pendukung profil publik.
--  Aman dijalankan berulang (semua pernyataan idempotent).
-- ============================================================================================

-- ------------------------------------------------------------------- profil publik ----
-- `last_seen_at` dipakai kartu profil untuk menampilkan "terakhir dilihat".
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS last_seen_at timestamptz;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS bio          TEXT NOT NULL DEFAULT '';

-- --------------------------------------------------------------------- chat global ----
-- Room/group global yang dikelola Developer dan otomatis tampil di semua pengguna.
--   kind = 'room'         → semua pengguna boleh menulis
--   kind = 'announcement' → hanya Developer yang boleh menulis (read-only bagi pengguna)
CREATE TABLE IF NOT EXISTS public.global_rooms (
    id           uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    slug         text        NOT NULL UNIQUE,
    name         text        NOT NULL,
    description  text        NOT NULL DEFAULT '',
    kind         text        NOT NULL DEFAULT 'room' CHECK (kind IN ('room', 'announcement')),
    icon         text        NOT NULL DEFAULT 'chat',
    sort_order   integer     NOT NULL DEFAULT 0,
    slow_seconds integer     NOT NULL DEFAULT 3,
    is_active    boolean     NOT NULL DEFAULT true,
    created_by   text        NOT NULL DEFAULT '',
    created_at   timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS global_rooms_active_idx ON public.global_rooms (is_active, sort_order, created_at);

-- Pesan di dalam room global. `deleted_at` dipakai untuk moderasi lunak: baris tetap ada
-- supaya balasan yang menunjuk ke pesan itu tidak menggantung, tetapi isinya disembunyikan.
CREATE TABLE IF NOT EXISTS public.global_messages (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    room_id    uuid        NOT NULL REFERENCES public.global_rooms(id) ON DELETE CASCADE,
    user_id    text        REFERENCES public.users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    body       text        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 1000),
    reply_id   uuid        REFERENCES public.global_messages(id) ON DELETE SET NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz,
    deleted_at timestamptz,
    deleted_by text        NOT NULL DEFAULT ''
);
CREATE INDEX IF NOT EXISTS global_messages_room_idx ON public.global_messages (room_id, created_at DESC);
CREATE INDEX IF NOT EXISTS global_messages_user_idx ON public.global_messages (user_id, created_at DESC);

-- Penanda "sudah dibaca sampai kapan" per pengguna per room — dipakai untuk badge belum dibaca.
CREATE TABLE IF NOT EXISTS public.global_reads (
    user_id      text        NOT NULL,
    room_id      uuid        NOT NULL REFERENCES public.global_rooms(id) ON DELETE CASCADE,
    last_read_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, room_id)
);

ALTER TABLE public.global_rooms    ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.global_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.global_reads    ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS kyora_public_all ON public.global_rooms;
DROP POLICY IF EXISTS kyora_public_all ON public.global_messages;
DROP POLICY IF EXISTS kyora_public_all ON public.global_reads;

REVOKE ALL ON public.global_rooms    FROM anon, authenticated;
REVOKE ALL ON public.global_messages FROM anon, authenticated;
REVOKE ALL ON public.global_reads    FROM anon, authenticated;

-- --------------------------------------------------- tekan "belum dibaca" untuk DM ----
-- `inbox.is_read` sudah per baris penerima, jadi tidak perlu kolom baru. Indeks kecil
-- mempercepat hitungan belum dibaca yang dipanggil tiap membuka Chat Manager.
CREATE INDEX IF NOT EXISTS inbox_unread_idx ON public.inbox (user_id, kind, is_read, created_at DESC);
CREATE INDEX IF NOT EXISTS inbox_sender_idx ON public.inbox (from_id, kind, created_at DESC);

-- ------------------------------------------------------------- sesi permanen ----
-- Sesi lama (30 hari) diperpanjang jauh ke depan; login hanya berakhir kalau pengguna
-- menekan Keluar atau akunnya diblokir.
UPDATE public.sessions SET expires_at = '2099-01-01T00:00:00Z'::timestamptz;

-- ------------------------------------------------------------ data awal room ----
INSERT INTO public.global_rooms (slug, name, description, kind, icon, sort_order, slow_seconds, created_by)
VALUES
    ('pengumuman', 'Pengumuman', 'Kabar resmi dari Developer Kyora. Hanya Developer yang bisa menulis di sini.', 'announcement', 'campaign', 0, 60, 'sistem'),
    ('global',     'Global',     'Ruang ngobrol bersama semua pengguna Kyora.',                                    'room',         'chat',     1, 3,  'sistem')
ON CONFLICT (slug) DO NOTHING;

-- Verifikasi: semua tabel inti harus rls = true.
--
--     SELECT relname AS tabel, relrowsecurity AS rls FROM pg_class
--      WHERE relname IN ('users','bookmarks','history','episode_comments','app_settings',
--                        'inbox','sessions','bans','global_rooms','global_messages','global_reads')
--      ORDER BY relname;

-- ============================================================================================
--  Kyora v2.15 — notifikasi balasan & komentar Developer yang disematkan
--  Aman dijalankan berulang (semua pernyataan idempotent).
-- ============================================================================================

-- ------------------------------------------------------------------- perangkat (FCM) ----
-- Token notifikasi per perangkat. `enabled` = sakelar "Kabar episode baru" (siaran episode &
-- rilis); `reply_push` = sakelar "Notifikasi balasan" (komentar dibalas & pesan pribadi).
-- Dipisah supaya mematikan salah satu tidak ikut mematikan yang lain.
CREATE TABLE IF NOT EXISTS public.device_tokens (
    token      text        PRIMARY KEY,
    user_id    text        NOT NULL,
    email      text        NOT NULL DEFAULT '',
    platform   text        NOT NULL DEFAULT 'android',
    enabled    boolean     NOT NULL DEFAULT true,
    reply_push boolean     NOT NULL DEFAULT true,
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS device_tokens_user_idx ON public.device_tokens (user_id, enabled);

ALTER TABLE public.device_tokens ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS kyora_public_all ON public.device_tokens;
REVOKE ALL ON public.device_tokens FROM anon, authenticated;

-- ------------------------------------------------- komentar Developer yang disematkan ----
-- Komentar sematan **nyata** milik pemilik (bisa dibalas, memakai profil aslinya), bukan kartu
-- terpisah di aplikasi. Satu sematan per episode dijaga indeks unik parsial.
ALTER TABLE public.episode_comments ADD COLUMN IF NOT EXISTS pinned boolean NOT NULL DEFAULT false;
CREATE INDEX IF NOT EXISTS comments_pinned_idx ON public.episode_comments (episode_slug, pinned);
CREATE UNIQUE INDEX IF NOT EXISTS episode_comments_one_pinned
    ON public.episode_comments (episode_slug) WHERE pinned;

-- ------------------------------------------------ peringkat Leaderboard (bingkai & tag) ----
-- Pemegang top 1–3 di Leaderboard Level dan Leaderboard Donatur otomatis memakai bingkai dan
-- tag milik posisinya. Kolomnya berisi ANGKA peringkat (1..3; 0 = bukan top 3) yang dihitung
-- server setiap papan dimuat, jadi bila pengguna turun dari top 1 ke top 2, nilai kolomnya
-- berubah menjadi 2 dan bingkai/tag yang sedang dipakai ikut berganti menjadi versi top 2.
-- Kolom ini tidak pernah ditulis klien dan tidak pernah digabung ke `avatar_frame`, sehingga
-- tidak pernah bertumpuk atau tersangkut setelah posisi di papan lepas.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS leader_level_rank INTEGER NOT NULL DEFAULT 0;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS leader_donor_rank INTEGER NOT NULL DEFAULT 0;


-- ============================================================================================
--  BAGIAN 2 — MIGRASI (urutan sama dengan vps/migrasi.sh)
-- ============================================================================================

-- --------------------------------------------------------------------------- 20260926_kyora_v2.sql
-- ============================================================================================
--  Kyora v2 — migrasi
--  Chat antar-pengguna, Chat Global (room + channel pengumuman), sesi permanen,
--  dan kolom pendukung profil publik.
--  Aman dijalankan berulang (semua pernyataan idempotent).
-- ============================================================================================

-- ------------------------------------------------------------------- profil publik ----
-- `last_seen_at` dipakai kartu profil untuk menampilkan "terakhir dilihat".
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS last_seen_at timestamptz;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS bio          TEXT NOT NULL DEFAULT '';

-- --------------------------------------------------------------------- chat global ----
-- Room/group global yang dikelola Developer dan otomatis tampil di semua pengguna.
--   kind = 'room'         → semua pengguna boleh menulis
--   kind = 'announcement' → hanya Developer yang boleh menulis (read-only bagi pengguna)
CREATE TABLE IF NOT EXISTS public.global_rooms (
    id           uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    slug         text        NOT NULL UNIQUE,
    name         text        NOT NULL,
    description  text        NOT NULL DEFAULT '',
    kind         text        NOT NULL DEFAULT 'room' CHECK (kind IN ('room', 'announcement')),
    icon         text        NOT NULL DEFAULT 'chat',
    sort_order   integer     NOT NULL DEFAULT 0,
    slow_seconds int NOT NULL DEFAULT 5,
    is_active    boolean     NOT NULL DEFAULT true,
    created_by   text        NOT NULL DEFAULT '',
    created_at   timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS global_rooms_active_idx ON public.global_rooms (is_active, sort_order, created_at);

-- Pesan di dalam room global. `deleted_at` dipakai untuk moderasi lunak: baris tetap ada
-- supaya balasan yang menunjuk ke pesan itu tidak menggantung, tetapi isinya disembunyikan.
CREATE TABLE IF NOT EXISTS public.global_messages (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    room_id    uuid        NOT NULL REFERENCES public.global_rooms(id) ON DELETE CASCADE,
    user_id    text        REFERENCES public.users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    body       text        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 1000),
    reply_id   uuid        REFERENCES public.global_messages(id) ON DELETE SET NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz,
    deleted_at timestamptz,
    deleted_by text        NOT NULL DEFAULT ''
);
CREATE INDEX IF NOT EXISTS global_messages_room_idx ON public.global_messages (room_id, created_at DESC);
CREATE INDEX IF NOT EXISTS global_messages_user_idx ON public.global_messages (user_id, created_at DESC);

-- Penanda "sudah dibaca sampai kapan" per pengguna per room — dipakai untuk badge belum dibaca.
CREATE TABLE IF NOT EXISTS public.global_reads (
    user_id      text        NOT NULL,
    room_id      uuid        NOT NULL REFERENCES public.global_rooms(id) ON DELETE CASCADE,
    last_read_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, room_id)
);

ALTER TABLE public.global_rooms    ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.global_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.global_reads    ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS kyora_public_all ON public.global_rooms;
DROP POLICY IF EXISTS kyora_public_all ON public.global_messages;
DROP POLICY IF EXISTS kyora_public_all ON public.global_reads;

REVOKE ALL ON public.global_rooms    FROM anon, authenticated;
REVOKE ALL ON public.global_messages FROM anon, authenticated;
REVOKE ALL ON public.global_reads    FROM anon, authenticated;

-- --------------------------------------------------- tekan "belum dibaca" untuk DM ----
-- `inbox.is_read` sudah per baris penerima, jadi tidak perlu kolom baru. Indeks kecil
-- mempercepat hitungan belum dibaca yang dipanggil tiap membuka Chat Manager.
CREATE INDEX IF NOT EXISTS inbox_unread_idx ON public.inbox (user_id, kind, is_read, created_at DESC);
CREATE INDEX IF NOT EXISTS inbox_sender_idx ON public.inbox (from_id, kind, created_at DESC);

-- ------------------------------------------------------------- sesi permanen ----
-- Sesi lama (30 hari) diperpanjang jauh ke depan; login hanya berakhir kalau pengguna
-- menekan Keluar atau akunnya diblokir.
UPDATE public.sessions SET expires_at = '2099-01-01T00:00:00Z'::timestamptz;

-- ------------------------------------------------------------ data awal room ----
INSERT INTO public.global_rooms (slug, name, description, kind, icon, sort_order, slow_seconds, created_by)
VALUES
    ('pengumuman', 'Pengumuman', 'Kabar resmi dari Developer Kyora. Hanya Developer yang bisa menulis di sini.', 'announcement', 'campaign', 0, 60, 'sistem'),
    ('global',     'Global Chat', 'Ruang ngobrol bersama semua pengguna Kyora.',                                  'room',         'chat',     1, 10, 'sistem')
ON CONFLICT (slug) DO NOTHING;

-- Room yang sudah ada disamakan jedanya ke 5 detik (jeda yang diminta untuk semua orang).
UPDATE public.global_rooms SET slow_seconds = 10 WHERE slug = 'global';

-- Verifikasi: semua tabel inti harus rls = true.
--
--     SELECT relname AS tabel, relrowsecurity AS rls FROM pg_class
--      WHERE relname IN ('users','bookmarks','history','episode_comments','app_settings',
--                        'inbox','sessions','bans','global_rooms','global_messages','global_reads')
--      ORDER BY relname;

-- --------------------------------------------------------------------------- 20260928_kyora_reply_push_pinned.sql
-- ============================================================================================
--  Kyora — notifikasi balasan & komentar Developer yang disematkan
--  Aman dijalankan berulang (semua pernyataan idempotent).
-- ============================================================================================
--
--  1) `device_tokens.reply_push` — sakelar "Notifikasi balasan" (komentar dibalas & pesan
--     pribadi). Terpisah dari `enabled` yang mengatur siaran episode/rilis, supaya mematikan
--     salah satu tidak ikut mematikan yang lain.
--
--  2) `episode_comments.pinned` — komentar Developer yang disematkan menjadi **komentar nyata**
--     milik pemilik, sehingga bisa dibalas, memakai profil aslinya, dan tidak lagi tampil
--     sebagai kartu/popup terpisah. Satu sematan per episode dijaga indeks unik parsial.
-- --------------------------------------------------------------------------------------------

ALTER TABLE public.device_tokens
    ADD COLUMN IF NOT EXISTS reply_push boolean NOT NULL DEFAULT true;

ALTER TABLE public.episode_comments
    ADD COLUMN IF NOT EXISTS pinned boolean NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS comments_pinned_idx
    ON public.episode_comments (episode_slug, pinned);

-- Satu komentar sematan per episode (bukan per beberapa baris kalau ada permintaan bersamaan).
CREATE UNIQUE INDEX IF NOT EXISTS episode_comments_one_pinned
    ON public.episode_comments (episode_slug)
    WHERE pinned;

-- Verifikasi:
--   SELECT episode_slug, pinned FROM public.episode_comments WHERE pinned LIMIT 10;

-- --------------------------------------------------------------------------- 20260929_kyora_avatar_owner.sql
-- ============================================================================================
--  Kyora — foto profil, label pemilik
--  Aman dijalankan berulang (semua pernyataan idempotent).
-- ============================================================================================
--
--  1) `users.google_avatar` — foto asli dari akun Google, diingat supaya tombol "hapus foto
--     profil" bisa mengembalikannya (bukan dikosongkan sampai tanpa foto).
--  2) Label pemilik aplikasi disamakan menjadi "Developer".
-- --------------------------------------------------------------------------------------------

ALTER TABLE public.users ADD COLUMN IF NOT EXISTS google_avatar text NOT NULL DEFAULT '';

-- Isi awal: kalau foto yang tersimpan memang foto Google, jadikan itu foto aslinya.
UPDATE public.users
   SET google_avatar = avatar_url
 WHERE google_avatar = ''
   AND avatar_url ILIKE '%googleusercontent.com%';

-- Pemilik aplikasi selalu berlabel "Developer".
UPDATE public.users
   SET tag = 'Developer'
 WHERE email IN ('gxyenndev@gmail.com', 'gxyenn5@gmail.com')
   AND (tag IS NULL OR tag = '');

-- Verifikasi:
--   SELECT email, tag, google_avatar FROM public.users WHERE tag = 'Developer';

-- --------------------------------------------------------------------------- 20261007_kyora_public_id.sql
-- ============================================================================================
--  Kyora · v2.5x — ID publik 1–9 digit
-- ============================================================================================
--  Kolom `public_id` adalah nomor pendek yang dipakai orang lain untuk mencari akun dan
--  membagikan profil. Sebelumnya nilainya berurutan (101, 102, …) sehingga mudah ditebak dan
--  tidak sesuai permintaan.
--
--  Aturan (dijaga juga oleh Edge Function `kyora`):
--    • hanya angka, 1–9 digit, tanpa nol di depan;
--    • pemilik asli = 99999;
--    • Developer mendapat nomor pendek di rentang 9–99998;
--    • pengguna biasa mendapat nomor acak 6–9 digit (kadang nomor cantik).
--
--  Aman dijalankan berulang: semua pernyataan idempotent.
-- ============================================================================================

-- Tipe yang dipakai di project Kyora adalah INTEGER. Angka 1–9 digit (maks 999.999.999)
-- masih masuk rentang int4, jadi tidak perlu bigint.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS public_id integer;

-- Satu nomor hanya boleh dipakai satu akun.
CREATE UNIQUE INDEX IF NOT EXISTS users_public_id_key
  ON public.users (public_id)
  WHERE public_id IS NOT NULL;

-- ── Pemilik asli selalu 99999 ──────────────────────────────────────────────────────────────
-- Lepaskan dulu nomor itu dari baris lain (kalau ada) supaya indeks unik tidak menolak.
UPDATE public.users
   SET public_id = NULL
 WHERE public_id = 99999
   AND lower(email) <> 'gxyenndev@gmail.com';

UPDATE public.users
   SET public_id = 99999
 WHERE lower(email) = 'gxyenndev@gmail.com';

-- ── Developer lain: nomor pendek 99998, 99997, … (khusus yang punya akses panel) ──────────
WITH dev AS (
  SELECT id, row_number() OVER (ORDER BY created_at, id) AS urut
    FROM public.users
   WHERE lower(email) <> 'gxyenndev@gmail.com'
     AND (is_developer = true OR lower(coalesce(tag, '')) = 'developer')
)
UPDATE public.users u
   SET public_id = (99998 - d.urut)::integer
  FROM dev d
 WHERE u.id = d.id
   AND NOT EXISTS (
     SELECT 1 FROM public.users lain WHERE lain.public_id = (99998 - d.urut)::integer
   );

-- ── Pengguna biasa: nomor acak baru 6–9 digit ─────────────────────────────────────────────
-- Nomor lama (101, 102, …) dilepas lebih dulu supaya semuanya benar-benar acak dan tidak
-- berurutan. Nomor pemilik/Developer tidak disentuh.
UPDATE public.users
   SET public_id = NULL
 WHERE lower(email) <> 'gxyenndev@gmail.com'
   AND NOT (is_developer = true OR lower(coalesce(tag, '')) = 'developer');

DO $$
DECLARE
  baris RECORD;
  nomor integer;
BEGIN
  FOR baris IN SELECT id FROM public.users WHERE public_id IS NULL LOOP
    LOOP
      -- 6–9 digit: 100000 … 999999999.
      nomor := 100000 + floor(random() * (999999999 - 100000 + 1))::integer;
      EXIT WHEN NOT EXISTS (SELECT 1 FROM public.users WHERE public_id = nomor);
    END LOOP;
    UPDATE public.users SET public_id = nomor WHERE id = baris.id;
  END LOOP;
END $$;

-- Verifikasi:
--   SELECT email, role, is_developer, tag, public_id
--     FROM public.users ORDER BY created_at;

-- --------------------------------------------------------------------------- 20261203_kyora_profile_background.sql
-- ============================================================================================
--  Kyora — background profil
--
--  Semua pengguna boleh memasang foto latar di kartu profilnya. Fotonya diunggah lewat
--  layanan gambar (Imgur) dan hanya URL-nya yang disimpan di sini.
--
--  background_blur = true  → aplikasi menampilkan latar dengan efek blur.
--  background_url  = ''    → tanpa background (gradien tema bawaan).
--
--  Aman dijalankan berulang.
-- ============================================================================================

ALTER TABLE public.users ADD COLUMN IF NOT EXISTS background_url  TEXT    NOT NULL DEFAULT '';
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS background_blur BOOLEAN NOT NULL DEFAULT false;

-- Verifikasi:
--   SELECT id, username, background_url, background_blur FROM public.users
--    WHERE background_url <> '' LIMIT 20;

-- --------------------------------------------------------------------------- 20261203_kyora_background_media.sql
-- ============================================================================================
--  Kyora — background profil: tipe media
--
--  background_type: 'image' | 'gif' | 'video'
--  Dipakai aplikasi untuk memilih cara menampilkan:
--    image → gambar statis, gif → animasi, video → diputar tanpa suara & berulang.
--
--  Aman dijalankan berulang.
-- ============================================================================================

ALTER TABLE public.users
    ADD COLUMN IF NOT EXISTS background_type TEXT NOT NULL DEFAULT 'image';

-- Background lama semuanya gambar statis.
UPDATE public.users SET background_type = 'image'
 WHERE background_url <> '' AND (background_type IS NULL OR background_type = '');

-- Verifikasi:
--   SELECT public_id, background_type, background_url FROM public.users
--    WHERE background_url <> '' LIMIT 20;

-- --------------------------------------------------------------------------- 20261203_kyora_background_transform.sql
-- ============================================================================================
--  Kyora — background: pengaturan tampilan (zoom & posisi)
--
--  Dipakai terutama untuk GIF/MP4 yang tidak dipotong (agar animasinya utuh):
--    background_scale  : 1.0 = normal, sampai 3.0 = diperbesar
--    background_shift_x/y : geser tampilan, -0.5 .. 0.5 dari lebar/tinggi area
--
--  Aman dijalankan berulang.
-- ============================================================================================

ALTER TABLE public.users ADD COLUMN IF NOT EXISTS background_scale   DOUBLE PRECISION NOT NULL DEFAULT 1;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS background_shift_x DOUBLE PRECISION NOT NULL DEFAULT 0;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS background_shift_y DOUBLE PRECISION NOT NULL DEFAULT 0;

-- Verifikasi:
--   SELECT public_id, background_type, background_scale, background_shift_x, background_shift_y
--     FROM public.users WHERE background_url <> '' LIMIT 20;

-- --------------------------------------------------------------------------- 20261203_kyora_public_id_berurutan.sql
-- ============================================================================================
--  Kyora · ID publik BERURUTAN sesuai urutan pendaftaran
-- ============================================================================================
--  Sebelumnya pengguna biasa mendapat ID acak 6–9 digit (lihat 20261007_kyora_public_id.sql).
--  Sekarang:
--    • pengguna biasa : 1, 2, 3, … sesuai urutan pendaftaran (bukan acak lagi);
--    • pemilik asli   : tetap 99999;
--    • Developer/admin: tetap nomor pendek 9–99998 seperti sebelumnya.
--
--  Nomor urut diambil dari SEQUENCE, jadi dua pendaftaran yang bersamaan tidak mungkin
--  mendapat nomor yang sama. Nomor yang sudah dipakai Developer dilewati.
--
--  Aman dijalankan berulang: semua pernyataan idempotent, dan penomoran ulang selalu
--  menghasilkan urutan yang sama (diurutkan menurut `created_at`).
-- ============================================================================================

-- ── 1. Sequence nomor urut ────────────────────────────────────────────────────────────────
CREATE SEQUENCE IF NOT EXISTS public.users_public_id_urut AS integer START WITH 1;

-- ── 2. Pemilik asli selalu 99999 ──────────────────────────────────────────────────────────
-- Lepaskan dulu nomor itu dari baris lain (kalau ada) supaya indeks unik tidak menolak.
UPDATE public.users
   SET public_id = NULL
 WHERE public_id = 99999
   AND lower(email) <> 'gxyenndev@gmail.com';

UPDATE public.users
   SET public_id = 99999
 WHERE lower(email) = 'gxyenndev@gmail.com';

-- ── 3. Developer / admin: pertahankan nomor pendek 9–99998 ────────────────────────────────
-- ID di luar rentang itu (mis. sisa nomor acak lama) dilepas lalu diganti nomor pendek.
UPDATE public.users
   SET public_id = NULL
 WHERE lower(email) <> 'gxyenndev@gmail.com'
   AND (is_developer = true OR lower(coalesce(tag, '')) = 'developer' OR role = 'admin')
   AND (public_id IS NULL OR public_id < 9 OR public_id > 99998);

DO $$
DECLARE
  baris RECORD;
  nomor integer;
BEGIN
  FOR baris IN
    SELECT id FROM public.users
     WHERE public_id IS NULL
       AND lower(email) <> 'gxyenndev@gmail.com'
       AND (is_developer = true OR lower(coalesce(tag, '')) = 'developer' OR role = 'admin')
     ORDER BY created_at, id
  LOOP
    nomor := 99998;
    WHILE EXISTS (SELECT 1 FROM public.users WHERE public_id = nomor) LOOP
      nomor := nomor - 1;
    END LOOP;
    UPDATE public.users SET public_id = nomor WHERE id = baris.id;
  END LOOP;
END $$;

-- ── 4. Pengguna biasa: nomor berurutan 1, 2, 3, … ─────────────────────────────────────────
-- Dilepas lebih dulu supaya penomoran ulang tidak bentrok dengan indeks unik.
UPDATE public.users
   SET public_id = NULL
 WHERE lower(email) <> 'gxyenndev@gmail.com'
   AND NOT (is_developer = true OR lower(coalesce(tag, '')) = 'developer' OR role = 'admin');

DO $$
DECLARE
  baris RECORD;
  nomor integer := 1;
BEGIN
  FOR baris IN
    SELECT id FROM public.users
     WHERE public_id IS NULL
       AND lower(email) <> 'gxyenndev@gmail.com'
       AND NOT (is_developer = true OR lower(coalesce(tag, '')) = 'developer' OR role = 'admin')
     ORDER BY created_at NULLS LAST, id
  LOOP
    -- Lewati nomor yang sudah dipakai Developer/pemilik.
    WHILE EXISTS (SELECT 1 FROM public.users WHERE public_id = nomor) LOOP
      nomor := nomor + 1;
    END LOOP;
    UPDATE public.users SET public_id = nomor WHERE id = baris.id;
    nomor := nomor + 1;
  END LOOP;
END $$;

-- Sequence dilanjutkan setelah nomor urut terakhir yang dipakai.
-- Hanya nomor pengguna biasa yang dihitung — nomor Developer (99996, 99997, …) tidak boleh
-- membuat nomor urut berikutnya melompat ke 100000.
SELECT setval(
  'public.users_public_id_urut',
  GREATEST(
    (
      SELECT COALESCE(MAX(public_id), 0)
        FROM public.users
       WHERE lower(email) <> 'gxyenndev@gmail.com'
         AND NOT (is_developer = true OR lower(coalesce(tag, '')) = 'developer' OR role = 'admin')
    ),
    0
  ) + 1,
  false
);

-- ── 5. Fungsi alokasi nomor (dipakai Edge Function `kyora`) ───────────────────────────────
CREATE OR REPLACE FUNCTION public.kyora_next_public_id()
RETURNS integer
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  nomor integer;
BEGIN
  LOOP
    nomor := nextval('public.users_public_id_urut');
    EXIT WHEN NOT EXISTS (SELECT 1 FROM public.users WHERE public_id = nomor);
  END LOOP;
  RETURN nomor;
END;
$$;

REVOKE ALL ON FUNCTION public.kyora_next_public_id() FROM PUBLIC;
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
    REVOKE ALL ON FUNCTION public.kyora_next_public_id() FROM anon;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
    REVOKE ALL ON FUNCTION public.kyora_next_public_id() FROM authenticated;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN
    GRANT EXECUTE ON FUNCTION public.kyora_next_public_id() TO service_role;
  END IF;
END $$;

-- Supaya fungsi baru langsung dikenal PostgREST.
NOTIFY pgrst, 'reload schema';

-- Verifikasi:
--   SELECT public_id, email, role, is_developer, tag
--     FROM public.users ORDER BY public_id NULLS LAST;

-- --------------------------------------------------------------------------- 20261203_kyora_staff_requests.sql
-- ============================================================================================
--  Kyora — permintaan persetujuan Developer
--
--  Admin (bukan Developer utama) tidak lagi langsung mengangkat admin atau memblokir akun.
--  Tindakannya dicatat di sini sebagai `pending`, lalu muncul di Panel Developer untuk
--  disetujui atau ditolak. Developer utama (pemilik) tetap berlaku langsung.
--
--  Aman dijalankan berulang (idempotent).
-- ============================================================================================

CREATE TABLE IF NOT EXISTS public.staff_requests (
    id                uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    -- admin  : angkat admin (payload: tag, name, admin_tag_style)
    -- ban    : blokir akun   (payload: until_ms, reason)
    -- unban  : cabut blokir  (payload: {})
    kind              text        NOT NULL CHECK (kind IN ('admin', 'ban', 'unban')),
    target_id         text        NOT NULL,
    target_name       text        NOT NULL DEFAULT '',
    target_email      text        NOT NULL DEFAULT '',
    target_public_id  text        NOT NULL DEFAULT '',
    target_avatar     text        NOT NULL DEFAULT '',
    reason            text        NOT NULL DEFAULT '',
    payload           jsonb       NOT NULL DEFAULT '{}'::jsonb,
    requested_by      text        NOT NULL,
    requested_by_name text        NOT NULL DEFAULT '',
    status            text        NOT NULL DEFAULT 'pending'
                      CHECK (status IN ('pending', 'approved', 'rejected')),
    decided_by        text        NOT NULL DEFAULT '',
    decided_at        timestamptz,
    created_at        timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS staff_requests_pending_idx
    ON public.staff_requests (status, created_at DESC);
CREATE INDEX IF NOT EXISTS staff_requests_target_idx
    ON public.staff_requests (kind, target_id, status);

-- Tidak ada akses langsung dari klien: seluruh operasi lewat Edge Function (service role).
ALTER TABLE public.staff_requests ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS kyora_staff_requests_all ON public.staff_requests;
REVOKE ALL ON public.staff_requests FROM anon, authenticated;

-- Verifikasi:
--   SELECT status, kind, target_name, requested_by_name, created_at
--     FROM public.staff_requests ORDER BY created_at DESC LIMIT 20;

-- --------------------------------------------------------------------------- 20261206_kyora_saweria_donations.sql
-- ============================================================================================
--  Kyora — donasi Saweria & leaderboard donatur
--  Aman dijalankan berulang (semua pernyataan idempotent).
-- ============================================================================================
--
--  Tabel `saweria_donations` menyimpan donasi yang masuk lewat webhook Saweria. Kolom
--  `external_id` (ID transaksi Saweria) unik supaya pengiriman ulang webhook tidak menambah
--  total donasi dua kali. Baris mentah tetap disimpan di `raw` untuk keperluan penyelidikan.
-- --------------------------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS public.saweria_donations (
  id           text        PRIMARY KEY DEFAULT (gen_random_uuid()::text),
  external_id  text        NOT NULL UNIQUE,
  donor_name   text        NOT NULL DEFAULT '',
  donor_email  text        NOT NULL DEFAULT '',
  amount       bigint      NOT NULL DEFAULT 0 CHECK (amount >= 0),
  message      text        NOT NULL DEFAULT '',
  created_at   timestamptz NOT NULL DEFAULT now(),
  verified     boolean     NOT NULL DEFAULT true,
  hidden       boolean     NOT NULL DEFAULT false,
  raw          jsonb       NOT NULL DEFAULT '{}'::jsonb,
  updated_at   timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS saweria_donations_created_idx
  ON public.saweria_donations (created_at DESC);
CREATE INDEX IF NOT EXISTS saweria_donations_donor_idx
  ON public.saweria_donations (lower(donor_name));
CREATE INDEX IF NOT EXISTS saweria_donations_visible_idx
  ON public.saweria_donations (hidden, created_at DESC);

ALTER TABLE public.saweria_donations ENABLE ROW LEVEL SECURITY;

-- Hanya backend (service_role) yang boleh membaca/menulis. Tidak ada policy untuk anon atau
-- authenticated: RLS tanpa policy berarti akses ditolak untuk keduanya.
REVOKE ALL ON public.saweria_donations FROM anon, authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.saweria_donations TO service_role;

-- --------------------------------------------------------------------------------------------
--  Leaderboard donatur.
--  p_period: 'all' (bawaan) | 'month' | 'week'
--  Mengagregasi total donasi per donatur (nama dinormalisasi huruf kecil + spasi tepi),
--  mengurutkan total terbesar, memberi peringkat, dan membatasi 100 baris.
--  Donatur dipetakan ke akun Kyora bila nama/username/email-nya cocok (opsional).
-- --------------------------------------------------------------------------------------------
-- Tipe kembalian berubah di migrasi berikutnya; hapus fungsi (bukan data) supaya bisa diulang.
DROP FUNCTION IF EXISTS public.kyora_donation_leaderboard(text);
CREATE OR REPLACE FUNCTION public.kyora_donation_leaderboard(p_period text DEFAULT 'all')
RETURNS TABLE (
  rank             bigint,
  donor_key        text,
  donor_name       text,
  total            bigint,
  donation_count   bigint,
  last_donation_at timestamptz,
  last_message     text,
  user_id          text,
  avatar_url       text,
  public_id        integer
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  WITH dasar AS (
    SELECT d.*
      FROM public.saweria_donations d
     WHERE d.hidden = false
       AND d.verified = true
       AND CASE lower(coalesce(p_period, 'all'))
             WHEN 'week'  THEN d.created_at >= date_trunc('week', now())
             WHEN 'month' THEN d.created_at >= date_trunc('month', now())
             ELSE true
           END
  ),
  agregat AS (
    SELECT lower(btrim(d.donor_name))                        AS kunci,
           (array_agg(d.donor_name ORDER BY d.created_at DESC))[1] AS nama,
           sum(d.amount)::bigint                             AS total,
           count(*)::bigint                                  AS jumlah,
           max(d.created_at)                                 AS terakhir,
           (array_agg(d.message ORDER BY d.created_at DESC))[1] AS pesan
      FROM dasar d
     GROUP BY lower(btrim(d.donor_name))
  ),
  berperingkat AS (
    SELECT row_number() OVER (ORDER BY total DESC, terakhir ASC, nama ASC) AS peringkat,
           a.*
      FROM agregat a
  )
  SELECT b.peringkat,
         b.kunci,
         b.nama,
         b.total,
         b.jumlah,
         b.terakhir,
         b.pesan,
         u.id,
         u.avatar_url,
         u.public_id
    FROM berperingkat b
    LEFT JOIN LATERAL (
      SELECT x.id, x.avatar_url, x.public_id
        FROM public.users x
       WHERE lower(btrim(coalesce(nullif(x.username, ''), nullif(x.name, ''), x.email))) = b.kunci
          OR lower(btrim(x.email)) = b.kunci
          OR (x.public_id IS NOT NULL AND x.public_id::text = b.kunci)
       LIMIT 1
    ) u ON true
   ORDER BY b.peringkat
   LIMIT 100;
$$;

REVOKE ALL ON FUNCTION public.kyora_donation_leaderboard(text) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.kyora_donation_leaderboard(text) TO service_role;

NOTIFY pgrst, 'reload schema';

-- Verifikasi:
--   SELECT * FROM public.kyora_donation_leaderboard('all');

-- --------------------------------------------------------------------------- 20261206_kyora_donation_link.sql
-- ============================================================================================
--  Kyora — penautan donasi Saweria ke akun Kyora
--  Aman dijalankan berulang (semua pernyataan idempotent).
-- ============================================================================================
--
--  Aturan produk:
--    Donasi hanya dianggap milik seorang pengguna bila DUA hal cocok:
--      1. kolom nama/username pada form Saweria berisi ID Kyora (public_id), dan
--      2. email donatur Saweria sama dengan email akun Kyora (case-insensitive, trim).
--    Hanya donasi dengan `link_status = 'verified'` yang tampil di leaderboard publik.
--    Donasi lain tetap disimpan di `saweria_donations` (tidak dibuang) untuk moderasi.
--
--  Kolom:
--    user_id      — id akun Kyora pemilik donasi (NULL bila tidak tertaut)
--    link_status  — 'verified' (tertaut) | 'none' (belum/tidak tertaut)
--    link_source  — keterangan cara penautan, mis. 'backfill' atau 'webhook:name+email'
-- --------------------------------------------------------------------------------------------

ALTER TABLE public.saweria_donations
  ADD COLUMN IF NOT EXISTS user_id     text,
  ADD COLUMN IF NOT EXISTS link_status text NOT NULL DEFAULT 'none',
  ADD COLUMN IF NOT EXISTS link_source text NOT NULL DEFAULT '';

CREATE INDEX IF NOT EXISTS saweria_donations_user_idx
  ON public.saweria_donations (user_id);

-- --------------------------------------------------------------------------------------------
--  Backfill baris lama.
--  Nama dinormalisasi: buang '#', kata "ID" (huruf besar/kecil), dan semua spasi; hasilnya
--  harus berupa angka murni yang sama dengan public_id seorang pengguna. Email donatur harus
--  sama (case-insensitive, trim) dengan email akun tersebut.
-- --------------------------------------------------------------------------------------------
WITH kandidat AS (
  SELECT d.id,
         nullif(regexp_replace(
           regexp_replace(
             regexp_replace(coalesce(d.donor_name, ''), '#', '', 'g'),
             '[Ii][Dd]', '', 'g'
           ),
           '\s+', '', 'g'
         ), '') AS id_kyora,
         lower(btrim(coalesce(d.donor_email, ''))) AS email_donatur
    FROM public.saweria_donations d
   WHERE d.link_status <> 'verified'
),
cocok AS (
  SELECT k.id, u.id AS user_id
    FROM kandidat k
    JOIN public.users u
      ON u.public_id IS NOT NULL
     AND u.public_id::text = k.id_kyora
   WHERE k.id_kyora ~ '^[0-9]{1,9}$'
     AND k.email_donatur <> ''
     AND lower(btrim(coalesce(u.email, ''))) = k.email_donatur
)
UPDATE public.saweria_donations d
   SET user_id     = c.user_id,
       link_status = 'verified',
       link_source = 'backfill',
       updated_at  = now()
  FROM cocok c
 WHERE d.id = c.id;

-- --------------------------------------------------------------------------------------------
--  Leaderboard donatur — versi baru.
--  HANYA baris tertaut (link_status = 'verified'), yang tidak disembunyikan, dan terverifikasi.
--  p_period: 'all' (bawaan) | 'month' | 'week'
--
--  Tipe kembalian berubah (ada `last_donation_id`), jadi fungsi lama harus dibuang lebih dulu;
--  CREATE OR REPLACE tidak boleh mengubah daftar kolom hasil.
-- --------------------------------------------------------------------------------------------
DROP FUNCTION IF EXISTS public.kyora_donation_leaderboard(text);

CREATE FUNCTION public.kyora_donation_leaderboard(p_period text DEFAULT 'all')
RETURNS TABLE (
  rank             bigint,
  donor_key        text,
  donor_name       text,
  total            bigint,
  donation_count   bigint,
  last_donation_at timestamptz,
  last_message     text,
  user_id          text,
  avatar_url       text,
  public_id        integer,
  last_donation_id text
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  WITH dasar AS (
    SELECT d.*
      FROM public.saweria_donations d
     WHERE d.link_status = 'verified'
       AND d.user_id IS NOT NULL
       AND d.hidden = false
       AND d.verified = true
       AND CASE lower(coalesce(p_period, 'all'))
             WHEN 'week'  THEN d.created_at >= date_trunc('week', now())
             WHEN 'month' THEN d.created_at >= date_trunc('month', now())
             ELSE true
           END
  ),
  agregat AS (
    SELECT d.user_id                                         AS uid,
           sum(d.amount)::bigint                             AS total,
           count(*)::bigint                                  AS jumlah,
           max(d.created_at)                                 AS terakhir,
           (array_agg(d.message    ORDER BY d.created_at DESC))[1] AS pesan,
           (array_agg(d.id         ORDER BY d.created_at DESC))[1] AS id_terakhir
      FROM dasar d
     GROUP BY d.user_id
  ),
  berperingkat AS (
    SELECT row_number() OVER (ORDER BY a.total DESC, a.terakhir ASC, a.uid ASC) AS peringkat,
           a.*
      FROM agregat a
  )
  SELECT b.peringkat,
         b.uid                                             AS donor_key,
         COALESCE(
           nullif(btrim(u.username), ''),
           nullif(btrim(u.name), ''),
           'Donatur'
         )                                                 AS donor_name,
         b.total,
         b.jumlah,
         b.terakhir,
         COALESCE(b.pesan, '')                             AS last_message,
         b.uid                                             AS user_id,
         u.avatar_url,
         u.public_id,
         b.id_terakhir                                     AS last_donation_id
    FROM berperingkat b
    LEFT JOIN public.users u ON u.id = b.uid
   ORDER BY b.peringkat
   LIMIT 100;
$$;

REVOKE ALL ON FUNCTION public.kyora_donation_leaderboard(text) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.kyora_donation_leaderboard(text) TO service_role;

NOTIFY pgrst, 'reload schema';

-- Verifikasi:
--   SELECT * FROM public.kyora_donation_leaderboard('all');
--   SELECT * FROM public.saweria_donations WHERE link_status = 'verified';

-- --------------------------------------------------------------------------- 20261206_kyora_user_xp.sql
-- Kyora: level & XP pengguna. Aman dijalankan berulang.
CREATE TABLE IF NOT EXISTS public.user_xp (
  user_id    text PRIMARY KEY REFERENCES public.users(id) ON DELETE CASCADE,
  xp         bigint NOT NULL DEFAULT 0,
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.user_xp ENABLE ROW LEVEL SECURITY;

-- Menambah XP dari detik tontonan: 100 XP per menit. Detik yang diakui tidak boleh melebihi
-- waktu nyata sejak klaim terakhir (maks 6 jam), jadi permintaan beruntun tidak menghasilkan XP.
CREATE OR REPLACE FUNCTION public.kyora_add_xp(p_user text, p_seconds integer)
RETURNS TABLE (total bigint, gained integer)
LANGUAGE plpgsql
AS $$
DECLARE
  terakhir timestamptz;
  detik    integer;
  tambah   integer;
BEGIN
  INSERT INTO public.user_xp (user_id, updated_at)
  VALUES (p_user, now() - interval '1 hour')
  ON CONFLICT (user_id) DO NOTHING;

  SELECT x.updated_at INTO terakhir FROM public.user_xp x WHERE x.user_id = p_user FOR UPDATE;

  detik := GREATEST(0, LEAST(p_seconds, floor(extract(epoch FROM now() - terakhir))::integer + 2, 21600));
  tambah := round(detik * 100 / 60.0)::integer;

  RETURN QUERY
    UPDATE public.user_xp x
       SET xp = x.xp + tambah, updated_at = now()
     WHERE x.user_id = p_user
    RETURNING x.xp, tambah;
END;
$$;

REVOKE ALL ON FUNCTION public.kyora_add_xp(text, integer) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.kyora_add_xp(text, integer) TO service_role;

-- --------------------------------------------------------------------------- 20261207_kyora_donation_setting.sql
-- ============================================================================
--  Kyora — setelan donasi (donation.saweria_url)
--  Tanggal: 2026-12-07
--
--  Kenapa perlu: dialog Donate hanya membuka tautan kalau `app_settings.donation`
--  berisi `saweria_url` yang diawali http/https. Tanpa baris ini, dialog selalu
--  menampilkan "Donasi belum dibuka" meskipun webhook dan secret sudah benar.
--
--  Nilai di sini hanya TAUTAN Halaman Saweria (yang dibuka donatur), bukan
--  stream key dan bukan URL widget alert. Stream key tetap disimpan sebagai
--  secret `SAWERIA_WEBHOOK_TOKEN` di Edge Functions, tidak pernah masuk repo.
--
--  Sifat migrasi: hanya MENGISI kalau `saweria_url` masih kosong. Kalau nanti
--  diubah lewat Panel Developer / `PUT /settings`, deploy berikutnya TIDAK
--  menimpanya.
-- ============================================================================

INSERT INTO public.app_settings (key, value, updated_at)
VALUES (
  'donation',
  jsonb_build_object('saweria_url', 'https://saweria.co/Gxyenn'),
  now()
)
ON CONFLICT (key) DO UPDATE
SET value = COALESCE(public.app_settings.value, '{}'::jsonb)
            || jsonb_build_object('saweria_url', 'https://saweria.co/Gxyenn'),
    updated_at = now()
WHERE COALESCE(public.app_settings.value ->> 'saweria_url', '') = '';

-- Cek hasilnya:
--   SELECT key, value FROM public.app_settings WHERE key = 'donation';
-- Harus: {"saweria_url": "https://saweria.co/Gxyenn"}

-- --------------------------------------------------------------------------- 20261207_kyora_leader_rank.sql
-- Peringkat papan skor (Leaderboard) untuk Bingkai & Tag peringkat.
--
-- Pemegang top 1–3 di Leaderboard Level maupun Leaderboard Donatur otomatis memakai bingkai
-- dan tag milik posisinya selama ia berada di posisi itu. Nilainya ANGKA peringkat (1..3),
-- bukan gaya beku — jadi bila pemegang turun dari top 1 ke top 2, bingkai/tag yang sedang
-- dipakai berubah sendiri menjadi versi top 2. Keluar dari top 3 → kembali 0 dan bingkai
-- pilihan sendiri tampil lagi.
--
-- Kolom ini dihitung SERVER (lihat `perbaruiPeringkatPapan` di Edge Function), tidak pernah
-- ditulis klien, dan tidak pernah digabung ke `avatar_frame` sehingga tidak pernah bertumpuk.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS leader_level_rank INTEGER NOT NULL DEFAULT 0;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS leader_donor_rank INTEGER NOT NULL DEFAULT 0;

NOTIFY pgrst, 'reload schema';

-- --------------------------------------------------------------------------- 20261208_kyora_affinity.sql
-- Hubungan Afinitas Kyora: permintaan dua arah, batas relasi, dan preferensi profil.
SELECT pg_advisory_xact_lock(20261208);

ALTER TABLE public.users
  ADD COLUMN IF NOT EXISTS affinity_public BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN IF NOT EXISTS affinity_requests_enabled BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE IF NOT EXISTS public.affinity_relationships (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  from_user_id TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
  to_user_id TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
  kind TEXT NOT NULL CHECK (kind IN ('partner', 'friend', 'sibling', 'trusted')),
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'accepted', 'declined', 'cancelled', 'ended')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  closed_at TIMESTAMPTZ,
  CHECK (from_user_id <> to_user_id)
);
CREATE INDEX IF NOT EXISTS affinity_from_idx ON public.affinity_relationships(from_user_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS affinity_to_idx ON public.affinity_relationships(to_user_id, status, created_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS affinity_open_pair_idx
  ON public.affinity_relationships (LEAST(from_user_id, to_user_id), GREATEST(from_user_id, to_user_id))
  WHERE status IN ('pending', 'accepted');
ALTER TABLE public.affinity_relationships ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.affinity_relationships FROM anon, authenticated;

CREATE OR REPLACE FUNCTION public.kyora_affinity_request(p_actor TEXT, p_target TEXT, p_kind TEXT)
RETURNS JSONB LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
  v_enabled BOOLEAN;
  v_last TIMESTAMPTZ;
  v_id UUID;
  v_limit INTEGER;
BEGIN
  IF p_actor = p_target THEN RETURN jsonb_build_object('ok', false, 'error', 'Kamu tidak bisa mengirim permintaan ke diri sendiri.'); END IF;
  IF p_kind IS NULL OR p_kind NOT IN ('partner', 'friend', 'sibling', 'trusted') THEN RETURN jsonb_build_object('ok', false, 'error', 'Jenis hubungan tidak dikenal.'); END IF;
  v_limit := CASE p_kind WHEN 'partner' THEN 1 ELSE 5 END;
  PERFORM id FROM public.users WHERE id IN (p_actor, p_target) ORDER BY id FOR UPDATE;
  IF (SELECT count(*) FROM public.users WHERE id IN (p_actor, p_target)) <> 2 THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Akun tidak ditemukan.');
  END IF;
  SELECT affinity_requests_enabled INTO v_enabled FROM public.users WHERE id = p_target;
  IF NOT COALESCE(v_enabled, TRUE) THEN RETURN jsonb_build_object('ok', false, 'error', 'Pengguna ini sedang tidak menerima permintaan afinitas.'); END IF;
  IF EXISTS (SELECT 1 FROM public.affinity_relationships WHERE LEAST(from_user_id, to_user_id) = LEAST(p_actor, p_target) AND GREATEST(from_user_id, to_user_id) = GREATEST(p_actor, p_target) AND status IN ('pending', 'accepted')) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Sudah ada permintaan atau hubungan aktif dengan pengguna ini.');
  END IF;
  SELECT max(closed_at) INTO v_last FROM public.affinity_relationships
    WHERE LEAST(from_user_id, to_user_id) = LEAST(p_actor, p_target)
      AND GREATEST(from_user_id, to_user_id) = GREATEST(p_actor, p_target)
      AND status IN ('declined', 'ended');
  IF v_last IS NOT NULL AND v_last > now() - interval '24 hours' THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Tunggu 24 jam setelah penolakan atau hubungan berakhir untuk mengirim permintaan baru.');
  END IF;
  IF (SELECT count(*) FROM public.affinity_relationships WHERE status = 'accepted' AND kind = p_kind AND (from_user_id = p_actor OR to_user_id = p_actor)) >= v_limit
     OR (SELECT count(*) FROM public.affinity_relationships WHERE status = 'accepted' AND kind = p_kind AND (from_user_id = p_target OR to_user_id = p_target)) >= v_limit THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Slot untuk jenis hubungan ini sudah penuh.');
  END IF;
  INSERT INTO public.affinity_relationships(from_user_id, to_user_id, kind)
    VALUES (p_actor, p_target, p_kind) RETURNING id INTO v_id;
  RETURN jsonb_build_object('ok', true, 'id', v_id);
EXCEPTION WHEN unique_violation THEN
  RETURN jsonb_build_object('ok', false, 'error', 'Sudah ada permintaan atau hubungan aktif dengan pengguna ini.');
END;
$$;

CREATE OR REPLACE FUNCTION public.kyora_affinity_decide(p_actor TEXT, p_id UUID, p_accept BOOLEAN)
RETURNS JSONB LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
  v_row public.affinity_relationships%ROWTYPE;
  v_limit INTEGER;
BEGIN
  SELECT * INTO v_row FROM public.affinity_relationships WHERE id = p_id;
  IF NOT FOUND THEN RETURN jsonb_build_object('ok', false, 'error', 'Permintaan tidak ditemukan.'); END IF;
  PERFORM id FROM public.users WHERE id IN (v_row.from_user_id, v_row.to_user_id) ORDER BY id FOR UPDATE;
  SELECT * INTO v_row FROM public.affinity_relationships WHERE id = p_id FOR UPDATE;
  IF v_row.to_user_id <> p_actor OR v_row.status <> 'pending' THEN RETURN jsonb_build_object('ok', false, 'error', 'Permintaan ini sudah tidak tersedia.'); END IF;
  IF NOT p_accept THEN
    UPDATE public.affinity_relationships SET status = 'declined', updated_at = now(), closed_at = now() WHERE id = p_id;
    RETURN jsonb_build_object('ok', true, 'status', 'declined', 'other_id', v_row.from_user_id);
  END IF;
  v_limit := CASE v_row.kind WHEN 'partner' THEN 1 ELSE 5 END;
  IF (SELECT count(*) FROM public.affinity_relationships WHERE status = 'accepted' AND kind = v_row.kind AND (from_user_id = v_row.from_user_id OR to_user_id = v_row.from_user_id)) >= v_limit
     OR (SELECT count(*) FROM public.affinity_relationships WHERE status = 'accepted' AND kind = v_row.kind AND (from_user_id = v_row.to_user_id OR to_user_id = v_row.to_user_id)) >= v_limit THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Slot untuk jenis hubungan ini sudah penuh.');
  END IF;
  UPDATE public.affinity_relationships SET status = 'accepted', updated_at = now(), closed_at = NULL WHERE id = p_id;
  RETURN jsonb_build_object('ok', true, 'status', 'accepted', 'other_id', v_row.from_user_id);
END;
$$;

CREATE OR REPLACE FUNCTION public.kyora_affinity_cancel(p_actor TEXT, p_id UUID)
RETURNS JSONB LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE v_other TEXT;
BEGIN
  UPDATE public.affinity_relationships SET status = 'cancelled', updated_at = now(), closed_at = now()
    WHERE id = p_id AND from_user_id = p_actor AND status = 'pending' RETURNING to_user_id INTO v_other;
  IF v_other IS NULL THEN RETURN jsonb_build_object('ok', false, 'error', 'Permintaan ini sudah tidak tersedia.'); END IF;
  RETURN jsonb_build_object('ok', true, 'status', 'cancelled', 'other_id', v_other);
END;
$$;

CREATE OR REPLACE FUNCTION public.kyora_affinity_end(p_actor TEXT, p_id UUID)
RETURNS JSONB LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE v_row public.affinity_relationships%ROWTYPE;
BEGIN
  SELECT * INTO v_row FROM public.affinity_relationships WHERE id = p_id;
  IF NOT FOUND OR v_row.status <> 'accepted' OR p_actor NOT IN (v_row.from_user_id, v_row.to_user_id) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Hubungan ini sudah tidak tersedia.');
  END IF;
  PERFORM id FROM public.users WHERE id IN (v_row.from_user_id, v_row.to_user_id) ORDER BY id FOR UPDATE;
  UPDATE public.affinity_relationships SET status = 'ended', updated_at = now(), closed_at = now()
    WHERE id = p_id AND status = 'accepted';
  IF NOT FOUND THEN RETURN jsonb_build_object('ok', false, 'error', 'Hubungan ini sudah tidak tersedia.'); END IF;
  RETURN jsonb_build_object('ok', true, 'status', 'ended', 'other_id', CASE WHEN p_actor = v_row.from_user_id THEN v_row.to_user_id ELSE v_row.from_user_id END);
END;
$$;

CREATE OR REPLACE FUNCTION public.kyora_affinity_preferences(p_actor TEXT, p_public BOOLEAN, p_requests BOOLEAN)
RETURNS JSONB LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
BEGIN
  UPDATE public.users SET affinity_public = p_public, affinity_requests_enabled = p_requests WHERE id = p_actor;
  IF NOT FOUND THEN RETURN jsonb_build_object('ok', false, 'error', 'Profil tidak ditemukan.'); END IF;
  RETURN jsonb_build_object('ok', true, 'public', p_public, 'requests_enabled', p_requests);
END;
$$;

REVOKE ALL ON FUNCTION public.kyora_affinity_request(TEXT, TEXT, TEXT) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.kyora_affinity_decide(TEXT, UUID, BOOLEAN) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.kyora_affinity_cancel(TEXT, UUID) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.kyora_affinity_end(TEXT, UUID) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.kyora_affinity_preferences(TEXT, BOOLEAN, BOOLEAN) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.kyora_affinity_request(TEXT, TEXT, TEXT) TO service_role;
GRANT EXECUTE ON FUNCTION public.kyora_affinity_decide(TEXT, UUID, BOOLEAN) TO service_role;
GRANT EXECUTE ON FUNCTION public.kyora_affinity_cancel(TEXT, UUID) TO service_role;
GRANT EXECUTE ON FUNCTION public.kyora_affinity_end(TEXT, UUID) TO service_role;
GRANT EXECUTE ON FUNCTION public.kyora_affinity_preferences(TEXT, BOOLEAN, BOOLEAN) TO service_role;

NOTIFY pgrst, 'reload schema';

-- --------------------------------------------------------------------------- 20261208_kyora_edit_pesan.sql
-- Kyora 2.70.0: penanda pesan yang diedit. Aman dijalankan berulang.
ALTER TABLE IF EXISTS public.inbox           ADD COLUMN IF NOT EXISTS edited_at TIMESTAMPTZ;
ALTER TABLE IF EXISTS public.global_messages ADD COLUMN IF NOT EXISTS edited_at TIMESTAMPTZ;

-- --------------------------------------------------------------------------- 20261208_kyora_schema_sync.sql
-- ============================================================================================
--  Kyora · Sinkronisasi skema penuh Edge Function <-> PostgreSQL
--  Aman dijalankan berulang (semua pernyataan idempotent).
-- ============================================================================================

SELECT pg_advisory_xact_lock(20261208);

-- 1. Kolom gaya lencana & bingkai avatar pada tabel users.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS dev_tag_style   TEXT NOT NULL DEFAULT '';
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS admin_tag_style TEXT NOT NULL DEFAULT '';
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS avatar_frame    TEXT NOT NULL DEFAULT '';

-- 2. Tabel pemetaan MAL/AniList & data skip intro/outro + sampel lompatan pengguna.
CREATE TABLE IF NOT EXISTS public.anime_mal (
    anime_slug TEXT        PRIMARY KEY,
    mal_id     INTEGER,
    durasi     INTEGER,
    judul      TEXT        NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
ALTER TABLE public.anime_mal ADD COLUMN IF NOT EXISTS durasi INTEGER;

CREATE TABLE IF NOT EXISTS public.skip_times (
    id             UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    anime_slug     TEXT             NOT NULL,
    episode_number TEXT             NOT NULL DEFAULT '',
    op_start       DOUBLE PRECISION,
    op_end         DOUBLE PRECISION,
    ed_start       DOUBLE PRECISION,
    ed_end         DOUBLE PRECISION,
    sumber         TEXT             NOT NULL DEFAULT 'aniskip',
    updated_at     TIMESTAMPTZ      NOT NULL DEFAULT now(),
    UNIQUE (anime_slug, episode_number)
);
CREATE INDEX IF NOT EXISTS skip_times_slug_idx ON public.skip_times (anime_slug, episode_number);

CREATE TABLE IF NOT EXISTS public.skip_seek_samples (
    id             UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    anime_slug     TEXT        NOT NULL,
    episode_number TEXT        NOT NULL DEFAULT '',
    dari           INTEGER     NOT NULL,
    ke             INTEGER     NOT NULL,
    user_id        TEXT        NOT NULL DEFAULT '',
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS skip_seek_samples_ep_idx ON public.skip_seek_samples (anime_slug, episode_number, created_at DESC);

ALTER TABLE public.anime_mal         ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.skip_times        ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.skip_seek_samples ENABLE ROW LEVEL SECURITY;

REVOKE ALL ON public.anime_mal         FROM anon, authenticated;
REVOKE ALL ON public.skip_times        FROM anon, authenticated;
REVOKE ALL ON public.skip_seek_samples FROM anon, authenticated;

-- 3. Perlebar batas panjang pesan Global Chat agar multi-foto (#imgs ... + caption) aman.
DO $$
DECLARE c_name text;
BEGIN
  SELECT conname INTO c_name
  FROM pg_constraint
  WHERE conrelid = 'public.global_messages'::regclass
    AND contype = 'c'
    AND pg_get_constraintdef(oid) ILIKE '%body%';
  IF c_name IS NOT NULL THEN
    EXECUTE format('ALTER TABLE public.global_messages DROP CONSTRAINT %I', c_name);
  END IF;
  ALTER TABLE public.global_messages
    ADD CONSTRAINT global_messages_body_check CHECK (char_length(body) BETWEEN 1 AND 2000);
EXCEPTION WHEN undefined_table THEN
  NULL;
END $$;

-- 4. Tutup akses langsung client pada tabel user_xp bila sudah ada.
DO $$
BEGIN
  REVOKE ALL ON public.user_xp FROM anon, authenticated;
EXCEPTION WHEN undefined_table THEN
  NULL;
END $$;

NOTIFY pgrst, 'reload schema';

-- --------------------------------------------------------------------------- 20261006_kyora_skip_durasi.sql
-- ============================================================================================
--  Kyora · v2.41 — lewati intro: durasi episode dari AniList
-- ============================================================================================
--  AniSkip mewajibkan `episodeLength` dan menolak permintaan yang panjangnya jauh dari panjang
--  asli episode. Sebelumnya aplikasi selalu mengirim 1440 detik; akibatnya anime berdurasi 12
--  menit (mis. Isekai Quartet) selalu tampil "tidak ada data" — padahal AniSkip punya datanya.
--
--  Kolom `durasi` menyimpan panjang episode resmi (detik) dari AniList, dipakai sebagai
--  panjang cadangan sebelum pemutar tahu durasi sebenarnya. 0 berarti "sudah dicek, AniList
--  tidak memberi durasi".
-- ============================================================================================

ALTER TABLE public.anime_mal ADD COLUMN IF NOT EXISTS durasi INTEGER;

-- --------------------------------------------------------------------------- 20261209_kyora_friendships.sql
-- Permintaan pertemanan dan penegakan akses chat/Afinitas.
SELECT pg_advisory_xact_lock(20261209);

CREATE TABLE IF NOT EXISTS public.friendships (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  requester_id TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
  addressee_id TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
  status TEXT NOT NULL DEFAULT 'pending'
    CHECK (status IN ('pending', 'accepted', 'declined', 'cancelled', 'removed')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  closed_at TIMESTAMPTZ,
  CHECK (requester_id <> addressee_id)
);
CREATE INDEX IF NOT EXISTS friendships_requester_idx ON public.friendships(requester_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS friendships_addressee_idx ON public.friendships(addressee_id, status, created_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS friendships_open_pair_idx
  ON public.friendships (LEAST(requester_id, addressee_id), GREATEST(requester_id, addressee_id))
  WHERE status IN ('pending', 'accepted');
ALTER TABLE public.friendships ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.friendships FROM anon, authenticated;

CREATE OR REPLACE FUNCTION public.kyora_friend_request(p_actor TEXT, p_target TEXT)
RETURNS JSONB LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE v_id UUID;
BEGIN
  IF p_actor = p_target THEN RETURN jsonb_build_object('ok', false, 'error', 'Kamu tidak bisa berteman dengan akun sendiri.'); END IF;
  PERFORM id FROM public.users WHERE id IN (p_actor, p_target) ORDER BY id FOR UPDATE;
  IF (SELECT count(*) FROM public.users WHERE id IN (p_actor, p_target)) <> 2 THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Akun tidak ditemukan.');
  END IF;
  IF EXISTS (
    SELECT 1 FROM public.friendships
    WHERE LEAST(requester_id, addressee_id) = LEAST(p_actor, p_target)
      AND GREATEST(requester_id, addressee_id) = GREATEST(p_actor, p_target)
      AND status IN ('pending', 'accepted')
  ) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Permintaan teman atau pertemanan sudah ada.');
  END IF;
  INSERT INTO public.friendships(requester_id, addressee_id)
    VALUES (p_actor, p_target) RETURNING id INTO v_id;
  RETURN jsonb_build_object('ok', true, 'id', v_id);
EXCEPTION WHEN unique_violation THEN
  RETURN jsonb_build_object('ok', false, 'error', 'Permintaan teman atau pertemanan sudah ada.');
END;
$$;

CREATE OR REPLACE FUNCTION public.kyora_friend_decision(p_actor TEXT, p_id UUID, p_accept BOOLEAN)
RETURNS JSONB LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE v_row public.friendships%ROWTYPE;
BEGIN
  SELECT * INTO v_row FROM public.friendships WHERE id = p_id;
  IF NOT FOUND THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Permintaan teman ini sudah tidak tersedia.');
  END IF;
  IF v_row.addressee_id <> p_actor OR v_row.status <> 'pending' THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Permintaan teman ini sudah tidak tersedia.');
  END IF;
  PERFORM id FROM public.users WHERE id IN (v_row.requester_id, v_row.addressee_id) ORDER BY id FOR UPDATE;
  SELECT * INTO v_row FROM public.friendships WHERE id = p_id FOR UPDATE;
  IF NOT FOUND THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Permintaan teman ini sudah tidak tersedia.');
  END IF;
  IF v_row.addressee_id <> p_actor OR v_row.status <> 'pending' THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Permintaan teman ini sudah tidak tersedia.');
  END IF;
  UPDATE public.friendships SET status = CASE WHEN p_accept THEN 'accepted' ELSE 'declined' END,
    updated_at = now(), closed_at = CASE WHEN p_accept THEN NULL ELSE now() END WHERE id = p_id;
  RETURN jsonb_build_object('ok', true, 'status', CASE WHEN p_accept THEN 'accepted' ELSE 'declined' END,
    'other_id', v_row.requester_id);
END;
$$;

CREATE OR REPLACE FUNCTION public.kyora_friend_cancel(p_actor TEXT, p_id UUID)
RETURNS JSONB LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE v_other TEXT;
BEGIN
  UPDATE public.friendships SET status = 'cancelled', updated_at = now(), closed_at = now()
    WHERE id = p_id AND requester_id = p_actor AND status = 'pending' RETURNING addressee_id INTO v_other;
  IF v_other IS NULL THEN RETURN jsonb_build_object('ok', false, 'error', 'Permintaan teman ini sudah tidak tersedia.'); END IF;
  RETURN jsonb_build_object('ok', true, 'other_id', v_other);
END;
$$;

CREATE OR REPLACE FUNCTION public.kyora_friend_remove(p_actor TEXT, p_id UUID)
RETURNS JSONB LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE v_row public.friendships%ROWTYPE; v_other TEXT;
BEGIN
  SELECT * INTO v_row FROM public.friendships WHERE id = p_id;
  IF NOT FOUND THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Pertemanan ini sudah tidak tersedia.');
  END IF;
  IF v_row.status <> 'accepted' OR p_actor NOT IN (v_row.requester_id, v_row.addressee_id) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Pertemanan ini sudah tidak tersedia.');
  END IF;
  PERFORM id FROM public.users WHERE id IN (v_row.requester_id, v_row.addressee_id) ORDER BY id FOR UPDATE;
  SELECT * INTO v_row FROM public.friendships WHERE id = p_id FOR UPDATE;
  IF NOT FOUND THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Pertemanan ini sudah tidak tersedia.');
  END IF;
  IF v_row.status <> 'accepted' OR p_actor NOT IN (v_row.requester_id, v_row.addressee_id) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Pertemanan ini sudah tidak tersedia.');
  END IF;
  UPDATE public.friendships SET status = 'removed', updated_at = now(), closed_at = now()
    WHERE id = p_id AND status = 'accepted'
    RETURNING CASE WHEN requester_id = p_actor THEN addressee_id ELSE requester_id END INTO v_other;
  IF v_other IS NULL THEN RETURN jsonb_build_object('ok', false, 'error', 'Pertemanan ini sudah tidak tersedia.'); END IF;
  RETURN jsonb_build_object('ok', true, 'other_id', v_other);
END;
$$;

-- Cek di database juga, supaya permintaan Afinitas tidak bisa dibuat lewat jalur selain aplikasi.
CREATE OR REPLACE FUNCTION public.kyora_affinity_requires_friend()
RETURNS TRIGGER LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
BEGIN
  PERFORM id FROM public.users WHERE id IN (NEW.from_user_id, NEW.to_user_id) ORDER BY id FOR SHARE;
  IF NEW.status IN ('pending', 'accepted') AND NOT EXISTS (
    SELECT 1 FROM public.friendships
    WHERE status = 'accepted'
      AND LEAST(requester_id, addressee_id) = LEAST(NEW.from_user_id, NEW.to_user_id)
      AND GREATEST(requester_id, addressee_id) = GREATEST(NEW.from_user_id, NEW.to_user_id)
  ) THEN
    RAISE EXCEPTION 'Berteman dulu sebelum meminta atau menerima Afinitas.';
  END IF;
  RETURN NEW;
END;
$$;
DROP TRIGGER IF EXISTS affinity_requires_friend ON public.affinity_relationships;
CREATE TRIGGER affinity_requires_friend
  BEFORE INSERT OR UPDATE OF status ON public.affinity_relationships
  FOR EACH ROW EXECUTE FUNCTION public.kyora_affinity_requires_friend();

-- Chat DM juga dilindungi di database dan diserialkan dengan proses hapus teman.
CREATE OR REPLACE FUNCTION public.kyora_chat_requires_friend()
RETURNS TRIGGER LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
BEGIN
  IF NEW.kind = 'chat' THEN
    PERFORM id FROM public.users WHERE id IN (NEW.user_id, NEW.from_id) ORDER BY id FOR SHARE;
    IF NOT EXISTS (
      SELECT 1 FROM public.friendships WHERE status = 'accepted'
        AND LEAST(requester_id, addressee_id) = LEAST(NEW.user_id, NEW.from_id)
        AND GREATEST(requester_id, addressee_id) = GREATEST(NEW.user_id, NEW.from_id)
    ) THEN
      RAISE EXCEPTION 'Tambahkan pengguna ini sebagai teman sebelum mengirim chat pribadi.';
    END IF;
  END IF;
  RETURN NEW;
END;
$$;
DROP TRIGGER IF EXISTS chat_requires_friend ON public.inbox;
CREATE TRIGGER chat_requires_friend BEFORE INSERT OR UPDATE OF body ON public.inbox
  FOR EACH ROW EXECUTE FUNCTION public.kyora_chat_requires_friend();

REVOKE ALL ON FUNCTION public.kyora_friend_request(TEXT, TEXT) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.kyora_friend_decision(TEXT, UUID, BOOLEAN) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.kyora_friend_cancel(TEXT, UUID) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.kyora_friend_remove(TEXT, UUID) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.kyora_friend_request(TEXT, TEXT) TO service_role;
GRANT EXECUTE ON FUNCTION public.kyora_friend_decision(TEXT, UUID, BOOLEAN) TO service_role;
GRANT EXECUTE ON FUNCTION public.kyora_friend_cancel(TEXT, UUID) TO service_role;
GRANT EXECUTE ON FUNCTION public.kyora_friend_remove(TEXT, UUID) TO service_role;
NOTIFY pgrst, 'reload schema';

-- --------------------------------------------------------------------------- 20261210_kyora_comment_likes.sql
-- Kyora: suka pada komentar (juga dibuat otomatis oleh edge function).
CREATE TABLE IF NOT EXISTS public.comment_likes (
  comment_id   text NOT NULL,
  user_id      text NOT NULL,
  episode_slug text NOT NULL,
  created_at   timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (comment_id, user_id)
);
CREATE INDEX IF NOT EXISTS comment_likes_episode_idx ON public.comment_likes (episode_slug);
ALTER TABLE public.comment_likes ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.comment_likes FROM anon, authenticated;
NOTIFY pgrst, 'reload schema';

-- --------------------------------------------------------------------------- 20261210_kyora_poll_votes.sql
-- Kyora: suara polling di channel Pengumuman (juga dibuat otomatis oleh edge function).
CREATE TABLE IF NOT EXISTS public.global_poll_votes (
  message_id text NOT NULL,
  user_id    text NOT NULL,
  option     smallint NOT NULL CHECK (option BETWEEN 0 AND 5),
  updated_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (message_id, user_id)
);
ALTER TABLE public.global_poll_votes ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.global_poll_votes FROM anon, authenticated;

-- --------------------------------------------------------------------------- 20261211_kyora_premium_trx.sql
-- Kyora Premium & Panel TRX schema
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS premium_until TIMESTAMPTZ;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS premium_started_at TIMESTAMPTZ;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS premium_package TEXT NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS public.premium_requests (
  id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id          TEXT NOT NULL,
  proof_url        TEXT NOT NULL DEFAULT '',
  note             TEXT NOT NULL DEFAULT '',
  package_id       TEXT NOT NULL DEFAULT '1m',
  package_name     TEXT NOT NULL DEFAULT '1 Bulan',
  duration_days    INTEGER NOT NULL DEFAULT 30,
  amount           INTEGER NOT NULL DEFAULT 5000,
  status           TEXT NOT NULL DEFAULT 'pending',
  rejection_reason TEXT NOT NULL DEFAULT '',
  decided_by       TEXT NOT NULL DEFAULT '',
  checkout_id      TEXT NOT NULL DEFAULT '',
  created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
  decided_at       TIMESTAMPTZ
);

ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS package_id TEXT NOT NULL DEFAULT '1m';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS package_name TEXT NOT NULL DEFAULT '1 Bulan';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS duration_days INTEGER NOT NULL DEFAULT 30;
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS rejection_reason TEXT NOT NULL DEFAULT '';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS decided_by TEXT NOT NULL DEFAULT '';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS checkout_id TEXT NOT NULL DEFAULT '';

CREATE INDEX IF NOT EXISTS premium_requests_status_idx ON public.premium_requests (status, created_at DESC);
CREATE INDEX IF NOT EXISTS premium_requests_user_idx ON public.premium_requests (user_id, created_at DESC);
ALTER TABLE public.premium_requests ENABLE ROW LEVEL SECURITY;

CREATE TABLE IF NOT EXISTS public.premium_checkouts (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id       TEXT NOT NULL,
  package_id    TEXT NOT NULL,
  package_name  TEXT NOT NULL,
  duration_days INTEGER NOT NULL,
  amount        INTEGER NOT NULL,
  qris_payload  TEXT NOT NULL,
  status        TEXT NOT NULL DEFAULT 'created',
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS premium_checkouts_user_idx ON public.premium_checkouts (user_id, created_at DESC);
ALTER TABLE public.premium_checkouts ENABLE ROW LEVEL SECURITY;

-- Satu pengguna hanya boleh punya satu transaksi menunggu (menahan kiriman ganda bersamaan).
DO $$ BEGIN
  CREATE UNIQUE INDEX IF NOT EXISTS premium_requests_satu_pending_idx
    ON public.premium_requests (user_id) WHERE status = 'pending';
EXCEPTION WHEN unique_violation THEN
  RAISE NOTICE 'masih ada transaksi pending ganda, indeks unik dilewati';
END $$;

-- --------------------------------------------------------------------------- 20261211_kyora_profile_cooldown.sql
-- Jeda ganti profil per kolom: nama, foto profil, dan background masing-masing 1× per 24 jam.
--
-- `name_changed_at` sudah ada sejak migrasi awal; dua kolom berikut menambahkan penanda untuk
-- foto dan background supaya mengganti salah satunya tidak memakai jatah field yang lain.
-- Idempoten — aman dijalankan berulang.
SELECT pg_advisory_xact_lock(20261211);

ALTER TABLE public.users ADD COLUMN IF NOT EXISTS avatar_changed_at     TIMESTAMPTZ;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS background_changed_at TIMESTAMPTZ;

-- Perbaikan data lama: `name_changed_at` dulu dipakai untuk jeda 1 jam. Tidak ada yang perlu
-- diubah — nilai lama tetap valid dan hanya memperpanjang jeda ke 24 jam sejak perubahan terakhir.

-- Verifikasi:
--   SELECT column_name FROM information_schema.columns
--    WHERE table_name = 'users'
--      AND column_name IN ('name_changed_at','avatar_changed_at','background_changed_at');

-- --------------------------------------------------------------------------- 20261213_kyora_giveaway_rank.sql
-- Peringkat Leaderboard Giveaway (top 3 pemberi gift/giveaway Premium terbanyak).
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS leader_giveaway_rank INTEGER NOT NULL DEFAULT 0;

-- --------------------------------------------------------------------------- 20261213_kyora_premium_tag_style.sql
-- Gaya badge PREMIUM terpisah untuk Developer/admin yang juga membeli Premium.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS premium_tag_style TEXT NOT NULL DEFAULT '';

-- --------------------------------------------------------------------------- 20261214_kyora_kyrstal.sql
-- Kyora: Kyrstal (mata uang) & koleksi border gacha. Aman dijalankan berulang.
CREATE TABLE IF NOT EXISTS public.user_kyrstal (
  user_id       text PRIMARY KEY REFERENCES public.users(id) ON DELETE CASCADE,
  saldo         bigint NOT NULL DEFAULT 0,
  total_didapat bigint NOT NULL DEFAULT 0,
  pity          integer NOT NULL DEFAULT 0,
  updated_at    timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS public.user_borders (
  user_id    text NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
  border_id  text NOT NULL,
  jumlah     integer NOT NULL DEFAULT 1,
  created_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, border_id)
);
CREATE TABLE IF NOT EXISTS public.kyrstal_bonus_premium (
  request_id text PRIMARY KEY,
  user_id    text NOT NULL,
  jumlah     integer NOT NULL,
  sumber     text NOT NULL DEFAULT 'beli',
  created_at timestamptz NOT NULL DEFAULT now()
);
ALTER TABLE public.kyrstal_bonus_premium ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.kyrstal_bonus_premium FROM anon, authenticated;
ALTER TABLE public.user_kyrstal ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_borders ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.user_kyrstal FROM anon, authenticated;
REVOKE ALL ON public.user_borders FROM anon, authenticated;
NOTIFY pgrst, 'reload schema';

-- --------------------------------------------------------------------------- 20261215_kyora_premium_pembayaran.sql
-- Perbaikan alur pembayaran Premium (QRIS dinamis + webhook DANA).
--
-- Tabel transaksi Premium memang dibaca/ditulis lewat Turso (lihat
-- supabase/functions/kyora/turso.ts), migrasi ini menjaga Supabase tetap punya bentuk yang
-- sama: indeks pengaman approve ganda, indeks pencocokan nominal, dan tabel audit notifikasi.
-- Semua pernyataan idempoten (aman dijalankan berulang), tidak ada tabel/data yang dijatuhkan.

-- 1) Satu checkout hanya boleh menghasilkan satu transaksi Premium.
--    Inilah pengaman terakhir idempotensi: webhook DANA yang dikirim dua kali tidak bisa
--    membuat dua transaksi untuk checkout yang sama.
DO $$ BEGIN
  CREATE UNIQUE INDEX IF NOT EXISTS premium_requests_checkout_unik
    ON public.premium_requests (checkout_id)
    WHERE checkout_id <> '';
EXCEPTION WHEN unique_violation THEN
  RAISE NOTICE 'masih ada checkout_id ganda, indeks unik dilewati';
END $$;

-- 2) Webhook DANA mencocokkan pembayaran lewat nominal + waktu, jadi keduanya diindeks.
CREATE INDEX IF NOT EXISTS premium_checkouts_amount_idx
  ON public.premium_checkouts (amount, created_at DESC);

-- 3) Audit notifikasi DANA: nominal yang terbaca, hasil pencocokan, dan cuplikan teks.
--    Dipakai untuk menjawab "kenapa pembayaran tidak masuk" tanpa menebak.
CREATE TABLE IF NOT EXISTS public.premium_payment_log (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  nominal     INTEGER NOT NULL DEFAULT 0,
  hasil       TEXT NOT NULL DEFAULT '',
  checkout_id TEXT NOT NULL DEFAULT '',
  teks        TEXT NOT NULL DEFAULT '',
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS premium_payment_log_created_idx
  ON public.premium_payment_log (created_at DESC);

ALTER TABLE public.premium_payment_log ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.premium_payment_log FROM anon, authenticated;

-- --------------------------------------------------------------------------- 20261216_kyora_selaras_vps.sql
-- ============================================================================================
--  Kyora · Penyelarasan skema untuk server VPS tunggal (Postgres + PostgREST + sqld)
--
--  Latar belakang: backend menambahkan beberapa kolom/tabel langsung saat boot (bukan lewat
--  berkas migrasi), sehingga database yang dibuat dari backend/schema.sql + daftar migrasi
--  bisa berbeda dari database produksi yang sedang berjalan. Selisih itu membuat vps/migrasi.sh
--  "buta" terhadap bentuk tabel yang sebenarnya. Berkas ini menutup selisih tersebut.
--
--  Semua pernyataan idempotent dan aman dijalankan pada database yang sudah berisi data:
--    • kolom baru memakai ADD COLUMN IF NOT EXISTS;
--    • perubahan tipe hanya dikerjakan bila tipenya masih berbeda, dan memakai USING;
--    • konversi id UUID → BIGINT dibuat lewat DO + pemeriksaan information_schema.
--  Tidak ada baris yang dihapus.
-- ============================================================================================

SELECT pg_advisory_xact_lock(20261216);

-- ------------------------------------------------------------------------------ users --------
-- `activity_public` (sakelar "aktivitas publik" di halaman profil) selama ini hanya dibuat oleh
-- backend saat boot (backend/server/index.ts), jadi dump/migrasi tidak pernah tahu kolom ini ada.
-- Nilai bawaan TRUE = aktivitas terlihat, sama seperti perilaku backend.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS activity_public BOOLEAN NOT NULL DEFAULT TRUE;

-- ------------------------------------------------------- skip_times / skip_seek_samples ------
-- Database produksi memakai id BIGINT + sequence, sedangkan repo membuatnya UUID.
-- Keduanya tidak bisa di-ALTER ... USING (tidak ada cast uuid → bigint), jadi id UUID diganti
-- dengan kolom BIGINT baru yang diisi berurutan, lalu kolom lama dibuang.
-- Id ini hanya dipakai internal (aplikasi mencari baris lewat anime_slug + episode_number),
-- jadi penomoran ulang aman.
DO $selaras$
DECLARE
  jenis text;
BEGIN
  -- ---------------------------------------------------------------- skip_times.id
  SELECT data_type INTO jenis FROM information_schema.columns
   WHERE table_schema = 'public' AND table_name = 'skip_times' AND column_name = 'id';

  IF jenis = 'uuid' THEN
    CREATE SEQUENCE IF NOT EXISTS public.skip_times_id_seq;
    ALTER TABLE public.skip_times DROP CONSTRAINT IF EXISTS skip_times_pkey;
    ALTER TABLE public.skip_times ALTER COLUMN id DROP DEFAULT;
    ALTER TABLE public.skip_times RENAME COLUMN id TO id_lama;
    ALTER TABLE public.skip_times ADD COLUMN id BIGINT;
    UPDATE public.skip_times SET id = nextval('public.skip_times_id_seq');
    ALTER TABLE public.skip_times ALTER COLUMN id SET DEFAULT nextval('public.skip_times_id_seq');
    ALTER TABLE public.skip_times ALTER COLUMN id SET NOT NULL;
    ALTER TABLE public.skip_times ADD CONSTRAINT skip_times_pkey PRIMARY KEY (id);
    ALTER TABLE public.skip_times DROP COLUMN id_lama;
    -- Baru setelah kolom lama dibuang: kalau tidak, sequence ikut terhapus bersama id_lama.
    ALTER SEQUENCE public.skip_times_id_seq OWNED BY public.skip_times.id;
    PERFORM setval('public.skip_times_id_seq',
                   GREATEST(COALESCE((SELECT max(id) FROM public.skip_times), 0), 1),
                   COALESCE((SELECT max(id) FROM public.skip_times), 0) > 0);
  END IF;

  -- ------------------------------------------------------- skip_seek_samples.id
  SELECT data_type INTO jenis FROM information_schema.columns
   WHERE table_schema = 'public' AND table_name = 'skip_seek_samples' AND column_name = 'id';

  IF jenis = 'uuid' THEN
    CREATE SEQUENCE IF NOT EXISTS public.skip_seek_samples_id_seq;
    ALTER TABLE public.skip_seek_samples DROP CONSTRAINT IF EXISTS skip_seek_samples_pkey;
    ALTER TABLE public.skip_seek_samples ALTER COLUMN id DROP DEFAULT;
    ALTER TABLE public.skip_seek_samples RENAME COLUMN id TO id_lama;
    ALTER TABLE public.skip_seek_samples ADD COLUMN id BIGINT;
    UPDATE public.skip_seek_samples SET id = nextval('public.skip_seek_samples_id_seq');
    ALTER TABLE public.skip_seek_samples ALTER COLUMN id SET DEFAULT nextval('public.skip_seek_samples_id_seq');
    ALTER TABLE public.skip_seek_samples ALTER COLUMN id SET NOT NULL;
    ALTER TABLE public.skip_seek_samples ADD CONSTRAINT skip_seek_samples_pkey PRIMARY KEY (id);
    ALTER TABLE public.skip_seek_samples DROP COLUMN id_lama;
    -- Baru setelah kolom lama dibuang: kalau tidak, sequence ikut terhapus bersama id_lama.
    ALTER SEQUENCE public.skip_seek_samples_id_seq OWNED BY public.skip_seek_samples.id;
    PERFORM setval('public.skip_seek_samples_id_seq',
                   GREATEST(COALESCE((SELECT max(id) FROM public.skip_seek_samples), 0), 1),
                   COALESCE((SELECT max(id) FROM public.skip_seek_samples), 0) > 0);
  END IF;
END
$selaras$;

-- Waktu intro/outro: produksi memakai REAL (float4), repo DOUBLE PRECISION (float8).
-- Diselaraskan ke REAL supaya skema hasil migrasi sama dengan database yang berjalan.
-- Nilainya detik dengan pecahan milidetik, jadi rentang float4 sudah lebih dari cukup.
DO $selaras$
DECLARE
  r record;
BEGIN
  FOR r IN
    SELECT table_name, column_name FROM information_schema.columns
     WHERE table_schema = 'public'
       AND table_name IN ('skip_times', 'skip_seek_samples')
       AND column_name IN ('op_start', 'op_end', 'ed_start', 'ed_end')
       AND data_type = 'double precision'
  LOOP
    EXECUTE format('ALTER TABLE public.%I ALTER COLUMN %I TYPE real USING %I::real',
                   r.table_name, r.column_name, r.column_name);
  END LOOP;
END
$selaras$;

-- --------------------------------------------------------------------------- catatan ---------
-- Tabel-tabel yang hanya ada di sqld (kyora_meta, premium_gifts, premium_gift_claims,
-- premium_hidden) TIDAK dibuat di sini: skemanya milik backend/server/turso.ts dan dibuat
-- otomatis oleh sqld saat backend pertama menyala.

-- --------------------------------------------------------------------------- 20261217_kyora_premium_manual.sql
-- Premium manual: pembeli mengunggah bukti bayar, Developer Utama menyetujui/menolak.
--
-- Tabel `premium_requests` dibaca/ditulis lewat sqld (Turso lokal) untuk data transaksi, tetapi
-- Supabase/Postgres tetap dibuat berbentuk sama supaya panel, backup, dan pemulihan konsisten.
-- Semua pernyataan idempoten (aman dijalankan berulang), tidak ada data yang dihapus.

ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS proof_url TEXT NOT NULL DEFAULT '';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS note TEXT NOT NULL DEFAULT '';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS status TEXT NOT NULL DEFAULT 'pending';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS rejection_reason TEXT NOT NULL DEFAULT '';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS decided_by TEXT NOT NULL DEFAULT '';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS checkout_id TEXT NOT NULL DEFAULT '';
ALTER TABLE public.premium_requests ADD COLUMN IF NOT EXISTS decided_at TIMESTAMPTZ;

-- Antrean verifikasi & riwayat per pengguna.
CREATE INDEX IF NOT EXISTS premium_requests_status_idx
  ON public.premium_requests (status, created_at DESC);
CREATE INDEX IF NOT EXISTS premium_requests_user_idx
  ON public.premium_requests (user_id, created_at DESC);

-- Bukti bayar yang sama tidak boleh dipakai dua kali.
CREATE INDEX IF NOT EXISTS premium_requests_proof_idx
  ON public.premium_requests (proof_url)
  WHERE proof_url <> '';

-- Satu pengguna hanya boleh punya satu pengajuan menunggu.
DO $$ BEGIN
  CREATE UNIQUE INDEX IF NOT EXISTS premium_requests_satu_pending_idx
    ON public.premium_requests (user_id) WHERE status = 'pending';
EXCEPTION WHEN unique_violation THEN
  RAISE NOTICE 'masih ada transaksi pending ganda, indeks unik dilewati';
END $$;

ALTER TABLE public.premium_requests ENABLE ROW LEVEL SECURITY;

-- --------------------------------------------------------------------------- 20261218_kyora_paket.sql
-- ============================================================================================
--  Kyora — daftar paket Premium untuk panel VPS
-- ============================================================================================
--  Backend menyimpan daftar paket sebagai konstanta (PREMIUM_PACKAGES di
--  backend/server/index.ts) karena harga ikut menentukan QRIS dinamis. Tabel ini adalah
--  salinan baca-saja untuk panel VPS, supaya pratinjau paket bisa dibaca langsung dari
--  database tanpa menebak isi kode.
--
--  Sumber kebenaran tetap konstanta backend. Saat harga berubah di kode, perbarui juga
--  baris di sini lewat migrasi BARU (jangan mengubah berkas migrasi lama).
--
--  Aman dijalankan berulang: tidak ada data pengguna yang disentuh.
-- ============================================================================================

CREATE TABLE IF NOT EXISTS public.packages (
    id             TEXT PRIMARY KEY,
    name           TEXT NOT NULL,
    price          INTEGER NOT NULL CHECK (price > 0),
    duration_days  INTEGER NOT NULL CHECK (duration_days > 0),
    duration_label TEXT NOT NULL DEFAULT '',
    active         BOOLEAN NOT NULL DEFAULT true,
    sort_order     INTEGER NOT NULL DEFAULT 0,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE public.packages ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.packages FROM anon, authenticated;

INSERT INTO public.packages (id, name, price, duration_days, duration_label, sort_order) VALUES
    ('1w', '1 Minggu', 5000,  7,   '1 Minggu', 1),
    ('1m', '1 Bulan',  10000, 30,  '1 Bulan',  2),
    ('2m', '2 Bulan',  15000, 60,  '2 Bulan',  3),
    ('4m', '4 Bulan',  30000, 120, '4 Bulan',  4),
    ('6m', '6 Bulan',  45000, 180, '6 Bulan',  5),
    ('1y', '1 Tahun',  65000, 365, '1 Tahun',  6)
ON CONFLICT (id) DO NOTHING;

NOTIFY pgrst, 'reload schema';

-- Verifikasi:
--   SELECT id, name, price, duration_days FROM public.packages ORDER BY sort_order;


-- ============================================================================================
--  BAGIAN 3 — DATA DASAR (BASIC)
-- ============================================================================================
--  Sebagian besar data dasar sudah dibuat oleh schema.sql/migrasi (app_settings + 2 room
--  Chat Global). Di bawah ini hanya penegasan idempoten supaya database kosong selalu punya
--  bentuk yang dipakai aplikasi.
-- ============================================================================================

INSERT INTO public.app_settings (key, value) VALUES
    ('maintenance', '{"enabled": false}'::jsonb),
    ('broadcast',   '{"enabled": false}'::jsonb),
    ('social',      '{}'::jsonb),
    ('update',      '{"version": "1.0", "versionCode": 1, "mandatory": false}'::jsonb),
    -- Limit gift & klaim Premium (lihat migrasi 20261221). Semua kunci berbasis HARI Premium.
    ('gift_limits', '{"gift_maks_hari_per_user": 30, "jendela_gift_hari": 1,
                      "gift_maks_hari_chat_global": 30, "gift_maks_hari_komentar": 30,
                      "pribadi_hari": 30, "klaim_hari": 30, "klaim_maks_jam": 60,
                      "reset_jam": 6, "jendela_klaim_hari": 1}'::jsonb)
ON CONFLICT (key) DO NOTHING;

INSERT INTO public.global_rooms (slug, name, description, kind, icon, sort_order, slow_seconds, created_by)
VALUES
    ('pengumuman', 'Pengumuman', 'Kabar resmi dari Developer Kyora. Hanya Developer yang bisa menulis di sini.', 'announcement', 'campaign', 0, 60, 'sistem'),
    ('global',     'Global',     'Ruang ngobrol bersama semua pengguna Kyora.',                                  'room',         'chat',     1, 3,  'sistem')
ON CONFLICT (slug) DO NOTHING;


-- ============================================================================================
--  BAGIAN 3b — MEDIA DI DATABASE SENDIRI (migrasi 20261219)
--  Disalin dari backend/migrations/20261219_kyora_media.sql.
-- ============================================================================================

-- ============================================================================================
--  Kyora — media di database sendiri
-- ============================================================================================
--  Foto profil, background profil, dan bukti bayar Premium tidak lagi disimpan sebagai URL ke
--  layanan gambar publik (Imgur/catbox.moe). Binernya disimpan di tabel ini, dan yang dipakai
--  di seluruh aplikasi hanya tautan internal `/media/<id>`.
--
--  Catatan penting:
--    • `id` UUID acak — tautan tidak bisa ditebak, karena `GET /media/<id>` memang publik
--      (dipakai <img> dan Coil yang tidak mengirim token).
--    • `data` NOT NULL: baris tanpa biner tidak pernah dibuat.
--    • `sha256` dipakai sebagai ETag dan untuk dedupe per pengguna: mengunggah gambar yang
--      sama dua kali tidak menambah kuota.
--    • `ukuran` = panjang biner dalam byte (dijaga CHECK agar tidak bisa berbeda dari `data`).
--    • Baris ikut terhapus bila akun pengguna dihapus (ON DELETE CASCADE).
--
--  Aman dijalankan berulang (IF NOT EXISTS).
-- ============================================================================================

CREATE TABLE IF NOT EXISTS public.media (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
    kind       TEXT NOT NULL CHECK (kind IN ('avatar', 'background', 'bukti', 'lain')),
    mime       TEXT NOT NULL CHECK (mime IN ('image/jpeg', 'image/png', 'image/webp')),
    ukuran     INTEGER NOT NULL CHECK (ukuran > 0),
    sha256     TEXT NOT NULL,
    data       BYTEA NOT NULL,
    lebar      INTEGER,
    tinggi     INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT media_ukuran_cocok CHECK (octet_length(data) = ukuran)
);

COMMENT ON TABLE  public.media            IS 'Biner media Kyora (avatar, background, bukti bayar) — pengganti URL Imgur/catbox.';
COMMENT ON COLUMN public.media.id         IS 'UUID acak; dipakai sebagai tautan publik /media/<id> dan tidak boleh ditebak.';
COMMENT ON COLUMN public.media.user_id    IS 'Pemilik media (public.users.id, yaitu sub Google).';
COMMENT ON COLUMN public.media.kind       IS 'avatar | background | bukti | lain.';
COMMENT ON COLUMN public.media.mime       IS 'Tipe MIME tersimpan; hanya JPEG, PNG, atau WebP.';
COMMENT ON COLUMN public.media.ukuran     IS 'Panjang biner dalam byte.';
COMMENT ON COLUMN public.media.sha256     IS 'SHA-256 heksadesimal biner; dipakai sebagai ETag dan kunci dedupe per pengguna.';
COMMENT ON COLUMN public.media.data       IS 'Isi berkas (bytea). Database ikut tumbuh; lihat DOKUMENTASI.md soal perkiraan ruang.';
COMMENT ON COLUMN public.media.lebar      IS 'Lebar piksel bila bisa dibaca dari header gambar.';
COMMENT ON COLUMN public.media.tinggi     IS 'Tinggi piksel bila bisa dibaca dari header gambar.';
COMMENT ON COLUMN public.media.created_at IS 'Waktu unggah.';

-- Daftar media milik satu pengguna menurut jenisnya (dipakai kuota & panel).
CREATE INDEX IF NOT EXISTS media_user_kind_idx ON public.media (user_id, kind, created_at DESC);
-- Dedupe: satu pengguna tidak menyimpan biner yang sama dua kali.
CREATE UNIQUE INDEX IF NOT EXISTS media_user_sha_idx ON public.media (user_id, sha256);
-- Pembersihan media yatim & statistik.
CREATE INDEX IF NOT EXISTS media_created_idx ON public.media (created_at DESC);

ALTER TABLE public.media ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.media FROM anon, authenticated;

NOTIFY pgrst, 'reload schema';

-- Verifikasi:
--   SELECT kind, count(*), pg_size_pretty(sum(ukuran)::bigint) FROM public.media GROUP BY kind;

-- ============================================================================================
--  MIGRASI 20261220 — kebijakan media hibrida (kind 'qris')
-- ============================================================================================
-- ============================================================================================
--  Kyora — kebijakan media hibrida
-- ============================================================================================
--  Keputusan pemilik (final):
--    • Database (`public.media`): avatar, bukti transfer/TRX, dan gambar QRIS statis.
--    • Layanan luar (Imgur → catbox.moe): chat global, gift, background profil, stiker.
--
--  Migrasi ini hanya MENAMBAH jenis `qris` ke CHECK yang sudah ada. Jenis `background` dan
--  `lain` sengaja tetap diizinkan di tingkat skema supaya baris warisan (hasil commit 4a0412f)
--  tidak membuat migrasi gagal sebelum dipindahkan dengan `vps/media-pindah.sh`. Backend tetap
--  menolak unggahan baru untuk kedua jenis itu lewat satu fungsi kebijakan (`tujuanMedia`).
--
--  Aman dijalankan berulang (idempoten).
-- ============================================================================================

DO $media$
DECLARE
  nama_check text;
BEGIN
  -- Nama constraint dibuat otomatis oleh Postgres saat tabel dibuat pada 20261219.
  SELECT c.conname INTO nama_check
    FROM pg_constraint c
    JOIN pg_class t ON t.oid = c.conrelid
    JOIN pg_namespace n ON n.oid = t.relnamespace
   WHERE n.nspname = 'public' AND t.relname = 'media' AND c.contype = 'c'
     AND pg_get_constraintdef(c.oid) LIKE '%kind%'
   LIMIT 1;

  IF nama_check IS NOT NULL THEN
    EXECUTE format('ALTER TABLE public.media DROP CONSTRAINT %I', nama_check);
  END IF;

  ALTER TABLE public.media
    ADD CONSTRAINT media_kind_check
    CHECK (kind IN ('avatar', 'bukti', 'qris', 'background', 'lain'));
END
$media$;

COMMENT ON TABLE  public.media      IS 'Biner media Kyora: avatar, bukti bayar, dan gambar QRIS. Media lain (chat/gift/background/stiker) di layanan luar.';
COMMENT ON COLUMN public.media.kind IS 'avatar | bukti | qris (aktif). background | lain hanya baris warisan yang menunggu vps/media-pindah.sh.';

NOTIFY pgrst, 'reload schema';

-- Verifikasi:
--   SELECT kind, count(*) FROM public.media GROUP BY kind ORDER BY kind;
--   SELECT conname, pg_get_constraintdef(oid) FROM pg_constraint
--    WHERE conrelid = 'public.media'::regclass AND contype = 'c';



-- ============================================================================================
--  MIGRASI 20261221 — limit gift & klaim Premium berbasis hari
--  Disalin apa adanya dari backend/migrations/20261221_kyora_limit_gift.sql.
-- ============================================================================================
-- ============================================================================================
--  Kyora — limit gift & klaim Premium berbasis HARI (bukan jumlah kiriman)
-- ============================================================================================
--  Perubahan aturan (diputuskan pemilik):
--    • Gift ke user yang sama dibatasi TOTAL HARI Premium per jendela, bukan lagi pasangan
--      "berapa hari × berapa kali kirim". Kunci lamanya (`pribadi_per_user`) dihapus.
--    • Gift di Chat Global dan gift di Komentar punya setelan terpisah.
--    • Klaim ditutup bila sisa Premium penerima sudah mencapai `klaim_maks_jam` (0 = nonaktif).
--    • `reset_jam` dipakai untuk SEMUA jendela (gift, klaim); `jendela_pribadi_hari` diganti
--      nama menjadi `jendela_gift_hari`.
--
--  Nilai yang sudah ada TIDAK ditimpa: bawaan digabung di bawah nilai lama
--  (`bawaan || lama`), lalu kunci usang dibuang. Aman dijalankan berulang (idempoten).
-- ============================================================================================

SELECT pg_advisory_xact_lock(20261221);

INSERT INTO public.app_settings (key, value, updated_at)
VALUES (
  'gift_limits',
  '{
    "gift_maks_hari_per_user": 30,
    "jendela_gift_hari": 1,
    "gift_maks_hari_chat_global": 30,
    "gift_maks_hari_komentar": 30,
    "pribadi_hari": 30,
    "klaim_hari": 30,
    "klaim_maks_jam": 60,
    "reset_jam": 6,
    "jendela_klaim_hari": 1
  }'::jsonb,
  now()
)
ON CONFLICT (key) DO UPDATE
SET value = (
      '{
        "gift_maks_hari_per_user": 30,
        "jendela_gift_hari": 1,
        "gift_maks_hari_chat_global": 30,
        "gift_maks_hari_komentar": 30,
        "pribadi_hari": 30,
        "klaim_hari": 30,
        "klaim_maks_jam": 60,
        "reset_jam": 6,
        "jendela_klaim_hari": 1
      }'::jsonb
      || COALESCE(public.app_settings.value, '{}'::jsonb)
    )
    - 'pribadi_per_user'
    - 'jendela_pribadi_hari',
    updated_at = now();

NOTIFY pgrst, 'reload schema';

-- Verifikasi:
--   SELECT key, value FROM public.app_settings WHERE key = 'gift_limits';
--   -- gift_maks_hari_per_user, gift_maks_hari_chat_global, gift_maks_hari_komentar,
--   -- klaim_maks_jam, jendela_gift_hari harus ada; pribadi_per_user harus tidak ada.


-- ============================================================================================
--  BAGIAN 3b — 20261222_kyora_clan_fondasi.sql
-- ============================================================================================
-- Kyora: fondasi database Clan (tahap 1). Hanya struktur data; belum ada rute atau fitur.
-- Aman dijalankan berulang (idempoten). Tidak ada DROP/TRUNCATE/DELETE data pengguna.
--
-- Isi tahap ini : clans, clan_roles, clan_role_permissions, clan_members,
--                 clan_join_requests, clan_invites, clan_settings.
-- Sengaja belum ada : XP/level, wallet, reward, leaderboard, chat, announcement, activity,
--                     kosmetik (tahap berikutnya menambah migrasinya sendiri, tanpa tabel ganda).
-- Konvensi ikut proyek: id pengguna TEXT -> public.users(id) ON DELETE/UPDATE CASCADE, RLS
-- menyala + REVOKE anon/authenticated (hanya service_role lewat backend), advisory lock di awal.
SELECT pg_advisory_xact_lock(20261222);

-- --------------------------------------------------------------------------------- clans ----
CREATE TABLE IF NOT EXISTS public.clans (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name            TEXT NOT NULL,
  tag             TEXT NOT NULL,
  description     TEXT NOT NULL DEFAULT '',
  logo_url        TEXT NOT NULL DEFAULT '',
  banner_url      TEXT NOT NULL DEFAULT '',
  membership_type TEXT NOT NULL DEFAULT 'public'
    CHECK (membership_type IN ('public', 'approval', 'invite_only')),
  max_members     INTEGER NOT NULL DEFAULT 30 CHECK (max_members BETWEEN 1 AND 200),
  status          TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'disbanded')),
  created_by      TEXT REFERENCES public.users(id) ON DELETE SET NULL ON UPDATE CASCADE,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  disbanded_at    TIMESTAMPTZ,
  CHECK (char_length(btrim(name)) BETWEEN 3 AND 24),
  CHECK (tag ~ '^[A-Za-z0-9]{2,5}$'),
  CHECK (char_length(description) <= 300)
);
-- Nama dan tag unik tanpa membedakan huruf besar/kecil. Clan bubar tidak memblokir nama lagi.
CREATE UNIQUE INDEX IF NOT EXISTS clans_name_uniq ON public.clans (lower(btrim(name))) WHERE status = 'active';
CREATE UNIQUE INDEX IF NOT EXISTS clans_tag_uniq  ON public.clans (upper(tag)) WHERE status = 'active';
CREATE INDEX IF NOT EXISTS clans_status_created_idx ON public.clans (status, created_at DESC);

-- ---------------------------------------------------------------------------------- roles ----
-- `rank` makin besar = makin berwenang. Dipakai aturan "tidak bisa kick/ubah role setara atau
-- di atas diri sendiri" di tahap 2. Isi tabel ini tetap (referensi), bukan data pengguna.
CREATE TABLE IF NOT EXISTS public.clan_roles (
  role       TEXT PRIMARY KEY,
  rank       INTEGER NOT NULL UNIQUE CHECK (rank > 0),
  label      TEXT NOT NULL
);
INSERT INTO public.clan_roles (role, rank, label) VALUES
  ('leader',  50, 'Leader'),
  ('vice',    40, 'Vice'),
  ('admiral', 30, 'Admiral'),
  ('officer', 20, 'Officer'),
  ('member',  10, 'Member')
ON CONFLICT (role) DO NOTHING;

-- Matriks izin per role. Strukturnya dibuat di sini; isi matriks ditetapkan di tahap 2.
CREATE TABLE IF NOT EXISTS public.clan_role_permissions (
  role       TEXT NOT NULL REFERENCES public.clan_roles(role) ON DELETE CASCADE ON UPDATE CASCADE,
  permission TEXT NOT NULL CHECK (permission ~ '^[a-z_]{3,40}$'),
  PRIMARY KEY (role, permission)
);

-- -------------------------------------------------------------------------------- members ----
CREATE TABLE IF NOT EXISTS public.clan_members (
  clan_id   UUID NOT NULL REFERENCES public.clans(id) ON DELETE CASCADE,
  user_id   TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
  role      TEXT NOT NULL DEFAULT 'member' REFERENCES public.clan_roles(role) ON UPDATE CASCADE,
  joined_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (clan_id, user_id)
);
-- Satu pengguna hanya boleh berada di satu clan.
CREATE UNIQUE INDEX IF NOT EXISTS clan_members_one_clan_idx ON public.clan_members (user_id);
-- Satu clan hanya punya satu Leader.
CREATE UNIQUE INDEX IF NOT EXISTS clan_members_one_leader_idx ON public.clan_members (clan_id) WHERE role = 'leader';
CREATE INDEX IF NOT EXISTS clan_members_clan_joined_idx ON public.clan_members (clan_id, joined_at, user_id);

-- ------------------------------------------------------------------------------- requests ----
CREATE TABLE IF NOT EXISTS public.clan_join_requests (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  clan_id    UUID NOT NULL REFERENCES public.clans(id) ON DELETE CASCADE,
  user_id    TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
  status     TEXT NOT NULL DEFAULT 'pending'
    CHECK (status IN ('pending', 'approved', 'rejected', 'cancelled')),
  message    TEXT NOT NULL DEFAULT '' CHECK (char_length(message) <= 200),
  decided_by TEXT REFERENCES public.users(id) ON DELETE SET NULL ON UPDATE CASCADE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  decided_at TIMESTAMPTZ
);
-- Satu permintaan terbuka per (clan, pengguna): mencegah spam request.
CREATE UNIQUE INDEX IF NOT EXISTS clan_join_requests_open_idx
  ON public.clan_join_requests (clan_id, user_id) WHERE status = 'pending';
CREATE INDEX IF NOT EXISTS clan_join_requests_clan_idx ON public.clan_join_requests (clan_id, status, created_at DESC, id);
CREATE INDEX IF NOT EXISTS clan_join_requests_user_idx ON public.clan_join_requests (user_id, status, created_at DESC);

-- --------------------------------------------------------------------------------- invites ----
CREATE TABLE IF NOT EXISTS public.clan_invites (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  clan_id      UUID NOT NULL REFERENCES public.clans(id) ON DELETE CASCADE,
  inviter_id   TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
  invitee_id   TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE ON UPDATE CASCADE,
  status       TEXT NOT NULL DEFAULT 'pending'
    CHECK (status IN ('pending', 'accepted', 'declined', 'cancelled', 'expired')),
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  expires_at   TIMESTAMPTZ NOT NULL DEFAULT (now() + interval '7 days'),
  responded_at TIMESTAMPTZ,
  CHECK (inviter_id <> invitee_id)
);
CREATE UNIQUE INDEX IF NOT EXISTS clan_invites_open_idx
  ON public.clan_invites (clan_id, invitee_id) WHERE status = 'pending';
CREATE INDEX IF NOT EXISTS clan_invites_invitee_idx ON public.clan_invites (invitee_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS clan_invites_clan_idx ON public.clan_invites (clan_id, status, created_at DESC, id);
-- Batas invite aktif per pengirim dan cooldown dicek di tahap 2 memakai indeks ini.
CREATE INDEX IF NOT EXISTS clan_invites_inviter_idx ON public.clan_invites (inviter_id, created_at DESC);

-- -------------------------------------------------------------------------------- settings ----
-- Pengaturan per clan yang bisa diubah pengurus. Baris dibuat bersamaan dengan clan (tahap 2).
CREATE TABLE IF NOT EXISTS public.clan_settings (
  clan_id                 UUID PRIMARY KEY REFERENCES public.clans(id) ON DELETE CASCADE,
  invite_cooldown_seconds INTEGER NOT NULL DEFAULT 30 CHECK (invite_cooldown_seconds BETWEEN 0 AND 3600),
  max_active_invites      INTEGER NOT NULL DEFAULT 20 CHECK (max_active_invites BETWEEN 1 AND 100),
  updated_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ------------------------------------------------------------------------------ akses data ----
ALTER TABLE public.clans                  ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clan_roles             ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clan_role_permissions  ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clan_members           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clan_join_requests     ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clan_invites           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clan_settings          ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.clans                 FROM anon, authenticated;
REVOKE ALL ON public.clan_roles            FROM anon, authenticated;
REVOKE ALL ON public.clan_role_permissions FROM anon, authenticated;
REVOKE ALL ON public.clan_members          FROM anon, authenticated;
REVOKE ALL ON public.clan_join_requests    FROM anon, authenticated;
REVOKE ALL ON public.clan_invites          FROM anon, authenticated;
REVOKE ALL ON public.clan_settings         FROM anon, authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.clans                 TO service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.clan_roles            TO service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.clan_role_permissions TO service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.clan_members          TO service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.clan_join_requests    TO service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.clan_invites          TO service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.clan_settings         TO service_role;

NOTIFY pgrst, 'reload schema';

-- Verifikasi:
--   SELECT role, rank FROM public.clan_roles ORDER BY rank DESC;   -- 5 baris, leader teratas
--   SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_name LIKE 'clan%'; -- 7


-- ============================================================================================
--  BAGIAN 4 — CATAT MIGRASI SUDAH TERPASANG
-- ============================================================================================
--  Supaya vps/migrasi.sh tidak menjalankan ulang berkas lama di database yang baru dibuat
--  dari berkas ini. Nama harus sama dengan basename berkas di backend/.
-- ============================================================================================
INSERT INTO kyora_infra.migrasi (nama) VALUES
    ('schema.sql'),
    ('20260926_kyora_v2.sql'),
    ('20260928_kyora_reply_push_pinned.sql'),
    ('20260929_kyora_avatar_owner.sql'),
    ('20261007_kyora_public_id.sql'),
    ('20261203_kyora_profile_background.sql'),
    ('20261203_kyora_background_media.sql'),
    ('20261203_kyora_background_transform.sql'),
    ('20261203_kyora_public_id_berurutan.sql'),
    ('20261203_kyora_staff_requests.sql'),
    ('20261206_kyora_saweria_donations.sql'),
    ('20261206_kyora_donation_link.sql'),
    ('20261206_kyora_user_xp.sql'),
    ('20261207_kyora_donation_setting.sql'),
    ('20261207_kyora_leader_rank.sql'),
    ('20261208_kyora_affinity.sql'),
    ('20261208_kyora_edit_pesan.sql'),
    ('20261208_kyora_schema_sync.sql'),
    ('20261006_kyora_skip_durasi.sql'),
    ('20261209_kyora_friendships.sql'),
    ('20261210_kyora_comment_likes.sql'),
    ('20261210_kyora_poll_votes.sql'),
    ('20261211_kyora_premium_trx.sql'),
    ('20261211_kyora_profile_cooldown.sql'),
    ('20261213_kyora_giveaway_rank.sql'),
    ('20261213_kyora_premium_tag_style.sql'),
    ('20261214_kyora_kyrstal.sql'),
    ('20261215_kyora_premium_pembayaran.sql'),
    ('20261216_kyora_selaras_vps.sql'),
    ('20261217_kyora_premium_manual.sql'),
    ('20261218_kyora_paket.sql'),
    ('20261219_kyora_media.sql'),
    ('20261220_kyora_media_hibrida.sql'),
    ('20261221_kyora_limit_gift.sql'),
    ('20261222_kyora_clan_fondasi.sql')
ON CONFLICT (nama) DO NOTHING;

NOTIFY pgrst, 'reload schema';

-- Verifikasi cepat:
--   SELECT count(*) FROM public.skema_terpasang;
--   SELECT nama FROM kyora_infra.migrasi ORDER BY nama;
--   SELECT id, name, price, duration_days FROM public.packages ORDER BY sort_order;
