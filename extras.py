"""Launcher-Extras ohne Oberfläche: Serverliste mit Ping, Welt-Backups, Screenshots, Statistik."""
import json
import re
import shutil
import socket
import struct
import time
import zipfile
from pathlib import Path

IMG_EXT = (".png", ".jpg", ".jpeg")


# ----------------------------------------------------------------------------- Server
def parse_hostport(text, default=25565):
    """'play.example.net:25570' -> ('play.example.net', 25570); None bei ungültigen Eingaben."""
    t = str(text or "").strip()
    if not t or len(t) > 120 or re.search(r"[\s/\\\"'<>]", t):
        return None
    m = re.match(r"^\[([0-9a-fA-F:]+)\](?::(\d{1,5}))?$", t)       # IPv6 in Klammern
    if m:
        host, port = m.group(1), m.group(2)
    elif t.count(":") == 1:
        host, port = t.split(":")
    elif t.count(":") == 0:
        host, port = t, None
    else:
        return None
    if not re.match(r"^[A-Za-z0-9._\-:]+$", host):
        return None
    if port is not None and not port.isdigit():
        return None
    port = int(port) if port else default
    return (host, port) if 0 < port < 65536 else None


def _varint(n):
    out = b""
    while True:
        b = n & 0x7F
        n >>= 7
        out += bytes([b | (0x80 if n else 0)])
        if not n:
            return out


def _read_varint(sock):
    n = 0
    for i in range(5):
        b = sock.recv(1)
        if not b:
            raise OSError("Verbindung geschlossen")
        n |= (b[0] & 0x7F) << (7 * i)
        if not b[0] & 0x80:
            return n
    raise OSError("Ungültiger VarInt")


def _motd_text(d):
    if isinstance(d, str):
        return d
    if isinstance(d, dict):
        s = d.get("text", "")
        for e in d.get("extra", []) or []:
            s += _motd_text(e)
        return s
    if isinstance(d, list):
        return "".join(_motd_text(x) for x in d)
    return ""


def ping_server(host, port=25565, timeout=3.0):
    """Minecraft-Statusabfrage. Gibt {online, ms, motd, players, max, version} zurück."""
    t0 = time.time()
    try:
        with socket.create_connection((host, port), timeout=timeout) as s:
            s.settimeout(timeout)
            h = host.encode("utf-8")
            data = _varint(0) + _varint(765) + _varint(len(h)) + h + struct.pack(">H", port) + _varint(1)
            s.sendall(_varint(len(data)) + data)
            s.sendall(_varint(1) + b"\x00")
            _read_varint(s)                      # Paketlänge
            if _read_varint(s) != 0:
                raise OSError("unerwartete Antwort")
            n = _read_varint(s)
            if n > 1_000_000:
                raise OSError("Antwort zu groß")
            buf = b""
            while len(buf) < n:
                chunk = s.recv(n - len(buf))
                if not chunk:
                    raise OSError("Verbindung geschlossen")
                buf += chunk
            ms = int((time.time() - t0) * 1000)
            info = json.loads(buf.decode("utf-8", "replace"))
        motd = re.sub(r"§.", "", _motd_text(info.get("description", ""))).strip()
        pl = info.get("players", {}) or {}
        return {"online": True, "ms": ms, "motd": motd[:160], "players": int(pl.get("online", 0)),
                "max": int(pl.get("max", 0)), "version": str((info.get("version") or {}).get("name", ""))[:40]}
    except (OSError, ValueError) as e:
        return {"online": False, "ms": 0, "motd": "", "players": 0, "max": 0, "version": "", "error": str(e)[:80]}


def mc_supports_quickplay(mc):
    """--quickPlayMultiplayer gibt es ab Minecraft 1.20 (und allen 26.x)."""
    m = re.match(r"^(\d+)\.(\d+)", str(mc or ""))
    if not m:
        return False
    a, b = int(m.group(1)), int(m.group(2))
    return a > 1 or (a == 1 and b >= 20)


def load_servers(path: Path):
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return []
    out = []
    for s in data if isinstance(data, list) else []:
        if isinstance(s, dict) and parse_hostport(s.get("addr", "")):
            out.append({"name": str(s.get("name") or s["addr"])[:40], "addr": str(s["addr"]).strip()})
    return out[:60]


def save_servers(path: Path, servers):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(servers, indent=1, ensure_ascii=False), encoding="utf-8")


# ----------------------------------------------------------------------------- Welten und Backups
def _dir_size(p: Path):
    total = 0
    for f in p.rglob("*"):
        try:
            if f.is_file():
                total += f.stat().st_size
        except OSError:
            pass
    return total


def worlds_list(game: Path):
    out = []
    saves = game / "saves"
    if saves.is_dir():
        for d in sorted(saves.iterdir(), key=lambda p: p.name.lower()):
            if d.is_dir() and (d / "level.dat").exists():
                try:
                    mt = int(max((d / "level.dat").stat().st_mtime, d.stat().st_mtime))
                except OSError:
                    mt = 0
                out.append({"name": d.name, "size": _dir_size(d), "modified": mt})
    return out


def _safe_name(name):
    n = str(name or "")
    if not n or n in (".", "..") or "/" in n or "\\" in n or "\x00" in n:
        raise RuntimeError("Ungültiger Name.")
    return n


def backup_world(game: Path, world, dest_dir: Path, keep=0):
    """Packt saves/<world> in dest_dir/<world>__<Zeit>.zip. keep>0: nur die neuesten N Backups dieser Welt behalten."""
    world = _safe_name(world)
    src = game / "saves" / world
    if not (src / "level.dat").exists():
        raise RuntimeError("Welt nicht gefunden.")
    dest_dir.mkdir(parents=True, exist_ok=True)
    stamp = time.strftime("%Y-%m-%d_%H-%M-%S")
    out = dest_dir / f"{world}__{stamp}.zip"
    n = 2
    while out.exists():
        out = dest_dir / f"{world}__{stamp}_{n}.zip"
        n += 1
    tmp = out.with_name(out.name + ".part")
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as z:
        for f in src.rglob("*"):
            if f.is_file() and f.name != "session.lock":
                try:
                    z.write(f, Path(world) / f.relative_to(src))
                except OSError:
                    pass                      # Datei wird gerade vom Spiel benutzt
    tmp.replace(out)
    if keep > 0:
        for old in list_backups(dest_dir, world)[keep:]:
            try:
                (dest_dir / old["file"]).unlink()
            except OSError:
                pass
    return out


def list_backups(dest_dir: Path, world=None):
    out = []
    if dest_dir.is_dir():
        for f in dest_dir.glob("*.zip"):
            w = f.name.rsplit("__", 1)[0] if "__" in f.name else f.stem
            if world is None or w == world:
                st = f.stat()
                out.append({"file": f.name, "world": w, "size": st.st_size, "time": int(st.st_mtime)})
    out.sort(key=lambda b: b["time"], reverse=True)
    return out


def restore_backup(game: Path, dest_dir: Path, file):
    """Stellt ein Backup wieder her. Eine vorhandene Welt wird vorher beiseitegelegt (nichts geht verloren)."""
    file = _safe_name(file)
    zpath = dest_dir / file
    if not zpath.is_file():
        raise RuntimeError("Backup nicht gefunden.")
    saves = game / "saves"
    with zipfile.ZipFile(zpath) as z:
        names = [n for n in z.namelist() if not n.endswith("/")]
        tops = {n.replace("\\", "/").split("/")[0] for n in names}
        if len(tops) != 1:
            raise RuntimeError("Ungültiges Backup.")
        world = tops.pop()
        _safe_name(world)
        root = saves.resolve()
        target = (saves / world)
        if target.exists():
            target.rename(saves / f"{world}.vor-wiederherstellung-{time.strftime('%Y%m%d-%H%M%S')}")
        for n in names:
            dest = (saves / n.replace("\\", "/")).resolve()
            if root not in dest.parents:
                raise RuntimeError("Ungültiges Backup (Pfad außerhalb).")
            dest.parent.mkdir(parents=True, exist_ok=True)
            with z.open(n) as src, open(dest, "wb") as out:
                shutil.copyfileobj(src, out)
    return world


def delete_backup(dest_dir: Path, file):
    file = _safe_name(file)
    p = dest_dir / file
    if p.is_file() and p.suffix == ".zip":
        p.unlink()
        return True
    return False


# ----------------------------------------------------------------------------- Screenshots
def screenshots_list(game: Path, limit=300):
    d = game / "screenshots"
    out = []
    if d.is_dir():
        for f in d.iterdir():
            if f.is_file() and f.suffix.lower() in IMG_EXT:
                try:
                    st = f.stat()
                except OSError:
                    continue
                out.append({"name": f.name, "time": int(st.st_mtime), "size": st.st_size})
    out.sort(key=lambda s: s["time"], reverse=True)
    return out[:limit]


def screenshot_path(game: Path, name):
    name = _safe_name(name)
    if Path(name).suffix.lower() not in IMG_EXT:
        raise RuntimeError("Ungültige Datei.")
    p = game / "screenshots" / name
    if not p.is_file():
        raise RuntimeError("Nicht gefunden.")
    return p


# ----------------------------------------------------------------------------- Absturzberichte
def crashes_list(game: Path, limit=30):
    d = game / "crash-reports"
    out = []
    if d.is_dir():
        for f in d.iterdir():
            if f.is_file() and f.suffix.lower() == ".txt":
                try:
                    st = f.stat()
                except OSError:
                    continue
                out.append({"name": f.name, "time": int(st.st_mtime), "size": st.st_size})
    out.sort(key=lambda c: c["time"], reverse=True)
    return out[:limit]


def crash_read(game: Path, name, max_chars=40000):
    name = _safe_name(name)
    p = game / "crash-reports" / name
    if p.suffix.lower() != ".txt" or not p.is_file():
        raise RuntimeError("Nicht gefunden.")
    text = p.read_text(encoding="utf-8", errors="replace")
    m = re.search(r"Description: (.+)", text)
    return {"text": text[:max_chars], "truncated": len(text) > max_chars, "summary": m.group(1).strip() if m else ""}


# ----------------------------------------------------------------------------- Instanz kopieren
def copy_instance_files(src: Path, dst: Path, with_worlds=False):
    """Kopiert den Instanzordner (ohne Logs/Absturzberichte/Fotos; Welten nur auf Wunsch)."""
    skip = {"logs", "crash-reports", "screenshots", "instance.json", ".cache"}
    if not with_worlds:
        skip.add("saves")
    dst.mkdir(parents=True, exist_ok=True)
    for item in src.iterdir():
        if item.name in skip:
            continue
        target = dst / item.name
        if item.is_dir():
            shutil.copytree(item, target, dirs_exist_ok=True)
        elif item.is_file():
            shutil.copy2(item, target)
