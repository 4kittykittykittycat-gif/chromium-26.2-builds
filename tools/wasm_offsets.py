#!/usr/bin/env python3
"""Map wasm code-byte offsets (as printed in TeaVM 'FakeClass' crash stacks) to function names.
usage: wasm_offsets.py <module.wasm> <offset> [offset...]
Reads the code section for function body ranges and the 'name' custom section for names."""
import sys

def leb(b, i):
    r = s = 0
    while True:
        x = b[i]; i += 1
        r |= (x & 0x7f) << s; s += 7
        if x < 0x80:
            return r, i

def main():
    data = open(sys.argv[1], 'rb').read()
    offs = [int(x) for x in sys.argv[2:]]
    i = 8
    imports = 0
    bodies = []
    names = {}
    while i < len(data):
        sid = data[i]; i += 1
        size, i = leb(data, i)
        end = i + size
        if sid == 2:  # imports: count function imports
            n, j = leb(data, i)
            for _ in range(n):
                l, j = leb(data, j); j += l
                l, j = leb(data, j); j += l
                kind = data[j]; j += 1
                if kind == 0:
                    imports += 1; _, j = leb(data, j)
                elif kind == 1:
                    j += 1; fl, j = leb(data, j); _, j = leb(data, j)
                    if fl & 1: _, j = leb(data, j)
                elif kind == 2:
                    fl, j = leb(data, j); _, j = leb(data, j)
                    if fl & 1: _, j = leb(data, j)
                elif kind == 3:
                    j += 2
                elif kind == 4:
                    j += 1; _, j = leb(data, j)
                else:
                    break
        elif sid == 10:
            n, j = leb(data, i)
            for k in range(n):
                sz, j2 = leb(data, j)
                bodies.append((j, j2 + sz, imports + k))
                j = j2 + sz
        elif sid == 0:
            l, j = leb(data, i)
            nm = data[j:j + l].decode('utf-8', 'replace'); j += l
            if nm == 'name':
                while j < end:
                    sub = data[j]; j += 1
                    ssz, j = leb(data, j)
                    send = j + ssz
                    if sub == 1:
                        n, k = leb(data, j)
                        for _ in range(n):
                            idx, k = leb(data, k)
                            l2, k = leb(data, k)
                            names[idx] = data[k:k + l2].decode('utf-8', 'replace'); k += l2
                    j = send
        i = end
    import bisect
    starts = [b[0] for b in bodies]
    for o in offs:
        p = bisect.bisect_right(starts, o) - 1
        if p < 0:
            print(o, '?'); continue
        s, e, idx = bodies[p]
        print(o, 'func', idx, names.get(idx, '<no name>') if o < e else '?')

main()
