import sys, re, collections
lines = open(sys.argv[1], encoding="utf-8", errors="replace").read().splitlines()
c = collections.Counter(); other = []
for i, l in enumerate(lines):
    if l.startswith("e: "):
        other.append(l[:220])
    if "error:" in l and ".java:" in l:
        f = re.sub(r".*minced.", "", l.split(": error:")[0]); msg = l.split("error:")[1].strip()
        if "cannot find symbol" in msg:
            sym = next((x.strip() for x in lines[i+1:i+5] if x.strip().startswith("symbol:")), "?")
            loc = next((x.strip() for x in lines[i+1:i+6] if x.strip().startswith("location:")), "")
            c[(sym, re.sub(r"variable \w+ of type ", "", loc), f.split(":")[0].split("\\")[-1])] += 1
        else:
            other.append(f + ": " + msg[:170])
for (s, l, f), n in sorted(c.items(), key=lambda x: (x[0][0], x[0][2])): print(n, s, "|", l, "|", f)
print("---"); print("\n".join(sorted(set(other))))
