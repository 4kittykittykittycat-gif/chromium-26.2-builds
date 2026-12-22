#!/usr/bin/env python3
"""Puts the page scripts into a built client: loading screen, frame generation, Eaglercraft Online page side
(accounts, regions, Realms, tag) and the Wisp/login library. Same job as hotfix/chromium-extras.ps1 on Windows.
Usage: python3 ci/finish_html.py <built.html>"""
import os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
def rd(p):
    with open(os.path.join(ROOT, p), encoding="latin-1", newline="") as f:
        return f.read()

page = sys.argv[1]
with open(page, encoding="latin-1", newline="") as f:
    html = f.read()

# newest page extras (packs, SRV lookup, settings fix, voice)
S, E = "/* chromium-extras-v1 */", "/* chromium-extras-end */"
i, j = html.find(S), html.find(E)
if i < 0 or j < i:
    sys.exit("no chromium-extras markers in " + page)
html = html[:i] + rd("hotfix/chromium-extras.js").strip() + html[j + len(E):]

head = ""
if "chromium-framegen\"" not in html[:200000]:
    head += rd("hotfix/chromium-framegen.html").strip() + "\n"
if "<!-- chromium-boot-v1 -->" not in html:
    head += rd("hotfix/chromium-boot.html").strip() + "\n"
if "__eaglercraftOnlineNet262" not in html:
    for n in ("eaglercraftonline/premade-defaults.js", "eaglercraftonline/eaglercraft-online-net.js", "eaglercraftonline/wispcraft-login.js"):
        if os.path.exists(os.path.join(ROOT, n)):
            js = re.sub(r"</(script)", r"<\\/\1", rd(n), flags=re.I)
            head += '<script type="text/javascript">\n' + js + "\n</script>\n"
k = html.index("<head>") + 6
html = html[:k] + "\n" + head + html[k:]
with open(page, "w", encoding="latin-1", newline="") as f:
    f.write(html)
print("page scripts added to " + page)
