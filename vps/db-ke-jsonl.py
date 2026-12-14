#!/usr/bin/env python3
"""Ubah berkas SQLite (.db, mis. hasil "Export Database" di dasbor Turso) menjadi berkas
.jsonl yang dimengerti `turso-alat.ts impor`.

Format baris sama persis dengan keluaran `turso-alat.ts ekspor`:
    {"t":"info", ...}
    {"t":"skema","jenis":"table|index|...","nama":...,"sql":...}
    {"t":"kolom","tabel":...,"v":[nama kolom...]}
    {"t":"baris","tabel":...,"v":[{"type":"integer","value":"1"}, ...]}

Pemakaian:
    python3 db-ke-jsonl.py kyora.db keluaran.jsonl

Berkas sumber dibuka READ-ONLY (salinan sementara), tidak pernah diubah.
Hanya memakai pustaka standar Python 3.
"""
import base64
import json
import os
import shutil
import sqlite3
import sys
import tempfile
from datetime import datetime, timezone

MAGIC = b"SQLite format 3\x00"


def nilai(v):
    """Ubah nilai Python → nilai bertipe protokol Hrana (dipakai /v2/pipeline sqld)."""
    if v is None:
        return {"type": "null"}
    if isinstance(v, bool):
        return {"type": "integer", "value": "1" if v else "0"}
    if isinstance(v, int):
        return {"type": "integer", "value": str(v)}
    if isinstance(v, float):
        return {"type": "float", "value": v}
    if isinstance(v, (bytes, bytearray, memoryview)):
        return {"type": "blob", "base64": base64.b64encode(bytes(v)).decode("ascii").rstrip("=")}
    return {"type": "text", "value": str(v)}


def q(nama):
    return '"' + nama.replace('"', '""') + '"'


def main():
    if len(sys.argv) != 3:
        print("Pakai: db-ke-jsonl.py <berkas.db> <keluaran.jsonl>", file=sys.stderr)
        return 2
    sumber, tujuan = sys.argv[1], sys.argv[2]

    if not os.path.isfile(sumber):
        print(f"Berkas tidak ditemukan: {sumber}", file=sys.stderr)
        return 1
    with open(sumber, "rb") as f:
        if f.read(16) != MAGIC:
            print("Bukan berkas SQLite yang valid (header tidak cocok).", file=sys.stderr)
            return 1

    # Salin dulu supaya berkas asli tidak tersentuh (SQLite bisa membuat -wal/-journal di sebelahnya).
    tmp = tempfile.mkdtemp(prefix="kyora-db-")
    try:
        salinan = os.path.join(tmp, "sumber.db")
        shutil.copyfile(sumber, salinan)
        con = sqlite3.connect(salinan)
        con.text_factory = lambda b: b.decode("utf-8", "replace")
        cur = con.cursor()

        hasil = cur.execute("PRAGMA integrity_check").fetchone()
        if not hasil or hasil[0] != "ok":
            print(f"Pemeriksaan integritas gagal: {hasil}", file=sys.stderr)
            return 1

        skema = cur.execute(
            "SELECT type, name, sql FROM sqlite_master WHERE sql IS NOT NULL "
            "AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'libsql_%' "
            "ORDER BY CASE type WHEN 'table' THEN 0 ELSE 1 END, rowid"
        ).fetchall()
        tabel = [n for (j, n, _s) in skema if j == "table"]
        if not tabel:
            print("Berkas ini tidak berisi tabel.", file=sys.stderr)
            return 1

        total = 0
        sementara = tujuan + ".part"
        with open(sementara, "w", encoding="utf-8") as out:
            def tulis(o):
                out.write(json.dumps(o, ensure_ascii=False, separators=(",", ":")) + "\n")

            tulis({"t": "info", "waktu": datetime.now(timezone.utc).isoformat(), "sumber": "berkas-db"})
            for jenis, nama, sql in skema:
                tulis({"t": "skema", "jenis": jenis, "nama": nama, "sql": sql})
            for nama in tabel:
                kolom = [r[1] for r in cur.execute(f"PRAGMA table_info({q(nama)})")]
                tulis({"t": "kolom", "tabel": nama, "v": kolom})
                n = 0
                for baris in cur.execute(f"SELECT * FROM {q(nama)}"):
                    tulis({"t": "baris", "tabel": nama, "v": [nilai(c) for c in baris]})
                    n += 1
                print(f"  {nama}: {n} baris")
                total += n
        os.replace(sementara, tujuan)
        print(f"Konversi selesai: {len(tabel)} tabel, {total} baris → {tujuan}")
        return 0
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


if __name__ == "__main__":
    sys.exit(main())
