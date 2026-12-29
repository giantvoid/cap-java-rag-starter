import { readdirSync, readFileSync, statSync } from "node:fs";
import { extname, join, relative, resolve } from "node:path";

const roots = [
  resolve("srv/src/main/resources/static"),
  resolve("app/admin/dist"),
  resolve("app/chat/dist")
].filter((path) => {
  try {
    return statSync(path).isDirectory() || path.endsWith("static");
  } catch {
    return false;
  }
});

const allowedHosts = new Set(["www.w3.org", "schemas.microsoft.com"]);
const loadPattern =
  /(?:src|href)\s*=\s*["'](https?:\/\/[^"']+)["']|url\(\s*["']?(https?:\/\/[^"')]+)["']?\s*\)/gi;
const cdnHosts = /ui5\.sap\.com|sapui5\.hana\.ondemand\.com|cdn\.|unpkg\.com|jsdelivr\.net/i;

const findings = [];

function walk(dir) {
  for (const entry of readdirSync(dir)) {
    const path = join(dir, entry);
    const stats = statSync(path);
    if (stats.isDirectory()) {
      walk(path);
      continue;
    }
    inspect(path);
  }
}

function inspect(path) {
  const ext = extname(path).toLowerCase();
  if (![".html", ".js", ".css", ".json", ".xml"].includes(ext)) {
    return;
  }
  const text = readFileSync(path, "utf8");
  const inLibrary = path.includes(`${join("resources")}/`) || path.includes("/resources/");
  if (cdnHosts.test(text) && (!inLibrary || ext === ".html")) {
    findings.push(`${relative(".", path)} mentions a CDN host`);
  }
  if (inLibrary && ext !== ".css" && ext !== ".html") {
    return;
  }
  for (const match of text.matchAll(loadPattern)) {
    const url = match[1] || match[2];
    try {
      const host = new URL(url).hostname;
      if (!allowedHosts.has(host)) {
        findings.push(`${relative(".", path)} loads ${url}`);
      }
    } catch {
      findings.push(`${relative(".", path)} has an invalid URL ${url}`);
    }
  }
}

if (roots.length === 0) {
  console.error("No built UI output found. Run npm run build:ui first.");
  process.exit(1);
}

for (const root of roots) {
  try {
    if (statSync(root).isDirectory()) {
      walk(root);
    }
  } catch {
    // Optional dist folders are created by the UI build.
  }
}

if (findings.length > 0) {
  console.error("External UI resources found:");
  for (const finding of findings) {
    console.error(" - " + finding);
  }
  process.exit(1);
}

console.log("UI resource check passed: no external http(s) loads.");
