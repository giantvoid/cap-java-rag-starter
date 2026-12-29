import {
  cpSync,
  existsSync,
  mkdirSync,
  rmSync,
  symlinkSync,
  writeFileSync
} from "node:fs";
import { spawnSync } from "node:child_process";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const staticRoot = resolve(root, "srv/src/main/resources/static");
const feLibraries = [
  "sap.fe.core",
  "sap.fe.macros",
  "sap.fe.navigation",
  "sap.fe.placeholder",
  "sap.fe.templates",
  "sap.fe.test"
];
const sapui5FeLibraries = ["sap.fe.base", "sap.fe.controls"];

function run(command, args, cwd) {
  const result = spawnSync(command, args, { cwd, stdio: "inherit", shell: false });
  if (result.status !== 0) {
    throw new Error(`${command} ${args.join(" ")} failed in ${cwd}`);
  }
}

function ensureNodeModules() {
  if (!existsSync(resolve(root, "node_modules/@ui5/cli"))) {
    run("npm", ["ci"], root);
  }
}

/**
 * @sap/open.fe ships collection shims without OpenUI5 framework libraries.
 * sap.fe.base and sap.fe.controls are published as SAPUI5 packages.
 * Theme compilation needs OpenUI5 sap.ui.core and themelib_sap_horizon.
 */
function declareOpenFeFramework() {
  const yaml = (name) => `specVersion: "3.0"
type: library
metadata:
  name: ${name}
framework:
  name: OpenUI5
  version: "1.153.0"
  libraries:
    - name: sap.ui.core
    - name: sap.m
    - name: sap.f
    - name: sap.ui.layout
    - name: sap.uxap
    - name: sap.ui.mdc
    - name: sap.ui.fl
    - name: sap.ui.unified
    - name: sap.ui.table
    - name: themelib_sap_horizon
`;
  for (const name of feLibraries) {
    const dir = resolve(root, "node_modules/@sap/open.fe/packages", name);
    if (!existsSync(dir)) {
      throw new Error(`Missing ${name} in node_modules/@sap/open.fe`);
    }
    writeFileSync(resolve(dir, "ui5.yaml"), yaml(name));
  }
  for (const name of sapui5FeLibraries) {
    const source = resolve(root, "node_modules/@sapui5", name);
    if (!existsSync(source)) {
      throw new Error(`Missing ${name} in node_modules/@sapui5`);
    }
    // @sapui5 packages are treated as framework libraries, so their OpenUI5
    // theme dependencies are not applied. Vendor them as normal UI5 libraries.
    const vendorDir = resolve(root, "vendor", name);
    rmSync(vendorDir, { recursive: true, force: true });
    mkdirSync(resolve(root, "vendor"), { recursive: true });
    cpSync(source, vendorDir, { recursive: true });
    writeFileSync(resolve(vendorDir, "ui5.yaml"), yaml(name));
    writeFileSync(
      resolve(vendorDir, "package.json"),
      JSON.stringify(
        {
          name: `${name}.local`,
          version: "1.153.0",
          private: true
        },
        null,
        2
      )
    );
    const link = resolve(root, "node_modules", `${name}.local`);
    rmSync(link, { recursive: true, force: true });
    symlinkSync(vendorDir, link, "dir");
  }
}

function pruneRuntimeExtras(distDir) {
  rmSync(resolve(distDir, "test-resources"), { recursive: true, force: true });
  rmSync(resolve(distDir, "resources/sap/ui/core/support"), { recursive: true, force: true });
  rmSync(resolve(distDir, "resources/sap/fe/test"), { recursive: true, force: true });
}

function writeUi5Version(distDir, libraries) {
  const payload = {
    name: "openui5",
    version: "1.153.0",
    buildTimestamp: "20261229120000",
    libraries: libraries.map((name) => ({ name, version: "1.153.0" }))
  };
  writeFileSync(
    resolve(distDir, "resources/sap-ui-version.json"),
    JSON.stringify(payload, null, 2)
  );
}

function buildApp(name) {
  const appDir = resolve(root, "app", name);
  const link = resolve(appDir, "node_modules");
  if (!existsSync(link)) {
    symlinkSync(resolve(root, "node_modules"), link, "dir");
  }
  const args = ["ui5", "build", "--all", "--clean-dest"];
  if (name === "admin") {
    args.push("--exclude-dependency", "sap.fe.test");
  }
  run("npx", args, appDir);
  pruneRuntimeExtras(resolve(appDir, "dist"));
  if (name === "admin") {
    writeUi5Version(resolve(appDir, "dist"), [
      "sap.ui.core",
      "sap.m",
      "sap.f",
      "sap.ui.layout",
      "sap.uxap",
      "sap.ui.mdc",
      "sap.ui.fl",
      "sap.ui.unified",
      "sap.ui.table",
      "sap.fe.base",
      "sap.fe.controls",
      "sap.fe.core",
      "sap.fe.macros",
      "sap.fe.navigation",
      "sap.fe.placeholder",
      "sap.fe.templates",
      "themelib_sap_horizon"
    ]);
  } else {
    writeUi5Version(resolve(appDir, "dist"), [
      "sap.ui.core",
      "sap.m",
      "sap.ui.layout",
      "sap.ui.unified",
      "themelib_sap_horizon"
    ]);
  }
}

ensureNodeModules();
declareOpenFeFramework();

rmSync(staticRoot, { recursive: true, force: true });
mkdirSync(staticRoot, { recursive: true });

buildApp("admin");
buildApp("chat");

cpSync(resolve(root, "app/index.html"), resolve(staticRoot, "index.html"));
cpSync(resolve(root, "app/admin/dist"), resolve(staticRoot, "admin"), { recursive: true });
cpSync(resolve(root, "app/chat/dist"), resolve(staticRoot, "chat"), { recursive: true });

run("node", [resolve(root, "scripts/check-ui-no-cdn.mjs")], root);
