#!/usr/bin/env python3
"""Carry the Eaglercraft changes from one Minecraft version onto another.

Three-way merge, file by file:
  base   = vanilla OLD decompiled tree (the 26.2 workspace's source/ folder)
  ours   = Eaglercraft OLD game tree (game/src/main/java + game/src/main/resources)
  theirs = vanilla NEW decompiled tree (the vanilla branch's source/ folder)

Usage: merge_port.py BASE_SRC OURS_JAVA OURS_RES THEIRS_SRC OUT_JAVA OUT_RES REPORT_JSON

Java files are merged with `git merge-file` (diff3 markers on conflict). Other files are
taken from the new version unless Eaglercraft changed them, in which case Eaglercraft's
copy is kept and listed in the report.
"""
import json
import os
import shutil
import subprocess
import sys


def tree(root, want_java):
    out = {}
    for dp, _, fn in os.walk(root):
        for f in fn:
            p = os.path.join(dp, f)
            r = os.path.relpath(p, root).replace(os.sep, "/")
            if r.endswith(".java") == want_java:
                out[r] = p
    return out


def read(p):
    with open(p, "rb") as fh:
        return fh.read()


def write(dst, data):
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    with open(dst, "wb") as fh:
        fh.write(data)


def merge(base_root, ours_root, theirs_root, out_root, java, report, kind):
    base = tree(base_root, java)
    ours = tree(ours_root, java) if java else {k: v for k, v in tree(ours_root, False).items()}
    theirs = tree(theirs_root, java)
    if os.path.exists(out_root):
        shutil.rmtree(out_root)
    keys = sorted(set(base) | set(ours) | set(theirs))
    r = {n: [] for n in ("clean", "conflict", "eagler_only", "new_in_target", "eagler_deleted",
                         "eagler_deleted_changed", "patched_removed_in_target", "kept_eagler_binary")}
    for k in keys:
        b, o, t = base.get(k), ours.get(k), theirs.get(k)
        bd = read(b) if b else None
        od = read(o) if o else None
        td = read(t) if t else None
        dst = os.path.join(out_root, k)
        if bd is None and od is not None and td is None:
            write(dst, od); r["eagler_only"].append(k); continue
        if bd is None and od is None and td is not None:
            write(dst, td); r["new_in_target"].append(k); continue
        if bd is None and od is not None and td is not None:
            # Eaglercraft added a file that vanilla now also has.
            write(dst, od); r["conflict" if od != td else "clean"].append(k); continue
        if od is None:
            if td is not None and td != bd:
                r["eagler_deleted_changed"].append(k)
            else:
                r["eagler_deleted"].append(k)
            continue
        if od == bd:
            if td is not None:
                write(dst, td)
            continue
        # Eaglercraft changed this file.
        if td is None:
            write(dst, od); r["patched_removed_in_target"].append(k); continue
        if td == bd:
            write(dst, od); r["clean"].append(k); continue
        if not java:
            write(dst, od); r["kept_eagler_binary"].append(k); continue
        tmp = dst + ".tmp"
        write(dst, od)
        write(tmp + ".base", bd)
        write(tmp + ".theirs", td)
        p = subprocess.run(["git", "merge-file", "--diff3", "-L", "eaglercraft-26.2", "-L", "vanilla-26.2",
                            "-L", "vanilla-26.4", dst, tmp + ".base", tmp + ".theirs"],
                           capture_output=True)
        os.remove(tmp + ".base"); os.remove(tmp + ".theirs")
        if p.returncode == 0:
            r["clean"].append(k)
        elif p.returncode > 0:
            r["conflict"].append(k)
        else:
            sys.exit(f"git merge-file failed on {k}: {p.stderr.decode()}")
    report[kind] = r


def main():
    base, ours_java, ours_res, theirs, out_java, out_res, rep = sys.argv[1:8]
    report = {}
    merge(base, ours_java, theirs, out_java, True, report, "java")
    merge(base, ours_res, theirs, out_res, False, report, "resources")
    with open(rep, "w") as fh:
        json.dump(report, fh, indent=1, sort_keys=True)
    for kind, r in report.items():
        print(kind, {k: len(v) for k, v in r.items()})


if __name__ == "__main__":
    main()
