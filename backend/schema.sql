-- ============================================================================================
--  Kyora · Skema CockroachDB
-- ============================================================================================
--  Jalankan seluruh berkas ini SEKALI, di database yang ada di connection string-mu.
--  Semua pernyataan idempoten, jadi aman dijalankan ulang.
--
--  PENTING soal nama database:
--  Berkas ini TIDAK membuat database dan TIDAK memilih database. Tabel dibuat di database
--  yang sedang aktif pada koneksimu. Connection string Kyora menunjuk ke `defaultdb`, jadi
--  di situlah tabel akan dibuat — backend memakai connection string yang sama, sehingga
--  keduanya pasti menunjuk database yang sama.
--
--  Cara menjalankan:
--    • SQL Shell: CockroachDB Cloud → cluster → Connect → SQL Shell, lalu tempel isi berkas ini.
--    • Terminal:  node backend/scripts/migrate.mjs   (pakai DATABASE_URL dari backend/.env)
--    • Cek hasil: SHOW TABLES;  → users, bookmarks, history, episode_comments
-- ============================================================================================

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
-- `ON UPDATE CASCADE` penting: kalau subject Google sebuah akun berubah (atau baris lama
-- diadopsi oleh subject baru — lihat upsertUser di server.mjs), id pengguna ikut berpindah dan
-- seluruh bookmark-nya harus ikut pindah, bukan gagal karena constraint.
CREATE TABLE IF NOT EXISTS bookmarks (
    user_id         STRING NOT NULL REFERENCES users(id) ON DELETE CASCADE ON UPDATE CASCADE,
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
    user_id        STRING NOT NULL REFERENCES users(id) ON DELETE CASCADE ON UPDATE CASCADE,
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
    user_id       STRING REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE,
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
-- Backend otomatis menaikkan role ke 'admin' saat profil di-upsert, jadi baris di bawah hanya
-- untuk memperbaiki data lama. Jalankan setelah admin login pertama kali:
--
--     UPDATE users SET role = 'admin' WHERE email = 'gxyenndev@gmail.com';
--
-- Backend juga otomatis menaikkan role ke 'admin' saat upsert profil kalau emailnya ada di
-- daftar ADMIN_EMAILS, jadi baris di atas hanya untuk memperbaiki data lama.

-- --------------------------------------------------------------------------- pembersihan ----
-- Contoh: hapus komentar lebih tua dari 90 hari (opsional, jalankan manual atau via cron).
-- DELETE FROM episode_comments WHERE created_at < now() - INTERVAL '90 days';
