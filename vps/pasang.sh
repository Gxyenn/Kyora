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
#      ./pasang.sh --domain http://1.2.3.4          alamat publik VPS
#      ./pasang.sh --dump ~/backup/supabase.dump    pulihkan Postgres dari dump
#      ./pasang.sh --yes                             tanpa tanya-tanya (pakai .env)
#      ./pasang.sh --env-file /path/kyora.env        pakai berkas env lain
#      ./pasang.sh --no-cron                         jangan pasang backup harian
#      ./pasang.sh --skip-restore                    lewati langkah pemulihan
#      ./pasang.sh --skip-build                      jangan build ulang image
# =============================================================================
set -Eeuo pipefail

DIR_SCRIPT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="$DIR_SCRIPT/.env"
DUMP=""
JAWAB_SEMUA=0
PASANG_CRON=1
LEWATI_PULIHKAN=0
LEWATI_BUILD=0
DOMAIN=""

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

tanya() { # tanya VAR "pertanyaan" "bawaan"
  local var="$1" tanya_teks="$2" bawaan="${3:-}" jawab=""
  if [ "$JAWAB_SEMUA" = "1" ]; then printf -v "$var" '%s' "$bawaan"; return 0; fi
  if [ -t 0 ]; then
    if [ -n "$bawaan" ]; then
      read -r -p "$tanya_teks [$bawaan]: " jawab || true
    else
      read -r -p "$tanya_teks: " jawab || true
    fi
    printf -v "$var" '%s' "${jawab:-$bawaan}"
  else
    printf -v "$var" '%s' "$bawaan"
  fi
}

tanya_rahasia() { # input tidak ditampilkan di layar
  local var="$1" tanya_teks="$2" jawab=""
  if [ "$JAWAB_SEMUA" = "1" ] || [ ! -t 0 ]; then printf -v "$var" '%s' ""; return 0; fi
  read -r -s -p "$tanya_teks (kosongkan untuk lewati): " jawab || true
  echo
  printf -v "$var" '%s' "$jawab"
}

bantuan() {
  cat <<'TXT'
Kyora — installer VPS satu perintah

Letakkan berkas ini di dalam folder `vps/` repo Kyora (branch server-vps), lalu jalankan:

    chmod +x pasang.sh
    ./pasang.sh

Script ini idempoten: aman dijalankan ulang kapan saja. Nilai rahasia yang sudah ada
di .env tidak akan ditimpa.

Pilihan:
    ./pasang.sh --help
    ./pasang.sh --domain http://1.2.3.4          alamat publik VPS
    ./pasang.sh --dump ~/backup/supabase.dump    pulihkan Postgres dari dump
    ./pasang.sh --yes                            tanpa tanya-tanya (pakai .env)
    ./pasang.sh --env-file /path/kyora.env       pakai berkas env lain
    ./pasang.sh --no-cron                        jangan pasang backup harian
    ./pasang.sh --skip-restore                   lewati langkah pemulihan data
    ./pasang.sh --skip-build                     jangan build ulang image

Berkas .env yang dibuat berisi kredensial; mode-nya 600 dan tidak ikut di-commit.
TXT
  exit 0
}

# -------------------------------------------------------------------- argumen --
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help)        bantuan ;;
    -y|--yes)         JAWAB_SEMUA=1 ;;
    --no-cron)        PASANG_CRON=0 ;;
    --skip-restore)   LEWATI_PULIHKAN=1 ;;
    --skip-build)     LEWATI_BUILD=1 ;;
    --domain)         DOMAIN="${2:-}"; shift ;;
    --dump)           DUMP="$(realpath -m -- "${2:-}")"; shift ;;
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
    # migrasi.sh, pulihkan.sh, turso.sh, backup.sh memanggil `docker` langsung.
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
    local alamat="${DOMAIN:-$(env_ambil PUBLIC_URL)}"
    if [ -z "$alamat" ]; then
      local ip
      ip=$(curl -4 -fsS --max-time 8 https://api.ipify.org 2>/dev/null || true)
      [[ "$ip" =~ ^[0-9]+(\.[0-9]+){3}$ ]] || ip=""
      tanya alamat "Alamat publik VPS (mis. http://1.2.3.4 atau https://api.domain.com)" "${ip:+http://$ip}"
    fi
    [ -n "$alamat" ] || mati "Alamat publik wajib diisi. Jalankan ulang dengan --domain http://IP_VPS"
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

# ============================================================= 4. pemulihan ====
salin_supabase() { # hanya MEMBACA Supabase; hasilnya berkas dump di ~/backup
  local SUMBER="${SUPABASE_DB_URL_LAMA:-}"
  if [ -z "$SUMBER" ]; then
    printf '\n  Salin data lama dari Supabase? Ambil "Session pooler" di Supabase → Connect.\n'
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

salin_turso() { # data sosial, gift, transaksi Premium
  local tanda="$DIR_SCRIPT/.turso-tersalin" jawab=""
  [ -f "$tanda" ] && { ok "Data Turso sudah pernah disalin."; return 0; }
  { [ "$JAWAB_SEMUA" != "1" ] && [ -t 0 ]; } || return 0
  tanya jawab "Salin data lama dari Turso sekarang? (y/N)" "N"
  case "$jawab" in y|Y|ya|YA) ;; *) ingat "Bisa nanti: ./turso.sh pindah"; return 0 ;; esac
  if bash "$DIR_SCRIPT/turso.sh" pindah; then touch "$tanda"; ok "Data Turso tersalin"
  else ingat "Salin Turso gagal; data lama tidak diubah. Ulangi: ./turso.sh pindah"; fi
}

pulihkan_data() {
  if [ "$LEWATI_PULIHKAN" = "1" ]; then
    ingat "Pemulihan data dilewati (--skip-restore)."
    return 0
  fi

  dc up -d db
  tunggu_service db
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
  info "Menyalakan Postgres dulu"
  dc up -d db
  tunggu_service db

  [ -f "$DIR_SCRIPT/pulihkan.sh" ] || mati "pulihkan.sh tidak ditemukan."
  local kode=0
  YA="$JAWAB_SEMUA" bash "$DIR_SCRIPT/pulihkan.sh" "$DUMP" || kode=$?
  case "$kode" in
    0) ok "Data lama dipulihkan" ;;
    3) ingat "Hasil pemulihan tidak diaktifkan; lanjut dengan database yang sekarang." ;;
    *) mati "Pemulihan gagal. Database aktif tidak berubah." ;;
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

  info "Membangun dan menyalakan backend Kyora"
  if [ "$LEWATI_BUILD" = "1" ]; then
    dc up -d
  else
    dc up -d --build
  fi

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

cek_sehat() {
  local url token kode
  url="$(env_ambil PUBLIC_URL)"; url="${url%/}"
  token="$(env_ambil KYORA_API_TOKEN)"
  [ -n "$url" ] || mati "PUBLIC_URL kosong di .env"

  info "Menguji endpoint kesehatan: $url/health"
  local i=0
  while [ "$i" -lt 60 ]; do
    kode=$(curl -s -o /tmp/kyora-health.$$ -w '%{http_code}' --max-time 8 \
      -H "x-kyora-token: $token" "$url/health" 2>/dev/null || echo 000)
    if [ "$kode" = "200" ]; then
      ok "Backend menjawab 200"
      cek_katalog "$url" "$token"
      printf '    %s\n' "$(head -c 300 /tmp/kyora-health.$$ 2>/dev/null || true)"
      rm -f /tmp/kyora-health.$$
      return 0
    fi
    i=$((i+5)); sleep 5; printf '.'
  done
  echo
  rm -f /tmp/kyora-health.$$
  gagal "Backend belum menjawab (kode terakhir: $kode)"
  dk compose logs --tail=40 kyora 2>&1 | sed 's/^/    /' || true
  mati "Cek log di atas. Sering karena secret Firebase/DANA belum diisi."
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
  printf '%sService%s            : %s\n' "$C_TEBAL" "$C_MATI" "${service:-tidak terdeteksi}"
  printf '%sBackup harian%s      : %s/backup/cron.log\n\n' "$C_TEBAL" "$C_MATI" "$HOME"

  printf '%sUji cepat (salin apa adanya):%s\n' "$C_TEBAL" "$C_MATI"
  printf '  curl -i %s/health -H "x-kyora-token: %s"\n' "$url" "$token"
  printf '  cd %s && docker compose ps\n' "$DIR_SCRIPT"
  printf '  cd %s && docker compose logs -f kyora\n\n' "$DIR_SCRIPT"

  printf '%sLangkah tersisa di sisi kamu:%s\n' "$C_TEBAL" "$C_MATI"
  step=1
  if [ -z "$(env_ambil DANA_WEBHOOK_SECRET)" ]; then
    printf '  %d. Isi DANA_WEBHOOK_SECRET di .env — tanpa ini pembayaran otomatis menolak notifikasi.\n' "$step"; step=$((step+1))
  fi
  printf '  %d. Arahkan webhook DANA ke: %s/functions/v1/kyora/webhook/dana\n' "$step" "$url"
  printf '  %d. Sambungkan APK: GitHub → Settings → Secrets and variables → Actions → Variables\n' "$((step+1))"
  printf '     buat KYORA_BACKEND_URL = %s/functions/v1/kyora\n' "$url"
  printf '     lalu Actions → Build App → Run workflow → pilih branch server-vps.\n'
  printf '  %d. Bila punya domain + HTTPS: ./pasang.sh --domain https://api.domainkamu.com\n\n' "$((step+2))"

  ingat "Port 5432 (Postgres) dan 8080 (sqld) sengaja tidak dibuka ke internet."
}

# ===================================================================== utama ==
utama() {
  banner
  cd "$DIR_SCRIPT"   # docker compose harus dijalankan dari folder vps/
  cek_prasyarat
  pasang_docker
  siapkan_env
  wizard_rahasia
  pulihkan_data
  nyalakan
  cek_sehat
  salin_turso
  pasang_cron
  ringkasan
}

trap 'kode=$?; [ "$kode" -ne 0 ] && gagal "Gagal pada baris ${LINENO} (kode $kode)." || true' ERR
utama "$@"
