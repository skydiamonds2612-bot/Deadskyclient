"""Automatische Selbst-Aktualisierung des Launchers (ersetzt nur die Programmdatei).

Ablauf: neueste GitHub-Release abfragen -> Tag (v2.<Build>.<Versuch>) mit der eingebauten Build-Nummer
vergleichen -> passende Datei laden (SHA-256 und Dateityp prüfen) -> laufende Datei ersetzen -> neu starten.
Windows erlaubt das Umbenennen einer laufenden .exe, deshalb wird die alte Datei zu `.old` und beim
nächsten Start gelöscht. Auf macOS wird nur auf die neue Version hingewiesen.
"""
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import time
import urllib.request
from pathlib import Path

REPO = "skydiamonds2612-bot/Deadskyclient"
API = f"https://api.github.com/repos/{REPO}/releases/latest"
ASSETS = {"windows": "DeadSky-Client.exe", "linux": "DeadSky-Client-linux"}
TAG_RE = re.compile(r"^v(\d+)\.(\d+)\.(\d+)$")


def parse_tag(tag):
    m = TAG_RE.match(str(tag or "").strip())
    return tuple(int(x) for x in m.groups()) if m else None


def current_build(base: Path):
    """(2, Build, Versuch) aus build_info.txt; (0, 0, 0) bei Entwickler-Starts ohne diese Datei."""
    try:
        return parse_tag((base / "build_info.txt").read_text(encoding="utf-8").strip()) or (0, 0, 0)
    except OSError:
        return (0, 0, 0)


def check(fetch, os_name, build, repo=REPO):
    """Fragt die neueste Release ab. Gibt {'available': bool, ...} zurück."""
    rel = fetch(f"https://api.github.com/repos/{repo}/releases/latest")
    tag = rel.get("tag_name", "")
    ver = parse_tag(tag)
    out = {"available": False, "tag": tag, "page": rel.get("html_url", ""), "notes": (rel.get("body") or "")[:600]}
    if not ver or ver <= build:
        return out
    out["available"] = True
    name = ASSETS.get(os_name)
    for a in rel.get("assets", []):
        if a.get("name") == name:
            out.update(name=name, url=a.get("browser_download_url", ""), size=int(a.get("size") or 0),
                       sha256=str(a.get("digest") or "").removeprefix("sha256:").lower()
                       if str(a.get("digest") or "").startswith("sha256:") else "")
            break
    return out


def _sha256(p: Path):
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def _looks_like_program(p: Path, os_name):
    with open(p, "rb") as f:
        head = f.read(4)
    return head[:2] == b"MZ" if os_name == "windows" else head == b"\x7fELF"


def download_and_replace(info, exe: Path, os_name, ua, progress=None, repo=REPO, url_prefix=None):
    """Lädt die neue Datei neben die laufende und tauscht sie aus. Wirft RuntimeError bei Problemen."""
    url = info.get("url", "")
    prefix = url_prefix or f"https://github.com/{repo}/releases/download/"
    if not url.startswith(prefix):
        raise RuntimeError("Unerwartete Download-Adresse - Update abgebrochen.")
    new = exe.with_name(exe.name + ".new")
    try:
        req = urllib.request.Request(url, headers={"User-Agent": ua})
        with urllib.request.urlopen(req, timeout=60) as r, open(new, "wb") as f:
            total = int(r.headers.get("Content-Length") or info.get("size") or 0)
            done = 0
            while True:
                chunk = r.read(1 << 18)
                if not chunk:
                    break
                f.write(chunk)
                done += len(chunk)
                if progress:
                    progress(done, total)
        size = new.stat().st_size
        if info.get("size") and size != info["size"]:
            raise RuntimeError("Die Datei ist unvollständig heruntergeladen.")
        if info.get("sha256") and _sha256(new) != info["sha256"]:
            raise RuntimeError("Prüfsumme stimmt nicht - Update abgebrochen.")
        if size < 1_000_000 or not _looks_like_program(new, os_name):
            raise RuntimeError("Die heruntergeladene Datei ist kein gültiges Programm.")
        if os_name != "windows":
            os.chmod(new, 0o755)
        old = exe.with_name(exe.name + ".old")
        if old.exists():
            try:
                old.unlink()
            except OSError:
                pass
        os.replace(exe, old)          # laufende Datei beiseite schieben (Windows erlaubt das)
        try:
            os.replace(new, exe)
        except OSError:
            os.replace(old, exe)      # zurückrollen
            raise
    except Exception:
        try:
            new.unlink()
        except OSError:
            pass
        raise


def cleanup_old(exe: Path):
    try:
        old = exe.with_name(exe.name + ".old")
        if old.exists():
            old.unlink()
    except OSError:
        pass


def relaunch(exe: Path):
    """Startet die neue Programmdatei. PyInstaller-Umgebungsvariablen werden entfernt, damit sie ihre Dateien neu entpackt."""
    env = {k: v for k, v in os.environ.items() if not k.startswith("_PYI") and k != "_MEIPASS2"}
    env["PYINSTALLER_RESET_ENVIRONMENT"] = "1"
    kwargs = {"env": env, "stdin": subprocess.DEVNULL, "stdout": subprocess.DEVNULL, "stderr": subprocess.DEVNULL,
              "cwd": str(exe.parent)}
    if sys.platform == "win32":
        kwargs["creationflags"] = 0x00000008 | 0x00000200   # DETACHED_PROCESS | CREATE_NEW_PROCESS_GROUP
    else:
        kwargs["start_new_session"] = True
    subprocess.Popen([str(exe)], **kwargs)
