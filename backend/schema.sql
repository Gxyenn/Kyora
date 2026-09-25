-- ============================================================================================
--  Kyora · Skema CockroachDB
-- ============================================================================================
--  Jalankan seluruh berkas ini SEKALI di CockroachDB Serverless (SQL Shell / `cockroach sql`).
--  Semua pernyataan idempoten, jadi aman dijalankan ulang.
--
--  Cara cepat:
--    1. Buka CockroachDB Cloud → cluster → "Connect" → "SQL Shell" (atau pakai connection string
--       dengan `cockroach sql --url "<CONNECTION_STRING>"`).
--    2. Tempel seluruh isi berkas ini, jalankan.
--    3. Cek: SELECT table_name FROM [SHOW TABLES];
-- ============================================================================================

CREATE DATABASE IF NOT EXISTS kyora;
SET DATABASE = kyora;

-- --------------------------------------------------------------------------------- pengguna ----
-- `sub` dari Google dipakai sebagai PRIMARY KEY karena stabil (email bisa berubah, sub tidak).
CREATE TABLE IF NOT EXISTS users (
    id          STRING PRIMARY KEY,
    email       STRING NOT NULL UNIQUE,
    name        STRING NOT NULL DEFAULT '',
    avatar_url  STRING NOT NULL DEFAULT '',
    username    STRING NOT NULL DEFAULT '',
    role        STRING NOT NULL DEFAULT 'member',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT users_role_check CHECK (role IN ('admin', 'member'))
);

-- --------------------------------------------------------------------------------- bookmark ----
CREATE TABLE IF NOT EXISTS bookmarks (
    user_id         STRING NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    anime_slug      STRING NOT NULL,
    title           STRING NOT NULL DEFAULT '',
    poster          STRING NOT NULL DEFAULT '',
    type            STRING NOT NULL DEFAULT '',
    quality         STRING NOT NULL DEFAULT '',
    status          STRING NOT NULL DEFAULT '',
    score           STRING NOT NULL DEFAULT '',
    episode         STRING NOT NULL DEFAULT '',
    total_episodes  STRING NOT NULL DEFAULT '',
    episode_slug    STRING NOT NULL DEFAULT '',
    source          STRING NOT NULL DEFAULT '',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, anime_slug)
);
CREATE INDEX IF NOT EXISTS bookmarks_user_idx ON bookmarks (user_id, created_at DESC);

-- ---------------------------------------------------------------------------------- riwayat ----
CREATE TABLE IF NOT EXISTS history (
    user_id        STRING NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    episode_slug   STRING NOT NULL,
    anime_slug     STRING NOT NULL DEFAULT '',
    anime_title    STRING NOT NULL DEFAULT '',
    episode_title  STRING NOT NULL DEFAULT '',
    poster         STRING NOT NULL DEFAULT '',
    position_ms    INT8   NOT NULL DEFAULT 0,
    duration_ms    INT8   NOT NULL DEFAULT 0,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, episode_slug)
);
CREATE INDEX IF NOT EXISTS history_user_idx ON history (user_id, updated_at DESC);

-- --------------------------------------------------------------------------------- komentar ----
-- Balasan hanya satu tingkat: `parent_id` menunjuk komentar induk (NULL = komentar utama).
CREATE TABLE IF NOT EXISTS episode_comments (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    episode_slug  STRING NOT NULL,
    anime_slug    STRING NOT NULL DEFAULT '',
    user_id       STRING REFERENCES users(id) ON DELETE SET NULL,
    parent_id     UUID REFERENCES episode_comments(id) ON DELETE CASCADE,
    body          STRING NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ,
    CONSTRAINT comment_body_len CHECK (length(body) BETWEEN 1 AND 2000)
);
CREATE INDEX IF NOT EXISTS comments_episode_idx ON episode_comments (episode_slug, created_at DESC);
CREATE INDEX IF NOT EXISTS comments_parent_idx ON episode_comments (parent_id);

-- ----------------------------------------------------------------------------------- admin ----
-- Admin ditentukan oleh email di backend (lihat ADMIN_EMAILS di server.mjs) DAN di sini.
-- Jalankan baris ini setelah admin login pertama kali (baris `users` dibuat saat login):
--
--     UPDATE users SET role = 'admin' WHERE email = 'gxyenndev@gmail.com';
--
-- Backend juga otomatis menaikkan role ke 'admin' saat upsert profil kalau emailnya ada di
-- daftar ADMIN_EMAILS, jadi baris di atas hanya untuk memperbaiki data lama.

-- --------------------------------------------------------------------------- pembersihan ----
-- Contoh: hapus komentar lebih tua dari 90 hari (opsional, jalankan manual atau via cron).
-- DELETE FROM episode_comments WHERE created_at < now() - INTERVAL '90 days';
