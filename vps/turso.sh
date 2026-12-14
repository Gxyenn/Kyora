#!/usr/bin/env bash
# Pindah / cadangkan database Turso tanpa perlu pasang apa pun selain Docker.
#   ./turso.sh pindah    → tanya alamat+token Turso LAMA, simpan cadangannya di VPS, lalu isi sqld di VPS
#   ./turso.sh cadangan  → cadangkan sqld di VPS ke folder backup/
set -euo pipefail
cd "$(dirname "$0")"
BACKUP_DIR="${BACKUP_DIR:-$PWD/backup}"
mkdir -p "$BACKUP_DIR"
DENO_IMG="denoland/deno:2.1.4"
JALUR="/backup"

jalankan() { # jalankan <perintah> <nama-berkas> (DB_URL & DB_TOKEN sudah di-export)
  docker run --rm --network kyora_default --user "$(id -u):$(id -g)" \
    -e DENO_DIR=/tmp/deno -e DB_URL -e DB_TOKEN \
    -v "$PWD/turso-alat.ts:/w/turso-alat.ts:ro" -v "$BACKUP_DIR:$JALUR" \
    "$DENO_IMG" run --allow-net --allow-env --allow-read --allow-write /w/turso-alat.ts "$1" "$JALUR/$2"
}

case "${1:-}" in
  pindah)
    read -rp "Alamat Turso lama (libsql://...): " DB_URL
    read -rsp "Token Turso lama (tidak terlihat saat diketik): " DB_TOKEN; echo
    DB_TOKEN="${DB_TOKEN//[[:space:]\"\']/}"
    [[ "$DB_TOKEN" == eyJ* ]] || { echo "Token kosong atau salah: token Turso diawali 'eyJ'. Tempel lalu tekan Enter."; exit 1; }
    echo "     Token diterima (${#DB_TOKEN} karakter)."
    export DB_URL DB_TOKEN
    F="turso-lama-$(date +%Y%m%d-%H%M).jsonl"
    echo "1/2  Menyalin dari Turso lama ke VPS ($BACKUP_DIR/$F) ..."
    jalankan ekspor "$F"
    export DB_URL="http://sqld:8080" DB_TOKEN="lokal"
    jalankan ekspor "sqld-sebelum-pindah-$(date +%Y%m%d-%H%M%S).jsonl"
    echo "2/2  Memasukkan ke sqld di VPS ..."
    jalankan impor "$F"
    ;;
  cadangan)
    export DB_URL="http://sqld:8080" DB_TOKEN="lokal"
    jalankan ekspor "sqld-$(date +%Y%m%d-%H%M).jsonl"
    ;;
  *) echo "Pakai: ./turso.sh pindah | cadangan"; exit 1 ;;
esac
