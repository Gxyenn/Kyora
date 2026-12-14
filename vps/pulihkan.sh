#!/usr/bin/env bash
# Memasukkan dump Postgres (pg_dump -Fc) lewat database SALINAN.
#   ./pulihkan.sh ~/backup/supabase_public.dump
#   EXCLUDE_TURSO_DATA=1 ./pulihkan.sh ~/backup/supabase_public.dump   (dipakai pasang.sh mode import)
# Dump dipulihkan ke database baru dulu. Database aktif baru diganti bila semuanya berhasil,
# dan database lama TIDAK dihapus (hanya diganti nama), jadi selalu bisa dikembalikan.
set -euo pipefail
cd "$(dirname "$0")"
F="${1:?Pakai: ./pulihkan.sh <berkas.dump>}"
[ -s "$F" ] || { echo "Berkas tidak ditemukan atau kosong: $F"; exit 1; }

# ------------------------------------------------------------------------------------------------
# Data 10 tabel yang ADA DI DUA SISI (Supabase dan Turso) TIDAK boleh masuk dari dump Supabase.
#
# Alasannya: untuk tabel-tabel ini Turso adalah sumber yang lebih baru (lebih banyak baris, sudah
# memuat penghapusan), sedangkan isi Supabase sudah basi. Impor Turso memakai INSERT OR IGNORE
# (lihat vps/turso-alat.ts) supaya aman diulang — akibatnya baris BASI yang masuk lebih dulu justru
# MENANG, dan pesan/komentar yang sudah dihapus bisa hidup lagi.
#
# Karena itu skema tabelnya tetap dipulihkan, tetapi datanya TIDAK: baris "TABLE DATA public.<tabel>"
# (dan "SEQUENCE SET public.<tabel>_id_seq") dibuang dari daftar TOC yang dipakai pg_restore -L.
# Catatan: pg_restore TIDAK punya opsi --exclude-table-data (itu hanya milik pg_dump); menghapus
# entri TOC adalah cara yang setara dan tetap satu transaksi. Daftar ini harus sama dengan tabel
# yang dilayani sqld di backend/server/turso.ts.
# Pemulihan backup Kyora sendiri (panel.sh) TIDAK memakai daftar ini: tanpa EXCLUDE_TURSO_DATA=1
# seluruh data dipulihkan seperti biasa.
TURSO_LEBIH_BARU=(
  global_messages
  inbox
  history
  episode_comments
  global_reads
  bookmarks
  comment_likes
  global_poll_votes
  premium_requests
  premium_checkouts
)
DAFTAR_SQL=""
POLA_TABEL=""
for t in "${TURSO_LEBIH_BARU[@]}"; do
  DAFTAR_SQL+="${DAFTAR_SQL:+,}'$t'"
  POLA_TABEL+="${POLA_TABEL:+|}${t}(_id_seq)?"
done

T=$(date +%Y%m%d%H%M%S)
BARU="kyora_coba_$T"; LAMA="kyora_lama_$T"
psqlc() { docker compose exec -T db psql -U postgres -X -q -v ON_ERROR_STOP=1 "$@"; }

psqlc -d template1 -c "CREATE DATABASE $BARU"
echo "Database uji: $BARU (database aktif belum disentuh)"
batal() {
  echo "GAGAL. Database aktif tidak berubah."
  psqlc -d template1 -c "DROP DATABASE IF EXISTS $BARU" || true
}
trap batal ERR

psqlc -d "$BARU" <<'SQL'
GRANT USAGE ON SCHEMA public TO anon, authenticated, service_role;
GRANT ALL ON SCHEMA public TO service_role;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO service_role;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON SEQUENCES TO service_role;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON FUNCTIONS TO service_role;
CREATE SCHEMA IF NOT EXISTS kyora_infra;
CREATE OR REPLACE FUNCTION kyora_infra.pgrst_watch() RETURNS event_trigger
LANGUAGE plpgsql AS $$ BEGIN NOTIFY pgrst, 'reload schema'; END; $$;
CREATE EVENT TRIGGER pgrst_watch ON ddl_command_end EXECUTE PROCEDURE kyora_infra.pgrst_watch();
SQL

# Buang entri "SCHEMA public" (sudah ada) supaya pemulihan bisa satu transaksi penuh.
docker compose cp "$F" db:/tmp/pulih.dump
docker compose exec -T db sh -c "pg_restore -l /tmp/pulih.dump | grep -vE ' (SCHEMA - public|COMMENT - SCHEMA public) ' > /tmp/pulih.list"

if [ "${EXCLUDE_TURSO_DATA:-0}" = 1 ]; then
  # Entri TOC berbentuk: "3577; 0 16998 TABLE DATA public bookmarks postgres".
  # Skema (TABLE public bookmarks) TETAP dipulihkan; hanya baris data (dan setelan sequence-nya)
  # yang dibuang, sehingga tabelnya kosong dan siap diisi Turso.
  docker compose exec -T db sh -c "grep -vE '^[0-9]+; [0-9]+ [0-9]+ (TABLE DATA|SEQUENCE SET) public (${POLA_TABEL}) ' /tmp/pulih.list > /tmp/pulih.list2 && mv /tmp/pulih.list2 /tmp/pulih.list"
fi

docker compose exec -T db pg_restore -U postgres -d "$BARU" --no-owner --no-privileges \
  --single-transaction --exit-on-error -L /tmp/pulih.list /tmp/pulih.dump
docker compose exec -T db rm -f /tmp/pulih.dump /tmp/pulih.list

if [ "${EXCLUDE_TURSO_DATA:-0}" = 1 ]; then
  # Penjaga: kalau salah satu tabel di atas tetap berisi baris (mis. dump memakai nama lain),
  # hentikan pemulihan sekarang — lebih baik gagal terang-terangan daripada data basi menang nanti.
  psqlc -d "$BARU" <<SQL
DO \$penjaga\$
DECLARE
  t text;
  n bigint;
  daftar text[] := ARRAY[$DAFTAR_SQL];
BEGIN
  FOREACH t IN ARRAY daftar LOOP
    IF to_regclass(format('public.%I', t)) IS NULL THEN CONTINUE; END IF;
    EXECUTE format('SELECT count(*) FROM public.%I', t) INTO n;
    IF n > 0 THEN
      RAISE EXCEPTION 'Tabel % masih berisi % baris dari dump. Data Supabase untuk tabel ini harus dikosongkan (Turso lebih baru).', t, n;
    END IF;
  END LOOP;
END
\$penjaga\$;
SQL
  echo "Data 10 tabel Turso dikosongkan dari dump (akan diisi Turso di langkah 2/2)."
fi

psqlc -d "$BARU" <<'SQL'
GRANT ALL ON ALL TABLES    IN SCHEMA public TO service_role;
GRANT ALL ON ALL SEQUENCES IN SCHEMA public TO service_role;
GRANT ALL ON ALL FUNCTIONS IN SCHEMA public TO service_role;
SQL
./migrasi.sh "$BARU"

echo "Isi database hasil pemulihan:"
psqlc -d "$BARU" -c "ANALYZE" -c \
  "SELECT relname AS tabel, n_live_tup AS perkiraan_baris FROM pg_stat_user_tables WHERE schemaname='public' ORDER BY 2 DESC LIMIT 12"

if [ "${YA:-0}" != 1 ]; then
  jawab=""
  [ -t 0 ] && read -r -p "Jadikan hasil ini database aktif? (y/N): " jawab
  case "$jawab" in
    y|Y) ;;
    *) echo "Database aktif tidak diganti. Hasil uji tetap ada di $BARU."; exit 3 ;;
  esac
fi

docker compose stop kyora postgrest cron 2>/dev/null || true
psqlc -d template1 <<SQL
SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname IN ('postgres','$BARU') AND pid <> pg_backend_pid();
BEGIN;
ALTER DATABASE postgres RENAME TO $LAMA;
ALTER DATABASE $BARU RENAME TO postgres;
COMMIT;
SQL
trap - ERR
docker compose start postgrest kyora cron 2>/dev/null || true
echo "Selesai. Database lama disimpan sebagai $LAMA."
