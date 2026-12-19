import { readFile, writeFile } from "node:fs/promises";

const accountId = process.env.CLOUDFLARE_ACCOUNT_ID;
const apiToken = process.env.CLOUDFLARE_API_TOKEN;
const databaseName = "netflix-db";

if (!accountId || !apiToken) {
  throw new Error("CLOUDFLARE_ACCOUNT_ID and CLOUDFLARE_API_TOKEN must be configured in GitHub Actions.");
}

const headers = {
  Authorization: `Bearer ${apiToken}`,
  "Content-Type": "application/json"
};

async function cloudflare(path, init = {}) {
  const response = await fetch(`https://api.cloudflare.com/client/v4${path}`, {
    ...init,
    headers: { ...headers, ...(init.headers ?? {}) }
  });
  const payload = await response.json();
  if (!response.ok || payload.success !== true) {
    const messages = Array.isArray(payload.errors)
      ? payload.errors.map((error) => error.message).join("; ")
      : "Cloudflare API request failed.";
    throw new Error(`Cloudflare API error: ${messages}`);
  }
  return payload.result;
}

const existing = await cloudflare(
  `/accounts/${accountId}/d1/database?name=${encodeURIComponent(databaseName)}`
);
let database = Array.isArray(existing)
  ? existing.find((item) => item.name === databaseName)
  : null;

if (!database) {
  database = await cloudflare(`/accounts/${accountId}/d1/database`, {
    method: "POST",
    body: JSON.stringify({ name: databaseName })
  });
}
if (!database?.uuid) throw new Error("Cloudflare did not return a D1 database ID.");

const configPath = new URL("../../../wrangler.jsonc", import.meta.url);
const config = JSON.parse(await readFile(configPath, "utf8"));
config.d1_databases = [{
  binding: "DB",
  database_name: databaseName,
  database_id: database.uuid,
  migrations_dir: "cloudflare/worker/migrations"
}];
config.vars = {
  BETTER_AUTH_URL: process.env.BETTER_AUTH_URL ?? "",
  GOOGLE_WEB_CLIENT_ID: process.env.GOOGLE_WEB_CLIENT_ID ?? "",
  GOOGLE_ANDROID_CLIENT_ID: process.env.GOOGLE_ANDROID_CLIENT_ID ?? "",
  ALLOWED_ORIGINS: process.env.ALLOWED_ORIGINS ?? ""
};
await writeFile(configPath, `${JSON.stringify(config, null, 2)}\n`, "utf8");

console.log(`D1 database ready: ${databaseName}`);
