import sys, re, collections
c = collections.Counter(); f = collections.Counter()
for l in open(sys.argv[1], encoding="utf-8", errors="replace"):
    l = l.replace(chr(92), "/")
    m = re.search(r"free/minced/(.+?[.]java):[0-9]+: error", l)
    if m:
        p = m.group(1).split("/")
        d = p[0]
        if p[0] in ("modules", "framework", "systems", "events", "primary", "crystal"): d = "/".join(p[:2])
        if len(p) > 2 and p[1] == "impl": d = "/".join(p[:3])
        c[d] += 1; f[m.group(1)] += 1
for k, v in c.most_common(): print(v, k)
print("--- top files")
for k, v in f.most_common(int(sys.argv[2]) if len(sys.argv) > 2 else 30): print(v, k)
