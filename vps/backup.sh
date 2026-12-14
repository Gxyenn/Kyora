#!/usr/bin/env bash
# Cadangan harian penuh: Postgres (dump + pg_dumpall) + sqld + .env. Simpan 14 hari terakhir.
#   Jadwalkan:  crontab -e  →  15 3 * * * /home/USER/Kyora/vps/backup.sh >> /home/USER/backup/cron.log 2>&1
set -euo pipefail
cd "$(dirname "$0")"
export BACKUP_DIR="${BACKUP_DIR:-$HOME/backup}"
mkdir -p "$BACKUP_DIR"
T="$(date +%Y%m%d-%H%M)"

docker compose exec -T db pg_dump -U postgres -d postgres --schema=public --no-owner --no-privileges -Fc \
  > "$BACKUP_DIR/postgres-$T.dump.part"
mv "$BACKUP_DIR/postgres-$T.dump.part" "$BACKUP_DIR/postgres-$T.dump"
# Cadangan penuh untuk bencana: semua database + peran/role (SQL teks, dikompres)
docker compose exec -T db pg_dumpall -U postgres | gzip > "$BACKUP_DIR/postgres-penuh-$T.sql.gz"
./pasang.sh turso cadangan
# Salinan .env (berisi rahasia, hanya bisa dibaca pemilik)
[ -f .env ] && { cp .env "$BACKUP_DIR/env-$T.bak"; chmod 600 "$BACKUP_DIR/env-$T.bak"; }
find "$BACKUP_DIR" -type f \( -name 'postgres-*.dump' -o -name 'postgres-penuh-*.sql.gz' -o -name 'sqld-*.jsonl' -o -name 'env-*.bak' \) -mtime +14 -delete
echo "[$T] cadangan selesai → $BACKUP_DIR"
