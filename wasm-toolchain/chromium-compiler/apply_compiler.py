#!/usr/bin/env python3
"""Chromium compiler fixes for the 26.2 kits: java numbers and errors like real Java (chromium-1.20, BUGS.md).

  python3 apply_compiler.py <workspace>

compiler-fixes.jar: corrected TeaVM compiler classes, put into the kit's own patched teavm-core.
runtime-fixes.jar:  corrected TeaVM library classes, first on the program classpath of the client, mesh and server.
Sources are in src/ and fixes/. Running it twice changes nothing."""
import re, shutil, sys, zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = Path(sys.argv[1]).resolve()
PATCH = ROOT / "wasm-toolchain/teavm-eagler-patch"

core = PATCH / "teavm-core-0.13.1-eagler.jar"
new = zipfile.ZipFile(HERE / "compiler-fixes.jar")
fixed = {n: new.read(n) for n in new.namelist() if n.endswith(".class")}
tmp = core.with_suffix(".tmp")
with zipfile.ZipFile(core) as old, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as out:
    for i in old.infolist():
        out.writestr(i, fixed.pop(i.filename, None) or old.read(i.filename), zipfile.ZIP_DEFLATED)
    for n, data in sorted(fixed.items()):
        out.writestr(zipfile.ZipInfo(n, (2026, 1, 1, 0, 0, 0)), data, zipfile.ZIP_DEFLATED)
tmp.replace(core)
if (PATCH / "runtime-fixes.jar") != HERE / "runtime-fixes.jar":
    shutil.copyfile(HERE / "runtime-fixes.jar", PATCH / "runtime-fixes.jar")

LINE = '\timplementation(files(rootProject.file("wasm-toolchain/teavm-eagler-patch/runtime-fixes.jar")))\n'
for t in ("target_teavm_wasm_gc", "target_teavm_wasm_gc_mesh", "target_teavm_wasm_gc_server"):
    f = ROOT / t / "build.gradle.kts"
    s = f.read_bytes().decode()
    if "runtime-fixes.jar" in s:
        continue
    nl = "\r\n" if "\r\n" in s else "\n"
    s2, n = re.subn(r'(?m)^(\timplementation\(files\(rootProject\.file\("wasm-toolchain/teavm-eagler-patch/uri-classlib-override\.jar"\)\)\))',
                    lambda m: LINE.rstrip("\n") + nl + m.group(1), s)
    if n != 1:
        sys.exit(f"{f}: place for the library fixes found {n} times")
    f.write_bytes(s2.encode())
print("compiler fixes in:", ", ".join(sorted({n.split("/")[-1].split("$")[0].split(".")[0] for n in new.namelist() if n.endswith(".class")})))
