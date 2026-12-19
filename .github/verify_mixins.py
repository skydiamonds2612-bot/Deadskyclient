"""Prueft, ob jede Mixin-Methodenangabe im Zielklassen-Jar der gebauten Version wirklich existiert.
Meldet 'FEHLT' = der Haken wird im Spiel stillschweigend uebersprungen (Funktion tot)."""
import glob, re, subprocess, sys, zipfile, os

src = sys.argv[1]
files = glob.glob(os.path.join(src, "**", "mixin", "*.java"), recursive=True)
targets = {}
for f in files:
    t = open(f, encoding="utf-8").read()
    imports = dict((m.group(2), m.group(1) + "." + m.group(2)) for m in re.finditer(r"import ([\w.]+)\.(\w+);", t))
    m = re.search(r"@Mixin\(\s*(?:value\s*=\s*)?(\w+)\.class", t)
    if not m:
        continue
    cls = imports.get(m.group(1))
    if not cls or not cls.startswith("net.minecraft"):
        continue
    methods = re.findall(r'method\s*=\s*"([^"]+)"', t)
    targets[(os.path.basename(f), cls)] = methods

jars = []
for root in ("/", ):
    out = subprocess.run("find / -name '*.jar' -path '*loom*' ! -name '*sources*' 2>/dev/null | head -300", shell=True, capture_output=True, text=True).stdout.split()
    jars = out
def find_jar(cls):
    entry = cls.replace(".", "/") + ".class"
    for j in jars:
        try:
            with zipfile.ZipFile(j) as z:
                if entry in z.namelist():
                    return j
        except Exception:
            pass
    return None

cache = {}
def sigs(jar, cls):
    key = (jar, cls)
    if key not in cache:
        p = subprocess.run(["javap", "-p", "-s", "-cp", jar, cls], capture_output=True, text=True).stdout.splitlines()
        res = []
        for i, line in enumerate(p):
            m = re.match(r"\s+.*?(\w+|<init>)\(.*\)", line)
            if m and i + 1 < len(p) and "descriptor:" in p[i + 1]:
                res.append((m.group(1), p[i + 1].split("descriptor:")[1].strip()))
        cache[key] = res
    return cache[key]

bad = 0
for (fn, cls), methods in sorted(targets.items()):
    jar = find_jar(cls)
    if not jar:
        print(f"?? {fn}: Klasse {cls} nicht gefunden")
        continue
    sg = sigs(jar, cls)
    for md in methods:
        name, _, desc = md.partition("(")
        desc = "(" + desc if desc else ""
        ok = any(n == name and (not desc or d == desc) for n, d in sg)
        if not ok:
            bad += 1
            near = [d for n, d in sg if n == name]
            print(f"FEHLT {fn}: {cls}.{md}" + (f"  vorhanden: {near[:3]}" if near else "  (Name gibt es nicht)"))
        else:
            print(f"ok    {fn}: {name}")
print(f"=== {bad} fehlende Haken")
