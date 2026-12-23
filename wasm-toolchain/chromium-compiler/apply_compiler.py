#!/usr/bin/env python3
"""Chromium compiler fixes for the 26.x kits: java numbers, errors and library like real Java
(chromium-1.20, BUGS.md: B-056, B-057, B-058, B-060, B-061; TTemplateCollections: 264-34; collections and buffers: B-014, B-015, B-017, B-029).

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
# the kit's own patches of java classes: Duration.toSeconds works, suppressed errors are kept (TThrowable does that now)
COMPAT = ROOT / "teavm-compat/src/main/java/net/lax1dude/eaglercraft/v1_8/teavmcompat"
shutil.copyfile(HERE / "DurationInject.java", COMPAT / "inject/DurationInject.java")
f = COMPAT / "plugin/JdkMethodInjector.java"
s = f.read_bytes().decode(); nl = "\r\n" if "\r\n" in s else "\n"; s = s.replace("\r\n", "\n")
if "DurationInject" not in s:
    for old, put in ((r'(\t\t\{ "MathInject", "java\.lang\.Math", false \},\n)', r'\1\t\t{ "DurationInject", "java.time.Duration", false },\n'),
                     (r'(?:\t\t//[^\n]*\n)*\t\t\{ "ThrowableInject", "java\.lang\.Throwable" \},\n', ''),
                     (r'\t\tMap\.entry\("java\.time\.Duration", List\.of\(\n\t\t\t"toSeconds\(\)J"\n\t\t\)\),\n', '')):
        s, n = re.subn(old, put, s)
        if n != 1:
            sys.exit(f"{f}: {old} found {n} times")
    f.write_bytes(s.replace("\n", nl).encode())
print("compiler fixes in:", ", ".join(sorted({n.split("/")[-1].split("$")[0].split(".")[0] for n in new.namelist() if n.endswith(".class")})))
