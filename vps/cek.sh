#!/usr/bin/env bash
# Memeriksa .env dan service. Hanya membaca; nilai rahasia tidak ditampilkan.
#   ./cek.sh
cd "$(dirname "$0")" || exit 1
[ -f .env ] || { echo ".env belum ada: jalankan ./pasang.sh"; exit 1; }
ambil() { grep -E "^$1=" .env | head -n1 | cut -d= -f2- | tr -d "\"'"; }
kurang=0
periksa() { # periksa KUNCI "akibat bila kosong"
  if [ -n "$(ambil "$1")" ]; then echo "  ok     $1"; else echo "  KOSONG $1 → $2"; kurang=1; fi
}
echo "Wajib:"
for k in PUBLIC_URL POSTGRES_PASSWORD AUTHENTICATOR_PASSWORD JWT_SECRET SERVICE_ROLE_KEY KYORA_API_TOKEN KYORA_CRON_TOKEN; do
  periksa "$k" "backend tidak jalan"
done
periksa KYORA_CATALOG_KEY "daftar anime di app tidak muncul"
echo "Per fitur:"
periksa DANA_WEBHOOK_SECRET "Premium otomatis mati"
for k in FIREBASE_PROJECT_ID FIREBASE_CLIENT_EMAIL FIREBASE_PRIVATE_KEY; do periksa "$k" "notifikasi push mati"; done
periksa KYORA_GITHUB_TOKEN "cek update APK gagal bila repo rilis privat"

app=$(grep -o 'CLOUD_API_TOKEN: String = "[^"]*"' ../app/src/main/kotlin/com/kyora/app/data/Social.kt | cut -d'"' -f2)
[ "$app" = "$(ambil KYORA_API_TOKEN)" ] && echo "  ok     token app = token server" || { echo "  BEDA   token app ≠ KYORA_API_TOKEN"; kurang=1; }
p=$(ambil FIREBASE_PROJECT_ID); g=$(grep -o '"project_id": *"[^"]*"' ../app/google-services.json | cut -d'"' -f4)
[ -z "$p" ] || [ "$p" = "$g" ] || { echo "  BEDA   FIREBASE_PROJECT_ID harus $g"; kurang=1; }

echo "Service:"
docker compose ps --format '  {{.Service}}: {{.Status}}' 2>/dev/null || echo "  jalankan dengan sudo: sudo ./cek.sh"
[ "$kurang" = 0 ] && echo "Semua lengkap." || echo "Ada yang perlu diisi: nano .env  lalu  sudo docker compose up -d kyora"
