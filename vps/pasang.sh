#!/usr/bin/env bash
# =============================================================================
#  Kyora — installer VPS satu perintah
#  Letakkan berkas ini di dalam folder `vps/` repo Kyora (branch server-vps),
#  lalu jalankan:
#
#      chmod +x pasang.sh
#      ./pasang.sh
#
#  Script ini idempoten: aman dijalankan ulang kapan saja. Nilai rahasia yang
#  sudah ada di .env tidak akan ditimpa.
#
#  Pilihan:
#      ./pasang.sh --help
#      ./pasang.sh --baru                            database baru, 0 data (Postgres + Turso)
#      ./pasang.sh --import                          import data lama: Supabase dulu, lalu Turso
#      ./pasang.sh --turso-lewati                    (mode import) Turso dibuat baru, 0 data
#      ./pasang.sh --turso-db ~/kyora.db             isi Turso dari berkas .db (hasil "Export Database" di dasbor Turso)
#      ./pasang.sh --ulang-pilihan                   tanya ulang pilihan database yang tersimpan
#      ./pasang.sh --dump ~/backup/supabase.dump     pulihkan Postgres dari dump (otomatis mode import)
#      ./pasang.sh --domain https://api.domain.com   alamat akhir, diterapkan SETELAH backend jalan
#      ./pasang.sh --yes                             tanpa tanya-tanya (pakai .env + pilihan tersimpan)
#      ./pasang.sh --env-file /path/kyora.env        pakai berkas env lain
#      ./pasang.sh --no-cron                         jangan pasang backup harian
#      ./pasang.sh --skip-restore                    lewati langkah pemulihan
#      ./pasang.sh --skip-build                      jangan build ulang image
#
#  Dashboard & alat kelola (real-time, ganti IP ⇄ domain, restart, log, backup):
#      ./pasang.sh panel                             sama dengan ./panel.sh
#
#  Alat Turso (dulu turso.sh, kini menyatu di sini):
#      ./pasang.sh turso pindah                      salin Turso lama → sqld di VPS
#      ./pasang.sh turso db ~/kyora.db               masukkan berkas .db (SQLite) ke sqld di VPS
#      ./pasang.sh turso cadangan                    cadangkan sqld di VPS ke backup/
# =============================================================================
set -Eeuo pipefail

DIR_SCRIPT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="$DIR_SCRIPT/.env"
DUMP=""
JAWAB_SEMUA=0
PASANG_CRON=1
LEWATI_PULIHKAN=0
LEWATI_BUILD=0
DOMAIN=""                       # alamat akhir yang diminta lewat --domain (diterapkan setelah backend jalan)
BACKUP_DIR="${BACKUP_DIR:-$DIR_SCRIPT/backup}"
FILE_PILIHAN="$DIR_SCRIPT/.pasang-pilihan"
TANDA_TURSO="$DIR_SCRIPT/.turso-tersalin"
PILIH_DB=""                     # baru | import
PILIH_TURSO=""                  # baru | import | berkas   (baru = dilewati, mulai 0 data)
RESET_PILIHAN=0
TURSO_LAMA_URL="${TURSO_URL_LAMA:-}"
TURSO_LAMA_TOKEN="${TURSO_TOKEN_LAMA:-}"
TURSO_DB_BERKAS=""              # berkas .db (SQLite) yang diunggah ke VPS, untuk mengisi sqld
SUBPERINTAH=""
KODE_TERAKHIR="000"

# ------------------------------------------------------------------ utilitas --
if [ -t 1 ] && [ "${NO_COLOR:-}" = "" ]; then
  C_HIJAU=$'\033[32m'; C_KUNING=$'\033[33m'; C_MERAH=$'\033[31m'
  C_TEBAL=$'\033[1m';  C_MATI=$'\033[0m'
else
  C_HIJAU=""; C_KUNING=""; C_MERAH=""; C_TEBAL=""; C_MATI=""
fi

info()  { printf '%s==>%s %s\n' "$C_TEBAL" "$C_MATI" "$*"; }
ok()    { printf '%s  ok%s %s\n' "$C_HIJAU" "$C_MATI" "$*"; }
ingat() { printf '%s  !! %s%s\n' "$C_KUNING" "$*" "$C_MATI"; }
gagal() { printf '%s  xx %s%s\n' "$C_MERAH" "$*" "$C_MATI" >&2; }
mati()  { gagal "$*"; printf '\nInstalasi dihentikan. Tidak ada data yang dihapus.\n' >&2; exit 1; }

tanya() { # tanya VAR "pertanyaan" "bawaan"   (nama lokal berawalan _ agar tidak bentrok dengan VAR)
  local _var="$1" _teks="$2" _bawaan="${3:-}" _jawab=""
  if [ "$JAWAB_SEMUA" = "1" ]; then printf -v "$_var" '%s' "$_bawaan"; return 0; fi
  if [ -t 0 ]; then
    if [ -n "$_bawaan" ]; then
      read -r -p "$_teks [$_bawaan]: " _jawab || true
    else
      read -r -p "$_teks: " _jawab || true
    fi
    printf -v "$_var" '%s' "${_jawab:-$_bawaan}"
  else
    printf -v "$_var" '%s' "$_bawaan"
  fi
}

tanya_rahasia() { # input tidak ditampilkan di layar
  local _var="$1" _teks="$2" _jawab=""
  if [ "$JAWAB_SEMUA" = "1" ] || [ ! -t 0 ]; then printf -v "$_var" '%s' ""; return 0; fi
  read -r -s -p "$_teks (kosongkan untuk lewati): " _jawab || true
  echo
  printf -v "$_var" '%s' "$_jawab"
}

bantuan() {
  cat <<'TXT'
Kyora — installer VPS satu perintah

Letakkan berkas ini di dalam folder `vps/` repo Kyora (branch server-vps), lalu jalankan:

    chmod +x pasang.sh
    ./pasang.sh

Script ini idempoten: aman dijalankan ulang kapan saja. Nilai rahasia yang sudah ada
di .env tidak akan ditimpa.

Alur:
    1. Backend dinyalakan dulu memakai alamat otomatis (http://IP_VPS). Tidak ada tanya alamat di awal.
    2. Pilih database: BARU (0 data) atau IMPORT.
         IMPORT → langkah 1: Supabase (isi connection string)
                  langkah 2: Turso — pilih: lewati (0 data) / Turso lama (alamat+token) / berkas .db
       Pilihan disimpan di .pasang-pilihan, jadi menjalankan ulang tidak menanyakannya lagi.
    3. Setelah backend sehat, baru ditanya alamat http/https final (Enter = tetap pakai IP).

Pilihan:
    ./pasang.sh --help
    ./pasang.sh --baru                           database baru, 0 data (Postgres + Turso)
    ./pasang.sh --import                         import data lama: Supabase dulu, lalu Turso
    ./pasang.sh --turso-lewati                   (mode import) Turso dibuat baru, 0 data
    ./pasang.sh --turso-db ~/kyora.db            isi Turso dari berkas .db (Export Database di dasbor Turso)
    ./pasang.sh --ulang-pilihan                  tanya ulang pilihan database yang tersimpan
    ./pasang.sh --dump ~/backup/supabase.dump    pulihkan Postgres dari dump (otomatis mode import)
    ./pasang.sh --domain https://api.domain.com  alamat final, diterapkan setelah backend jalan
    ./pasang.sh --yes                            tanpa tanya-tanya (pakai .env + pilihan tersimpan)
    ./pasang.sh --env-file /path/kyora.env       pakai berkas env lain
    ./pasang.sh --no-cron                        jangan pasang backup harian
    ./pasang.sh --skip-restore                   lewati langkah pemulihan data
    ./pasang.sh --skip-build                     jangan build ulang image

Dashboard & alat kelola:
    ./pasang.sh panel                            dashboard real-time (atau langsung ./panel.sh)

Alat Turso (dulu turso.sh):
    ./pasang.sh turso pindah                     salin Turso lama → sqld di VPS
    ./pasang.sh turso db ~/kyora.db              masukkan berkas .db (SQLite) → sqld di VPS
    ./pasang.sh turso cadangan                   cadangkan sqld di VPS ke backup/

Berkas .env yang dibuat berisi kredensial; mode-nya 600 dan tidak ikut di-commit.
TXT
  exit 0
}

# -------------------------------------------------------------------- argumen --
if [ "${1:-}" = "panel" ]; then      # ./pasang.sh panel [opsi panel.sh]
  shift
  [ -f "$DIR_SCRIPT/panel.sh" ] || { echo "panel.sh tidak ditemukan di $DIR_SCRIPT" >&2; exit 1; }
  exec bash "$DIR_SCRIPT/panel.sh" "$@"
fi
ARGS_TURSO=()
if [ "${1:-}" = "turso" ]; then      # ./pasang.sh turso pindah|cadangan
  SUBPERINTAH="turso"; shift
  ARGS_TURSO=("$@"); set --
fi
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help)        bantuan ;;
    -y|--yes)         JAWAB_SEMUA=1 ;;
    --no-cron)        PASANG_CRON=0 ;;
    --skip-restore)   LEWATI_PULIHKAN=1 ;;
    --skip-build)     LEWATI_BUILD=1 ;;
    --baru)           PILIH_DB="baru" ;;
    --import)         PILIH_DB="import" ;;
    --turso-lewati|--skip-turso) PILIH_TURSO="baru" ;;
    --turso-db)       TURSO_DB_BERKAS="$(realpath -m -- "${2:-}")"; PILIH_TURSO="berkas"; shift ;;
    --ulang-pilihan)  RESET_PILIHAN=1 ;;
    --domain)         DOMAIN="${2:-}"; shift ;;
    --dump)           DUMP="$(realpath -m -- "${2:-}")"; PILIH_DB="import"; shift ;;
    --env-file)       ENV_FILE="$(realpath -m -- "${2:-}")"; shift ;;
    *)                mati "Pilihan tidak dikenal: $1 (coba --help)" ;;
  esac
  shift
done

# ------------------------------------------------------------------- .env baca --
env_ambil() { # env_ambil KUNCI
  [ -f "$ENV_FILE" ] || return 0
  grep -E "^$1=" "$ENV_FILE" 2>/dev/null | head -n1 | cut -d= -f2- || true
}
env_isi() { # env_isi KUNCI NILAI  → hanya bila kosong
  local k="$1" v="$2"
  [ -z "$v" ] && return 0
  [ -n "$(env_ambil "$k")" ] && return 0
  if grep -qE "^${k}=" "$ENV_FILE" 2>/dev/null; then
    python3 - "$ENV_FILE" "$k" "$v" <<'PY' 2>/dev/null || \
      sed -i "s|^${k}=.*|${k}=${v}|" "$ENV_FILE"
import sys, io
f, k, v = sys.argv[1], sys.argv[2], sys.argv[3]
lines = io.open(f, encoding="utf-8").read().splitlines()
out = []
for ln in lines:
    if ln.startswith(k + "="):
        out.append(k + "=" + v)
    else:
        out.append(ln)
io.open(f, "w", encoding="utf-8").write("\n".join(out) + "\n")
PY
  else
    printf '%s=%s\n' "$k" "$v" >> "$ENV_FILE"
  fi
}
env_paksa() { # env_paksa KUNCI NILAI → selalu timpa; nilai ditulis apa adanya (tanpa sed)
  local k="$1" v="$2" tmp
  [ -z "$v" ] && return 0
  tmp=$(mktemp "$ENV_FILE.XXXXXX")
  K="$k" V="$v" awk '
    BEGIN { k = ENVIRON["K"]; v = ENVIRON["V"] }
    index($0, k "=") == 1 || index($0, "# " k "=") == 1 { if (!ada) print k "=" v; ada = 1; next }
    { print }
    END { if (!ada) print k "=" v }
  ' "$ENV_FILE" > "$tmp"
  mv "$tmp" "$ENV_FILE"
}

# ---------------------------------------------------------------- docker pakai --
DOCKER_SUDO=""
docker_ada() { command -v docker >/dev/null 2>&1; }
deteksi_sudo_docker() {
  if [ -n "$DOCKER_SUDO" ]; then return 0; fi
  if docker info >/dev/null 2>&1; then DOCKER_SUDO=""; return 0; fi
  if command -v sudo >/dev/null 2>&1 && sudo docker info >/dev/null 2>&1; then DOCKER_SUDO="sudo"; return 0; fi
  return 1
}
dk() { if [ -n "$DOCKER_SUDO" ]; then sudo docker "$@"; else docker "$@"; fi; }
dc() { # dc <argumen compose>
  if docker compose version >/dev/null 2>&1; then dk compose "$@"
  elif command -v docker-compose >/dev/null 2>&1; then
    if [ -n "$DOCKER_SUDO" ]; then sudo docker-compose "$@"; else docker-compose "$@"; fi
  else mati "docker compose tidak ditemukan."; fi
}
dc_ok() {
  if docker compose version >/dev/null 2>&1; then return 0; fi
  command -v docker-compose >/dev/null 2>&1
}

# ============================================================== 1. prasyarat ==
banner() {
  printf '\n%s┌──────────────────────────────────────────────┐%s\n' "$C_TEBAL" "$C_MATI"
  printf '%s│   Kyora — pemasangan backend di VPS sendiri   │%s\n' "$C_TEBAL" "$C_MATI"
  printf '%s└──────────────────────────────────────────────┘%s\n\n' "$C_TEBAL" "$C_MATI"
}

cek_prasyarat() {
  info "Memeriksa VPS"

  [ -f "$DIR_SCRIPT/docker-compose.yml" ] || \
    mati "docker-compose.yml tidak ditemukan di $DIR_SCRIPT. Jalankan script ini dari dalam folder vps/ repo Kyora."

  local os_id="" os_ver="" arch
  if [ -r /etc/os-release ]; then
    . /etc/os-release
    os_id="${ID:-tidak-diketahui}"; os_ver="${VERSION_ID:-}"
  fi
  arch="$(uname -m)"
  case "$arch" in
    x86_64|aarch64|arm64|armv7l) ;;
    *) ingat "Arsitektur $arch belum pernah diuji. Image mungkin tidak tersedia.";;
  esac
  ok "Sistem      : ${os_id} ${os_ver} (${arch})"
  ok "Kernel      : $(uname -r)"

  if [ "$(id -u)" = "0" ]; then
    ok "Hak akses   : root"
  elif command -v sudo >/dev/null 2>&1; then
    ok "Hak akses   : sudo tersedia"
  else
    mati "Perlu root atau sudo untuk memasang Docker dan membuka port 80/443."
  fi

  local ram_mb disk_gb
  ram_mb=$(awk '/MemTotal/{printf "%d", $2/1024}' /proc/meminfo 2>/dev/null || echo 0)
  disk_gb=$(df -Pk "$DIR_SCRIPT" | awk 'NR==2{printf "%d", $4/1024/1024}')
  ok "RAM         : ${ram_mb} MB"
  ok "Disk bebas  : ${disk_gb} GB"
  ok "CPU         : $(nproc) core"
  if [ "${ram_mb:-0}" -lt 1800 ]; then
    ingat "RAM di bawah 2 GB. Postgres + Deno + PostgREST bisa kehabisan memori."
    ingat "Disarankan menambah swap:  fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile"
  fi
  if [ "${disk_gb:-0}" -lt 8 ]; then
    ingat "Disk bebas di bawah 8 GB. Build image butuh ruang; bersihkan dulu bila perlu."
  fi

  # Port publik
  if command -v ss >/dev/null 2>&1; then
    local p
    for p in 80 443; do
      if ss -lntH 2>/dev/null | awk '{print $4}' | grep -qE "[:.]${p}$"; then
        if dk ps --format '{{.Names}}' 2>/dev/null | grep -q kyora; then
          ok "Port $p     : dipakai container Kyora (normal saat menjalankan ulang)"
        else
          mati "Port $p sudah dipakai proses lain. Hentikan dulu (mis. nginx/apache) lalu jalankan ulang."
        fi
      fi
    done
  fi

  # koneksi internet
  if command -v curl >/dev/null 2>&1; then
    curl -fsS --max-time 8 -o /dev/null https://registry-1.docker.io/v2/ 2>/dev/null \
      && ok "Internet    : Docker Hub terjangkau" \
      || ingat "Tidak bisa menghubungi Docker Hub — build image bisa gagal."
  else
    mati "curl tidak terpasang. Pasang dulu: apt install -y curl  (atau padanan distro kamu)."
  fi
}

# =============================================================== 2. docker =====
pasang_docker() {
  if docker_ada && dc_ok; then
    ok "Docker sudah terpasang ($(dk --version 2>/dev/null | head -n1))"
  else
    info "Memasang Docker"
    if [ "$(id -u)" = "0" ]; then
      curl -fsSL https://get.docker.com | sh
    else
      curl -fsSL https://get.docker.com | sudo sh
    fi
    docker_ada || mati "Pemasangan Docker gagal. Cek keluaran di atas."
    ok "Docker terpasang"
  fi

  if ! deteksi_sudo_docker; then
    mati "Docker tidak bisa dijalankan. Cek: sudo systemctl status docker"
  else
    # migrasi.sh, pulihkan.sh, backup.sh memanggil `docker` langsung.
    if [ -n "$DOCKER_SUDO" ]; then docker() { sudo docker "$@"; }; export -f docker; fi
    ok "Docker siap dipakai${DOCKER_SUDO:+ (lewat sudo)}"
  fi

  if [ "$(id -u)" != "0" ] && ! id -nG "$USER" 2>/dev/null | grep -qw docker; then
    sudo usermod -aG docker "$USER" 2>/dev/null || true
    ingat "Akun $USER sudah ditambahkan ke grup docker (berlaku setelah login ulang)."
    ingat "Script ini tetap jalan sekarang dengan sudo, jadi kamu tidak perlu logout."
  fi
}

# ================================================================ 3. .env =====
alamat_otomatis() { # IP publik VPS; kalau gagal, IP lokal; terakhir localhost
  local ip=""
  ip=$(curl -4 -fsS --max-time 8 https://api.ipify.org 2>/dev/null || true)
  [[ "$ip" =~ ^[0-9]+(\.[0-9]+){3}$ ]] || ip=$(hostname -I 2>/dev/null | awk '{print $1}' || true)
  [[ "$ip" =~ ^[0-9]+(\.[0-9]+){3}$ ]] || ip="127.0.0.1"
  printf 'http://%s' "$ip"
}

siapkan_env() {
  info "Menyiapkan berkas konfigurasi .env"

  # docker compose & siapkan.sh selalu membaca vps/.env: salin, jangan timpa.
  if [ "$ENV_FILE" != "$DIR_SCRIPT/.env" ]; then
    [ -f "$ENV_FILE" ] || mati "Berkas env tidak ditemukan: $ENV_FILE"
    if [ -f "$DIR_SCRIPT/.env" ] && ! cmp -s "$ENV_FILE" "$DIR_SCRIPT/.env"; then
      mati "$DIR_SCRIPT/.env sudah ada dan isinya berbeda. Gabungkan manual dulu."
    fi
    cp "$ENV_FILE" "$DIR_SCRIPT/.env"
    ENV_FILE="$DIR_SCRIPT/.env"
  fi

  if [ ! -f "$ENV_FILE" ]; then
    if [ -f "$DIR_SCRIPT/.env.example" ]; then
      cp "$DIR_SCRIPT/.env.example" "$ENV_FILE"
      ok "Dibuat dari .env.example"
    else
      : > "$ENV_FILE"
      ok "Dibuat baru"
    fi
  else
    ok "Memakai .env yang sudah ada ($ENV_FILE)"
  fi

  # Nilai yang bisa dibuat sendiri (password, JWT, token cron, token API APK).
  if [ -x "$DIR_SCRIPT/siapkan.sh" ] || [ -f "$DIR_SCRIPT/siapkan.sh" ]; then
    # Alamat TIDAK ditanyakan di sini. Pakai yang sudah ada di .env; kalau belum ada, pakai
    # IP VPS (otomatis). Alamat http/https final baru ditanya setelah backend berjalan.
    local alamat
    alamat="$(env_ambil PUBLIC_URL)"
    if [ -z "$alamat" ]; then
      alamat="$(alamat_otomatis)"
      ok "Alamat sementara: $alamat (bisa diganti setelah backend jalan)"
    fi
    if ! bash "$DIR_SCRIPT/siapkan.sh" "$alamat"; then
      mati "siapkan.sh gagal. Baca pesan di atas; biasanya karena token API di Social.kt tidak ditemukan."
    fi
    ok "Password, JWT, dan token dibuat otomatis"
  else
    mati "siapkan.sh tidak ditemukan di folder vps/. Pastikan kamu menjalankan versi branch server-vps yang lengkap."
  fi

  # Token server harus sama dengan yang tertanam di APK; kalau beda, semua permintaan ditolak.
  local token_app
  token_app=$(grep -o 'CLOUD_API_TOKEN: String = "[^"]*"' "$DIR_SCRIPT/../app/src/main/kotlin/com/kyora/app/data/Social.kt" 2>/dev/null | cut -d'"' -f2 || true)
  if [ -n "$token_app" ] && [ "$(env_ambil KYORA_API_TOKEN)" != "$token_app" ]; then
    env_paksa KYORA_API_TOKEN "$token_app"
    ingat "KYORA_API_TOKEN disamakan dengan token di aplikasi."
  fi

  # Pastikan kunci wajib benar-benar terisi.
  local k
  for k in PUBLIC_URL POSTGRES_PASSWORD AUTHENTICATOR_PASSWORD JWT_SECRET SERVICE_ROLE_KEY KYORA_API_TOKEN KYORA_CRON_TOKEN; do
    [ -n "$(env_ambil "$k")" ] || mati "$k masih kosong di .env. Jalankan ./siapkan.sh <alamat> lalu ulangi."
  done

  chmod 600 "$ENV_FILE"
  ok "Kunci wajib sudah terisi"
}

firebase_dari_json() { # isi tiga nilai FIREBASE_* sekaligus dari berkas service account
  [ "$JAWAB_SEMUA" != "1" ] && [ -t 0 ] && command -v python3 >/dev/null 2>&1 || return 0
  [ -z "$(env_ambil FIREBASE_PROJECT_ID)" ] || [ -z "$(env_ambil FIREBASE_CLIENT_EMAIL)" ] || \
    [ -z "$(env_ambil FIREBASE_PRIVATE_KEY)" ] || return 0
  local berkas="" hasil pid email kunci
  printf '  Firebase Console → Project settings → Service accounts → Generate new private key.\n'
  tanya berkas "Lokasi berkas JSON itu di VPS (Enter = isi manual)" ""
  [ -n "$berkas" ] || return 0
  hasil=$(python3 -I -c 'import json,sys
d=json.load(open(sys.argv[1]))
print(d["project_id"]); print(d["client_email"]); print(d["private_key"].replace("\n","\\n"))' "${berkas/#\~/$HOME}" 2>/dev/null) || {
    ingat "Berkas tidak terbaca atau bukan service account JSON."; return 0; }
  { read -r pid; read -r email; read -r kunci; } <<<"$hasil"
  env_paksa FIREBASE_PROJECT_ID "$pid"
  env_paksa FIREBASE_CLIENT_EMAIL "$email"
  env_paksa FIREBASE_PRIVATE_KEY "'${kunci}'"
  ok "Firebase diisi dari berkas JSON"
}

wizard_rahasia() {
  info "Rahasia dari layanan lama"
  printf '  Tekan Enter untuk melewati. Boleh diisi belakangan: nano %s lalu ./pasang.sh --skip-build\n\n' "$ENV_FILE"

  firebase_dari_json
  local v
  [ -z "$(env_ambil KYORA_CATALOG_KEY)" ] && { tanya_rahasia v "KYORA_CATALOG_KEY"; env_paksa KYORA_CATALOG_KEY "$v"; }
  [ -z "$(env_ambil DANA_WEBHOOK_SECRET)" ] && { tanya_rahasia v "DANA_WEBHOOK_SECRET (untuk pembayaran otomatis)"; env_paksa DANA_WEBHOOK_SECRET "$v"; }
  [ -z "$(env_ambil FIREBASE_PROJECT_ID)" ] && { tanya v "FIREBASE_PROJECT_ID"; env_paksa FIREBASE_PROJECT_ID "$v"; }
  [ -z "$(env_ambil FIREBASE_CLIENT_EMAIL)" ] && { tanya v "FIREBASE_CLIENT_EMAIL"; env_paksa FIREBASE_CLIENT_EMAIL "$v"; }
  if [ -z "$(env_ambil FIREBASE_PRIVATE_KEY)" ]; then
    tanya v "FIREBASE_PRIVATE_KEY (tempel satu baris, biarkan \\n apa adanya)" ""
    if [ -n "$v" ]; then
      # Kutip tunggal supaya \n tidak diubah shell/compose.
      v="${v#[\"\']}"; v="${v%[\"\']}"
      env_paksa FIREBASE_PRIVATE_KEY "'${v}'"
    fi
  fi

  chmod 600 "$ENV_FILE"

  if [ -z "$(env_ambil DANA_WEBHOOK_SECRET)" ]; then
    env_paksa DANA_WEBHOOK_SECRET "$(openssl rand -hex 24)"
    ingat "DANA_WEBHOOK_SECRET dibuat otomatis. Pasang di MacroDroid sebagai header x-device-secret:"
    ingat "lihat dengan:  grep DANA_WEBHOOK_SECRET $ENV_FILE"
  else
    ok "Webhook DANA sudah punya secret"
  fi

  info "Memeriksa kelengkapan .env"
  bash "$DIR_SCRIPT/cek.sh" --env || ingat "Masih ada yang kosong/salah. Instalasi dilanjutkan; jalankan ./pasang.sh lagi untuk mengisinya."
}

# ------------------------------------------------------- pilihan database (tersimpan) --
muat_pilihan() { # nilai dari flag menang atas yang tersimpan
  [ -f "$FILE_PILIHAN" ] || return 0
  local v tersimpan_db=""
  tersimpan_db="$(grep -E '^DB=' "$FILE_PILIHAN" 2>/dev/null | head -n1 | cut -d= -f2- || true)"
  if [ -z "$PILIH_DB" ]; then
    case "$tersimpan_db" in baru|import) PILIH_DB="$tersimpan_db" ;; esac
  elif [ "$PILIH_DB" != "$tersimpan_db" ]; then
    return 0    # mode DB diganti lewat flag → pilihan Turso lama tidak relevan
  fi
  if [ -z "$PILIH_TURSO" ]; then
    v="$(grep -E '^TURSO=' "$FILE_PILIHAN" 2>/dev/null | head -n1 | cut -d= -f2- || true)"
    case "$v" in baru|import|berkas) PILIH_TURSO="$v" ;; esac
  fi
  if [ "$PILIH_TURSO" = "berkas" ] && [ -z "$TURSO_DB_BERKAS" ]; then
    TURSO_DB_BERKAS="$(grep -E '^TURSO_DB=' "$FILE_PILIHAN" 2>/dev/null | head -n1 | cut -d= -f2- || true)"
  fi
}

simpan_pilihan() {
  { printf 'DB=%s\n' "$PILIH_DB"; printf 'TURSO=%s\n' "$PILIH_TURSO"; printf 'TURSO_DB=%s\n' "$TURSO_DB_BERKAS"; } > "$FILE_PILIHAN"
  chmod 600 "$FILE_PILIHAN" 2>/dev/null || true
}

teks_pilihan() {
  local d t
  case "$PILIH_DB" in import) d="import dari Supabase" ;; *) d="baru (0 data)" ;; esac
  case "$PILIH_TURSO" in
    import) t="import dari Turso lama" ;;
    berkas) t="import dari berkas .db" ;;
    "")     [ "$PILIH_DB" = "import" ] && t="ditanya setelah Supabase (mau/lewati)" || t="baru (0 data)" ;;
    *)      t="baru (0 data)" ;;
  esac
  printf 'Postgres: %s · Turso: %s' "$d" "$t"
}

pilih_data() {
  info "Pilihan database"
  [ "$RESET_PILIHAN" = "1" ] && rm -f "$FILE_PILIHAN"
  local dari_flag_turso="$PILIH_TURSO"
  muat_pilihan

  if [ -z "$PILIH_DB" ]; then
    local jawab=""
    if [ "$JAWAB_SEMUA" != "1" ] && [ -t 0 ]; then
      printf '  Data Kyora di VPS ini mau dimulai dari mana?\n'
      printf '    1) Baru     — database kosong (Postgres & Turso 0 data)\n'
      printf '    2) Import   — salin data lama: Supabase dulu, lalu Turso (Turso boleh dilewati)\n'
      tanya jawab "Pilih 1 atau 2" "1"
      case "$jawab" in 2|import|Import|i|I) PILIH_DB="import" ;; *) PILIH_DB="baru" ;; esac
    else
      PILIH_DB="baru"      # tanpa tanya-tanya: kosong, kecuali --import / --dump
    fi
  fi

  if [ "$PILIH_DB" = "baru" ]; then
    # mode baru → Turso baru juga, kecuali berkas .db diberikan lewat --turso-db
    [ "$PILIH_TURSO" = "berkas" ] || PILIH_TURSO="baru"
  elif [ "$dari_flag_turso" = "baru" ]; then
    PILIH_TURSO="baru"
  fi
  # PILIH_TURSO untuk mode import ditanya di langkah 2/2 (setelah Supabase).

  simpan_pilihan
  ok "Pilihan tersimpan → $(teks_pilihan)"
  ok "Ubah kapan saja dengan: ./pasang.sh --ulang-pilihan"
}

# ============================================================= 4. pemulihan ====
salin_supabase() { # hanya MEMBACA Supabase; hasilnya berkas dump di ~/backup
  local SUMBER="${SUPABASE_DB_URL_LAMA:-}"
  if [ -z "$SUMBER" ]; then
    printf '\n  Ambil "Session pooler" di Supabase → Connect.\n'
    tanya_rahasia SUMBER "Connection string Supabase (postgresql://...)"
  fi
  [ -n "$SUMBER" ] || return 0
  SUMBER="${SUMBER#"${SUMBER%%[![:space:]\"\']*}"}"; SUMBER="${SUMBER%"${SUMBER##*[![:space:]\"\']}"}"
  case "$SUMBER" in
    postgres://*|postgresql://*) ;;
    *) mati "Harus diawali postgresql:// (bukan token sbp_, anon key, atau alamat https://)." ;;
  esac
  case "$SUMBER" in
    *YOUR-PASSWORD*) mati "Ganti [YOUR-PASSWORD] dengan password database kamu (tanpa kurung siku)." ;;
    *@db.*.supabase.co*) mati "Itu 'Direct connection' (hanya IPv6). Pakai 'Session pooler' (...pooler.supabase.com:5432)." ;;
  esac
  local dir="$HOME/backup" f
  mkdir -p "$dir"; chmod 700 "$dir"
  f="$dir/supabase-$(date +%Y%m%d-%H%M%S).dump"
  info "Menyalin data dari Supabase (baca saja)"
  # Lewat variabel lingkungan supaya password tidak terlihat di daftar proses.
  if ! (export SUMBER; [ -z "$DOCKER_SUDO" ] || { sudo --preserve-env=SUMBER docker run --rm -e SUMBER postgres:17-alpine \
          sh -c 'pg_dump "$SUMBER" --schema=public --no-owner --no-privileges -Fc'; exit; }
        docker run --rm -e SUMBER postgres:17-alpine \
          sh -c 'pg_dump "$SUMBER" --schema=public --no-owner --no-privileges -Fc') > "$f"; then
    rm -f "$f"
    mati "Gagal menyalin dari Supabase. Lihat pesan pg_dump di atas. Umumnya: password salah (karakter @ # : / harus di-encode, atau reset jadi huruf+angka saja), atau bukan Session pooler."
  fi
  [ -s "$f" ] || mati "Hasil salinan kosong."
  DUMP="$f"
  ok "Tersalin → $f"
}

pulihkan_postgres() { # langkah 1/2 (mode import)
  local berisi=""
  berisi=$(dc exec -T db psql -U postgres -d postgres -Atc \
    "SELECT 1 FROM public.users LIMIT 1" 2>/dev/null || true)
  if [ -z "$DUMP" ] && [ "$berisi" = "1" ]; then
    ok "Database sudah berisi data — tidak disalin ulang."
    return 0
  fi
  [ -n "$DUMP" ] || salin_supabase

  if [ -z "$DUMP" ]; then
    ingat "Tidak ada dump Postgres yang diberikan → database akan KOSONG."
    ingat "Kalau punya cadangan: ./pasang.sh --dump ~/backup/supabase_public.dump"
    if [ "$JAWAB_SEMUA" != "1" ] && [ -t 0 ]; then
      local lanjut=""
      tanya lanjut "Lanjut menyalakan backend dengan database kosong? (Y/n)" "Y"
      case "$lanjut" in y|Y|ya|YA) ;; *) mati "Dibatalkan oleh pengguna." ;; esac
    fi
    return 0
  fi

  [ -f "$DUMP" ] || mati "Berkas dump tidak ditemukan: $DUMP"
  [ -s "$DUMP" ] || mati "Berkas dump kosong: $DUMP"

  info "Memulihkan database dari $DUMP ($(du -h "$DUMP" | cut -f1))"
  [ -f "$DIR_SCRIPT/pulihkan.sh" ] || mati "pulihkan.sh tidak ditemukan."
  local kode=0
  # Mode import: dump berasal dari Supabase. Data 10 tabel yang dilayani sqld sengaja TIDAK
  # dipulihkan dari dump — Turso lebih baru dan impornya memakai INSERT OR IGNORE (lihat pulihkan.sh).
  EXCLUDE_TURSO_DATA=1 YA="$JAWAB_SEMUA" bash "$DIR_SCRIPT/pulihkan.sh" "$DUMP" || kode=$?
  case "$kode" in
    0) ok "Data lama dipulihkan" ;;
    3) ingat "Hasil pemulihan tidak diaktifkan; lanjut dengan database yang sekarang." ;;
    *) mati "Pemulihan gagal. Database aktif tidak berubah." ;;
  esac
}

minta_turso_lama() { # isi TURSO_LAMA_URL/TOKEN; gagal (return 1) bila dikosongkan
  local coba=0
  while [ "$coba" -lt 3 ]; do
    coba=$((coba+1))
    if [ -z "$TURSO_LAMA_URL" ]; then
      tanya TURSO_LAMA_URL "Alamat Turso lama (libsql://..., kosongkan = lewati)" ""
    fi
    [ -n "$TURSO_LAMA_URL" ] || return 1
    TURSO_LAMA_URL="${TURSO_LAMA_URL//[[:space:]\"\']/}"
    case "$TURSO_LAMA_URL" in
      libsql://*|https://*|http://*|wss://*) ;;
      *) ingat "Alamat Turso harus diawali libsql:// atau https://"; TURSO_LAMA_URL=""; continue ;;
    esac
    if [ -z "$TURSO_LAMA_TOKEN" ]; then
      tanya_rahasia TURSO_LAMA_TOKEN "Token Turso lama (tidak terlihat saat diketik)"
    fi
    TURSO_LAMA_TOKEN="${TURSO_LAMA_TOKEN//[[:space:]\"\']/}"
    if [[ "$TURSO_LAMA_TOKEN" != eyJ* ]]; then
      ingat "Token kosong atau salah: token Turso diawali 'eyJ'."
      TURSO_LAMA_TOKEN=""; [ "$coba" -lt 3 ] || return 1; continue
    fi
    ok "Token diterima (${#TURSO_LAMA_TOKEN} karakter)"
    return 0
  done
  return 1
}

minta_berkas_db() { # isi TURSO_DB_BERKAS; gagal (return 1) bila dikosongkan atau tidak valid
  local coba=0 f
  while [ "$coba" -lt 3 ]; do
    coba=$((coba+1))
    if [ -z "$TURSO_DB_BERKAS" ]; then
      printf '  Unggah dulu berkas .db ke VPS, mis. dari laptop:  scp kyora.db USER@IP_VPS:~/kyora.db\n'
      tanya TURSO_DB_BERKAS "Lokasi berkas .db di VPS (kosongkan = lewati)" ""
    fi
    [ -n "$TURSO_DB_BERKAS" ] || return 1
    TURSO_DB_BERKAS="${TURSO_DB_BERKAS//\"/}"; TURSO_DB_BERKAS="${TURSO_DB_BERKAS//\'/}"
    f="$(realpath -m -- "${TURSO_DB_BERKAS/#\~/$HOME}")"
    if [ ! -f "$f" ]; then
      ingat "Berkas tidak ditemukan: $f"; TURSO_DB_BERKAS=""; continue
    fi
    if [ "$(head -c 15 -- "$f" 2>/dev/null)" != "SQLite format 3" ]; then
      ingat "Itu bukan berkas SQLite (.db) yang valid: $f"; TURSO_DB_BERKAS=""; continue
    fi
    if [ ! -s "$f" ]; then
      ingat "Berkas kosong: $f"; TURSO_DB_BERKAS=""; continue
    fi
    TURSO_DB_BERKAS="$f"
    ok "Berkas diterima: $f ($(du -h -- "$f" | cut -f1))"
    return 0
  done
  return 1
}

langkah_turso() { # langkah 2/2 (mode import): mau atau lewati; hasilnya disimpan
  [ "$PILIH_DB" = "import" ] || return 0
  [ "$LEWATI_PULIHKAN" = "1" ] && return 0
  [ -f "$TANDA_TURSO" ] && { ok "Turso: data lama sudah pernah disalin."; return 0; }

  info "Langkah 2/2 — Turso"
  if [ -z "$PILIH_TURSO" ]; then
    if [ "$JAWAB_SEMUA" != "1" ] && [ -t 0 ]; then
      local jawab=""
      printf '  Isi Turso di VPS ini dari mana?\n'
      printf '    1) Lewati         — Turso baru, 0 data\n'
      printf '    2) Turso lama     — salin lewat alamat + token\n'
      printf '    3) Berkas .db     — unggah hasil "Export Database → Download SQLite File" dari dasbor Turso\n'
      tanya jawab "Pilih 1, 2 atau 3" "1"
      case "$jawab" in
        2|import|y|Y|ya|YA|mau|Mau) PILIH_TURSO="import" ;;
        3|berkas|db|DB)              PILIH_TURSO="berkas" ;;
        *)                           PILIH_TURSO="baru" ;;
      esac
    elif [ -n "$TURSO_DB_BERKAS" ]; then
      PILIH_TURSO="berkas"
    elif [ -n "$TURSO_LAMA_URL" ] && [ -n "$TURSO_LAMA_TOKEN" ]; then
      PILIH_TURSO="import"
    else
      PILIH_TURSO="baru"
    fi
  fi

  if [ "$PILIH_TURSO" = "import" ]; then
    if ! minta_turso_lama; then
      ingat "Alamat/token Turso tidak diisi → Turso dibuat baru (0 data)."
      ingat "Bisa menyusul nanti: ./pasang.sh turso pindah"
      PILIH_TURSO="baru"
    fi
  elif [ "$PILIH_TURSO" = "berkas" ]; then
    if ! minta_berkas_db; then
      ingat "Berkas .db tidak diisi → Turso dibuat baru (0 data)."
      ingat "Bisa menyusul nanti: ./pasang.sh turso db ~/kyora.db"
      PILIH_TURSO="baru"
    fi
  fi
  simpan_pilihan
  ok "Disimpan → $(teks_pilihan)"
}

pulihkan_data() {
  if [ "$LEWATI_PULIHKAN" = "1" ]; then
    ingat "Pemulihan data dilewati (--skip-restore)."
    return 0
  fi

  dc up -d db
  tunggu_service db

  if [ "$PILIH_DB" = "baru" ]; then
    local ada=""
    ada=$(dc exec -T db psql -U postgres -d postgres -Atc \
      "SELECT 1 FROM public.users LIMIT 1" 2>/dev/null || true)
    if [ "$ada" = "1" ]; then
      ok "Mode baru, tetapi database sudah berisi data — dibiarkan apa adanya (tidak dihapus)."
    else
      ok "Database baru: mulai kosong (0 data). Skema diterapkan di langkah berikutnya."
    fi
    return 0
  fi

  info "Langkah 1/2 — Supabase (Postgres)"
  pulihkan_postgres
  langkah_turso
}

# Salin Turso lama → sqld. Dipanggil setelah sqld hidup tetapi SEBELUM backend pertama menyala.
salin_turso() {
  [ "$LEWATI_PULIHKAN" = "1" ] && return 0
  if [ "$PILIH_TURSO" = "berkas" ]; then
    [ -f "$TANDA_TURSO" ] && { ok "Data Turso sudah pernah dimasukkan."; return 0; }
    if [ -z "$TURSO_DB_BERKAS" ] || [ ! -f "$TURSO_DB_BERKAS" ]; then
      ingat "Berkas .db Turso tidak ditemukan (${TURSO_DB_BERKAS:-belum diisi})."
      ingat "Masukkan nanti: ./pasang.sh turso db ~/kyora.db   (backend tetap jalan dengan Turso kosong)"
      return 0
    fi
    info "Memasukkan berkas .db ke sqld"
    if turso_dari_db "$TURSO_DB_BERKAS"; then
      touch "$TANDA_TURSO"; ok "Data Turso dari berkas .db tersalin"
    else
      ingat "Memasukkan berkas .db gagal; berkas asli tidak diubah. Ulangi: ./pasang.sh turso db $TURSO_DB_BERKAS"
    fi
    return 0
  fi
  if [ "$PILIH_TURSO" != "import" ]; then
    ok "Turso: baru, 0 data"
    return 0
  fi
  [ -f "$TANDA_TURSO" ] && { ok "Data Turso sudah pernah disalin."; return 0; }
  if [ -z "$TURSO_LAMA_URL" ] || [ -z "$TURSO_LAMA_TOKEN" ]; then
    ingat "Alamat/token Turso lama belum ada di sesi ini (mungkin dijalankan dengan --yes)."
    ingat "Salin nanti: ./pasang.sh turso pindah   (backend tetap jalan dengan Turso kosong)"
    return 0
  fi
  info "Menyalin data Turso lama ke sqld"
  if turso_pindah "$TURSO_LAMA_URL" "$TURSO_LAMA_TOKEN"; then
    touch "$TANDA_TURSO"; ok "Data Turso tersalin"
  else
    ingat "Salin Turso gagal; data lama tidak diubah. Ulangi: ./pasang.sh turso pindah"
  fi
  TURSO_LAMA_TOKEN=""
}

# ================================================================ Alat Turso =====
# (dulu turso.sh)
DENO_IMG="denoland/deno:2.1.4"
JALUR_BACKUP="/backup"

turso_jalankan() { # turso_jalankan URL TOKEN <ekspor|impor> <nama-berkas>
  local DB_URL="$1" DB_TOKEN="$2" aksi="$3" nama="$4"
  export DB_URL DB_TOKEN
  [ -f "$DIR_SCRIPT/turso-alat.ts" ] || { gagal "turso-alat.ts tidak ditemukan di $DIR_SCRIPT"; return 1; }
  mkdir -p "$BACKUP_DIR"
  local pre=(docker)
  # sudo menghapus env; teruskan DB_URL/DB_TOKEN tanpa menaruhnya di daftar proses.
  [ -z "$DOCKER_SUDO" ] || pre=(sudo --preserve-env=DB_URL,DB_TOKEN docker)
  "${pre[@]}" run --rm --network kyora_default --user "$(id -u):$(id -g)" \
    -e DENO_DIR=/tmp/deno -e DB_URL -e DB_TOKEN \
    -v "$DIR_SCRIPT/turso-alat.ts:/w/turso-alat.ts:ro" -v "$BACKUP_DIR:$JALUR_BACKUP" \
    "$DENO_IMG" run --allow-net --allow-env --allow-read --allow-write /w/turso-alat.ts "$aksi" "$JALUR_BACKUP/$nama"
}

tunggu_sqld() { # sqld belum punya healthcheck: tunggu sampai menjawab
  local i=0
  while [ "$i" -lt 30 ]; do
    if dk run --rm --network kyora_default curlimages/curl:8.11.1 -s -o /dev/null -m 3 http://sqld:8080/health 2>/dev/null; then
      return 0
    fi
    i=$((i+1)); sleep 2
  done
  ingat "sqld belum menjawab /health setelah 60 detik; mencoba lanjut."
  return 0
}

turso_pindah() { # turso_pindah URL_LAMA TOKEN_LAMA
  local url="$1" token="$2" f
  f="turso-lama-$(date +%Y%m%d-%H%M).jsonl"
  mkdir -p "$BACKUP_DIR"
  info "Turso 1/2: menyalin dari Turso lama ke VPS ($BACKUP_DIR/$f)"
  turso_jalankan "$url" "$token" ekspor "$f" || return 1
  turso_jalankan "http://sqld:8080" "lokal" ekspor "sqld-sebelum-pindah-$(date +%Y%m%d-%H%M%S).jsonl" || return 1
  info "Turso 2/2: memasukkan ke sqld di VPS"
  turso_jalankan "http://sqld:8080" "lokal" impor "$f"
}

turso_dari_db() { # turso_dari_db BERKAS.db → ubah ke .jsonl lalu masukkan ke sqld (berkas asli tidak diubah)
  local sumber="$1" f
  [ -f "$sumber" ] || { gagal "Berkas tidak ditemukan: $sumber"; return 1; }
  command -v python3 >/dev/null 2>&1 || { gagal "python3 diperlukan: apt install -y python3"; return 1; }
  [ -f "$DIR_SCRIPT/db-ke-jsonl.py" ] || { gagal "db-ke-jsonl.py tidak ditemukan di $DIR_SCRIPT"; return 1; }
  f="turso-berkas-$(date +%Y%m%d-%H%M%S).jsonl"
  mkdir -p "$BACKUP_DIR"
  info "Turso 1/3: membaca $sumber (baca saja, berkas asli tidak diubah)"
  python3 "$DIR_SCRIPT/db-ke-jsonl.py" "$sumber" "$BACKUP_DIR/$f" || return 1
  info "Turso 2/3: cadangan isi sqld sebelum ditimpa"
  turso_jalankan "http://sqld:8080" "lokal" ekspor "sqld-sebelum-berkas-$(date +%Y%m%d-%H%M%S).jsonl" || return 1
  info "Turso 3/3: memasukkan ke sqld di VPS"
  turso_jalankan "http://sqld:8080" "lokal" impor "$f"
}

turso_perintah() { # ./pasang.sh turso pindah | db BERKAS | cadangan
  docker_ada || mati "Docker belum terpasang. Jalankan ./pasang.sh dulu."
  deteksi_sudo_docker || mati "Docker tidak bisa dijalankan. Cek: sudo systemctl status docker"
  case "${1:-}" in
    pindah)
      TURSO_LAMA_URL="${TURSO_URL_LAMA:-}"; TURSO_LAMA_TOKEN="${TURSO_TOKEN_LAMA:-}"
      [ -t 0 ] || [ -n "$TURSO_LAMA_URL" ] || mati "Perlu terminal interaktif, atau isi TURSO_URL_LAMA dan TURSO_TOKEN_LAMA."
      minta_turso_lama || mati "Alamat/token Turso lama tidak diisi. Dibatalkan."
      dc up -d sqld
      tunggu_sqld
      if turso_pindah "$TURSO_LAMA_URL" "$TURSO_LAMA_TOKEN"; then
        touch "$TANDA_TURSO"; ok "Data Turso tersalin ke sqld."
        ingat "Jika backend sudah menyala: docker compose restart kyora"
      else
        mati "Salin Turso gagal. Data lama tidak diubah."
      fi
      ;;
    db)
      TURSO_DB_BERKAS="${2:-}"
      [ -t 0 ] || [ -n "$TURSO_DB_BERKAS" ] || mati "Pakai: ./pasang.sh turso db /lokasi/kyora.db"
      minta_berkas_db || mati "Berkas .db tidak diisi atau tidak valid. Dibatalkan."
      dc up -d sqld
      tunggu_sqld
      if turso_dari_db "$TURSO_DB_BERKAS"; then
        touch "$TANDA_TURSO"; ok "Data dari berkas .db masuk ke sqld."
        ingat "Jika backend sudah menyala: docker compose restart kyora"
      else
        mati "Memasukkan berkas .db gagal. Berkas asli tidak diubah."
      fi
      ;;
    cadangan)
      turso_jalankan "http://sqld:8080" "lokal" ekspor "sqld-$(date +%Y%m%d-%H%M).jsonl"
      ;;
    *) echo "Pakai: ./pasang.sh turso pindah | db BERKAS.db | cadangan"; exit 1 ;;
  esac
}

# ================================================================ 5. jalan =====
tunggu_service() { # tunggu_service NAMA [detik]
  local nama="$1" batas="${2:-180}" i=0 status=""
  info "Menunggu service '$nama' sehat"
  while [ "$i" -lt "$batas" ]; do
    status=$(dk inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' \
      "$(dk compose ps -q "$nama" 2>/dev/null | head -n1)" 2>/dev/null || echo "")
    case "$status" in
      healthy|running) ok "Service '$nama' $status"; return 0 ;;
    esac
    i=$((i+3)); sleep 3
    printf '.'
  done
  echo
  gagal "Service '$nama' tidak sehat setelah ${batas}s. 40 baris log terakhir:"
  dk compose logs --tail=40 "$nama" 2>&1 | sed 's/^/    /'
  mati "Perbaiki penyebab di atas lalu jalankan ulang ./pasang.sh"
}

nyalakan() {
  info "Menyalakan database dan lapisan data"
  dc up -d db
  tunggu_service db

  info "Menerapkan skema database"
  bash "$DIR_SCRIPT/migrasi.sh" || mati "Skema gagal diterapkan. Baca pesan di atas; cadangan ada di ~/backup."

  local daftar
  daftar=$(dc config --services 2>/dev/null || true)
  for s in sqld postgrest; do
    if printf '%s\n' "$daftar" | grep -qx "$s"; then dc up -d "$s"; fi
  done

  # Impor Turso harus selesai SEBELUM backend pertama menyala (catatan salin_* ikut terbawa).
  if printf '%s\n' "$daftar" | grep -qx sqld; then
    tunggu_sqld
    salin_turso
  fi

  info "Membangun dan menyalakan backend Kyora"
  if [ "$LEWATI_BUILD" = "1" ]; then
    dc up -d
  else
    dc up -d --build
  fi
  dc restart caddy >/dev/null 2>&1 || true   # Caddyfile dibaca ulang

  for s in kyora postgrest sqld caddy; do
    if printf '%s\n' "$daftar" | grep -qx "$s"; then tunggu_service "$s" 180; fi
  done
}

cek_katalog() { # daftar anime benar-benar bisa diambil?
  local kode
  kode=$(curl -s -o /dev/null -w '%{http_code}' --max-time 20 -H "x-kyora-token: $2" "$1/anime/genres" 2>/dev/null || true)
  case "$kode" in
    200) ok "Katalog anime terbaca" ;;
    503) ingat "Katalog mati: KYORA_CATALOG_KEY kosong." ;;
    401|403) ingat "Katalog ditolak penyedia: KYORA_CATALOG_KEY salah. Perbaiki di $ENV_FILE." ;;
    *) ingat "Katalog belum bisa dicek (kode ${kode:-000})." ;;
  esac
}

tes_health() { # tes_health BASE_URL TOKEN DETIK → 0 bila /health menjawab 200
  local base="${1%/}" token="$2" batas="${3:-60}" i=0 kode="000"
  while [ "$i" -lt "$batas" ]; do
    kode=$(curl -s -o /tmp/kyora-health.$$ -w '%{http_code}' --max-time 8 \
      -H "x-kyora-token: $token" "$base/health" 2>/dev/null || echo 000)
    if [ "$kode" = "200" ]; then return 0; fi
    i=$((i+5)); sleep 5; printf '.'
  done
  echo
  KODE_TERAKHIR="$kode"
  return 1
}

cek_sehat() { # dites lewat alamat lokal: tidak bergantung pada IP publik / DNS
  local token kode="" lokal="http://127.0.0.1" pub
  token="$(env_ambil KYORA_API_TOKEN)"
  pub="$(env_ambil PUBLIC_URL)"
  # Caddy dengan domain HTTPS tidak melayani Host 127.0.0.1 → tes lewat alamat domainnya.
  case "$pub" in https://*) lokal="${pub%/}" ;; esac
  info "Menguji endpoint kesehatan: $lokal/health"
  if tes_health "$lokal" "$token" 60; then
    ok "Backend menjawab 200"
    cek_katalog "$lokal" "$token"
    printf '    %s\n' "$(head -c 300 /tmp/kyora-health.$$ 2>/dev/null || true)"
    rm -f /tmp/kyora-health.$$
    return 0
  fi
  rm -f /tmp/kyora-health.$$
  kode="${KODE_TERAKHIR:-000}"
  gagal "Backend belum menjawab (kode terakhir: $kode)"
  dk compose logs --tail=40 kyora 2>&1 | sed 's/^/    /' || true
  mati "Cek log di atas. Sering karena secret Firebase/DANA belum diisi."
}

# ============================================================ 5b. alamat final ===
normalisasi_alamat() { # "api.x.com" → https://api.x.com ; "1.2.3.4" → http://1.2.3.4
  local a="${1//[[:space:]]/}"
  a="${a%/}"
  case "$a" in
    http://*|https://*) printf '%s' "$a" ;;
    "") printf '' ;;
    *) if [[ "$a" =~ ^[0-9]+(\.[0-9]+){3}(:[0-9]+)?$ ]]; then printf 'http://%s' "$a"; else printf 'https://%s' "$a"; fi ;;
  esac
}

terapkan_alamat() { # terapkan_alamat ALAMAT → tulis .env, nyalakan ulang kyora+caddy
  local alamat="$1" dom
  case "$alamat" in
    https://*) dom="${alamat#https://}"; dom="${dom%%/*}" ;;
    *)         dom=":80" ;;
  esac
  env_paksa PUBLIC_URL "$alamat"
  env_paksa DOMAIN "$dom"
  info "Menerapkan alamat baru (kyora + caddy dinyalakan ulang)"
  dc up -d kyora caddy
  tunggu_service kyora 120
}

atur_alamat() { # ditanya SETELAH backend jalan
  local lama baru="" token
  lama="$(env_ambil PUBLIC_URL)"; lama="${lama%/}"
  token="$(env_ambil KYORA_API_TOKEN)"

  if [ -n "$DOMAIN" ]; then
    baru="$(normalisasi_alamat "$DOMAIN")"
  elif [ "$JAWAB_SEMUA" != "1" ] && [ -t 0 ]; then
    printf '\n  Backend sudah jalan di %s%s%s\n' "$C_TEBAL" "$lama" "$C_MATI"
    printf '  Mau pakai alamat lain? Masukkan http:// atau https:// (mis. https://api.domainkamu.com).\n'
    printf '  HTTPS otomatis dari Caddy bila memakai domain yang sudah mengarah ke VPS ini.\n'
    tanya baru "Alamat baru (Enter = tetap $lama)" ""
    baru="$(normalisasi_alamat "$baru")"
  fi

  if [ -z "$baru" ] || [ "$baru" = "$lama" ]; then
    ok "Alamat tetap: $lama"
    return 0
  fi
  case "$baru" in http://*|https://*) ;; *) ingat "Alamat tidak valid, dilewati: $baru"; return 0 ;; esac

  # Peringatan DNS bila memakai domain HTTPS
  case "$baru" in
    https://*)
      local host ip_vps ip_dns
      host="${baru#https://}"; host="${host%%/*}"; host="${host%%:*}"
      ip_vps="$(curl -4 -fsS --max-time 8 https://api.ipify.org 2>/dev/null || true)"
      ip_dns="$(getent ahostsv4 "$host" 2>/dev/null | awk 'NR==1{print $1}' || true)"
      if [ -z "$ip_dns" ]; then
        ingat "Domain $host belum punya DNS A record. Sertifikat HTTPS akan gagal sampai DNS mengarah ke VPS ini."
      elif [ -n "$ip_vps" ] && [ "$ip_dns" != "$ip_vps" ]; then
        ingat "DNS $host → $ip_dns, sedangkan IP VPS ini $ip_vps. Sertifikat HTTPS bisa gagal."
      elif [ -z "$ip_vps" ]; then
        ingat "DNS $host → $ip_dns (IP publik VPS ini tidak bisa dicek; pastikan sama)."
      else
        ok "DNS $host sudah mengarah ke VPS ini ($ip_dns)"
      fi
      if [ "$JAWAB_SEMUA" != "1" ] && [ -t 0 ] && [ -z "$DOMAIN" ]; then
        local lanjut=""
        tanya lanjut "Tetap terapkan $baru? (Y/n)" "Y"
        case "$lanjut" in n|N|tidak|Tidak) ok "Alamat tetap: $lama"; return 0 ;; esac
      fi
      ;;
  esac

  local dom_lama; dom_lama="$(env_ambil DOMAIN)"
  terapkan_alamat "$baru"

  info "Menguji alamat baru: $baru/health (HTTPS bisa butuh sampai 1-2 menit untuk sertifikat)"
  local batas=30; case "$baru" in https://*) batas=120 ;; esac
  if tes_health "$baru" "$token" "$batas"; then
    rm -f /tmp/kyora-health.$$
    ok "Alamat baru menjawab 200: $baru"
    return 0
  fi
  rm -f /tmp/kyora-health.$$
  gagal "Alamat baru belum menjawab (kode ${KODE_TERAKHIR:-000}). Mengembalikan ke alamat sebelumnya supaya backend tetap bisa dipakai."
  env_paksa PUBLIC_URL "$lama"
  env_paksa DOMAIN "${dom_lama:-:80}"
  dc up -d kyora caddy
  tunggu_service kyora 120
  ingat "Alamat kembali ke $lama. Perbaiki DNS/port 80+443 lalu ulangi: ./pasang.sh --domain $baru"
}

# ================================================================ 6. backup ===
pasang_cron() {
  [ "$PASANG_CRON" = "1" ] || { ingat "Backup harian tidak dipasang (--no-cron)."; return 0; }
  command -v crontab >/dev/null 2>&1 || {
    ingat "crontab tidak tersedia — lewati backup otomatis. Pasang paket cron lalu jalankan ./pasang.sh"
    return 0
  }

  local skrip="$DIR_SCRIPT/backup.sh"
  [ -f "$skrip" ] || { ingat "backup.sh tidak ditemukan — lewati backup otomatis."; return 0; }
  chmod +x "$skrip" 2>/dev/null || true
  local log_dir="$HOME/backup"
  mkdir -p "$log_dir" 2>/dev/null || true

  local baris="15 3 * * * cd $DIR_SCRIPT && /usr/bin/env bash $skrip >> $log_dir/cron.log 2>&1"
  local isi
  isi=$(crontab -l 2>/dev/null || true)
  if printf '%s\n' "$isi" | grep -Fq "$skrip"; then
    ok "Backup harian sudah terjadwal sebelumnya"
  else
    { printf '%s\n' "$isi" | sed '/^$/d'; printf '%s\n' "$baris"; } | crontab -
    ok "Backup harian dipasang (03:15 setiap hari) → $log_dir/cron.log"
  fi

  # verifikasi benar-benar terpasang
  if crontab -l 2>/dev/null | grep -Fq "$skrip"; then
    ok "Entri crontab terverifikasi"
  else
    ingat "Entri crontab tidak terbaca kembali — periksa manual dengan: crontab -l"
  fi
}

# =============================================================== 7. ringkasan ==
ringkasan() {
  local url token service
  url="$(env_ambil PUBLIC_URL)"; url="${url%/}"
  token="$(env_ambil KYORA_API_TOKEN)"
  service=$(dc config --services 2>/dev/null | tr '\n' ' ' || true)

  printf '\n%s╔══════════════════════════════════════════════════════════╗%s\n' "$C_HIJAU" "$C_MATI"
  printf '%s║           Backend Kyora sudah berjalan di VPS            ║%s\n' "$C_HIJAU" "$C_MATI"
  printf '%s╚══════════════════════════════════════════════════════════╝%s\n\n' "$C_HIJAU" "$C_MATI"

  printf '%sAlamat backend%s     : %s\n' "$C_TEBAL" "$C_MATI" "$url"
  printf '%sEndpoint APK%s       : %s/functions/v1/kyora\n' "$C_TEBAL" "$C_MATI" "$url"
  printf '%sBerkas rahasia%s     : %s  (mode 600)\n' "$C_TEBAL" "$C_MATI" "$ENV_FILE"
  printf '%sDatabase%s           : %s\n' "$C_TEBAL" "$C_MATI" "$(teks_pilihan)"
  printf '%sService%s            : %s\n' "$C_TEBAL" "$C_MATI" "${service:-tidak terdeteksi}"
  printf '%sBackup harian%s      : %s/backup/cron.log\n\n' "$C_TEBAL" "$C_MATI" "$HOME"

  printf '%sUji cepat (salin apa adanya):%s\n' "$C_TEBAL" "$C_MATI"
  printf '  curl -i %s/health -H "x-kyora-token: %s"\n' "$url" "$token"
  printf '  cd %s && docker compose ps\n' "$DIR_SCRIPT"
  printf '  cd %s && docker compose logs -f kyora\n' "$DIR_SCRIPT"
  printf '  cd %s && ./panel.sh        # dashboard real-time + ganti IP/domain\n\n' "$DIR_SCRIPT"

  printf '%sLangkah tersisa di sisi kamu:%s\n' "$C_TEBAL" "$C_MATI"
  step=1
  if [ -z "$(env_ambil DANA_WEBHOOK_SECRET)" ]; then
    printf '  %d. Isi DANA_WEBHOOK_SECRET di .env — tanpa ini pembayaran otomatis menolak notifikasi.\n' "$step"; step=$((step+1))
  fi
  printf '  %d. Arahkan webhook DANA ke: %s/functions/v1/kyora/webhook/dana\n' "$step" "$url"
  printf '  %d. Sambungkan APK: GitHub → Settings → Secrets and variables → Actions → Variables\n' "$((step+1))"
  printf '     buat KYORA_BACKEND_URL = %s/functions/v1/kyora\n' "$url"
  printf '     lalu Actions → Build App → Run workflow → pilih branch server-vps.\n'
  case "$url" in
    https://*) printf '\n' ;;
    *) printf '  %d. Bila punya domain + HTTPS: ./pasang.sh --domain https://api.domainkamu.com\n\n' "$((step+2))" ;;
  esac

  ingat "Port 5432 (Postgres) dan 8080 (sqld) sengaja tidak dibuka ke internet."
}

# ===================================================================== utama ==
utama() {
  banner
  cd "$DIR_SCRIPT"   # docker compose harus dijalankan dari folder vps/
  cek_prasyarat
  pasang_docker
  pilih_data         # 1) baru / import (tersimpan di .pasang-pilihan)
  siapkan_env        # alamat otomatis (IP VPS) — tidak ditanya
  wizard_rahasia
  pulihkan_data      # import: 1/2 Supabase, 2/2 Turso (mau/lewati)
  nyalakan           # Turso disalin sebelum backend pertama menyala
  cek_sehat
  atur_alamat        # baru di sini ditanya http/https final
  pasang_cron
  ringkasan
}

trap 'kode=$?; [ "$kode" -ne 0 ] && gagal "Gagal pada baris ${LINENO} (kode $kode)." || true' ERR

if [ "$SUBPERINTAH" = "turso" ]; then
  cd "$DIR_SCRIPT"
  turso_perintah "${ARGS_TURSO[@]:-}"
  exit 0
fi
utama "$@"
