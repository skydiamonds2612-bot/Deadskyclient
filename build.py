#!/usr/bin/env python3
"""Baut DeadSky Client zu einer einzelnen Programmdatei (Python wird eingebettet).

Voraussetzung (einmalig):   pip install pyinstaller certifi
Aufruf:                     python build.py
Ergebnis:                   dist/DeadSky-Client.exe  (Windows)
                            dist/DeadSky-Client      (Linux)
                            dist/DeadSky-Client.app  (macOS)

Gebaut wird immer für das System, auf dem build.py läuft. Für alle drei Systeme
siehe .github/workflows/build.yml (baut automatisch auf Windows, macOS und Linux).
"""
import os
import subprocess
import sys
from pathlib import Path

# --onedir: Ordner statt Einzeldatei. Nichts wird beim Start entpackt (Ausweg, falls die Einzeldatei
# wegen Virenscanner/Overlays "Failed to extract entry" meldet).
ONEDIR = "--onedir" in sys.argv
cmd = [sys.executable, "-m", "PyInstaller", "--noconfirm", "--clean", "--noupx",
       "--onedir" if ONEDIR else "--onefile", "--windowed",
       "--name", "DeadSky-Client-Ordner" if ONEDIR else "DeadSky-Client", "launcher.py"]
try:
    import certifi  # noqa: F401
    cmd[-1:-1] = ["--collect-data", "certifi"]
except ImportError:
    print("Hinweis: 'certifi' fehlt - unter macOS können HTTPS-Zertifikate fehlen. pip install certifi")

sep = os.pathsep
try:
    import webview  # noqa: F401
    cmd[-1:-1] = ["--collect-all", "webview"]
    if sys.platform == "win32":
        cmd[-1:-1] = ["--hidden-import", "clr"]
    if sys.platform == "win32":
        cmd[-1:-1] = ["--collect-all", "pythonnet", "--collect-all", "clr_loader"]
except ImportError:
    if sys.platform in ("win32", "darwin"):
        sys.exit("FEHLER: 'pywebview' fehlt (pip install pywebview). Ohne das hätte das Programm kein eigenes Fenster.")
    print("Hinweis: 'pywebview' fehlt - dieser Linux-Build nutzt den Browser.")
icon = {"win32": "assets/icon.ico", "darwin": "assets/icon.icns"}.get(sys.platform)
if icon and Path(icon).exists():
    cmd[-1:-1] = ["--icon", icon]          # Symbol auf dem Desktop, in der Taskleiste und im Task-Manager
cmd[-1:-1] = ["--add-data", f"ui{sep}ui"]
# Die Programmdatei ist nur die Startdatei (unter 20 MB). Die DeadSky-Mod wird beim ersten Start aus dem
# neuesten GitHub-Release nachgeladen. Nur mit --with-mods (lokale Tests ohne Internet) wird sie eingebaut.
if "--with-mods" in sys.argv and list(Path("bundled_mods").glob("*.jar")):
    cmd[-1:-1] = ["--add-data", f"bundled_mods{sep}bundled_mods"]
else:
    print("Hinweis: Mod-Jars werden nicht eingebaut, sie werden beim ersten Start nachgeladen.")

if Path("ms_client_id.txt").exists():
    cmd[-1:-1] = ["--add-data", f"ms_client_id.txt{sep}."]
else:
    print("Hinweis: ms_client_id.txt fehlt - Microsoft-Login braucht dann eine eigene Client-ID in den Einstellungen.")

if Path("build_info.txt").exists():
    cmd[-1:-1] = ["--add-data", f"build_info.txt{sep}."]
else:
    print("Hinweis: build_info.txt fehlt - diese Datei sucht nicht automatisch nach Updates (nur GitHub-Builds haben sie).")

if Path("cf_key.txt").exists():
    cmd[-1:-1] = ["--add-data", f"cf_key.txt{sep}."]
else:
    print("Hinweis: cf_key.txt fehlt - CurseForge braucht dann einen eigenen API-Key des Nutzers.")

subprocess.check_call(cmd)
if not ONEDIR and "--with-mods" not in sys.argv:
    exe = next((p for p in Path("dist").glob("DeadSky-Client*") if p.is_file()), None)
    if exe and exe.stat().st_size > 20 * 1000 * 1000:
        sys.exit(f"FEHLER: {exe.name} ist {exe.stat().st_size / 1e6:.1f} MB gross - die Startdatei muss unter 20 MB bleiben.")
print("\nFertig: siehe Ordner dist/")
