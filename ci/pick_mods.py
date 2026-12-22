#!/usr/bin/env python3
"""Fills fabric/mods from fabric/mod-library with the mods listed in ci/mods.txt."""
import os, shutil, sys

os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
prefixes = [l.strip() for l in open("ci/mods.txt") if l.strip() and not l.startswith("#")]
shutil.rmtree("fabric/mods", ignore_errors=True)
os.makedirs("fabric/mods")
jars, missing = os.listdir("fabric/mod-library"), []
for p in prefixes:
    hits = [j for j in jars if j.lower().startswith(p.lower()) and j.endswith(".jar")]
    if not hits:
        missing.append(p)
    for j in hits:
        shutil.copyfile("fabric/mod-library/" + j, "fabric/mods/" + j)
if missing:
    sys.exit("Missing mod jars: " + " ".join(missing))
print("%d mod jars" % len(os.listdir("fabric/mods")))
