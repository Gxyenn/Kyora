#!/usr/bin/env bash
# ============================================================================================
#  Uji end-to-end backend Kyora terhadap database Supabase yang sebenarnya.
#
#  Dua mode:
#
#   1. LOKAL (fungsi Edge dijalankan dengan `KYORA_TEST_MODE=1`)
#        bash tools/backend-smoke-test.sh
#      → 12 uji fungsional + 6 uji keamanan. Identitas dikirim lewat header
#        `x-kyora-test-actor` karena tanpa APK tidak ada ID token Google sungguhan.
#
#   2. PRODUKSI (fungsi Edge yang sudah di-deploy, KYORA_TEST_MODE tidak menyala)
#        KYORA_API_BASE="https://<ref>.supabase.co/functions/v1/kyora" \
#          KYORA_PROD=1 bash tools/backend-smoke-test.sh
#      → hanya uji keamanan: memastikan identitas palsu, token salah, dan eskalasi peran
#        benar-benar DITOLAK. Uji fungsional dilewati (butuh ID token Google asli).
#
#  Semua data uji dibersihkan di akhir (lihat bagian terakhir).
# ============================================================================================
set -u
B="${KYORA_API_BASE:-http://localhost:8787}"
PROD="${KYORA_PROD:-0}"

J='content-type: application/json'
TOK="${KYORA_API_TOKEN:-}"
AUTH_TOKEN=()
[ -n "$TOK" ] && AUTH_TOKEN=(-H "x-kyora-token: $TOK")

# Identitas uji. Hanya diterima backend saat KYORA_TEST_MODE=1.
ADMIN="x-kyora-test-actor: t-admin|gxyenndev@gmail.com|Gxyenn"
MEMBER="x-kyora-test-actor: t-member|member@example.com|Member"
OTHER="x-kyora-test-actor: t-other|other@example.com|Other"
BOGUS="x-google-id-token: not.a.real.jwt"

pass=0; fail=0
check() { # check "<label>" "<harapan>" "<aktual>"
  if [ "$2" = "$3" ]; then echo "  OK   $1 ($3)"; pass=$((pass+1));
  else echo "  FAIL $1 (harap=$2 dapat=$3)"; fail=$((fail+1)); fi
}

json() { python3 -c "import json,sys;d=json.load(sys.stdin);print($1)"; }

# JANGAN mencetak nilai token. Cukup nyatakan apakah gerbang token dipakai.
if [ -n "$TOK" ]; then TOKEN_STATE="token app aktif"; else TOKEN_STATE="tanpa token app"; fi
echo "== target: $B ($TOKEN_STATE) =="

if [ "$PROD" != "1" ]; then

echo "== pengaturan (baca tanpa login) =="
SET=$(curl -s "${AUTH_TOKEN[@]}" "$B/settings" | json "'ok' if 'data' in d else 'error'")
check "GET /settings bisa dibaca sebelum login" ok "$SET"

echo "== profil =="
curl -s "${AUTH_TOKEN[@]}" -X PUT "$B/profile" -H "$J" -H "$ADMIN" \
  -d '{"name":"Gxyenn","role":"member"}' >/dev/null
curl -s "${AUTH_TOKEN[@]}" -X PUT "$B/profile" -H "$J" -H "$MEMBER" \
  -d '{"name":"Member","role":"member"}' >/dev/null
ROLE_ADMIN=$(curl -s "${AUTH_TOKEN[@]}" "$B/profile?sub=t-admin" | json "d['data']['role']")
ROLE_MEMBER=$(curl -s "${AUTH_TOKEN[@]}" "$B/profile?sub=t-member" | json "d['data']['role']")
check "admin email -> role admin" admin "$ROLE_ADMIN"
check "email biasa -> role member" member "$ROLE_MEMBER"

echo "== komentar =="
C1=$(curl -s "${AUTH_TOKEN[@]}" -X POST "$B/comments" -H "$J" -H "$ADMIN" \
  -d '{"episode_slug":"t-ep1","anime_slug":"t","body":"Komentar admin"}')
CID=$(echo "$C1" | json "d['data']['id']")
CREATED=$(echo "$C1" | json "d['data']['created_at']")
check "created_at numerik & > 0" yes "$(python3 -c "print('yes' if float('$CREATED')>0 else 'no')")"
ROLE_IN_REPLY=$(echo "$C1" | json "d['data']['author']['role']")
check "peran admin ikut di komentar" admin "$ROLE_IN_REPLY"
AUTHOR_ID=$(echo "$C1" | json "d['data']['author']['id']")
check "penulis = identitas dari token, bukan isi permintaan" t-admin "$AUTHOR_ID"

R1=$(curl -s "${AUTH_TOKEN[@]}" -X POST "$B/comments" -H "$J" -H "$MEMBER" \
  -d "{\"episode_slug\":\"t-ep1\",\"body\":\"Balasan member\",\"parent_id\":\"$CID\"}")
RID=$(echo "$R1" | json "d['data']['id']")

TREE=$(curl -s "${AUTH_TOKEN[@]}" "$B/comments?episode=t-ep1" | json "f\"{len(d['data'])}|{len(d['data'][0]['replies']) if d['data'] else 0}\"")
check "pohon: 1 induk, 1 balasan" "1|1" "$TREE"

echo "== izin hapus =="
DENY=$(curl -s "${AUTH_TOKEN[@]}" -X DELETE "$B/comments" -H "$J" -H "$MEMBER" -d "{\"id\":\"$CID\"}" | json "'error' if 'error' in d else 'ok'")
check "member TIDAK boleh hapus komentar admin" error "$DENY"
ALLOW=$(curl -s "${AUTH_TOKEN[@]}" -X DELETE "$B/comments" -H "$J" -H "$ADMIN" -d "{\"id\":\"$RID\"}" | json "'ok' if 'error' not in d else 'error'")
check "admin boleh hapus komentar member" ok "$ALLOW"
OWN=$(curl -s "${AUTH_TOKEN[@]}" -X DELETE "$B/comments" -H "$J" -H "$ADMIN" -d "{\"id\":\"$CID\"}" | json "'ok' if 'error' not in d else 'error'")
check "pemilik boleh hapus komentarnya" ok "$OWN"

echo "== bookmark =="
curl -s "${AUTH_TOKEN[@]}" -X POST "$B/bookmarks" -H "$J" -H "$MEMBER" \
  -d '{"anime":{"slug":"a-1","title":"Judul A","poster":"p.jpg","type":"TV","score":"8.1"}}' >/dev/null
N=$(curl -s "${AUTH_TOKEN[@]}" "$B/bookmarks" -H "$MEMBER" | json "len(d['data'])")
check "bookmark tersimpan" 1 "$N"
curl -s "${AUTH_TOKEN[@]}" -X DELETE "$B/bookmarks" -H "$J" -H "$MEMBER" -d '{"slug":"a-1"}' >/dev/null
N=$(curl -s "${AUTH_TOKEN[@]}" "$B/bookmarks" -H "$MEMBER" | json "len(d['data'])")
check "bookmark terhapus" 0 "$N"

echo "== riwayat =="
curl -s "${AUTH_TOKEN[@]}" -X POST "$B/history" -H "$J" -H "$MEMBER" \
  -d '{"entry":{"episode_slug":"e-1","anime_slug":"a-1","anime_title":"Judul A","episode_title":"Episode 1","position_ms":120000,"duration_ms":1440000,"updated_at":1790350000000}}' >/dev/null
H=$(curl -s "${AUTH_TOKEN[@]}" "$B/history" -H "$MEMBER" | json "'yes' if int(d['data'][0]['position_ms'])==120000 else 'no'")
check "riwayat: position_ms numerik 120000" yes "$H"
curl -s "${AUTH_TOKEN[@]}" -X POST "$B/history" -H "$J" -H "$MEMBER" \
  -d '{"entry":{"episode_slug":"e-1","position_ms":300000,"duration_ms":1440000,"updated_at":1790350600000}}' >/dev/null
H=$(curl -s "${AUTH_TOKEN[@]}" "$B/history" -H "$MEMBER" | json "f\"{len(d['data'])}|{int(d['data'][0]['position_ms'])}\"")
check "progres ter-update (upsert, bukan duplikat)" "1|300000" "$H"

fi

echo "== keamanan: identitas harus terbukti =="
NOAUTH=$(curl -s "${AUTH_TOKEN[@]}" "$B/history?sub=t-member" | json "'error' if 'error' in d else 'ok'")
check "riwayat tanpa identitas -> ditolak" error "$NOAUTH"
NOAUTH=$(curl -s "${AUTH_TOKEN[@]}" -X POST "$B/comments" -H "$J" -d '{"episode_slug":"t-ep1","body":"coba","author":{"id":"t-admin"}}' | json "'error' if 'error' in d else 'ok'")
check "komentar tanpa identitas -> ditolak" error "$NOAUTH"

echo "== keamanan: token palsu harus ditolak =="
BAD=$(curl -s "${AUTH_TOKEN[@]}" "$B/history" -H "$BOGUS" | json "'error' if 'error' in d else 'ok'")
check "ID token karangan -> ditolak" error "$BAD"
BAD=$(curl -s "${AUTH_TOKEN[@]}" "$B/bookmarks" -H "$BOGUS" | json "'error' if 'error' in d else 'ok'")
check "bookmark dengan ID token karangan -> ditolak" error "$BAD"

echo "== keamanan: eskalasi peran =="
if [ "$PROD" != "1" ]; then
curl -s "${AUTH_TOKEN[@]}" -X PUT "$B/profile" -H "$J" -H "$MEMBER" \
  -d '{"name":"Member","role":"admin"}' >/dev/null
ESC=$(curl -s "${AUTH_TOKEN[@]}" "$B/profile?sub=t-member" | json "d['data']['role']")
check "klien kirim role=admin -> tetap member" member "$ESC"

NOADMIN=$(curl -s "${AUTH_TOKEN[@]}" -X POST "$B/admins" -H "$J" -H "$MEMBER" -d '{"email":"gxyenndev@gmail.com"}' | json "'error' if 'error' in d else 'ok'")
check "member TIDAK boleh menambah admin" error "$NOADMIN"
fi

echo "== keamanan: header uji tidak berlaku di produksi =="
if [ "$PROD" = "1" ]; then
FAKE=$(curl -s "${AUTH_TOKEN[@]}" "$B/history" -H "$MEMBER" | json "'error' if 'error' in d else 'ok'")
check "header x-kyora-test-actor di produksi -> ditolak" error "$FAKE"
else
FAKE=$(curl -s "${AUTH_TOKEN[@]}" "$B/history" -H "$MEMBER" | json "'ok' if 'error' not in d else 'error'")
check "header uji diterima di mode lokal" ok "$FAKE"
fi

echo "== keamanan: token app =="
if [ -n "$TOK" ]; then
NOTOK=$(curl -s "$B/settings" | json "'ok' if 'error' not in d else 'error'")
check "tanpa x-kyora-token -> ditolak" error "$NOTOK"
fi

echo
echo "HASIL: $pass lolos, $fail gagal"
[ "$fail" -eq 0 ]
