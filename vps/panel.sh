#!/usr/bin/env bash
# =============================================================================
#  Kyora Panel — dashboard real-time di terminal + alat kelola VPS
#
#  Jalankan dari folder vps/ (atau lewat ./pasang.sh panel):
#
#      chmod +x panel.sh
#      ./panel.sh                    dashboard hidup, refresh tiap 3 detik
#
#  Di dalam dashboard (tekan satu tombol):
#      a  ganti alamat: IP ⇄ domain (HTTPS otomatis, dites, dikembalikan bila gagal)
#      r  restart service          l  lihat log langsung
#      b  cadangkan sekarang       d  masukkan berkas .db ke sqld
#      e  edit .env                c  cek DNS domain
#      q  keluar
#
#  Tanpa dashboard:
#      ./panel.sh --sekali                       cetak satu potret status lalu selesai
#      ./panel.sh --interval 5                   refresh tiap 5 detik
#      ./panel.sh --alamat https://api.domain.com    ganti alamat langsung
#      ./panel.sh --alamat ip                    kembali memakai IP VPS (http)
#
#  Hanya membaca status, kecuali kamu memilih aksi. Rahasia di .env tidak pernah ditampilkan.
# =============================================================================
set -o pipefail

DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
cd "$DIR" || exit 1
ENV_FILE="$DIR/.env"
INTERVAL=3
SEKALI=0
ALAMAT_CLI=""
SIKLUS=0
STAT=""
LEBAR=80
DOCKER_SUDO=""

if [ -t 1 ] && [ -z "${NO_COLOR:-}" ]; then
  C_HIJAU=$'\033[32m'; C_KUNING=$'\033[33m'; C_MERAH=$'\033[31m'; C_BIRU=$'\033[36m'
  C_TEBAL=$'\033[1m';  C_REDUP=$'\033[2m';   C_MATI=$'\033[0m'
else
  C_HIJAU=""; C_KUNING=""; C_MERAH=""; C_BIRU=""; C_TEBAL=""; C_REDUP=""; C_MATI=""
fi

bantuan() { sed -n '2,/^# =====/p' "${BASH_SOURCE[0]}" | sed '$d' | sed 's/^# \{0,1\}//'; exit 0; }

while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help)        bantuan ;;
    --sekali|--once)  SEKALI=1 ;;
    --interval)       INTERVAL="${2:-3}"; shift ;;
    --alamat)         ALAMAT_CLI="${2:-}"; shift ;;
    *) echo "Pilihan tidak dikenal: $1 (coba --help)" >&2; exit 1 ;;
  esac
  shift
done
case "$INTERVAL" in ''|*[!0-9]*) INTERVAL=3 ;; esac
[ "$INTERVAL" -ge 1 ] || INTERVAL=3

# ------------------------------------------------------------------ utilitas --
env_ambil() { # env_ambil KUNCI
  [ -f "$ENV_FILE" ] || return 0
  grep -E "^$1=" "$ENV_FILE" 2>/dev/null | head -n1 | cut -d= -f2- | tr -d "\"'" || true
}

env_paksa() { # env_paksa KUNCI NILAI → selalu timpa, nilai ditulis apa adanya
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

siapkan_docker() {
  command -v docker >/dev/null 2>&1 || { echo "Docker belum terpasang. Jalankan ./pasang.sh dulu." >&2; exit 1; }
  if docker info >/dev/null 2>&1; then DOCKER_SUDO=""
  elif command -v sudo >/dev/null 2>&1 && sudo docker info >/dev/null 2>&1; then
    DOCKER_SUDO="sudo"
    docker() { sudo docker "$@"; }; export -f docker   # backup.sh & pasang.sh memanggil `docker` langsung
  else
    echo "Docker tidak bisa dijalankan. Cek: sudo systemctl status docker" >&2; exit 1
  fi
  [ -f "$DIR/docker-compose.yml" ] || { echo "docker-compose.yml tidak ada di $DIR. Jalankan dari folder vps/." >&2; exit 1; }
  [ -f "$ENV_FILE" ] || { echo ".env belum ada: jalankan ./pasang.sh dulu." >&2; exit 1; }
}
dk() { if [ -n "$DOCKER_SUDO" ]; then sudo docker "$@"; else docker "$@"; fi; }
dc() { dk compose "$@"; }

alamat_otomatis() { # IP publik VPS; kalau gagal IP lokal
  local ip=""
  ip=$(curl -4 -fsS --max-time 8 https://api.ipify.org 2>/dev/null || true)
  [[ "$ip" =~ ^[0-9]+(\.[0-9]+){3}$ ]] || ip=$(hostname -I 2>/dev/null | awk '{print $1}' || true)
  [[ "$ip" =~ ^[0-9]+(\.[0-9]+){3}$ ]] || ip="127.0.0.1"
  printf 'http://%s' "$ip"
}

normalisasi_alamat() { # "api.x.com" → https://api.x.com ; "1.2.3.4" → http://1.2.3.4
  local a="${1//[[:space:]]/}"
  a="${a%/}"
  case "$a" in
    ip|IP) alamat_otomatis ;;
    http://*|https://*) printf '%s' "$a" ;;
    "") printf '' ;;
    *) if [[ "$a" =~ ^[0-9]+(\.[0-9]+){3}(:[0-9]+)?$ ]]; then printf 'http://%s' "$a"; else printf 'https://%s' "$a"; fi ;;
  esac
}

# ============================================================ pengumpul data ====
ambil_host() {
  LOAD="$(cut -d' ' -f1-3 /proc/loadavg 2>/dev/null || echo '? ? ?')"
  CORE="$(nproc 2>/dev/null || echo 1)"
  LOAD_PCT="$(awk -v l="${LOAD%% *}" -v c="$CORE" 'BEGIN{ if (c<1) c=1; printf "%d", l*100/c }' 2>/dev/null || echo 0)"
  local tot avail
  tot="$(awk '/MemTotal/{print $2}' /proc/meminfo 2>/dev/null || echo 1)"
  avail="$(awk '/MemAvailable/{print $2}' /proc/meminfo 2>/dev/null || echo 0)"
  [ "${tot:-0}" -gt 0 ] || tot=1
  RAM_TOT=$((tot/1024)); RAM_PAKAI=$(((tot-avail)/1024)); RAM_PCT=$(((tot-avail)*100/tot))
  local _fs _blk _used _av _cap
  read -r _fs _blk _used _av _cap _ < <(df -Pk / 2>/dev/null | awk 'NR==2') || true
  DISK_TOT=$(( ${_blk:-0} / 1024 / 1024 )); DISK_PAKAI=$(( ${_used:-0} / 1024 / 1024 )); DISK_PCT="${_cap%\%}"
  : "${DISK_PCT:=0}"
  UPTIME="$(uptime -p 2>/dev/null | sed 's/^up //' || true)"
}

ambil_service() {
  SVC=()
  local b
  while IFS= read -r b; do [ -n "$b" ] && SVC+=("$b"); done < <(
    dc ps -a --format '{{.Service}}|{{.State}}|{{.Health}}|{{.Status}}' 2>/dev/null | sort)
}

ambil_stat() { # CPU & memori per container (agak lambat → tidak tiap siklus)
  STAT="$(dk stats --no-stream --format '{{.Name}}|{{.CPUPerc}}|{{.MemUsage}}' 2>/dev/null | grep '^kyora-' || true)"
}
stat_untuk() { # stat_untuk SERVICE → "cpu|memori"
  printf '%s\n' "$STAT" | awk -F'|' -v s="kyora-$1-" 'index($1, s) == 1 { split($3, m, " / "); print $2 "|" m[1]; exit }'
}

cek_endpoint() { # cek_endpoint BASE → "kode ms"
  local base="${1%/}" token out
  token="$(env_ambil KYORA_API_TOKEN)"
  out="$(curl -s -o /dev/null -m 5 -w '%{http_code} %{time_total}' -H "x-kyora-token: $token" "$base/health" 2>/dev/null || true)"
  [ -n "$out" ] || out="000 0"
  printf '%s %s' "${out%% *}" "$(awk -v t="${out##* }" 'BEGIN{printf "%d", t*1000}' 2>/dev/null || echo 0)"
}

ambil_health() {
  local pub lokal r
  pub="$(env_ambil PUBLIC_URL)"; pub="${pub%/}"
  lokal="http://127.0.0.1"
  case "$pub" in https://*) lokal="$pub" ;; esac   # Caddy+HTTPS tidak melayani Host 127.0.0.1
  r="$(cek_endpoint "$lokal")"; H_LOKAL="${r%% *}"; H_LOKAL_MS="${r##* }"
  H_PUB=""; H_PUB_MS=""
  if [ -n "$pub" ] && [ "$pub" != "$lokal" ]; then
    r="$(cek_endpoint "$pub")"; H_PUB="${r%% *}"; H_PUB_MS="${r##* }"
  fi
}

ambil_data() { # lebih jarang (query ke database)
  local out
  out="$(dc exec -T db psql -U postgres -d postgres -Atc \
    "select pg_size_pretty(pg_database_size('postgres')) || '|' || (select count(*) from public.users)" 2>/dev/null | head -n1 || true)"
  if [[ "$out" == *"|"* ]]; then PG_UKURAN="${out%%|*}"; PG_USER="${out##*|}"; else PG_UKURAN="-"; PG_USER="-"; fi
  LOG_ERR="$(dc logs --since 5m --no-color kyora 2>&1 | grep -ciE 'error|fatal|panic|exception' || true)"
  [[ "$LOG_ERR" =~ ^[0-9]+$ ]] || LOG_ERR=0
  LOG_AKHIR="$(dc logs --tail 4 --no-color kyora 2>&1 | sed 's/^[^|]*| *//' | cut -c1-$((LEBAR-6)) || true)"
}

# ================================================================ tampilan =====
bar() { # bar PERSEN LEBAR
  local p="${1:-0}" w="$2" n i out warna
  [[ "$p" =~ ^[0-9]+$ ]] || p=0
  [ "$p" -gt 100 ] && p=100
  n=$((p*w/100))
  if [ "$p" -ge 90 ]; then warna="$C_MERAH"; elif [ "$p" -ge 70 ]; then warna="$C_KUNING"; else warna="$C_HIJAU"; fi
  out="$warna"
  for ((i=0;i<n;i++)); do out+="█"; done
  out+="$C_MATI$C_REDUP"
  for ((i=n;i<w;i++)); do out+="░"; done
  printf '%s%s' "$out" "$C_MATI"
}

warna_kode() { # warna_kode KODE → hijau bila 200
  case "$1" in 200) printf '%s%s%s' "$C_HIJAU" "$1" "$C_MATI" ;; 000|"") printf '%smati%s' "$C_MERAH" "$C_MATI" ;; *) printf '%s%s%s' "$C_KUNING" "$1" "$C_MATI" ;; esac
}

L=()
t() { L+=("$1"); }
garis() { local s="" i; for ((i=0;i<LEBAR;i++)); do s+="─"; done; t "${C_REDUP}${s}${C_MATI}"; }

susun() {
  L=()
  local pub dom mode row ket dot svc state health status stat cpu mem b
  pub="$(env_ambil PUBLIC_URL)"; dom="$(env_ambil DOMAIN)"
  case "$pub" in https://*) mode="domain · HTTPS" ;; http://*) mode="IP · HTTP" ;; *) mode="belum diatur" ;; esac

  printf -v row '%s KYORA PANEL %s  %s%s%s  ·  refresh %ss' "$C_TEBAL" "$C_MATI" "$C_REDUP" "$(date '+%a %d %b %H:%M:%S')" "$C_MATI" "$INTERVAL"
  t "$row"
  printf -v row ' Alamat  %s%s%s  (%s)' "$C_BIRU" "${pub:-—}" "$C_MATI" "$mode"
  t "$row"
  [ -n "$dom" ] && [ "$dom" != ":80" ] && { printf -v row ' Domain  %s' "$dom"; t "$row"; }
  garis

  t "${C_TEBAL} SERVER${C_MATI}  ${C_REDUP}up ${UPTIME:--}${C_MATI}"
  printf -v row ' CPU   %s %3s%%  load %s (%s core)' "$(bar "$LOAD_PCT" 20)" "$LOAD_PCT" "$LOAD" "$CORE"; t "$row"
  printf -v row ' RAM   %s %3s%%  %s / %s MB' "$(bar "$RAM_PCT" 20)" "$RAM_PCT" "$RAM_PAKAI" "$RAM_TOT"; t "$row"
  printf -v row ' Disk  %s %3s%%  %s / %s GB' "$(bar "$DISK_PCT" 20)" "$DISK_PCT" "$DISK_PAKAI" "$DISK_TOT"; t "$row"
  garis

  t "${C_TEBAL} SERVICE${C_MATI}"
  if [ "${#SVC[@]}" -eq 0 ]; then
    t " ${C_KUNING}Belum ada service yang berjalan. Jalankan ./pasang.sh${C_MATI}"
  else
    printf -v row '   %s%-10s %-11s %7s %11s%s' "$C_REDUP" "nama" "status" "cpu" "memori" "$C_MATI"; t "$row"
    for b in "${SVC[@]}"; do
      IFS='|' read -r svc state health status <<<"$b"
      if [ "$health" = "unhealthy" ]; then dot="${C_MERAH}●${C_MATI}"; ket="tidak sehat"
      elif [ "$state" = "running" ] && { [ -z "$health" ] || [ "$health" = "healthy" ]; }; then dot="${C_HIJAU}●${C_MATI}"; ket="jalan"
      elif [ "$state" = "running" ] && [ "$health" = "starting" ]; then dot="${C_KUNING}●${C_MATI}"; ket="memulai"
      else dot="${C_MERAH}●${C_MATI}"; ket="${state:-?}"; fi
      stat="$(stat_untuk "$svc")"; cpu="${stat%%|*}"; mem="${stat##*|}"
      printf -v row ' %s %-10s %-11s %7s %11s' "$dot" "$svc" "$ket" "${cpu:--}" "${mem:--}"; t "$row"
    done
  fi
  garis

  t "${C_TEBAL} ENDPOINT /health${C_MATI}"
  printf -v row ' lokal  %s  %s ms' "$(warna_kode "$H_LOKAL")" "$H_LOKAL_MS"; t "$row"
  if [ -n "$H_PUB" ]; then
    printf -v row ' publik %s  %s ms  %s%s%s' "$(warna_kode "$H_PUB")" "$H_PUB_MS" "$C_REDUP" "$pub" "$C_MATI"; t "$row"
  fi
  garis

  t "${C_TEBAL} DATA${C_MATI}"
  printf -v row ' Postgres %s   ·   pengguna terdaftar %s' "${PG_UKURAN:--}" "${PG_USER:--}"; t "$row"
  if [ "${LOG_ERR:-0}" -gt 0 ]; then
    printf -v row ' Log backend: %s%s baris error%s dalam 5 menit terakhir' "$C_MERAH" "$LOG_ERR" "$C_MATI"
  else
    printf -v row ' Log backend: %sbersih%s dalam 5 menit terakhir' "$C_HIJAU" "$C_MATI"
  fi
  t "$row"
  while IFS= read -r b; do [ -n "$b" ] && t "   ${C_REDUP}${b}${C_MATI}"; done <<<"${LOG_AKHIR:-}"
  garis
  t " ${C_TEBAL}a${C_MATI} alamat  ${C_TEBAL}r${C_MATI} restart  ${C_TEBAL}l${C_MATI} log  ${C_TEBAL}b${C_MATI} backup  ${C_TEBAL}d${C_MATI} impor .db  ${C_TEBAL}e${C_MATI} .env  ${C_TEBAL}c${C_MATI} DNS  ${C_TEBAL}q${C_MATI} keluar"
}

gambar() {
  local baris
  susun
  [ "$SEKALI" = "1" ] || printf '\033[H'
  for baris in "${L[@]}"; do
    if [ "$SEKALI" = "1" ]; then printf '%s\n' "$baris"; else printf '%s\033[K\n' "$baris"; fi
  done
  [ "$SEKALI" = "1" ] || printf '\033[J'
}

# ================================================================== aksi =======
tanya() { # tanya VAR "pertanyaan" [bawaan]
  local _j=""
  read -r -p "$2 ${3:+[$3] }: " _j || true
  printf -v "$1" '%s' "${_j:-${3:-}}"
}

cek_dns() { # cek_dns HOST → DNS_OK=1 bila A record mengarah ke VPS ini
  local host="$1" ip_vps ip_dns
  ip_vps="$(curl -4 -fsS --max-time 8 https://api.ipify.org 2>/dev/null || true)"
  ip_dns="$(getent ahostsv4 "$host" 2>/dev/null | awk 'NR==1{print $1}' || true)"
  printf '  IP publik VPS : %s\n' "${ip_vps:-tidak terbaca}"
  printf '  DNS %s → %s\n' "$host" "${ip_dns:-BELUM ADA A record}"
  DNS_OK=0
  if [ -z "$ip_dns" ]; then
    printf '  %s!! Buat A record %s → %s di pengelola DNS-mu, tunggu menyebar, lalu coba lagi.%s\n' "$C_KUNING" "$host" "${ip_vps:-IP_VPS}" "$C_MATI"
  elif [ -n "$ip_vps" ] && [ "$ip_dns" != "$ip_vps" ]; then
    printf '  %s!! DNS mengarah ke IP lain. (Kalau memakai proxy Cloudflare oranye, matikan dulu agar sertifikat bisa terbit.)%s\n' "$C_KUNING" "$C_MATI"
  else
    printf '  %sok DNS sudah mengarah ke VPS ini.%s\n' "$C_HIJAU" "$C_MATI"; DNS_OK=1
  fi
}

menu_cek_dns() {
  local d=""
  tanya d "Domain yang dicek (mis. api.domainmu.com)" "$(env_ambil DOMAIN | sed 's/^:80$//')"
  [ -n "$d" ] || { echo "  Dibatalkan."; return 0; }
  d="${d#https://}"; d="${d#http://}"; d="${d%%/*}"
  cek_dns "$d"
}

terapkan_alamat() { # terapkan_alamat ALAMAT_BARU → 0 sukses; gagal = kembali ke alamat lama
  local baru="$1" lama dom_lama dom token batas=30 i=0 kode="000"
  lama="$(env_ambil PUBLIC_URL)"; lama="${lama%/}"; dom_lama="$(env_ambil DOMAIN)"
  case "$baru" in https://*) dom="${baru#https://}"; dom="${dom%%/*}"; batas=120 ;; *) dom=":80" ;; esac
  token="$(env_ambil KYORA_API_TOKEN)"

  printf '  Menerapkan %s (kyora + caddy dinyalakan ulang)...\n' "$baru"
  env_paksa PUBLIC_URL "$baru"; env_paksa DOMAIN "$dom"
  dc up -d kyora caddy >/dev/null 2>&1 || true

  printf '  Menguji %s/health (HTTPS bisa butuh 1-2 menit untuk sertifikat) ' "$baru"
  while [ "$i" -lt "$batas" ]; do
    kode="$(curl -s -o /dev/null -m 8 -w '%{http_code}' -H "x-kyora-token: $token" "$baru/health" 2>/dev/null || echo 000)"
    [ "$kode" = "200" ] && break
    i=$((i+5)); sleep 5; printf '.'
  done
  echo
  if [ "$kode" = "200" ]; then
    printf '  %sok Alamat baru menjawab 200: %s%s\n' "$C_HIJAU" "$baru" "$C_MATI"
    printf '\n  %sLangkah di sisi kamu (alamat berubah!):%s\n' "$C_TEBAL" "$C_MATI"
    printf '   1. GitHub → Settings → Variables: KYORA_BACKEND_URL = %s/functions/v1/kyora\n' "$baru"
    printf '      lalu build ulang APK (Actions → Build App → branch server-vps).\n'
    printf '   2. Webhook DANA/MacroDroid → %s/functions/v1/kyora/webhook/dana\n' "$baru"
    return 0
  fi
  printf '  %sxx Belum menjawab (kode %s). Mengembalikan ke alamat sebelumnya.%s\n' "$C_MERAH" "$kode" "$C_MATI"
  env_paksa PUBLIC_URL "$lama"; env_paksa DOMAIN "${dom_lama:-:80}"
  dc up -d kyora caddy >/dev/null 2>&1 || true
  printf '  Alamat kembali ke %s. Cek DNS dan port 80/443 terbuka, lalu ulangi.\n' "$lama"
  return 1
}

ganti_alamat() { # interaktif
  local pilih="" baru="" d="" lanjut="" lama ip
  lama="$(env_ambil PUBLIC_URL)"
  ip="$(alamat_otomatis)"
  printf '%sGanti alamat backend%s\n\n  Sekarang : %s\n  IP VPS   : %s\n\n' "$C_TEBAL" "$C_MATI" "${lama:-—}" "$ip"
  printf '  1) Pakai IP VPS (http, tanpa domain)\n'
  printf '  2) Pakai domain (HTTPS otomatis dari Caddy)\n'
  printf '  3) Ketik alamat sendiri (http:// atau https://)\n'
  printf '  0) Batal\n\n'
  tanya pilih "Pilih" "0"
  case "$pilih" in
    1) baru="$ip" ;;
    2) tanya d "Domain (mis. api.domainmu.com)" ""
       [ -n "$d" ] || { echo "  Dibatalkan."; return 0; }
       baru="$(normalisasi_alamat "$d")"
       case "$baru" in http://*) baru="https://${baru#http://}" ;; esac
       echo; cek_dns "${baru#https://}"
       if [ "${DNS_OK:-0}" != "1" ]; then
         tanya lanjut "DNS belum cocok. Tetap lanjut? (y/N)" "N"
         case "$lanjut" in y|Y|ya|YA) ;; *) echo "  Dibatalkan."; return 0 ;; esac
       fi ;;
    3) tanya d "Alamat" ""; baru="$(normalisasi_alamat "$d")" ;;
    *) echo "  Dibatalkan."; return 0 ;;
  esac
  [ -n "$baru" ] || { echo "  Alamat kosong. Dibatalkan."; return 0; }
  case "$baru" in http://*|https://*) ;; *) echo "  Alamat tidak valid: $baru"; return 0 ;; esac
  [ "$baru" != "${lama%/}" ] || { echo "  Alamat sama dengan yang sekarang, tidak ada yang diubah."; return 0; }
  tanya lanjut "Terapkan $baru ? (Y/n)" "Y"
  case "$lanjut" in n|N|tidak) echo "  Dibatalkan."; return 0 ;; esac
  echo
  terapkan_alamat "$baru"
}

menu_restart() {
  local daftar="" pilih="" s
  daftar="$(dc config --services 2>/dev/null | sort | tr '\n' ' ')"
  printf '%sRestart service%s\n\n  Tersedia: %s\n  (ketik nama, atau "semua")\n\n' "$C_TEBAL" "$C_MATI" "$daftar"
  tanya pilih "Service" "kyora"
  case "$pilih" in
    semua|all) dc restart ;;
    *) for s in $daftar; do
         [ "$s" = "$pilih" ] && { dc restart "$s"; return 0; }
       done
       echo "  Service tidak dikenal: $pilih" ;;
  esac
}

menu_log() {
  local s="" daftar
  daftar="$(dc config --services 2>/dev/null | sort | tr '\n' ' ')"
  printf '%sLog langsung%s  (Ctrl+C untuk kembali ke dashboard)\n\n  Tersedia: %s\n\n' "$C_TEBAL" "$C_MATI" "$daftar"
  tanya s "Service" "kyora"
  dc logs -f --tail=60 "$s"
}

menu_backup() {
  [ -f "$DIR/backup.sh" ] || { echo "  backup.sh tidak ditemukan."; return 1; }
  printf '%sCadangkan sekarang%s (Postgres + sqld → ~/backup)\n\n' "$C_TEBAL" "$C_MATI"
  bash "$DIR/backup.sh"
}

menu_impor_db() {
  local f="" r=""
  printf '%sMasukkan berkas .db ke sqld (Turso lokal)%s\n\n' "$C_TEBAL" "$C_MATI"
  printf '  Berkas dari dasbor Turso: Export Database → Download SQLite File.\n'
  printf '  Unggah ke VPS dulu, mis.:  scp kyora.db USER@IP_VPS:~/kyora.db\n\n'
  tanya f "Lokasi berkas .db di VPS" ""
  [ -n "$f" ] || { echo "  Dibatalkan."; return 0; }
  bash "$DIR/pasang.sh" turso db "$f" || return 1
  tanya r "Restart backend sekarang supaya membaca data baru? (Y/n)" "Y"
  case "$r" in n|N|tidak) ;; *) dc restart kyora ;; esac
}

menu_env() {
  local ed r=""
  ed="${EDITOR:-}"
  [ -n "$ed" ] || { command -v nano >/dev/null 2>&1 && ed=nano || ed=vi; }
  "$ed" "$ENV_FILE"
  tanya r "Terapkan perubahan (nyalakan ulang backend)? (Y/n)" "Y"
  case "$r" in n|N|tidak) ;; *) dc up -d kyora ;; esac
}

aksi() { # aksi FUNGSI → keluar dari mode dashboard, jalankan, lalu kembali
  printf '\033[?25h\033[2J\033[H'
  "$@"
  printf '\n'
  read -r -s -p "  Tekan Enter untuk kembali ke dashboard... " _ || true
  printf '\033[?25l\033[2J'
}

# ================================================================== utama ======
selesai() { printf '\033[?25h\033[0m\n'; }

hitung_lebar() {
  LEBAR="$(tput cols 2>/dev/null || echo 80)"
  [[ "$LEBAR" =~ ^[0-9]+$ ]] || LEBAR=80
  [ "$LEBAR" -gt 90 ] && LEBAR=90
  [ "$LEBAR" -lt 40 ] && LEBAR=40
  return 0
}

kumpulkan() {
  SIKLUS=$((SIKLUS+1))
  ambil_host
  ambil_service
  if [ "$SIKLUS" -eq 1 ] || [ $((SIKLUS % 2)) -eq 1 ]; then ambil_stat; fi
  ambil_health
  if [ "$SIKLUS" -eq 1 ] || [ $(((SIKLUS-1) % 5)) -eq 0 ]; then ambil_data; fi
}

dashboard() {
  local k=""
  trap selesai EXIT
  trap ':' INT                 # Ctrl+C hanya menghentikan log/aksi, bukan dashboard
  printf '\033[?25l\033[2J'
  while true; do
    hitung_lebar
    kumpulkan
    gambar
    if read -rsn1 -t "$INTERVAL" k; then
      case "$k" in
        q|Q) break ;;
        a|A) aksi ganti_alamat ;;
        r|R) aksi menu_restart ;;
        l|L) aksi menu_log ;;
        b|B) aksi menu_backup ;;
        d|D) aksi menu_impor_db ;;
        e|E) aksi menu_env ;;
        c|C) aksi menu_cek_dns ;;
      esac
      SIKLUS=0
    fi
  done
  printf '\033[2J\033[H'
}

siapkan_docker

if [ -n "$ALAMAT_CLI" ]; then
  baru="$(normalisasi_alamat "$ALAMAT_CLI")"
  case "$baru" in http://*|https://*) ;; *) echo "Alamat tidak valid: $ALAMAT_CLI" >&2; exit 1 ;; esac
  case "$baru" in https://*) cek_dns "${baru#https://}" ;; esac
  terapkan_alamat "$baru"
  exit $?
fi

if [ "$SEKALI" = "1" ] || [ ! -t 0 ] || [ ! -t 1 ]; then
  SEKALI=1
  hitung_lebar
  kumpulkan
  ambil_data
  gambar
  exit 0
fi

dashboard
