#!/usr/bin/env bash
# =============================================================================
#  Kyora — SATU perintah untuk pasang dan kelola server
#
#      ./start.sh
#
#  • Belum terpasang → muncul formulir pemasangan (menu panah seperti panel):
#    pilih data baru/import, alamat, isi .env, lalu pasang otomatis.
#  • Sudah terpasang → langsung membuka panel kelola (pengguna, Premium, domain,
#    restart, backup, SQL, setelan .env, dashboard).
#
#  Pilihan:
#      ./start.sh --pasang      paksa tampilkan formulir pemasangan
#      ./start.sh --help
#      ./start.sh --sekali      (terpasang) cetak status lalu selesai
#  Pilihan lain diteruskan ke panel.sh.
# =============================================================================
set -o pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
VPS="$ROOT/vps"
ENV_FILE="$VPS/.env"
[ -d "$VPS" ] || { echo "Folder vps/ tidak ditemukan di $ROOT. Jalankan dari repo Kyora (branch server-vps)." >&2; exit 1; }

if [ -t 1 ] && [ -z "${NO_COLOR:-}" ]; then
  C_HIJAU=$'\033[32m'; C_KUNING=$'\033[33m'; C_MERAH=$'\033[31m'; C_BIRU=$'\033[36m'
  C_TEBAL=$'\033[1m';  C_REDUP=$'\033[2m';   C_MATI=$'\033[0m'
else
  C_HIJAU=""; C_KUNING=""; C_MERAH=""; C_BIRU=""; C_TEBAL=""; C_REDUP=""; C_MATI=""
fi

bantuan() { sed -n '2,/^# =====/p' "${BASH_SOURCE[0]}" | sed '$d' | sed 's/^# \{0,1\}//'; exit 0; }

# ------------------------------------------------------------------ utilitas --
env_ambil() { # env_ambil KUNCI
  [ -f "$ENV_FILE" ] || return 0
  grep -E "^$1=" "$ENV_FILE" 2>/dev/null | head -n1 | cut -d= -f2- | tr -d "\"'" || true
}

env_paksa() { # env_paksa KUNCI NILAI → timpa/tambah; nilai kosong diabaikan
  local k="$1" v="$2" tmp
  [ -z "$v" ] && return 0
  tmp=$(mktemp "$ENV_FILE.XXXXXX") || return 1
  K="$k" V="$v" awk '
    BEGIN { k = ENVIRON["K"]; v = ENVIRON["V"] }
    index($0, k "=") == 1 || index($0, "# " k "=") == 1 { if (!ada) print k "=" v; ada = 1; next }
    { print }
    END { if (!ada) print k "=" v }
  ' "$ENV_FILE" > "$tmp" && chmod 600 "$tmp" && mv "$tmp" "$ENV_FILE"
}

DOCKER_SUDO=""
siapkan_docker() {
  command -v docker >/dev/null 2>&1 || return 1
  if docker info >/dev/null 2>&1; then DOCKER_SUDO=""
  elif sudo docker info >/dev/null 2>&1; then DOCKER_SUDO="sudo"
  else return 1; fi
}
dk() { if [ -n "$DOCKER_SUDO" ]; then sudo docker "$@"; else docker "$@"; fi; }

terpasang() { # .env lengkap DAN container kyora sudah ada
  [ -n "$(env_ambil PUBLIC_URL)" ] && [ -n "$(env_ambil POSTGRES_PASSWORD)" ] || return 1
  siapkan_docker || return 1
  ( cd "$VPS" && dk compose ps -a -q kyora 2>/dev/null | grep -q . )
}

LEBAR=80
hitung_lebar() { LEBAR=$(tput cols 2>/dev/null || echo 80); [ "$LEBAR" -ge 40 ] || LEBAR=40; }

AWAL=0; PILIH=0
pilih() { # pilih "Judul" item... → PILIH=indeks; return 1 bila kembali (q). Mulai dari $AWAL.
  local judul="$1"; shift
  local -a item=("$@")
  local n=${#item[@]} i=$AWAL atas=0 tinggi k sisa j
  [ "$n" -gt 0 ] || return 1
  [ "$i" -lt "$n" ] || i=0
  while true; do
    tinggi=$(( $(tput lines 2>/dev/null || echo 24) - 6 )); [ "$tinggi" -ge 5 ] || tinggi=5
    [ "$i" -ge "$atas" ] || atas=$i
    [ "$i" -lt $((atas+tinggi)) ] || atas=$((i-tinggi+1))
    hitung_lebar
    printf '\033[?25l\033[2J\033[H %s%s%s\n\n' "$C_TEBAL" "$judul" "$C_MATI"
    for ((j=atas; j<n && j<atas+tinggi; j++)); do
      if [ "$j" -eq "$i" ]; then printf ' %s❯ %2d  %s%s\n' "$C_BIRU$C_TEBAL" $((j+1)) "${item[$j]:0:$((LEBAR-8))}" "$C_MATI"
      else printf '   %2d  %s\n' $((j+1)) "${item[$j]:0:$((LEBAR-8))}"; fi
    done
    printf '\n %s↑/↓ pilih · Enter buka · q keluar · %d/%d%s\n' "$C_REDUP" $((i+1)) "$n" "$C_MATI"
    IFS= read -rsn1 k || { printf '\033[?25h'; return 1; }
    if [ "$k" = $'\033' ]; then
      sisa=""; read -rsn2 -t 0.2 sisa || true
      case "$sisa" in '[A'|OA) k=k ;; '[B'|OB) k=j ;; *) k=q ;; esac
    fi
    case "$k" in
      k|K) i=$(( (i-1+n) % n )) ;;
      j|J) i=$(( (i+1) % n )) ;;
      [1-9]) if [ "$k" -le "$n" ]; then PILIH=$((k-1)); printf '\033[?25h\033[2J\033[H'; return 0; fi ;;
      "") PILIH=$i; printf '\033[?25h\033[2J\033[H'; return 0 ;;
      q|Q|0) printf '\033[?25h\033[2J\033[H'; return 1 ;;
    esac
  done
}

yakin() { local j=""; read -r -p "  $1 (y/N): " j || true; case "$j" in y|Y|ya|YA) return 0 ;; *) return 1 ;; esac; }
jeda() { printf '\n'; read -r -s -p "  Tekan Enter untuk lanjut... " _ || true; printf '\n'; }
judul() { printf '\033[2J\033[H %s%s%s\n\n' "$C_TEBAL" "$1" "$C_MATI"; }
ingat() { printf '  %s!! %s%s\n' "$C_KUNING" "$*" "$C_MATI"; }
ok() { printf '  %s✓ %s%s\n' "$C_HIJAU" "$*" "$C_MATI"; }
mask() { [ -n "$1" ] && printf '●●●● (terisi)' || printf '—'; }
isi() { [ -n "$1" ] && printf '%s' "$1" || printf '—'; }

# -------------------------------------------------------------- isian formulir --
MODE="baru"            # baru | import
DOMAIN=""              # kosong = pakai IP VPS (http)
CAT=""; DANA=""; OWNER=""; ADMIN=""
FB_ID=""; FB_EMAIL=""; FB_KEY=""
SB_URL=""; SB_DUMP=""  # sumber Postgres lama (import)
T_MODE="lewati"        # lewati | lama | berkas
T_URL=""; T_TOKEN=""; T_DB=""

muat_awal() { # isi formulir dari .env bila ada (pemasangan yang terputus bisa dilanjutkan)
  CAT="$(env_ambil KYORA_CATALOG_KEY)"; DANA="$(env_ambil DANA_WEBHOOK_SECRET)"
  OWNER="$(env_ambil KYORA_OWNER_EMAILS)"; ADMIN="$(env_ambil KYORA_ADMIN_EMAILS)"
  FB_ID="$(env_ambil FIREBASE_PROJECT_ID)"; FB_EMAIL="$(env_ambil FIREBASE_CLIENT_EMAIL)"
  FB_KEY="$(env_ambil FIREBASE_PRIVATE_KEY)"
  local d; d="$(env_ambil DOMAIN)"
  case "$d" in ""|:80) ;; *) DOMAIN="$d" ;; esac
}

ip_publik() { curl -4 -fsS --max-time 6 https://api.ipify.org 2>/dev/null || true; }

atur_mode() {
  pilih "Data server" "Server baru (database kosong)" "Import data lama dari Supabase & Turso" || return 0
  case "$PILIH" in 0) MODE=baru ;; 1) MODE=import ;; esac
}

atur_alamat() {
  local d="" host_ip dns_ip
  pilih "Alamat server" "Pakai IP VPS (http, tanpa domain)" "Pakai domain (HTTPS otomatis)" || return 0
  if [ "$PILIH" -eq 0 ]; then DOMAIN=""; return 0; fi
  judul "Domain"
  printf '  Arahkan A record domain ke IP VPS ini dulu. Port 80 dan 443 harus terbuka.\n\n'
  read -r -p "  Domain (mis. api.domainkamu.com, kosong = batal): " d || true
  d="${d#http://}"; d="${d#https://}"; d="${d%%/*}"; d="${d,,}"
  [ -n "$d" ] || return 0
  if ! [[ "$d" =~ ^([a-z0-9]([a-z0-9-]*[a-z0-9])?\.)+[a-z]{2,}$ ]]; then
    ingat "Format domain tidak valid: $d"; jeda; return 0
  fi
  DOMAIN="$d"
  host_ip="$(ip_publik)"; dns_ip="$(getent ahostsv4 "$d" 2>/dev/null | awk 'NR==1{print $1}')"
  if [ -z "$dns_ip" ]; then ingat "DNS $d belum ada. HTTPS baru terbit setelah A record mengarah ke VPS ini."
  elif [ -n "$host_ip" ] && [ "$dns_ip" != "$host_ip" ]; then ingat "DNS $d → $dns_ip, sedangkan IP VPS ini $host_ip."
  else ok "DNS $d mengarah ke $dns_ip"; fi
  jeda
}

baca_rahasia() { # baca_rahasia VAR "label" → kosong = tidak berubah
  local _v=""
  read -r -s -p "  $2 (kosong = tidak diubah): " _v || true; printf '\n'
  [ -z "$_v" ] || printf -v "$1" '%s' "$_v"
}

atur_firebase() {
  local f="" hasil=""
  pilih "Firebase (notifikasi push)" "Dari berkas JSON service account" "Isi manual" "Kosongkan" || return 0
  case "$PILIH" in
    0)
      judul "Firebase"
      printf '  Firebase Console → Project settings → Service accounts → Generate new private key.\n  Unggah berkasnya ke VPS (mis. scp), lalu tulis lokasinya.\n\n'
      read -r -p "  Lokasi berkas JSON (kosong = batal): " f || true
      [ -n "$f" ] || return 0
      command -v python3 >/dev/null 2>&1 || { ingat "python3 diperlukan: apt install -y python3"; jeda; return 0; }
      hasil=$(python3 -I -c 'import json,sys
d=json.load(open(sys.argv[1]))
print(d["project_id"]); print(d["client_email"]); print(d["private_key"].replace("\n","\\n"))' "${f/#\~/$HOME}" 2>/dev/null) || {
        ingat "Berkas tidak terbaca atau bukan service account JSON."; jeda; return 0; }
      { read -r FB_ID; read -r FB_EMAIL; read -r FB_KEY; } <<<"$hasil"
      FB_KEY="'${FB_KEY}'"
      ok "Firebase terisi: $FB_ID"; jeda ;;
    1)
      judul "Firebase (manual)"
      local v=""
      read -r -p "  FIREBASE_PROJECT_ID [$FB_ID]: " v || true; [ -z "$v" ] || FB_ID="$v"
      read -r -p "  FIREBASE_CLIENT_EMAIL [$FB_EMAIL]: " v || true; [ -z "$v" ] || FB_EMAIL="$v"
      read -r -p "  FIREBASE_PRIVATE_KEY (satu baris, biarkan \\n apa adanya): " v || true
      if [ -n "$v" ]; then v="${v#[\"\']}"; v="${v%[\"\']}"; FB_KEY="'${v}'"; fi ;;
    2) FB_ID=""; FB_EMAIL=""; FB_KEY="" ;;
  esac
}

atur_supabase() {
  local v=""
  pilih "Sumber Postgres lama (Supabase)" "Connection string (Session pooler)" "Berkas dump .dump di VPS" "Lewati (database kosong)" || return 0
  case "$PILIH" in
    0) judul "Supabase"
       printf '  Supabase → Connect → Session pooler (bukan Direct connection).\n\n'
       read -r -s -p "  postgresql://... (tidak terlihat, kosong = batal): " v || true; printf '\n'
       [ -n "$v" ] || return 0
       v="${v//[[:space:]\"\']/}"
       case "$v" in
         *YOUR-PASSWORD*) ingat "Ganti [YOUR-PASSWORD] dengan password database."; jeda; return 0 ;;
         *@db.*.supabase.co*) ingat "Itu Direct connection (hanya IPv6). Pakai Session pooler."; jeda; return 0 ;;
         postgres://*|postgresql://*) SB_URL="$v"; SB_DUMP="" ;;
         *) ingat "Harus diawali postgresql://"; jeda ;;
       esac ;;
    1) judul "Berkas dump"
       read -r -p "  Lokasi berkas .dump (kosong = batal): " v || true
       [ -n "$v" ] || return 0
       v="${v/#\~/$HOME}"
       [ -s "$v" ] || { ingat "Berkas tidak ditemukan atau kosong: $v"; jeda; return 0; }
       SB_DUMP="$(realpath -m -- "$v")"; SB_URL="" ;;
    2) SB_URL=""; SB_DUMP="" ;;
  esac
}

atur_turso() {
  local v=""
  pilih "Sumber Turso lama" "Lewati (sqld baru, 0 data)" "Turso lama: alamat + token" "Berkas .db (Export Database dari Turso)" || return 0
  case "$PILIH" in
    0) T_MODE=lewati; T_URL=""; T_TOKEN=""; T_DB="" ;;
    1) judul "Turso lama"
       read -r -p "  Alamat (libsql://... atau https://..., kosong = batal): " v || true
       [ -n "$v" ] || return 0
       v="${v//[[:space:]\"\']/}"
       case "$v" in libsql://*|https://*) ;; *) ingat "Harus diawali libsql:// atau https://"; jeda; return 0 ;; esac
       T_URL="$v"
       read -r -s -p "  Token (tidak terlihat): " v || true; printf '\n'
       v="${v//[[:space:]\"\']/}"
       [[ "$v" == eyJ* ]] || { ingat "Token Turso biasanya diawali eyJ. Dibatalkan."; jeda; T_URL=""; return 0; }
       T_TOKEN="$v"; T_MODE=lama; T_DB="" ;;
    2) judul "Berkas .db"
       printf '  Unggah dulu ke VPS, mis.:  scp kyora.db USER@IP_VPS:~/kyora.db\n\n'
       read -r -p "  Lokasi berkas .db (kosong = batal): " v || true
       [ -n "$v" ] || return 0
       v="${v/#\~/$HOME}"
       [ -s "$v" ] || { ingat "Berkas tidak ditemukan atau kosong: $v"; jeda; return 0; }
       T_DB="$(realpath -m -- "$v")"; T_MODE=berkas; T_URL=""; T_TOKEN="" ;;
  esac
}

ubah_teks() { # ubah_teks VAR "label"
  local v=""
  read -r -p "  $2 [$(isi "${!1}")] (kosong = tidak diubah, - = hapus): " v || true
  case "$v" in "") ;; -) printf -v "$1" '%s' "" ;; *) printf -v "$1" '%s' "$v" ;; esac
}

# --------------------------------------------------------------------- pasang --
ringkasan() {
  judul "Ringkasan — siap dipasang"
  printf '  Data            : %s\n' "$([ "$MODE" = baru ] && echo 'server baru (kosong)' || echo 'import data lama')"
  printf '  Alamat          : %s\n' "$([ -n "$DOMAIN" ] && echo "https://$DOMAIN" || echo 'IP VPS (http)')"
  if [ "$MODE" = import ]; then
    printf '  Postgres lama   : %s\n' "$([ -n "$SB_URL" ] && echo 'connection string' || { [ -n "$SB_DUMP" ] && echo "$SB_DUMP" || echo 'dilewati (kosong)'; })"
    printf '  Turso lama      : %s\n' "$(case "$T_MODE" in lama) echo "$T_URL";; berkas) echo "$T_DB";; *) echo 'dilewati (sqld baru)';; esac)"
  fi
  printf '  KYORA_CATALOG_KEY : %s\n' "$([ -n "$CAT" ] && echo terisi || echo 'KOSONG → daftar anime tidak muncul')"
  printf '  Webhook DANA    : %s\n' "$([ -n "$DANA" ] && echo terisi || echo 'dibuat otomatis')"
  printf '  Firebase        : %s\n' "$([ -n "$FB_ID" ] && [ -n "$FB_EMAIL" ] && [ -n "$FB_KEY" ] && echo "$FB_ID" || echo 'tidak lengkap → push mati')"
  printf '\n  Semua nilai rahasia lain (password DB, JWT, token) dibuat otomatis.\n\n'
}

jalankan_pasang() {
  local -a args=(--yes)
  [ -f "$ENV_FILE" ] || cp "$VPS/.env.example" "$ENV_FILE" || return 1
  chmod 600 "$ENV_FILE"
  env_paksa KYORA_CATALOG_KEY "$CAT"
  env_paksa DANA_WEBHOOK_SECRET "$DANA"
  env_paksa KYORA_OWNER_EMAILS "$OWNER"
  env_paksa KYORA_ADMIN_EMAILS "$ADMIN"
  env_paksa FIREBASE_PROJECT_ID "$FB_ID"
  env_paksa FIREBASE_CLIENT_EMAIL "$FB_EMAIL"
  env_paksa FIREBASE_PRIVATE_KEY "$FB_KEY"

  if [ "$MODE" = baru ]; then
    args+=(--baru)
  else
    args+=(--import)
    [ -z "$SB_DUMP" ] || args+=(--dump "$SB_DUMP")
    case "$T_MODE" in
      berkas) args+=(--turso-db "$T_DB") ;;
      lama)   ;;
      *)      args+=(--turso-lewati) ;;
    esac
  fi
  [ -z "$DOMAIN" ] || args+=(--domain "https://$DOMAIN")

  printf '\033[2J\033[H'
  # Rahasia sumber lama hanya lewat variabel lingkungan proses ini.
  SUPABASE_DB_URL_LAMA="$SB_URL" TURSO_URL_LAMA="$T_URL" TURSO_TOKEN_LAMA="$T_TOKEN" \
    bash "$VPS/pasang.sh" "${args[@]}"
}

wizard() {
  local -a item=() kode=()
  local aw=0 v
  add() { kode+=("$1"); item+=("$2"); }
  while true; do
    item=(); kode=()
    add mode    "Data server        : $([ "$MODE" = baru ] && echo 'Server baru (kosong)' || echo 'Import data lama')"
    add alamat  "Alamat             : $([ -n "$DOMAIN" ] && echo "https://$DOMAIN" || echo 'IP VPS (http)')"
    if [ "$MODE" = import ]; then
      add sb    "Postgres lama      : $([ -n "$SB_URL" ] && echo 'connection string' || { [ -n "$SB_DUMP" ] && echo "berkas $(basename "$SB_DUMP")" || echo 'belum diisi'; })"
      add turso "Turso lama         : $(case "$T_MODE" in lama) echo 'alamat + token';; berkas) echo "berkas $(basename "$T_DB")";; *) echo 'lewati (0 data)';; esac)"
    fi
    add cat     "Katalog API key    : $(mask "$CAT")"
    add dana    "Webhook DANA       : $([ -n "$DANA" ] && mask "$DANA" || echo 'otomatis')"
    add fb      "Firebase (push)    : $([ -n "$FB_ID" ] && [ -n "$FB_EMAIL" ] && [ -n "$FB_KEY" ] && echo "$FB_ID" || echo 'belum lengkap')"
    add owner   "Email Developer    : $(isi "$OWNER")"
    add admin   "Email admin        : $(isi "$ADMIN")"
    add mulai   "▶ MULAI PASANG"
    AWAL=$aw pilih "KYORA · PASANG SERVER  ·  isi yang perlu, lalu pilih ▶ MULAI PASANG" "${item[@]}" || {
      printf '\n'; yakin "Keluar tanpa memasang?" && { printf '\033[?25h\n'; exit 0; }; continue; }
    aw=$PILIH
    case "${kode[$PILIH]}" in
      mode)   atur_mode ;;
      alamat) atur_alamat ;;
      sb)     atur_supabase ;;
      turso)  atur_turso ;;
      cat)    judul "KYORA_CATALOG_KEY"; baca_rahasia CAT "API key katalog (VelyDocs)" ;;
      dana)   judul "Webhook DANA"; baca_rahasia DANA "DANA_WEBHOOK_SECRET (kosong = dibuat otomatis)" ;;
      fb)     atur_firebase ;;
      owner)  judul "Email Developer utama"; printf '  Pisahkan dengan koma. Akunnya harus sudah pernah login di app.\n\n'; ubah_teks OWNER "Email Developer" ;;
      admin)  judul "Email admin bawaan"; printf '  Pisahkan dengan koma.\n\n'; ubah_teks ADMIN "Email admin" ;;
      mulai)
        ringkasan
        if [ "$MODE" = import ] && [ -z "$SB_URL" ] && [ -z "$SB_DUMP" ]; then
          ingat "Mode import tapi Postgres lama belum diisi: database akan KOSONG."
        fi
        yakin "Mulai pasang sekarang?" || continue
        printf '\033[?25h'
        if jalankan_pasang; then
          SB_URL=""; T_TOKEN=""
          printf '\n%sPemasangan selesai.%s\n' "$C_HIJAU$C_TEBAL" "$C_MATI"
          return 0
        fi
        printf '\n%sPemasangan berhenti.%s Isian di .env tersimpan; jalankan ./start.sh lagi untuk melanjutkan.\n' "$C_MERAH$C_TEBAL" "$C_MATI"
        exit 1 ;;
    esac
  done
}

# ===================================================================== utama ==
FORCE=0; ARGS=()
for a in "$@"; do
  case "$a" in
    -h|--help) bantuan ;;
    --pasang)  FORCE=1 ;;
    *)         ARGS+=("$a") ;;
  esac
done

if [ "$FORCE" = 0 ] && terpasang; then
  exec bash "$VPS/panel.sh" "${ARGS[@]}"
fi

[ -t 0 ] && [ -t 1 ] || { echo "start.sh perlu terminal interaktif (jalankan lewat ssh, bukan lewat pipe)." >&2; exit 1; }
trap 'printf "\033[?25h\033[0m\n"' EXIT
muat_awal
wizard
terpasang || { echo "Server belum terdeteksi berjalan. Cek: cd vps && sudo docker compose ps"; exit 1; }
printf '\n'
jwb=""; read -r -p "  Buka panel kelola sekarang? (Y/n): " jwb || true
case "$jwb" in n|N|tidak) ;; *) trap - EXIT; exec bash "$VPS/panel.sh" ;; esac
printf '\n  Kapan saja: ./start.sh\n\n'
