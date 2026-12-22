"use strict";
// Chromium Client: small Windows compatibility layer for the build scripts.
// The upstream toolchain targets macOS/Linux. On Windows we run it from Git Bash's
// tools on PATH, and translate the few things Node cannot do there directly.

const fs = require("node:fs");
const path = require("node:path");
const zlib = require("node:zlib");

const isWindows = process.platform === "win32";

function quoteForCmd(arg) {
  const s = String(arg);
  if (s === "") return '""';
  return /[\s"&|<>^()%!]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s;
}

// ./gradlew is a shell script; on Windows run gradlew.bat through cmd.exe.
function adapt(command, args, options = {}) {
  if (!isWindows) return [command, args, options];
  let cmd = command;
  if (cmd === "./gradlew" || cmd === "gradlew") cmd = "gradlew.bat";
  if (/\.(bat|cmd)$/i.test(cmd)) {
    return [cmd, args.map(quoteForCmd), { ...options, shell: true }];
  }
  return [cmd, args, options];
}

// Executable lookup that understands PATHEXT (java -> java.exe).
function executableCandidates(dir, command) {
  const base = path.resolve(dir || ".", command);
  if (!isWindows || path.extname(command)) return [base];
  const exts = (process.env.PATHEXT || ".EXE;.CMD;.BAT").split(";").filter(Boolean);
  return [base, ...exts.map(ext => base + ext.toLowerCase()), ...exts.map(ext => base + ext)];
}

function toolBaseName(file) {
  const name = path.basename(file);
  return isWindows ? name.replace(/\.(exe|cmd|bat)$/i, "").toLowerCase() : name;
}

// Read one entry from a zip/jar without the external `unzip` tool.
function readZipEntry(zipPath, entryName) {
  const d = fs.readFileSync(zipPath);
  let end = -1;
  for (let i = d.length - 22; i >= Math.max(0, d.length - 65557); i--) {
    if (d.readUInt32LE(i) === 0x06054b50) { end = i; break; }
  }
  if (end < 0) return null;
  const count = d.readUInt16LE(end + 10);
  let off = d.readUInt32LE(end + 16);
  for (let k = 0; k < count; k++) {
    if (d.readUInt32LE(off) !== 0x02014b50) return null;
    const method = d.readUInt16LE(off + 10);
    const csize = d.readUInt32LE(off + 20);
    const nlen = d.readUInt16LE(off + 28), xlen = d.readUInt16LE(off + 30), clen = d.readUInt16LE(off + 32);
    const local = d.readUInt32LE(off + 42);
    const name = d.toString("utf8", off + 46, off + 46 + nlen);
    if (name === entryName) {
      const start = local + 30 + d.readUInt16LE(local + 26) + d.readUInt16LE(local + 28);
      const raw = d.subarray(start, start + csize);
      if (method === 0) return Buffer.from(raw);
      if (method === 8) return zlib.inflateRawSync(raw);
      return null;
    }
    off += 46 + nlen + xlen + clen;
  }
  return null;
}

module.exports = { isWindows, adapt, executableCandidates, toolBaseName, readZipEntry };
