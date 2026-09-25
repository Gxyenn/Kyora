/**
 * Jalankan `schema.sql` ke CockroachDB.
 *
 *   node scripts/migrate.mjs
 *
 * DATABASE_URL diambil dari `backend/.env` (atau dari environment kalau sudah disetel),
 * jadi connection string tidak pernah perlu ditempel ke command line.
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { Client } from "pg";

const here = path.dirname(fileURLToPath(import.meta.url));
const backendDir = path.resolve(here, "..");

/** Parser .env sederhana — cukup untuk berkas tanpa kutip bertingkat. */
function loadEnvFile(file) {
  if (!fs.existsSync(file)) return {};
  const out = {};
  for (const raw of fs.readFileSync(file, "utf8").split("\n")) {
    const line = raw.trim();
    if (!line || line.startsWith("#")) continue;
    const eq = line.indexOf("=");
    if (eq < 0) continue;
    out[line.slice(0, eq).trim()] = line.slice(eq + 1).trim();
  }
  return out;
}

const env = { ...loadEnvFile(path.join(backendDir, ".env")), ...process.env };
const url = env.DATABASE_URL;
if (!url) {
  console.error("DATABASE_URL kosong. Isi backend/.env dulu (lihat .env.example).");
  process.exit(1);
}

// CockroachDB Cloud memakai TLS. `sslmode=verify-full` di connection string membuat driver
// menuntut berkas CA; kita biarkan driver memakai TLS tanpa memverifikasi CA (tetap terenkripsi)
// supaya cukup satu connection string.
const cleanUrl = url.replace(/([?&])sslmode=[^&]*/g, "$1").replace(/[?&]$/, "");

const sqlPath = path.join(backendDir, "schema.sql");
const rawSql = fs.readFileSync(sqlPath, "utf8");

// Buang baris komentar, lalu pecah per pernyataan.
const statements = rawSql
  .split("\n")
  .filter((l) => !l.trim().startsWith("--"))
  .join("\n")
  .split(";")
  .map((s) => s.trim())
  .filter(Boolean);

const client = new Client({ connectionString: cleanUrl, ssl: { rejectUnauthorized: false } });

try {
  await client.connect();
  const who = await client.query("SELECT current_database() AS db, version() AS v");
  console.log("Terhubung ke database:", who.rows[0].db);
  console.log("Server:", String(who.rows[0].v).split(" ").slice(0, 3).join(" "));

  let ok = 0;
  for (const stmt of statements) {
    await client.query(stmt);
    ok++;
  }
  console.log(`Selesai: ${ok} pernyataan dijalankan.`);

  const tables = await client.query(
    `SELECT table_name FROM information_schema.tables
      WHERE table_schema = 'public' ORDER BY table_name`,
  );
  console.log("Tabel di database:", tables.rows.map((r) => r.table_name).join(", ") || "(kosong)");
} catch (err) {
  console.error("GAGAL:", err.message);
  process.exitCode = 1;
} finally {
  await client.end().catch(() => {});
}
