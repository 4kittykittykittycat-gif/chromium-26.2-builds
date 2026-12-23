"""The function names of a linked wasm with its name section: number, size and name, one per line. python3 names.py classes.wasm out.txt.gz"""
import gzip, sys
b = open(sys.argv[1], "rb").read(); o = 8
def leb(o):
    r = s = 0
    while True:
        x = b[o]; o += 1; r |= (x & 127) << s; s += 7
        if x < 128: return r, o
out = gzip.open(sys.argv[2], "wt")
while o < len(b):
    i = b[o]; n, o = leb(o + 1); end = o + n
    if i == 0:
        l, p = leb(o); name = b[p:p + l].decode(); p += l
        if name == "name":
            while p < end:
                t = b[p]; m, p = leb(p + 1); e2 = p + m
                if t == 1:
                    c, q = leb(p)
                    for _ in range(c): k, q = leb(q); l, q = leb(q); out.write("%d %s\n" % (k, b[q:q + l].decode("utf8", "replace"))); q += l
                p = e2
    o = end
out.close()
