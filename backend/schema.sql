-- ============================================================================================
--  Kyora · Skema Supabase (PostgreSQL)
-- ============================================================================================
--  Jalankan sekali:  node backend/scripts/migrate.mjs
--  Semua pernyataan idempoten, aman dijalankan ulang.
--
--  ────────────────────────────────────────────────────────────────────────────────────────────
--  KENAPA ADA BAGIAN "KUNCI AKSES" DI BAWAH
--  ────────────────────────────────────────────────────────────────────────────────────────────
--  Supabase otomatis memaparkan seluruh tabel di schema `public` lewat REST API (PostgREST)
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

-- --------------------------------------------------------------------------- pemeriksaan ------
-- Verifikasi setelah migrasi (harus rls = true untuk keempat tabel):
--
--     SELECT relname AS tabel, relrowsecurity AS rls
--       FROM pg_class WHERE relname IN
--            ('users','bookmarks','history','episode_comments') ORDER BY relname;
