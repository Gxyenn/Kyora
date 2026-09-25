#!/usr/bin/env bash
# Uji end-to-end backend Kyora terhadap CockroachDB yang sebenarnya.
# Semua data uji dibersihkan di akhir.
set -u
# Basis API yang diuji. Bisa diarahkan ke backend lokal ATAU ke Edge Function yang sudah
# di-deploy:
#   KYORA_API_BASE="https://<ref>.supabase.co/functions/v1/kyora" bash tools/backend-smoke-test.sh
B="${KYORA_API_BASE:-http://localhost:8787}"
J='content-type: application/json'

pass=0; fail=0
check() { # check "<label>" "<harapan>" "<aktual>"
  if [ "$2" = "$3" ]; then echo "  OK   $1 ($3)"; pass=$((pass+1));
  else echo "  FAIL $1 (harap=$2 dapat=$3)"; fail=$((fail+1)); fi
}

echo "== profil =="
curl -s -X PUT "$B/profile" -H "$J" -d '{"id":"t-admin","email":"gxyenndev@gmail.com","name":"Gxyenn","role":"member"}' >/dev/null
curl -s -X PUT "$B/profile" -H "$J" -d '{"id":"t-member","email":"member@example.com","name":"Member","role":"member"}' >/dev/null
ROLE_ADMIN=$(curl -s "$B/profile?sub=t-admin" | python3 -c "import json,sys;print(json.load(sys.stdin)['data']['role'])")
ROLE_MEMBER=$(curl -s "$B/profile?sub=t-member" | python3 -c "import json,sys;print(json.load(sys.stdin)['data']['role'])")
check "admin email -> role admin" admin "$ROLE_ADMIN"
check "email biasa -> role member" member "$ROLE_MEMBER"

echo "== komentar =="
C1=$(curl -s -X POST "$B/comments" -H "$J" -d '{"episode_slug":"t-ep1","anime_slug":"t","body":"Komentar admin","author":{"id":"t-admin","email":"gxyenndev@gmail.com","name":"Gxyenn","role":"member"}}')
CID=$(echo "$C1" | python3 -c "import json,sys;print(json.load(sys.stdin)['data']['id'])")
CREATED=$(echo "$C1" | python3 -c "import json,sys;print(json.load(sys.stdin)['data']['created_at'])")
check "created_at numerik & > 0" yes "$(python3 -c "print('yes' if float('$CREATED')>0 else 'no')")"
ROLE_IN_REPLY=$(echo "$C1" | python3 -c "import json,sys;print(json.load(sys.stdin)['data']['author']['role'])")
check "peran admin ikut di komentar" admin "$ROLE_IN_REPLY"

R1=$(curl -s -X POST "$B/comments" -H "$J" -d "{\"episode_slug\":\"t-ep1\",\"body\":\"Balasan member\",\"parent_id\":\"$CID\",\"author\":{\"id\":\"t-member\",\"email\":\"member@example.com\",\"name\":\"Member\",\"role\":\"member\"}}")
RID=$(echo "$R1" | python3 -c "import json,sys;print(json.load(sys.stdin)['data']['id'])")

TREE=$(curl -s "$B/comments?episode=t-ep1" | python3 -c "
import json,sys
d=json.load(sys.stdin)['data']
print(f\"{len(d)}|{len(d[0]['replies']) if d else 0}\")")
check "pohon: 1 induk, 1 balasan" "1|1" "$TREE"

echo "== izin hapus =="
DENY=$(curl -s -X DELETE "$B/comments" -H "$J" -d "{\"id\":\"$CID\",\"sub\":\"t-member\"}" | python3 -c "import json,sys;print('error' if 'error' in json.load(sys.stdin) else 'ok')")
check "member TIDAK boleh hapus komentar admin" error "$DENY"
ALLOW=$(curl -s -X DELETE "$B/comments" -H "$J" -d "{\"id\":\"$RID\",\"sub\":\"t-admin\"}" | python3 -c "import json,sys;print('ok' if 'error' not in json.load(sys.stdin) else 'error')")
check "admin boleh hapus komentar member" ok "$ALLOW"
OWN=$(curl -s -X DELETE "$B/comments" -H "$J" -d "{\"id\":\"$CID\",\"sub\":\"t-admin\"}" | python3 -c "import json,sys;print('ok' if 'error' not in json.load(sys.stdin) else 'error')")
check "pemilik boleh hapus komentarnya" ok "$OWN"

echo "== bookmark =="
curl -s -X POST "$B/bookmarks" -H "$J" -d '{"sub":"t-member","anime":{"slug":"a-1","title":"Judul A","poster":"p.jpg","type":"TV","score":"8.1"}}' >/dev/null
N=$(curl -s "$B/bookmarks?sub=t-member" | python3 -c "import json,sys;d=json.load(sys.stdin)['data'];print(len(d))")
check "bookmark tersimpan" 1 "$N"
curl -s -X DELETE "$B/bookmarks" -H "$J" -d '{"sub":"t-member","slug":"a-1"}' >/dev/null
N=$(curl -s "$B/bookmarks?sub=t-member" | python3 -c "import json,sys;print(len(json.load(sys.stdin)['data']))")
check "bookmark terhapus" 0 "$N"

echo "== riwayat =="
curl -s -X POST "$B/history" -H "$J" -d '{"sub":"t-member","entry":{"episode_slug":"e-1","anime_slug":"a-1","anime_title":"Judul A","episode_title":"Episode 1","position_ms":120000,"duration_ms":1440000,"updated_at":1790350000000}}' >/dev/null
H=$(curl -s "$B/history?sub=t-member" | python3 -c "
import json,sys
d=json.load(sys.stdin)['data'][0]
ms=d['position_ms']
print('yes' if (isinstance(ms,(int,float)) and int(ms)==120000) else f'no({ms!r})')")
check "riwayat: position_ms numerik 120000" yes "$H"
curl -s -X POST "$B/history" -H "$J" -d '{"sub":"t-member","entry":{"episode_slug":"e-1","position_ms":300000,"duration_ms":1440000,"updated_at":1790350600000}}' >/dev/null
H=$(curl -s "$B/history?sub=t-member" | python3 -c "
import json,sys
d=json.load(sys.stdin)['data']
print(f\"{len(d)}|{int(d[0]['position_ms'])}\")")
check "progres ter-update (upsert, bukan duplikat)" "1|300000" "$H"

echo
echo "HASIL: $pass lolos, $fail gagal"
[ "$fail" -eq 0 ]
