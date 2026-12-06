-- ============================================================================
--  Kyora — Leaderboard Level (XP)
--  Tanggal: 2026-12-07
--
--  Peringkat berdasarkan XP tontonan (`public.user_xp`). Aman dijalankan berulang.
--
--  Aturan:
--   • Hanya akun yang punya XP > 0 yang masuk peringkat.
--   • Akun Developer utama TIDAK pernah muncul:
--       - `is_developer = true` (kolom penanda Developer di schema),
--       - `tag` berisi "Developer" (jaring pengaman kalau kolomnya belum ter-set),
--       - email pemilik yang dikirim server lewat `p_exclude_emails` (OWNER_EMAILS),
--         karena pemilik asli selalu berlevel Lv.99999 dan akan menutupi puncak.
--   • Level dihitung sama persis dengan aplikasi: level = xp / 1000 + 1
--     (lihat `XpStore.level`), tier mengikuti `XpStore.BATAS_TIER`.
--   • Email TIDAK pernah dikembalikan ke aplikasi.
-- ============================================================================

-- Jaring pengaman: kolom yang dipakai fungsi ini mungkin belum ada di database lama.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS tag          TEXT NOT NULL DEFAULT '';
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS is_developer BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS public_id    TEXT;

CREATE OR REPLACE FUNCTION public.kyora_level_leaderboard(
  p_limit integer DEFAULT 100,
  p_exclude_emails text[] DEFAULT '{}'::text[]
)
RETURNS TABLE (
  rank        bigint,
  user_id     text,
  username    text,
  avatar_url  text,
  public_id   text,
  xp          bigint,
  level       integer,
  tier        text,
  tier_index  integer
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  WITH dasar AS (
    SELECT
      u.id                                              AS uid,
      COALESCE(NULLIF(TRIM(u.username), ''), NULLIF(TRIM(u.name), ''), 'Penonton') AS nama,
      COALESCE(u.avatar_url, '')                        AS avatar,
      COALESCE(u.public_id, '')                         AS pid,
      COALESCE(x.xp, 0)                                 AS total_xp
    FROM public.users u
    LEFT JOIN public.user_xp x ON x.user_id = u.id
    WHERE COALESCE(x.xp, 0) > 0
      AND COALESCE(u.is_developer, false) = false
      AND LOWER(TRIM(COALESCE(u.tag, ''))) <> 'developer'
      AND (
        COALESCE(array_length(p_exclude_emails, 1), 0) = 0
        OR LOWER(TRIM(u.email)) <> ALL (
          SELECT LOWER(TRIM(e)) FROM unnest(p_exclude_emails) AS e
        )
      )
  ),
  berlevel AS (
    SELECT
      d.*,
      ((d.total_xp / 1000) + 1)::integer AS lv
    FROM dasar d
  ),
  berperingkat AS (
    SELECT
      b.*,
      RANK() OVER (ORDER BY b.total_xp DESC, b.uid ASC) AS posisi
    FROM berlevel b
  )
  SELECT
    r.posisi                AS rank,
    r.uid                   AS user_id,
    r.nama                  AS username,
    r.avatar                AS avatar_url,
    r.pid                   AS public_id,
    r.total_xp              AS xp,
    r.lv                    AS level,
    CASE
      WHEN r.lv >= 150000 THEN 'Eternal'
      WHEN r.lv >= 75000  THEN 'Celestial'
      WHEN r.lv >= 25000  THEN 'Ruby Star'
      WHEN r.lv >= 10000  THEN 'Amethyst'
      WHEN r.lv >= 5500   THEN 'Sapphire'
      WHEN r.lv >= 1500   THEN 'Emerald'
      WHEN r.lv >= 400    THEN 'Gold'
      WHEN r.lv >= 100    THEN 'Silver'
      WHEN r.lv >= 50     THEN 'Bronze'
      ELSE 'Stone'
    END                     AS tier,
    CASE
      WHEN r.lv >= 150000 THEN 9
      WHEN r.lv >= 75000  THEN 8
      WHEN r.lv >= 25000  THEN 7
      WHEN r.lv >= 10000  THEN 6
      WHEN r.lv >= 5500   THEN 5
      WHEN r.lv >= 1500   THEN 4
      WHEN r.lv >= 400    THEN 3
      WHEN r.lv >= 100    THEN 2
      WHEN r.lv >= 50     THEN 1
      ELSE 0
    END                     AS tier_index
  FROM berperingkat r
  ORDER BY r.posisi ASC
  LIMIT GREATEST(1, LEAST(COALESCE(p_limit, 100), 200));
$$;

-- Hanya server (service_role) yang boleh memanggil — isinya bukan untuk anon.
REVOKE ALL ON FUNCTION public.kyora_level_leaderboard(integer, text[]) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.kyora_level_leaderboard(integer, text[]) TO service_role;

-- Cek cepat:
--   SELECT * FROM public.kyora_level_leaderboard(10);
