# usage: scproc.py <src dir> <out dir> <version>
# A small Stonecutter stand-in for quick compiles: copies every .java file, keeping only the version-block branches
# whose condition holds for <version> (uncommented) and dropping the markers and the other branches.
# Supports: //? if <cond> {   //?} else if <cond> {   //?} else {   //?}   and the one-statement forms
# //? if <cond>  /  //?} else  (followed by a /*...*/ statement), nested blocks, /^ ^/ inner comments.
# <cond> is one or more space-separated comparisons: >=1.12 <1.21 =1.8.9 >1.9 <=1.12.2
import os, re, sys, shutil

SRC, OUT, VERSION = sys.argv[1], sys.argv[2], sys.argv[3]


def vtuple(v):
    return tuple(int(x) for x in re.findall(r"\d+", v))


def cmp(a, b):
    a, b = list(vtuple(a)), list(vtuple(b))
    n = max(len(a), len(b))
    a += [0] * (n - len(a))
    b += [0] * (n - len(b))
    return (a > b) - (a < b)


def holds(cond):
    for part in cond.split():
        m = re.match(r"(>=|<=|>|<|=)?(.+)", part)
        op, v = m.group(1) or "=", m.group(2)
        c = cmp(VERSION, v)
        ok = {">=": c >= 0, "<=": c <= 0, ">": c > 0, "<": c < 0, "=": c == 0}[op]
        if not ok:
            return False
    return True


MARK = re.compile(r"^\s*(?:\*/)?\s*//\?\s*(.*?)\s*$")


def uncomment(lines):
    text = "\n".join(lines)
    s = text.strip()
    if s.startswith("/*") and s.endswith("*/"):
        start = text.index("/*")
        end = text.rindex("*/")
        text = text[:start] + text[start + 2:end] + text[end + 2:]
    text = text.replace("/^", "/*").replace("^/", "*/")
    return text.split("\n")


def process(lines):
    """Returns the kept lines for a list of source lines (recursive for nested blocks)."""
    out = []
    i = 0
    n = len(lines)
    while i < n:
        line = lines[i]
        stripped = line.strip()
        # a closing marker glued to the end of a commented branch: "...*///?} else {" -> treat as its own line
        if "//?" in line and not stripped.startswith("//?") and not stripped.startswith("*///?"):
            out.append(line)
            i += 1
            continue
        m = MARK.match(line)
        if not m or not m.group(1).startswith("if"):
            out.append(line)
            i += 1
            continue
        # a block or one-statement conditional starting here
        branches = []  # (cond or None for else, [lines])
        cond = m.group(1)[2:].strip()
        block = cond.endswith("{")
        cond = cond.rstrip("{").strip()
        i += 1
        if not block:
            # one statement: the next line, possibly followed by "//?} else" and one more statement
            stmt = [lines[i]]
            if not lines[i].strip().startswith("/*") or "*/" in lines[i]:
                i += 1
            else:
                while "*/" not in lines[i]:
                    i += 1
                    stmt.append(lines[i])
                i += 1
            branches.append((cond, stmt))
        else:
            depth = 0
            current = []
            ccond = cond
            while i < n:
                l = lines[i]
                ls = l.strip()
                mm = MARK.match(l) if (ls.startswith("//?") or ls.startswith("*///?")) else None
                if mm:
                    body = mm.group(1)
                    if body.startswith("if") and body.endswith("{"):
                        depth += 1
                        current.append(l)
                    elif body.startswith("}") and depth > 0:
                        if not body.endswith("{"):
                            depth -= 1
                        current.append(l)
                    elif body.startswith("}"):
                        # closes this branch
                        if ls.startswith("*/"):
                            current.append("*/")
                        branches.append((ccond, current))
                        current = []
                        rest = body[1:].strip()
                        if rest.startswith("else"):
                            rest = rest[4:].strip()
                            if rest.startswith("if"):
                                ccond = rest[2:].rstrip("{").strip()
                            else:
                                ccond = None
                            if not rest.endswith("{") and not rest.startswith("if"):
                                # "//?} else" one-statement else
                                i += 1
                                stmt = [lines[i]]
                                if lines[i].strip().startswith("/*") and "*/" not in lines[i]:
                                    while "*/" not in lines[i]:
                                        i += 1
                                        stmt.append(lines[i])
                                branches.append((None, stmt))
                                i += 1
                                break
                        else:
                            i += 1
                            break
                    else:
                        current.append(l)
                else:
                    current.append(l)
                i += 1
            else:
                branches.append((ccond, current))
        # one-statement if may be followed by "//?} else"
        if not block and i < n and MARK.match(lines[i]) and MARK.match(lines[i]).group(1).startswith("} else"):
            i += 1
            stmt = [lines[i]]
            if lines[i].strip().startswith("/*") and "*/" not in lines[i]:
                while "*/" not in lines[i]:
                    i += 1
                    stmt.append(lines[i])
            branches.append((None, stmt))
            i += 1
        chosen = None
        for c, body in branches:
            if c is None or holds(c):
                chosen = body
                break
        if chosen is not None:
            body = chosen
            if any(x.strip() for x in body) and body[0].strip().startswith("/*") or (body and body[-1].strip().endswith("*/") and "/*" in "\n".join(body)[:4 + len(body[0])]):
                body = uncomment(body)
            out.extend(process(body))
    return out


for root, dirs, files in os.walk(SRC):
    rel = os.path.relpath(root, SRC)
    os.makedirs(os.path.join(OUT, rel), exist_ok=True)
    for f in files:
        src = os.path.join(root, f)
        dst = os.path.join(OUT, rel, f)
        if not f.endswith(".java"):
            shutil.copyfile(src, dst)
            continue
        text = open(src, encoding="utf-8").read()
        if "//?" in text:
            text = "\n".join(process(text.split("\n")))
        open(dst, "w", encoding="utf-8").write(text)
