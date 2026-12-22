#!/usr/bin/env python3
"""Puts the Eaglercraft Online page side (accounts, regions, Realms, tag) and the Wisp/login library into a built client.
Usage: python3 eaglercraftonline/finish_html.py <built.html>"""
import os, re, sys
HERE = os.path.dirname(os.path.abspath(__file__))
page = sys.argv[1]
with open(page, encoding="latin-1", newline="") as f:
    html = f.read()
if "__eaglercraftOnlineNet262" in html:
    sys.exit("the page scripts are already in " + page)
head = ""
for n in ("eaglercraft-online-net.js", "wispcraft-login.js"):
    with open(os.path.join(HERE, n), encoding="latin-1", newline="") as f:
        head += '<script type="text/javascript">\n' + re.sub(r"</(script)", r"<\\/\1", f.read(), flags=re.I) + "\n</script>\n"
k = html.index("<head>") + 6
with open(page, "w", encoding="latin-1", newline="") as f:
    f.write(html[:k] + "\n" + head + html[k:])
print("page scripts added to " + page)
