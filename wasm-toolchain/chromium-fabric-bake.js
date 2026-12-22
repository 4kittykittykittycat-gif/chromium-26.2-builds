"use strict";
// Chromium Client: bake Fabric mods (fabric/mods/*.jar) into the game jar before TeaVM links it.
// The baker applies the mods' mixins and class tweakers ahead of time and generates the mod index
// the in-game Fabric stand-in (chromium.fabric.ChromiumFabric) reads at startup.
const childProcess = require("node:child_process");
const fs = require("node:fs");
const path = require("node:path");
const zlib = require("node:zlib");

// ---- shared vanilla-asset overrides -------------------------------------------------------
// The Fabric baker copies compat-layer resources (e.g. Shade & Saturation Slider's fog.glsl, the
// Chromium panorama) into game/src/main/resources, and that one tree is packed into assets.epk for
// EVERY preset. A build that does not bake a mod still gets whatever the last build left there, so
// overrides of assets/minecraft/** must be safe without their mod and must be refreshed before
// every bake (the vanilla preset is built first). This copies them from fabric/compat/*.jar.
function readZipEntries(file, filter) {
  const buf = fs.readFileSync(file);
  let eocd = -1;
  for (let i = buf.length - 22; i >= Math.max(0, buf.length - 65557); i--) {
    if (buf.readUInt32LE(i) === 0x06054b50) { eocd = i; break; }
  }
  if (eocd < 0) throw new Error(`not a zip file: ${file}`);
  const count = buf.readUInt16LE(eocd + 10);
  let p = buf.readUInt32LE(eocd + 16);
  const out = [];
  for (let n = 0; n < count; n++) {
    if (buf.readUInt32LE(p) !== 0x02014b50) throw new Error(`bad zip directory in ${file}`);
    const method = buf.readUInt16LE(p + 10);
    const csize = buf.readUInt32LE(p + 20);
    const nameLen = buf.readUInt16LE(p + 28), extraLen = buf.readUInt16LE(p + 30), commentLen = buf.readUInt16LE(p + 32);
    const local = buf.readUInt32LE(p + 42);
    const name = buf.toString("utf8", p + 46, p + 46 + nameLen);
    p += 46 + nameLen + extraLen + commentLen;
    if (name.endsWith("/") || !filter(name)) continue;
    const dataStart = local + 30 + buf.readUInt16LE(local + 26) + buf.readUInt16LE(local + 28);
    const raw = buf.subarray(dataStart, dataStart + csize);
    if (method === 0) out.push({ name, data: Buffer.from(raw) });
    else if (method === 8) out.push({ name, data: zlib.inflateRawSync(raw) });
    else throw new Error(`unsupported zip method ${method} for ${name} in ${file}`);
  }
  return out;
}

function syncSharedAssetOverrides(repo, label) {
  const compatDir = path.join(repo, "fabric", "compat");
  const resources = path.join(repo, "game", "src", "main", "resources");
  if (!fs.existsSync(compatDir) || !fs.existsSync(resources)) return;
  let updated = 0;
  for (const jar of fs.readdirSync(compatDir).filter(f => f.toLowerCase().endsWith(".jar")).sort()) {
    for (const { name, data } of readZipEntries(path.join(compatDir, jar), n => n.startsWith("assets/minecraft/"))) {
      const target = path.join(resources, ...name.split("/"));
      if (fs.existsSync(target) && fs.readFileSync(target).equals(data)) continue;
      fs.mkdirSync(path.dirname(target), { recursive: true });
      fs.writeFileSync(target, data);
      console.log(`[${label}] fabric: shared asset override ${name} (from ${jar})`);
      updated++;
    }
  }
  if (updated === 0) console.log(`[${label}] fabric: shared asset overrides up to date`);
}

// ---- Mod Menu icons ---------------------------------------------------------------------------
// Mods find their icon through the game's resource lookup, which only sees assets/**. Icons at a
// jar's root ("icon.png", "logo.png") would collide between mods and are not packed, so Mod Menu
// showed "?" for BetterF3, Cloth Config, Sodium, ... Copy each such icon to
// assets/chromium_icons/<mod id>.png; the Mod Menu compat layer looks there.
function modIconPath(meta) {
  const icon = meta && meta.icon;
  if (typeof icon === "string") return icon;
  if (icon && typeof icon === "object") {
    const sizes = Object.keys(icon).map(Number).filter(Number.isFinite).sort((a, b) => b - a);
    for (const size of sizes) if (typeof icon[String(size)] === "string") return icon[String(size)];
  }
  return null;
}

function syncModIcons(repo, modsDir, mods, label) {
  const resources = path.join(repo, "game", "src", "main", "resources");
  if (!fs.existsSync(resources)) return;
  let updated = 0;
  for (const jar of mods) {
    try {
      const file = path.join(modsDir, jar);
      const metaEntry = readZipEntries(file, n => n === "fabric.mod.json")[0];
      if (!metaEntry) continue;
      let meta;
      try { meta = JSON.parse(metaEntry.data.toString("utf8")); }
      catch (e) { meta = JSON.parse(metaEntry.data.toString("utf8").replace(/[\r\n\t]+/g, " ")); }
      const id = meta && typeof meta.id === "string" ? meta.id : null;
      let icon = modIconPath(meta);
      if (!id || !icon || !/^[a-z0-9_.-]+$/i.test(id)) continue;
      icon = icon.replace(/\\/g, "/").replace(/^\/+/, "");
      if (/^assets\/[^/]+\/.+/.test(icon)) continue; // namespaced assets are packed already
      const entry = readZipEntries(file, n => n === icon)[0];
      if (!entry) continue;
      const target = path.join(resources, "assets", "chromium_icons", `${id}.png`);
      if (fs.existsSync(target) && fs.readFileSync(target).equals(entry.data)) continue;
      fs.mkdirSync(path.dirname(target), { recursive: true });
      fs.writeFileSync(target, entry.data);
      console.log(`[${label}] fabric: Mod Menu icon for ${id} (${icon})`);
      updated++;
    } catch (e) {
      console.log(`[${label}] fabric: could not read the icon of ${jar}: ${e.message || e}`);
    }
  }
  if (updated === 0) console.log(`[${label}] fabric: Mod Menu icons up to date`);
}

function bakeIfModsPresent({ repo, programClasspath, label }) {
  syncSharedAssetOverrides(repo, label);
  const fabricDir = path.join(repo, "fabric");
  const modsDir = path.join(fabricDir, "mods");
  const mods = fs.existsSync(modsDir) ? fs.readdirSync(modsDir).filter(f => f.toLowerCase().endsWith(".jar")) : [];
  if (mods.length === 0) {
    console.log(`[${label}] fabric: no mods in fabric/mods, building vanilla Chromium Client`);
    return null;
  }
  syncModIcons(repo, modsDir, mods, label);
  const libDir = path.join(fabricDir, "lib");
  const bakerJar = path.join(fabricDir, "baker", "chromium-fabric-baker.jar");
  for (const required of [bakerJar, libDir]) {
    if (!fs.existsSync(required)) throw new Error(`Fabric baker is missing: ${required}`);
  }
  const libJars = fs.readdirSync(libDir).filter(f => f.endsWith(".jar")).map(f => path.join(libDir, f));
  const runtimeJars = libJars.filter(f => /sponge-mixin|mixinextras/.test(path.basename(f)));
  const gameJar = programClasspath.find(e => e.endsWith(path.join("game", "build", "libs", "game.jar")));
  if (!gameJar) throw new Error("Fabric bake: game.jar is not on the client classpath");

  const outDir = path.join(repo, "wasm-toolchain", "generated", "fabric");
  fs.mkdirSync(outDir, { recursive: true });
  const outJar = path.join(outDir, "baked-game.jar");
  const report = path.join(fabricDir, "bake-report.txt");
  // Bigger mod sets (full Fabric API + Sodium) need more than 3 GiB while Mixin applies everything.
  const args = ["-Xmx6g", "-cp", [bakerJar, ...libJars].join(path.delimiter), "chromium.fabric.Baker",
    "--game", gameJar, "--mods", modsDir, "--out", outJar, "--report", report,
    "--assets", path.join(repo, "game", "src", "main", "resources")];
  for (const entry of programClasspath) {
    if (entry !== gameJar && entry.endsWith(".jar") && fs.existsSync(entry)) args.push("--lib", entry);
  }
  for (const r of runtimeJars) args.push("--runtime", r);
  // Browser compatibility layers (fabric/compat/*.jar): replace parts of specific mods that need a desktop JVM.
  const compatDir = path.join(fabricDir, "compat");
  if (fs.existsSync(compatDir)) args.push("--compat", compatDir);
  console.log(`[${label}] fabric: baking ${mods.length} mod jar(s): ${mods.join(", ")}`);
  const result = childProcess.spawnSync("java", args, { cwd: repo, stdio: "inherit" });
  if (result.error) throw result.error;
  if (result.status !== 0) throw new Error(`Fabric baker failed (exit ${result.status}); see ${report}`);
  console.log(`[${label}] fabric: baked game jar ${outJar} (report: ${report})`);
  return { programClasspath: programClasspath.map(e => (e === gameJar ? outJar : e)) };
}

module.exports = { bakeIfModsPresent };
