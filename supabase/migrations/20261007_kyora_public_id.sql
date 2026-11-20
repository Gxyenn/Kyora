-- ============================================================================================
--  Kyora · v2.5x — ID publik 1–9 digit
-- ============================================================================================
--  Sebelumnya satu-satunya identitas pengguna adalah `id` (subjek Google) yang panjang dan
--  teknis — tidak mungkin diingat atau disebut orang lain. Kolom `public_id` menyimpan nomor
--  pendek yang dipakai untuk mencari akun dan membagikan profil.
--
--  Aturan (dijaga juga oleh Edge Function `kyora`):
--    • hanya angka, 1–9 digit, tanpa nol di depan;
--    • pemilik asli = 99999;
--    • Developer mendapat nomor pendek di rentang 9–99998;
--    • pengguna biasa mendapat nomor acak 6–9 digit (kadang nomor cantik).
--
--  Aman dijalankan berulang: semua pernyataan idempotent.
-- ============================================================================================

ALTER TABLE public.users ADD COLUMN IF NOT EXISTS public_id text;

-- Satu nomor hanya boleh dipakai satu akun. Indeks parsial supaya baris lama yang belum punya
-- nomor tidak saling bentrok saat backfill.
CREATE UNIQUE INDEX IF NOT EXISTS users_public_id_key
  ON public.users (public_id)
  WHERE public_id IS NOT NULL;

-- ── Backfill untuk akun yang sudah ada ──────────────────────────────────────────────────────
-- Nomor dibuat berurutan dari 100000001 supaya dijamin unik (tanpa perlu percobaan berulang).
WITH belum AS (
  SELECT id, row_number() OVER (ORDER BY created_at, id) AS urut
    FROM public.users
   WHERE public_id IS NULL OR public_id = ''
)
UPDATE public.users u
   SET public_id = (100000000 + b.urut)::text
  FROM belum b
 WHERE u.id = b.id;

-- Pemilik asli selalu 99999. Lepaskan dulu nomor itu dari baris lain (kalau ada) supaya
-- indeks unik tidak menolak.
UPDATE public.users
   SET public_id = NULL
 WHERE public_id = '99999'
   AND lower(email) NOT IN ('gxyenndev@gmail.com', 'gxyenn5@gmail.com');

UPDATE public.users
   SET public_id = '99999'
 WHERE lower(email) IN ('gxyenndev@gmail.com', 'gxyenn5@gmail.com')
   AND (public_id IS NULL OR public_id <> '99999');

-- Nomor cantik khusus Developer yang sudah ditandai: beri nomor pendek bila masih memakai
-- nomor backfill panjang.
UPDATE public.users u
   SET public_id = sub.nomor
  FROM (
    SELECT id,
           (99998 - row_number() OVER (ORDER BY created_at, id))::text AS nomor
      FROM public.users
     WHERE (is_developer = true OR lower(coalesce(tag, '')) = 'developer')
       AND lower(email) NOT IN ('gxyenndev@gmail.com', 'gxyenn5@gmail.com')
       AND public_id ~ '^[0-9]{7,9}$'
  ) sub
 WHERE u.id = sub.id
   AND NOT EXISTS (
     SELECT 1 FROM public.users lain WHERE lain.public_id = sub.nomor
   );

-- Verifikasi:
--   SELECT email, public_id FROM public.users ORDER BY created_at DESC LIMIT 20;
