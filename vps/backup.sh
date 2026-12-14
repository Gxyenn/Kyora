#!/usr/bin/env bash
# Cadangan harian: Postgres + sqld. Simpan 14 hari terakhir.
#   Jadwalkan:  crontab -e  →  15 3 * * * /home/USER/Kyora/vps/backup.sh >> /home/USER/backup/cron.log 2>&1
set -euo pipefail
cd "$(dirname "$0")"
export BACKUP_DIR="${BACKUP_DIR:-$HOME/backup}"
mkdir -p "$BACKUP_DIR"
T="$(date +%Y%m%d-%H%M)"

docker compose exec -T db pg_dump -U postgres -d postgres --schema=public --no-owner --no-privileges -Fc \
  > "$BACKUP_DIR/postgres-$T.dump.part"
mv "$BACKUP_DIR/postgres-$T.dump.part" "$BACKUP_DIR/postgres-$T.dump"
./pasang.sh turso cadangan
find "$BACKUP_DIR" -type f \( -name 'postgres-*.dump' -o -name 'sqld-*.jsonl' \) -mtime +14 -delete
echo "[$T] cadangan selesai → $BACKUP_DIR"
