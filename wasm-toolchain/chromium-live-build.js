// Chromium Client: Live Mods (owner-only beta). Only runs when CHROMIUM_LIVE=1 (bat 116's test copy).
// 1) before the bake: leaves the test mods (CHROMIUM_LIVE_SKIP) out, so they can be loaded live instead
// 2) after the bake: compiles the live-mod code, runs LiveBuild (hook points + bridge), compiles the in-game
//    screen, and swaps the game jar on the TeaVM class path for the one with hook points.
"use strict";
const fs = require("fs");
const path = require("path");
const childProcess = require("child_process");

function enabled() {
  return process.env.CHROMIUM_LIVE === "1";
}

function log(label, msg) {
  console.log(`[${label}] live mods: ${msg}`);
}

function javaBin(name) {
  if (process.env.CHROMIUM_LIVE_JDK) return path.join(process.env.CHROMIUM_LIVE_JDK, "bin", name);
  if (process.env.JAVA_HOME) {
    const p = path.join(process.env.JAVA_HOME, "bin", name + (process.platform === "win32" ? ".exe" : ""));
    if (fs.existsSync(p)) return p;
  }
  return name;
}

function run(label, exe, args, what) {
  // long class paths go through an @argfile so Windows' command-line limit is never hit
  const argDir = path.join(liveOut(), "args");
  fs.mkdirSync(argDir, { recursive: true });
  const argFile = path.join(argDir, `${what.replace(/[^a-z0-9]+/gi, "-")}.txt`);
  fs.writeFileSync(argFile, args.map(a => `"${String(a).replace(/\\/g, "\\\\").replace(/"/g, '\\"')}"`).join("\n") + "\n");
  log(label, what + "...");
  const r = childProcess.spawnSync(exe, ["@" + argFile], { stdio: "inherit" });
  if (r.error) throw new Error(`live mods: ${what} could not start ${exe}: ${r.error.message}`);
  if (r.status !== 0) throw new Error(`live mods: ${what} failed (exit ${r.status})`);
}

let outDirCache = null;
function liveOut() {
  return outDirCache;
}

function javaFiles(dir) {
  const out = [];
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) out.push(...javaFiles(p));
    else if (e.name.endsWith(".java")) out.push(p);
  }
  return out;
}

function prefixes() {
  return (process.env.CHROMIUM_LIVE_SKIP || "").split(",").map(s => s.trim()).filter(Boolean);
}

/** Heavy mods left out of the test copy completely (no hook points either), so the build fits in memory. */
function dropped() {
  return (process.env.CHROMIUM_LIVE_DROP || "").split(",").map(s => s.trim()).filter(Boolean);
}

/** Custom build (CHROMIUM_LIVE_KEEP): only these stay baked; every other mod can be loaded live instead. */
function kept() {
  return (process.env.CHROMIUM_LIVE_KEEP || "").split(",").map(s => s.trim()).filter(Boolean);
}

function matches(list, f) {
  const lower = f.toLowerCase();
  return list.some(p => lower.startsWith(p.toLowerCase()));
}

/** Before the bake: move the test mods out of fabric/mods (Build Presets puts fabric/mods back after). */
function beforeBake({ repo, label }) {
  if (!enabled()) return;
  const modsDir = path.join(repo, "fabric", "mods");
  const keep = path.join(repo, "wasm-toolchain", "generated", "live", "test-mods");
  fs.rmSync(keep, { recursive: true, force: true }); // only this run's mods
  fs.mkdirSync(keep, { recursive: true });
  if (!fs.existsSync(modsDir)) return;
  const skip = prefixes();
  const drop = dropped();
  let n = 0, d = 0;
  const keepOnly = kept();
  for (const f of fs.readdirSync(modsDir)) {
    if (!f.toLowerCase().endsWith(".jar")) continue;
    const lower = f.toLowerCase();
    const live = keepOnly.length ? !matches(keepOnly, f) && !matches(drop, f) : skip.some(p => lower.startsWith(p.toLowerCase()));
    if (live) {
      fs.copyFileSync(path.join(modsDir, f), path.join(keep, f));
      fs.unlinkSync(path.join(modsDir, f));
      n++;
    } else if (drop.some(p => lower.startsWith(p.toLowerCase()))) {
      fs.unlinkSync(path.join(modsDir, f)); // still in fabric/mod-library; Build Presets refills fabric/mods next time
      d++;
    }
  }
  log(label, `left ${n} test mod(s) out of the bake (copies in ${keep})` + (d ? `, and ${d} heavy mod(s) out of this test copy to save memory` : ""));
}

/** After the bake: returns the new TeaVM program class path. */
function afterBake({ repo, programClasspath, toolClasspath, label }) {
  if (!enabled()) return programClasspath;
  const src = process.env.CHROMIUM_LIVE_DIR;
  if (!src || !fs.existsSync(path.join(src, "src", "chromium", "live", "Interp.java"))) {
    throw new Error("live mods: CHROMIUM_LIVE_DIR doesn't point at the live mods folder");
  }
  const out = path.join(repo, "wasm-toolchain", "generated", "live");
  outDirCache = out;
  for (const d of ["core", "glue"]) fs.rmSync(path.join(out, d), { recursive: true, force: true });
  fs.mkdirSync(path.join(out, "core"), { recursive: true });
  fs.mkdirSync(path.join(out, "glue"), { recursive: true });

  const lib = path.join(repo, "fabric", "lib");
  const libJars = fs.readdirSync(lib).filter(f => f.endsWith(".jar")).map(f => path.join(lib, f));
  const asm = name => {
    const j = libJars.find(f => new RegExp(`^${name}-\\d`).test(path.basename(f)));
    if (!j) throw new Error(`live mods: ${name} jar is missing from fabric/lib`);
    return j;
  };
  const asmJars = [asm("asm"), asm("asm-tree"), asm("asm-analysis"), asm("asm-commons")];
  const gson = libJars.find(f => /^gson-/.test(path.basename(f)));
  const gameJar = programClasspath.find(e => /baked-game\.jar$/.test(e)) ||
    programClasspath.find(e => e.endsWith(path.join("game", "build", "libs", "game.jar")));
  if (!gameJar) throw new Error("live mods: the game jar isn't on the class path");
  const others = programClasspath.filter(e => e !== gameJar && e.endsWith(".jar") && fs.existsSync(e));
  // what LiveBuild reads as "the game": not TeaVM's own compiler/library jars
  const gameLibs = others.filter(e => !/^teavm-|classlib-override|fiber-override/.test(path.basename(e)));
  const sep = path.delimiter;

  // 1) the interpreter + LiveBuild
  run(label, javaBin("javac"), ["-nowarn", "-encoding", "UTF-8", "-proc:none", "-d", path.join(out, "core"),
    "-cp", [...asmJars, gson, gameJar, ...others].filter(Boolean).join(sep),
    ...javaFiles(path.join(src, "src", "chromium", "live"))], "compiling the live-mod code");

  // Only mods that are NOT baked into this build can be loaded live, so only they get hook points and
  // bridge entries (all 69 made the build ~10x bigger and TeaVM's analysis never finished).
  const bakedNames = new Set(fs.existsSync(path.join(repo, "fabric", "mods")) ? fs.readdirSync(path.join(repo, "fabric", "mods")).map(f => f.toLowerCase()) : []);
  const libDir = path.join(repo, "fabric", "mod-library");
  // with CHROMIUM_LIVE_SKIP set (the test copy), just the mods it left out; Sodium/Iris/Shine never run live anyway
  // with CHROMIUM_LIVE_KEEP (the Custom build): every library mod that isn't baked, minus the ones that can't run live
  const only = kept().length ? [] : prefixes().map(p => p.toLowerCase());
  const takenOut = path.join(repo, "wasm-toolchain", "generated", "live", "test-mods");
  // a mod-test build (CHROMIUM_LIVE_EXTRA_LIST): hook points for exactly the mods in that list, nothing else
  const extraList = process.env.CHROMIUM_LIVE_EXTRA_LIST;
  if (extraList) {
    const root = process.env.CHROMIUM_LIVE_EXTRA_ROOT || path.dirname(extraList);
    for (const f of fs.readdirSync(takenOut)) fs.rmSync(path.join(takenOut, f), { force: true });
    let n = 0;
    for (const line of fs.readFileSync(extraList, "utf8").split(/\r?\n/)) {
      const rel = line.trim();
      if (!rel) continue;
      const from = path.isAbsolute(rel) ? rel : path.join(root, rel);
      if (!fs.existsSync(from)) { log(label, `mod-test list: missing ${from}`); continue; }
      fs.copyFileSync(from, path.join(takenOut, path.basename(from)));
      n++;
    }
    log(label, `mod-test build: ${n} mod(s) from ${extraList}`);
  } else if (kept().length) {
    // the Custom build: also every mod in the mod library the preset didn't pick (all of them can be loaded live)
    const have = new Set(fs.readdirSync(takenOut).map(f => f.toLowerCase()));
    for (const f of fs.readdirSync(libDir)) {
      if (!f.toLowerCase().endsWith(".jar") || have.has(f.toLowerCase()) || bakedNames.has(f.toLowerCase())) continue;
      if (matches(kept(), f) || matches(dropped(), f)) continue;
      fs.copyFileSync(path.join(libDir, f), path.join(takenOut, f));
    }
  }
  const liveMods = kept().length
    ? fs.readdirSync(takenOut).filter(f => f.toLowerCase().endsWith(".jar") && !matches(dropped(), f)).map(f => path.join(takenOut, f))
    : fs.readdirSync(libDir).filter(f => f.toLowerCase().endsWith(".jar") && !bakedNames.has(f.toLowerCase())
    && !matches(dropped(), f)
    && (only.length === 0 || only.some(p => f.toLowerCase().startsWith(p)))).map(f => path.join(libDir, f));
  // the general build (CHROMIUM_LIVE_GENERAL = a folder with points.txt, generic.txt, members.txt from the planner):
  // hook points for hundreds of mods and a bridge picked by how many mods use each member, so mods the build was
  // never made for can load; the mods above (if any) are included whole on top
  const general = process.env.CHROMIUM_LIVE_GENERAL;
  const generalArgs = [];
  if (general) {
    for (const [opt, f] of [["--point-mods", "points.txt"], ["--generic-methods", "generic.txt"], ["--bridge-members", "members.txt"]]) {
      const p = path.join(general, f);
      if (fs.existsSync(p)) generalArgs.push(opt, p);
      else log(label, `general build: ${p} is missing (skipped)`);
    }
    log(label, `general build from ${general}`);
  }
  if (liveMods.length === 0 && !general) throw new Error("live mods: every library mod is baked into this build, so there's nothing to load live");
  log(label, `hook points for ${liveMods.length} mod(s) not baked into this build: ${liveMods.map(f => path.basename(f)).join(", ")}`);

  // 2) hook points + bridge, checked against TeaVM's Java library
  // TeaVM's Java library: Chromium's overrides first (they win), then TeaVM's own; it may sit on either class path
  const all = [...programClasspath, ...(toolClasspath || [])].filter(f => f.endsWith(".jar") && fs.existsSync(f));
  const pick = re => [...new Set(all.filter(f => re.test(path.basename(f))))];
  const teavmJars = [...pick(/classlib-override|fiber-override/), ...pick(/^teavm-classlib/), ...pick(/teavm-compat|platform-teavm/)];
  if (!teavmJars.some(f => /teavm-classlib/.test(path.basename(f)))) throw new Error("live mods: TeaVM's class library jar wasn't found on the tool class path");
  const genJar = path.join(out, "live-gen.jar");
  const liveGame = path.join(out, "live-game.jar");
  run(label, javaBin("java"), ["-Xmx8g", "-cp", [path.join(out, "core"), ...asmJars, gson].join(sep),
    "chromium.live.build.LiveBuild", genJar, "--merge", gameJar, liveGame,
    "--teavm", ...teavmJars,
    "--game", gameJar, ...gameLibs,
    ...generalArgs,
    "--mods", ...liveMods], "adding hook points (LiveBuild)");

  // pre-check: everything the generated code uses from Java's library must exist in TeaVM's exactly (130 and 131
  // failed at the very end of the browser build on that); stops here in a minute instead of 40 minutes later
  run(label, javaBin("java"), ["-Xmx4g", "-cp", [path.join(out, "core"), ...asmJars, gson].join(sep),
    "chromium.live.build.VerifyTeaVM", "--teavm", ...teavmJars, "--game", liveGame, "--check", genJar], "checking the hook code against the browser's Java library");

  // anything the link check found goes into build.log, so a TeaVM failure is easy to trace
  let linkProblems = 0;
  try {
    const rep = fs.readFileSync(path.join(out, "live-gen-report.txt"), "utf8");
    const m = rep.split("== LINK PROBLEMS (would stop TeaVM)")[1];
    const lines = m ? m.split("\n==")[0].split("\n").filter(l => l.trim()) : [];
    if (lines.length) {
      log(label, `link check found ${lines.length} reference(s) that may not exist:`);
      for (const l of lines.slice(0, 40)) console.log("    " + l);
      // the browser build would stop on these 35+ minutes from now: stop here instead
      // only methods/fields of our own accessors are sure to be called (a missing class can sit in dead code, as in 135)
      linkProblems = lines.filter(l => /^\s*(method|field) \S*\.live\$acc\$/.test(l)).length;
    } else log(label, "link check: everything the new code uses exists");
  } catch (e) { /* report is optional */ }
  if (linkProblems) throw new Error(`live mods: ${linkProblems} missing reference(s) - the browser build would fail on them (see live-gen-report.txt)`);

  // 3) the in-game screen and loader
  run(label, javaBin("javac"), ["-nowarn", "-encoding", "UTF-8", "-proc:none", "-d", path.join(out, "glue"),
    "-cp", [genJar, path.join(out, "core"), ...asmJars, gameJar, ...others].join(sep),
    ...javaFiles(path.join(src, "src-game"))], "compiling the Live Mods screen");

  // 4) one jar for the interpreter + screen (build-time code left out)
  const coreJar = path.join(out, "live-core.jar");
  // ASM goes inside the jar under its own name (chromium/live/asm): the game build already has a cut-down ASM
  // copy, and TeaVM would take that one first
  run(label, javaBin("java"), ["-cp", [path.join(out, "core"), ...asmJars].join(sep), "chromium.live.build.LiveBuild",
    "--pack", coreJar, path.join(out, "core"), path.join(out, "glue"), "--shade", asm("asm"), asm("asm-tree")], "packing");

  // the interpreter + screen get the same check (ASM inside is left out: it has always compiled)
  run(label, javaBin("java"), ["-Xmx4g", "-cp", [path.join(out, "core"), ...asmJars, gson].join(sep),
    "chromium.live.build.VerifyTeaVM", "--teavm", ...teavmJars, "--game", liveGame, "--check", coreJar, "--skip", "chromium/live/asm/"],
    "checking the live-mod code against the browser's Java library");

  // 5) fixes for bugs in TeaVM's own Java library (see FixTeaVM), first on the class path so they win
  const fixJar = path.join(out, "live-teavm-fixes.jar");
  const classlib = teavmJars.find(f => /^teavm-classlib/.test(path.basename(f)));
  run(label, javaBin("java"), ["-cp", [path.join(out, "core"), ...asmJars].join(sep), "chromium.live.build.FixTeaVM", fixJar, classlib],
    "fixing TeaVM's list iterator");

  const next = programClasspath.map(e => (e === gameJar ? liveGame : e));
  next.unshift(fixJar);
  next.push(coreJar);
  log(label, `ready: ${liveGame} + ${coreJar}`);
  return next;
}

module.exports = { beforeBake, afterBake, enabled };
