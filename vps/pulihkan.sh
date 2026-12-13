#!/usr/bin/env bash
# Memasukkan dump Postgres (hasil pg_dump -Fc) ke database di VPS.
# Pemakaian:  ./pulihkan.sh ~/backup/supabase_public.dump
set -euo pipefail
cd "$(dirname "$0")"
F="${1:?Pakai: ./pulihkan.sh <berkas.dump>}"
[ -f "$F" ] || { echo "Berkas tidak ditemukan: $F"; exit 1; }

echo "Memulihkan $F ..."
# Peringatan semacam 'schema "public" already exists' itu wajar dan boleh diabaikan.
docker compose exec -T db pg_restore -U postgres -d postgres --no-owner --no-privileges < "$F" || true

docker compose exec -T db psql -U postgres -d postgres -v ON_ERROR_STOP=1 <<'SQL'
GRANT USAGE ON SCHEMA public TO anon, authenticated, service_role;
GRANT ALL ON ALL TABLES    IN SCHEMA public TO service_role;
GRANT ALL ON ALL SEQUENCES IN SCHEMA public TO service_role;
GRANT ALL ON ALL FUNCTIONS IN SCHEMA public TO service_role;
NOTIFY pgrst, 'reload schema';
SQL

echo "Jumlah baris tabel utama:"
docker compose exec -T db psql -U postgres -d postgres -c \
  "SELECT relname AS tabel, n_live_tup AS perkiraan_baris FROM pg_stat_user_tables ORDER BY n_live_tup DESC LIMIT 12;"
