#!/usr/bin/env bash
# =============================================================================
#  Cadangan Kyora — Postgres + sqld + .env. Simpan 14 hari terakhir.
#
#      ./backup.sh              cadangan penuh (semua jenis berkas)
#      ./backup.sh --sqld-saja  hanya ekspor sqld (dipakai `pasang.sh turso cadangan`)
#
#  Berkas yang dibuat:
#      postgres-<waktu>.dump          pg_dump -Fc (pulihkan lewat ./pulihkan.sh)
#      postgres-penuh-<waktu>.sql.gz  pg_dumpall: semua database + peran
#      postgres-sql-<waktu>.sql.gz    pg_dump teks: skema + data, siap dijalankan
#      postgres-data-<waktu>.sql.gz   pg_dump teks: data saja (untuk isi database kosong)
#      sqld-<waktu>.jsonl             seluruh isi sqld
#      env-<waktu>.bak                salinan .env (rahasia, mode 600)
#      kyora-backup-<waktu>.zip       SEMUANYA dalam satu ZIP — inilah yang dibawa saat pindah server
#                                     (pulihkan di server baru: ./pulihkan.sh kyora-backup-<waktu>.zip)
#
#  Jadwalkan:  crontab -e  →  15 3 * * * /home/USER/Kyora/vps/backup.sh >> /home/USER/backup/cron.log 2>&1
#  Cara pulihkan tiap jenis berkas: lihat vps/BACKUP-README.md
# =============================================================================
set -euo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")"
DIR="$(pwd)"
export BACKUP_DIR="${BACKUP_DIR:-$HOME/backup}"

MODE="penuh"
case "${1:-}" in
  --sqld-saja|sqld) MODE="sqld" ;;
  -h|--help) sed -n '2,/^# =====/p' "$DIR/$(basename "${BASH_SOURCE[0]}")" | sed '$d' | sed 's/^# \{0,1\}//'; exit 0 ;;
  "") ;;
  *) echo "Pilihan tidak dikenal: $1 (coba --help)" >&2; exit 1 ;;
esac

T="$(date +%Y%m%d-%H%M)"
mkdir -p "$BACKUP_DIR"
chmod 700 "$BACKUP_DIR" 2>/dev/null || true

DOCKER_SUDO=""
if command -v docker >/dev/null 2>&1; then
  if docker info >/dev/null 2>&1; then DOCKER_SUDO=""
  elif command -v sudo >/dev/null 2>&1 && sudo docker info >/dev/null 2>&1; then DOCKER_SUDO="sudo"
  fi
fi
dk() { if [ -n "$DOCKER_SUDO" ]; then sudo docker "$@"; else docker "$@"; fi; }
dc() { dk compose "$@"; }

ingat() { printf '  !!  %s\n' "$*" >&2; }

# ------------------------------------------------------------------- sqld ----
cadangkan_sqld() {
  local keluar="$BACKUP_DIR/sqld-$T.jsonl"
  local gambar="denoland/deno:2.1.4"
  if [ ! -f "$DIR/turso-alat.ts" ]; then
    ingat "turso-alat.ts tidak ditemukan; cadangan sqld dilewati."
    return 0
  fi
  dc up -d sqld >/dev/null 2>&1 || true
  local i=0
  while [ "$i" -lt 15 ]; do
    if dk run --rm --network kyora_default curlimages/curl:8.11.1 \
        -s -o /dev/null -m 3 http://sqld:8080/health >/dev/null 2>&1; then break; fi
    i=$((i+1)); sleep 1
  done
  if ! dk run --rm --network kyora_default --user "$(id -u):$(id -g)" \
      -e DENO_DIR=/tmp/deno -e DB_URL=http://sqld:8080 -e DB_TOKEN=lokal \
      -v "$DIR/turso-alat.ts:/w/turso-alat.ts:ro" -v "$BACKUP_DIR:/backup" \
      "$gambar" run --allow-net --allow-env --allow-read --allow-write \
      /w/turso-alat.ts ekspor "/backup/sqld-$T.jsonl"; then
    ingat "Ekspor sqld gagal; cadangan Postgres tetap dibuat."
    [ -f "$keluar" ] && rm -f "$keluar"
    return 0
  fi
  [ -s "$keluar" ] || { ingat "Berkas sqld kosong; dihapus."; rm -f "$keluar"; return 0; }
}

if [ "$MODE" = "sqld" ]; then
  command -v docker >/dev/null 2>&1 || { ingat "Docker belum terpasang."; exit 1; }
  cadangkan_sqld
  echo "[$T] cadangan sqld selesai → $BACKUP_DIR"
  exit 0
fi

DIR="$(pwd)"
command -v docker >/dev/null 2>&1 || { ingat "Docker belum terpasang. Jalankan ./pasang.sh dulu."; exit 1; }
[ -f docker-compose.yml ] || { ingat "docker-compose.yml tidak ditemukan di $(pwd)"; exit 1; }

# Pastikan database hidup supaya pg_dump tidak mengejar container yang mati.
dc up -d db >/dev/null

# 1) Format custom — cepat dipulihkan lewat vps/pulihkan.sh.
dc exec -T db pg_dump -U postgres -d postgres --schema=public --no-owner --no-privileges -Fc \
  > "$BACKUP_DIR/postgres-$T.dump.part"
[ -s "$BACKUP_DIR/postgres-$T.dump.part" ] || { ingat "Dump Postgres kosong; dibatalkan."; rm -f "$BACKUP_DIR/postgres-$T.dump.part"; exit 1; }
mv "$BACKUP_DIR/postgres-$T.dump.part" "$BACKUP_DIR/postgres-$T.dump"

# 2) Semua database + peran/role (SQL teks, dikompres).
dc exec -T db pg_dumpall -U postgres | gzip > "$BACKUP_DIR/postgres-penuh-$T.sql.gz.part"
mv "$BACKUP_DIR/postgres-penuh-$T.sql.gz.part" "$BACKUP_DIR/postgres-penuh-$T.sql.gz"

# 3) SQL teks penuh siap-jalan: skema + data (pg_dump non-Fc).
#    Cocok untuk dibaca manusia, diperiksa, atau dipulihkan dengan psql.
dc exec -T db pg_dump -U postgres -d postgres --schema=public --no-owner --no-privileges \
  | gzip > "$BACKUP_DIR/postgres-sql-$T.sql.gz.part"
mv "$BACKUP_DIR/postgres-sql-$T.sql.gz.part" "$BACKUP_DIR/postgres-sql-$T.sql.gz"

# 4) Data saja, tanpa skema. Dipakai untuk mengisi ulang database kosong yang sudah
#    memiliki skema. --disable-triggers membuat urutan foreign key tidak menjadi masalah.
dc exec -T db pg_dump -U postgres -d postgres --schema=public --data-only \
  --no-owner --no-privileges --disable-triggers \
  | gzip > "$BACKUP_DIR/postgres-data-$T.sql.gz.part"
mv "$BACKUP_DIR/postgres-data-$T.sql.gz.part" "$BACKUP_DIR/postgres-data-$T.sql.gz"

# 5) sqld (chat, komentar, transaksi Premium, gift).
cadangkan_sqld

# 6) Salinan .env (berisi rahasia, hanya bisa dibaca pemilik).
[ -f .env ] && { cp .env "$BACKUP_DIR/env-$T.bak"; chmod 600 "$BACKUP_DIR/env-$T.bak"; }


# 7) Satu berkas ZIP berisi semua yang dibutuhkan untuk pindah server: Postgres (termasuk
#    media), sqld, .env, dan MANIFEST. Di server baru cukup: ./pulihkan.sh kyora-backup-*.zip
buat_zip() {
  local zip="$BACKUP_DIR/kyora-backup-$T.zip"
  command -v python3 >/dev/null 2>&1 || { ingat "python3 tidak ada; ZIP gabungan dilewati (apt install -y python3)."; return 0; }
  BD="$BACKUP_DIR" TT="$T" python3 - <<'PY' || { ingat "Gagal membuat ZIP gabungan."; rm -f "$zip.part"; return 0; }
import os, zipfile, datetime
bd, t = os.environ["BD"], os.environ["TT"]
isi = [
    ("postgres.dump",        f"postgres-{t}.dump"),
    ("postgres-sql.sql.gz",  f"postgres-sql-{t}.sql.gz"),
    ("sqld.jsonl",           f"sqld-{t}.jsonl"),
    ("env.bak",              f"env-{t}.bak"),
]
ada = [(n, f) for n, f in isi if os.path.isfile(os.path.join(bd, f))]
out = os.path.join(bd, f"kyora-backup-{t}.zip.part")
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    for nama, f in ada:
        z.write(os.path.join(bd, f), nama)
    z.writestr("MANIFEST.txt",
        "kyora-backup 1\nwaktu=%s\nberkas=%s\n" % (t, ",".join(n for n, _ in ada)))
os.chmod(out, 0o600)
os.replace(out, out[:-5])
PY
  echo "  ZIP gabungan: $zip"
}
buat_zip

# Retensi 14 hari — tidak menyentuh berkas lain di folder.
find "$BACKUP_DIR" -type f \( -name 'postgres-*.dump' -o -name 'postgres-*.sql.gz' \
  -o -name 'sqld-*.jsonl' -o -name 'env-*.bak' -o -name 'kyora-backup-*.zip' \) -mtime +14 -delete

echo "[$T] cadangan selesai → $BACKUP_DIR"
ls -1t "$BACKUP_DIR"/kyora-backup-"$T".zip "$BACKUP_DIR"/postgres-*"$T"* "$BACKUP_DIR"/sqld-*"$T"* 2>/dev/null | sed 's/^/  /' || true
