#!/usr/bin/env bash
# =============================================================================
#  Pulihkan Postgres Kyora dari berkas cadangan.
#
#      ./pulihkan.sh ~/backup/postgres-YYYYMMDD-HHMM.dump
#      ./pulihkan.sh ~/backup/postgres-sql-YYYYMMDD-HHMM.sql.gz
#
#  Dump dipulihkan ke database SALINAN dulu. Database aktif baru diganti bila
#  semuanya berhasil, dan database lama TIDAK dihapus (hanya diganti nama),
#  jadi selalu bisa dikembalikan.
#
#  Untuk berkas data-only (postgres-data-*.sql.gz), lihat vps/BACKUP-README.md:
#  berkas itu dijalankan ke database yang SUDAH punya skema, bukan lewat skrip ini.
# =============================================================================
set -euo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")"
F="${1:?Pakai: ./pulihkan.sh <berkas.dump|berkas.sql.gz>}"
[ -s "$F" ] || { echo "Berkas tidak ditemukan atau kosong: $F"; exit 1; }

case "$F" in
  *.dump|*.sql|*.sql.gz|*.zip) ;;
  *) echo "Jenis berkas tidak dikenal. Pakai .zip, .dump, .sql, atau .sql.gz dari vps/backup.sh."; exit 1 ;;
esac

# ZIP gabungan (pindah server): buka dulu, lalu pulihkan Postgres + sqld dari isinya.
SQLD_FILE=""; TMPZ=""
if [[ "$F" == *.zip ]]; then
  command -v python3 >/dev/null 2>&1 || { echo "python3 diperlukan: apt install -y python3"; exit 1; }
  TMPZ="$(mktemp -d)"; trap 'rm -rf "$TMPZ"' EXIT
  ZF="$F" TD="$TMPZ" python3 - <<'PY'
import os, zipfile
z = zipfile.ZipFile(os.environ["ZF"])
ok = {"postgres.dump", "postgres-sql.sql.gz", "sqld.jsonl", "env.bak", "MANIFEST.txt"}
for n in z.namelist():
    if n not in ok:        # tolak nama aneh / path traversal
        raise SystemExit("Isi ZIP tidak dikenal: " + n)
    z.extract(n, os.environ["TD"])
PY
  if   [ -s "$TMPZ/postgres.dump" ];       then F="$TMPZ/postgres.dump"
  elif [ -s "$TMPZ/postgres-sql.sql.gz" ]; then F="$TMPZ/postgres-sql.sql.gz"
  else echo "ZIP ini tidak berisi backup Postgres."; exit 1; fi
  [ -s "$TMPZ/sqld.jsonl" ] && SQLD_FILE="$TMPZ/sqld.jsonl"
  echo "ZIP dibuka: Postgres ✓  sqld $([ -n "$SQLD_FILE" ] && echo ✓ || echo '(tidak ada)')"
  if [ -s "$TMPZ/env.bak" ]; then
    cp "$TMPZ/env.bak" .env.dari-backup && chmod 600 .env.dari-backup
    echo ".env lama disimpan sebagai vps/.env.dari-backup (TIDAK menimpa .env yang sekarang)."
  fi
fi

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

case "$F" in
  *.dump)
    # Buang entri "SCHEMA public" (sudah ada) supaya pemulihan bisa satu transaksi penuh.
    docker compose cp "$F" db:/tmp/pulih.dump
    docker compose exec -T db sh -c "pg_restore -l /tmp/pulih.dump | grep -vE ' (SCHEMA - public|COMMENT - SCHEMA public) ' > /tmp/pulih.list"
    docker compose exec -T db pg_restore -U postgres -d "$BARU" --no-owner --no-privileges \
      --single-transaction --exit-on-error -L /tmp/pulih.list /tmp/pulih.dump
    docker compose exec -T db rm -f /tmp/pulih.dump /tmp/pulih.list
    ;;
  *.sql.gz)
    echo "Memulihkan SQL teks (skema + data) ke $BARU"
    # Schema public sudah ada di database baru; entri CREATE SCHEMA public dari pg_dump
    # dibuang supaya pemulihan tidak gagal karena "schema already exists".
    gunzip -c "$F" | sed '/^CREATE SCHEMA public;$/d' | psqlc -d "$BARU" -f -
    ;;
  *.sql)
    echo "Memulihkan SQL teks (skema + data) ke $BARU"
    sed '/^CREATE SCHEMA public;$/d' "$F" | psqlc -d "$BARU" -f -
    ;;
esac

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
if [ -n "$SQLD_FILE" ]; then
  echo "Memulihkan sqld (chat, komentar, transaksi, gift)…"
  docker compose up -d sqld >/dev/null
  for _ in $(seq 1 20); do
    docker run --rm --network kyora_default curlimages/curl:8.11.1 -s -o /dev/null -m 3 http://sqld:8080/health && break
    sleep 1
  done
  docker run --rm --network kyora_default --user "$(id -u):$(id -g)" \
    -e DENO_DIR=/tmp/deno -e DB_URL=http://sqld:8080 -e DB_TOKEN=lokal \
    -v "$PWD/turso-alat.ts:/w/turso-alat.ts:ro" -v "$(dirname "$SQLD_FILE"):/backup:ro" \
    denoland/deno:2.1.4 run --allow-net --allow-env --allow-read --allow-write \
    /w/turso-alat.ts impor "/backup/$(basename "$SQLD_FILE")" \
    || echo "PERINGATAN: impor sqld gagal; Postgres sudah pulih. Ulangi lewat vps/BACKUP-README.md."
fi
docker compose start postgrest kyora cron 2>/dev/null || true
echo "Selesai. Database lama disimpan sebagai $LAMA."
