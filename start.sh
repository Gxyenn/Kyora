#!/usr/bin/env bash
# =============================================================================
#  Kyora — SATU perintah untuk pasang dan kelola server
#
#      ./start.sh
#
#  • Belum terpasang → muncul formulir pemasangan (menu panah seperti panel):
#    pilih alamat, isi .env, lalu pasang otomatis (database selalu baru).
#  • Sudah terpasang → langsung membuka panel kelola (pengguna, Premium, domain,
#    restart, backup, SQL, setelan .env, dashboard).
#
#  Pilihan:
#      ./start.sh --pasang      paksa tampilkan formulir pemasangan
#      ./start.sh --help
#      ./start.sh --sekali      (terpasang) cetak status lalu selesai
#  Pilihan lain diteruskan ke panel.sh.
#
#  Limit gift & klaim bisa diatur langsung ke .env (ditulis aman, idempoten):
#      ./start.sh --jam-reset 6 --jendela-gift 1 \
#                 --gift-maks-hari 30 --gift-chat-global 30 --gift-komentar 30 \
#                 --klaim-hari 30 --jendela-klaim 1 --premium-maks-hari 60
#      ./start.sh --limit-bawaan      tulis SEMUA nilai bawaan yang belum ada di .env
#  Nilai bawaan ditulis otomatis saat memasang dan saat ./start.sh dijalankan pada
#  server yang sudah terpasang — jadi tidak perlu menyebut flag satu per satu.
#  Nilai Panel (app_settings) selalu menang atas .env; .env menang atas bawaan kode.
#
#  Memperbarui server dari GitHub (aman untuk .env yang tidak di-commit):
#      ./start.sh --update      git pull --ff-only; bila ada perubahan lokal yang
#                               bentrok, perubahan itu di-stash dulu lalu dilaporkan.
#
#  Kesehatan sqld (chat/komentar/gift error 429 "Timed out while opening database connection"):
#      ./start.sh --sehat-sqld   periksa tulis ke sqld; nyalakan ulang bila macet
#
#  Batas gift & klaim:
#      ./start.sh --limit        langsung buka menu Limit & Reset (tanpa lewat menu utama)
#
#  Gift Kyrstal (server sudah terpasang):
#      ./start.sh --kyrstal              buka menu gift Kyrstal
#      ./start.sh --kyrstal 12345 500    kirim 500 Kyrstal ke ID publik 12345 (tetap konfirmasi)
#
#  Cek versi: ./start.sh --versi  (commit yang dipakai + berkas yang masih diubah lokal)
# =============================================================================
set -o pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
VPS="$ROOT/vps"
ENV_FILE="$VPS/.env"
[ -d "$VPS" ] || { echo "Folder vps/ tidak ditemukan di $ROOT. Jalankan dari repo Kyora (branch main)." >&2; exit 1; }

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

# ------------------------------------------------------------- limit & reset ---
# Angka limit disimpan sebagai variabel .env (KYORA_*). Panel (app_settings) tetap menang,
# lalu env, lalu bawaan kode. env_paksa hanya mengubah baris kuncinya sendiri — baris lain utuh.
LIM_JAM_RESET=""; LIM_JENDELA_GIFT=""; LIM_GIFT_MAKS_HARI=""
LIM_GIFT_CHAT=""; LIM_GIFT_KOMENTAR=""; LIM_PREMIUM_MAKS_HARI=""
LIM_KLAIM_HARI=""; LIM_JENDELA_KLAIM=""; LIM_GIFT_PER_GIFT=""
ADA_LIMIT=0

# Bawaan limit — sama dengan bawaan backend (backend/server/index.ts). Dipakai bila .env
# belum punya kuncinya, supaya setelan limit benar-benar ada di start.sh / .env.
BAWAAN_JAM_RESET=6            # jam reset semua jendela limit (0–23 WIB)
BAWAAN_JENDELA_GIFT=1         # panjang jendela limit gift (hari)
BAWAAN_GIFT_MAKS_HARI=30      # total hari gift ke user yang sama per jendela
BAWAAN_GIFT_CHAT=30           # total hari giveaway di Chat Global per jendela
BAWAAN_GIFT_KOMENTAR=30       # total hari giveaway di Komentar per jendela
BAWAAN_GIFT_PRIBADI=30        # maks hari dalam SATU gift pribadi
BAWAAN_KLAIM_HARI=30          # maks hari diterima per jendela klaim
BAWAAN_JENDELA_KLAIM=1        # panjang jendela limit klaim (hari)
BAWAAN_PREMIUM_MAKS_HARI=60   # klaim ditutup bila sisa Premium ≥ N hari (0 = nonaktif)

cek_kisaran() { # cek_kisaran NAMA NILAI MIN MAKS  (kosong = tidak diubah)
  [ -z "$2" ] && return 0
  case "$2" in *[!0-9]*) echo "  $1: '$2' bukan angka." >&2; return 1 ;; esac
  [ "$2" -ge "$3" ] && [ "$2" -le "$4" ] || {
    echo "  $1: $2 di luar rentang $3–$4." >&2; return 1; }
}

simpan_limit() {
  [ -f "$ENV_FILE" ] || { cp "$VPS/.env.example" "$ENV_FILE" && chmod 600 "$ENV_FILE"; } || return 1
  cek_kisaran "--jam-reset" "$LIM_JAM_RESET" 0 23 || return 1
  cek_kisaran "--jendela-gift" "$LIM_JENDELA_GIFT" 1 30 || return 1
  cek_kisaran "--gift-maks-hari" "$LIM_GIFT_MAKS_HARI" 1 365 || return 1
  cek_kisaran "--gift-chat-global" "$LIM_GIFT_CHAT" 1 365 || return 1
  cek_kisaran "--gift-komentar" "$LIM_GIFT_KOMENTAR" 1 365 || return 1
  cek_kisaran "--premium-maks-hari" "$LIM_PREMIUM_MAKS_HARI" 0 3650 || return 1
  cek_kisaran "--klaim-hari" "$LIM_KLAIM_HARI" 1 365 || return 1
  cek_kisaran "--jendela-klaim" "$LIM_JENDELA_KLAIM" 1 30 || return 1
  cek_kisaran "--gift-maks-hari-pribadi" "$LIM_GIFT_PER_GIFT" 1 365 || return 1
  env_paksa KYORA_JAM_RESET "$LIM_JAM_RESET"
  env_paksa KYORA_GIFT_JENDELA_HARI "$LIM_JENDELA_GIFT"
  env_paksa KYORA_GIFT_MAKS_HARI_PER_USER "$LIM_GIFT_MAKS_HARI"
  env_paksa KYORA_GIFT_MAKS_HARI_CHAT_GLOBAL "$LIM_GIFT_CHAT"
  env_paksa KYORA_GIFT_MAKS_HARI_KOMENTAR "$LIM_GIFT_KOMENTAR"
  env_paksa KYORA_PREMIUM_MAKS_HARI "$LIM_PREMIUM_MAKS_HARI"
  env_paksa KYORA_KLAIM_HARI "$LIM_KLAIM_HARI"
  env_paksa KYORA_JENDELA_KLAIM_HARI "$LIM_JENDELA_KLAIM"
  env_paksa KYORA_GIFT_MAKS_HARI_PRIBADI "$LIM_GIFT_PER_GIFT"
  echo "  Tersimpan di $ENV_FILE:"
  grep -E '^KYORA_(JAM_RESET|GIFT_JENDELA_HARI|GIFT_MAKS_HARI_PER_USER|GIFT_MAKS_HARI_CHAT_GLOBAL|GIFT_MAKS_HARI_KOMENTAR|PREMIUM_MAKS_HARI|KLAIM_HARI|JENDELA_KLAIM_HARI|GIFT_MAKS_HARI_PRIBADI)=' "$ENV_FILE" | sed 's/^/    /'
  if terpasang; then
    echo "  Menyalakan ulang backend supaya nilai baru terbaca…"
    ( cd "$VPS" && dk compose up -d kyora >/dev/null 2>&1 ) && echo "  Backend dinyalakan ulang." \
      || echo "  Peringatan: backend gagal dinyalakan ulang; cek cd vps && sudo docker compose ps"
  else
    echo "  Server belum terpasang; nilai dipakai saat ./start.sh memasang."
  fi
  echo "  Catatan: angka yang diubah dari Panel (Premium & Gift → Limit & Reset) menang atas .env."
}

# Tulis nilai bawaan limit ke .env hanya untuk kunci yang BELUM ada. Idempoten: nilai yang
# sudah diisi (dari panel, dari flag, atau hasil edit manual) tidak pernah ditimpa.
tulis_limit_bawaan() {
  [ -f "$ENV_FILE" ] || return 0
  local jumlah=0
  pasang_bawaan() { # pasang_bawaan KUNCI BAWAAN
    [ -z "$1" ] && return 0
    [ -n "$(env_ambil "$1")" ] && return 0
    env_paksa "$1" "$2" && jumlah=$((jumlah + 1))
  }
  pasang_bawaan KYORA_JAM_RESET                 "$BAWAAN_JAM_RESET"
  pasang_bawaan KYORA_GIFT_JENDELA_HARI         "$BAWAAN_JENDELA_GIFT"
  pasang_bawaan KYORA_GIFT_MAKS_HARI_PER_USER   "$BAWAAN_GIFT_MAKS_HARI"
  pasang_bawaan KYORA_GIFT_MAKS_HARI_CHAT_GLOBAL "$BAWAAN_GIFT_CHAT"
  pasang_bawaan KYORA_GIFT_MAKS_HARI_KOMENTAR   "$BAWAAN_GIFT_KOMENTAR"
  pasang_bawaan KYORA_GIFT_MAKS_HARI_PRIBADI    "$BAWAAN_GIFT_PRIBADI"
  pasang_bawaan KYORA_KLAIM_HARI                "$BAWAAN_KLAIM_HARI"
  pasang_bawaan KYORA_JENDELA_KLAIM_HARI        "$BAWAAN_JENDELA_KLAIM"
  pasang_bawaan KYORA_PREMIUM_MAKS_HARI            "$BAWAAN_PREMIUM_MAKS_HARI"
  if [ "$jumlah" -gt 0 ]; then
    echo "  Limit gift & klaim: $jumlah nilai bawaan ditulis ke $ENV_FILE."
    echo "  Ubah kapan saja: ./start.sh --jam-reset 6 --gift-maks-hari 30 (lihat --help)."
  fi
  return 0
}

# Tampilkan versi checkout ini. Berguna saat perubahan tidak muncul setelah git pull:
# berkas yang masih diubah lokal akan MENUTUPI berkas dari repo, jadi perubahannya tidak terlihat.
versi() {
  cd "$ROOT" || return 1
  echo "  Folder  : $ROOT"
  if ! command -v git >/dev/null 2>&1; then echo "  git tidak ditemukan."; return 1; fi
  echo "  Commit  : $(git log -1 --format='%h %s' 2>/dev/null || echo '-') (branch $(git rev-parse --abbrev-ref HEAD 2>/dev/null || echo '-'))"
  local ubah
  ubah="$(git status --porcelain --untracked-files=no 2>/dev/null)"
  if [ -z "$ubah" ]; then
    echo "  Berkas  : bersih (sama dengan commit di atas)"
  else
    echo "  Berkas  : ada perubahan lokal yang MENUTUPI versi repo:"
    printf '%s\n' "$ubah" | sed 's/^/            /'
    echo "  Perubahan di atas tidak akan hilang karena git pull, tapi juga membuat perbaikan"
    echo "  dari repo tidak terlihat. Simpan dulu: git stash push -m cadangan"
  fi
  echo "  panel.sh: $( [ -f "$VPS/panel.sh" ] && { git diff --quiet HEAD -- vps/panel.sh 2>/dev/null && echo 'sama dengan repo' || echo 'BERBEDA dari repo (diubah lokal)'; } || echo 'tidak ada')"
}

# Perbarui repo dari GitHub. .env tidak di-commit, jadi tidak tersentuh; perubahan lokal pada
# berkas yang ikut berubah disimpan ke git stash lebih dulu supaya pull tidak gagal.
perbarui() {
  cd "$ROOT" || return 1
  command -v git >/dev/null 2>&1 || { echo "  git tidak ditemukan." >&2; return 1; }
  echo "  Mengambil versi terbaru dari GitHub…"
  if ! git pull --ff-only --quiet 2>/tmp/kyora-pull.$$; then
    if grep -qiE 'local changes|would be overwritten|not possible because you have unmerged' /tmp/kyora-pull.$$; then
      echo "  Ada perubahan lokal yang bentrok — disimpan ke git stash dulu."
      git stash push -m "start.sh: sebelum update $(date '+%F %H:%M')" --quiet || {
        cat /tmp/kyora-pull.$$ >&2; rm -f /tmp/kyora-pull.$$; return 1; }
      if ! git pull --ff-only --quiet; then
        echo "  Pull tetap gagal. Perubahan lokal ada di: git stash list" >&2
        rm -f /tmp/kyora-pull.$$; return 1
      fi
      echo "  Perubahan lokal tersimpan: git stash list (pulihkan: git stash pop)."
    else
      cat /tmp/kyora-pull.$$ >&2; rm -f /tmp/kyora-pull.$$; return 1
    fi
  fi
  rm -f /tmp/kyora-pull.$$
  echo "  Sekarang di: $(git log -1 --format='%h %s')"
  tulis_limit_bawaan
  if terpasang; then
    echo "  Membangun ulang backend supaya kode baru dipakai…"
    if ( cd "$VPS" && dk compose up -d --build kyora >/dev/null 2>&1 ); then
      echo "  Backend dinyalakan ulang."
    else
      echo "  Peringatan: build ulang gagal; cek: cd vps && sudo docker compose logs --tail=80 kyora" >&2
    fi
    echo "  Memeriksa kesehatan sqld (chat/komentar/gift)…"
    bash "$VPS/sehat-sqld.sh" || echo "  sqld belum sehat; lihat $VPS/sehat-sqld.log" >&2
    echo "  Sekali saja setelah update: cd vps && ./migrasi.sh (menerapkan migrasi database baru)."
  fi
  return 0
}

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
DOMAIN=""              # kosong = pakai IP VPS (http)
CAT=""; DANA=""; OWNER=""; ADMIN=""
FB_ID=""; FB_EMAIL=""; FB_KEY=""

muat_awal() { # isi formulir dari .env bila ada (pemasangan yang terputus bisa dilanjutkan)
  CAT="$(env_ambil KYORA_CATALOG_KEY)"; DANA="$(env_ambil DANA_WEBHOOK_SECRET)"
  OWNER="$(env_ambil KYORA_OWNER_EMAILS)"; ADMIN="$(env_ambil KYORA_ADMIN_EMAILS)"
  FB_ID="$(env_ambil FIREBASE_PROJECT_ID)"; FB_EMAIL="$(env_ambil FIREBASE_CLIENT_EMAIL)"
  FB_KEY="$(env_ambil FIREBASE_PRIVATE_KEY)"
  local d; d="$(env_ambil DOMAIN)"
  case "$d" in ""|:80) ;; *) DOMAIN="$d" ;; esac
}

ip_publik() { curl -4 -fsS --max-time 6 https://api.ipify.org 2>/dev/null || true; }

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

ubah_teks() { # ubah_teks VAR "label"
  local v=""
  read -r -p "  $2 [$(isi "${!1}")] (kosong = tidak diubah, - = hapus): " v || true
  case "$v" in "") ;; -) printf -v "$1" '%s' "" ;; *) printf -v "$1" '%s' "$v" ;; esac
}

# --------------------------------------------------------------------- pasang --
ringkasan() {
  judul "Ringkasan — siap dipasang"
  printf '  Data            : server baru (kosong, skema basic dari sql/)\n'
  printf '  Alamat          : %s\n' "$([ -n "$DOMAIN" ] && echo "https://$DOMAIN" || echo 'IP VPS (http)')"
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

  args+=(--baru)
  [ -z "$DOMAIN" ] || args+=(--domain "https://$DOMAIN")

  printf '\033[2J\033[H'
  bash "$VPS/pasang.sh" "${args[@]}"
}

wizard() {
  local -a item=() kode=()
  local aw=0 v
  add() { kode+=("$1"); item+=("$2"); }
  while true; do
    item=(); kode=()
    add alamat  "Alamat             : $([ -n "$DOMAIN" ] && echo "https://$DOMAIN" || echo 'IP VPS (http)')"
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
      alamat) atur_alamat ;;
      cat)    judul "KYORA_CATALOG_KEY"; baca_rahasia CAT "API key katalog (VelyDocs)" ;;
      dana)   judul "Webhook DANA"; baca_rahasia DANA "DANA_WEBHOOK_SECRET (kosong = dibuat otomatis)" ;;
      fb)     atur_firebase ;;
      owner)  judul "Email Developer utama"; printf '  Pisahkan dengan koma. Akunnya harus sudah pernah login di app.\n\n'; ubah_teks OWNER "Email Developer" ;;
      admin)  judul "Email admin bawaan"; printf '  Pisahkan dengan koma.\n\n'; ubah_teks ADMIN "Email admin" ;;
      mulai)
        ringkasan
        yakin "Mulai pasang sekarang?" || continue
        printf '\033[?25h'
        if jalankan_pasang; then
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
while [ $# -gt 0 ]; do
  a="$1"; shift
  case "$a" in
    -h|--help) bantuan ;;
    --pasang)  FORCE=1 ;;
    --limit-bawaan)
      [ -f "$ENV_FILE" ] || { echo "  $ENV_FILE belum ada; jalankan ./start.sh dulu untuk memasang." >&2; exit 1; }
      tulis_limit_bawaan
      echo "  Isi sekarang:"
      grep -E '^KYORA_(JAM_RESET|GIFT_JENDELA_HARI|GIFT_MAKS_HARI_PER_USER|GIFT_MAKS_HARI_CHAT_GLOBAL|GIFT_MAKS_HARI_KOMENTAR|GIFT_MAKS_HARI_PRIBADI|PREMIUM_MAKS_HARI|KLAIM_HARI|JENDELA_KLAIM_HARI)=' "$ENV_FILE" | sed 's/^/    /'
      exit 0 ;;
    --update|--perbarui)
      perbarui; exit $? ;;
    --versi|--cek)
      versi; exit $? ;;
    --limit|--limit-reset)
      [ -f "$VPS/panel.sh" ] || { echo "  vps/panel.sh tidak ditemukan di $ROOT." >&2; exit 1; }
      [ -t 0 ] && [ -t 1 ] || { echo "  Menu perlu terminal interaktif (jalankan lewat ssh)." >&2; exit 1; }
      exec bash "$VPS/panel.sh" --limit ;;
    --kyrstal|--gift-kyrstal)
      [ -f "$VPS/panel.sh" ] || { echo "  vps/panel.sh tidak ditemukan di $ROOT." >&2; exit 1; }
      [ -t 0 ] && [ -t 1 ] || { echo "  Gift Kyrstal perlu terminal interaktif (jalankan lewat ssh)." >&2; exit 1; }
      exec bash "$VPS/panel.sh" --kyrstal "$@" ;;
    --sehat-sqld)
      bash "$VPS/sehat-sqld.sh" "${@}"; exit $? ;;
    --jam-reset|--jendela-gift|--gift-maks-hari|--gift-chat-global|--gift-komentar|\
    --premium-maks-hari|--klaim-hari|--jendela-klaim|--gift-maks-hari-pribadi)
      [ $# -gt 0 ] || { echo "  $a butuh angka." >&2; exit 1; }
      nilai="$1"; shift
      case "$a" in
        --jam-reset)              LIM_JAM_RESET="$nilai" ;;
        --jendela-gift)           LIM_JENDELA_GIFT="$nilai" ;;
        --gift-maks-hari)         LIM_GIFT_MAKS_HARI="$nilai" ;;
        --gift-chat-global)       LIM_GIFT_CHAT="$nilai" ;;
        --gift-komentar)          LIM_GIFT_KOMENTAR="$nilai" ;;
        --premium-maks-hari)         LIM_PREMIUM_MAKS_HARI="$nilai" ;;
        --klaim-hari)             LIM_KLAIM_HARI="$nilai" ;;
        --jendela-klaim)          LIM_JENDELA_KLAIM="$nilai" ;;
        --gift-maks-hari-pribadi) LIM_GIFT_PER_GIFT="$nilai" ;;
      esac
      ADA_LIMIT=1 ;;
    *) ARGS+=("$a") ;;
  esac
done

if [ "$ADA_LIMIT" = 1 ]; then
  simpan_limit
  exit $?
fi

if [ "$FORCE" = 0 ] && terpasang; then
  tulis_limit_bawaan
  exec bash "$VPS/panel.sh" "${ARGS[@]}"
fi

[ -t 0 ] && [ -t 1 ] || { echo "start.sh perlu terminal interaktif (jalankan lewat ssh, bukan lewat pipe)." >&2; exit 1; }
trap 'printf "\033[?25h\033[0m\n"' EXIT
muat_awal
wizard
terpasang || { echo "Server belum terdeteksi berjalan. Cek: cd vps && sudo docker compose ps"; exit 1; }
tulis_limit_bawaan
printf '\n'
jwb=""; read -r -p "  Buka panel kelola sekarang? (Y/n): " jwb || true
case "$jwb" in n|N|tidak) ;; *) trap - EXIT; exec bash "$VPS/panel.sh" ;; esac
printf '\n  Kapan saja: ./start.sh\n\n'
