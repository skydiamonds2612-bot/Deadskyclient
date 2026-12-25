#!/usr/bin/env python3
"""
DeadSky Client (v2) - ein schlanker Minecraft-Java-Launcher (nur Python-Standardbibliothek).

Funktionen
  * Lädt den OFFIZIELLEN Minecraft-Client, Bibliotheken, Assets und die passende Java-Runtime von Mojang
  * Alle Release- (und optional Snapshot-)Versionen
  * Fabric Loader + DeadSky-Mod (Ingame-Menü, Rainbow-Module, Freunde), Mods in <Datenordner>/instances/*/mods
  * Login: Microsoft-Konto (Device-Code-Login), Besitzprüfung über die offiziellen Minecraft-Dienste
  * Einstellbarer RAM, eigener Java-Pfad, zusätzliche JVM-Argumente
  * Mod-Manager mit Modrinth- und CurseForge-Tab (inkl. Abhängigkeiten);
    Fabric API wird beim Start automatisch installiert
  * Pro Minecraft-Version und Loader eine eigene Instanz (eigener mods-Ordner)
  * Moderne Oberfläche im eigenen App-Fenster (Edge/Chrome), Freunde-Hub mit Fake-LAN-Tunnel

Start:  python launcher.py        (Python 3.9+, kein tkinter nötig)
Als fertige Programmdatei ohne Python: siehe build.py und README.md
"""
import collections
import hashlib
import hmac
import http.server
import json
import os
import platform
import re
import shlex
import secrets
import shutil
import subprocess
import sys
import tempfile
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
import webbrowser
import zipfile
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

try:  # aktuelle CA-Zertifikate, falls vorhanden (nötig bei manchen Python-Installationen unter macOS)
    import certifi
    os.environ.setdefault("SSL_CERT_FILE", certifi.where())
except ImportError:
    pass

import extras
import hub_client
import updater

# --------------------------------------------------------------------------- Konstanten
LAUNCHER_NAME = "DeadSky Client"
LAUNCHER_VERSION = "4"
# Minecraft-Namen (klein geschrieben), die noch nicht freigegebene Beta-Funktionen sehen
BETA_TESTERS = {"skydiamonds2612"}
# Minecraft-Namen mit Admin-Panel (zeigt die Hub-Statistik; der Hub verlangt zusaetzlich den Admin-Schluessel)
ADMINS = {"skydiamonds2612"}
UA = f"DeadSkyClient/{LAUNCHER_VERSION}"

MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
RESOURCES_URL = "https://resources.download.minecraft.net"
RUNTIME_ALL_URL = ("https://launchermeta.mojang.com/v1/products/java-runtime/"
                   "2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json")
FABRIC_META = "https://meta.fabricmc.net/v2"
QUILT_META = "https://meta.quiltmc.org/v3"
FORGE_PROMOS = "https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json"
FORGE_MAVEN = "https://maven.minecraftforge.net/net/minecraftforge/forge"
NEOFORGE_MAVEN = "https://maven.neoforged.net/releases/net/neoforged/neoforge"
NEOFORGE_VERSIONS = "https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge"
MODRINTH = "https://api.modrinth.com/v2"
CURSEFORGE = "https://api.curseforge.com/v1"

MS_DEVICE_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode"
MS_TOKEN_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token"
MS_SCOPE = "XboxLive.signin offline_access"
XBL_URL = "https://user.auth.xboxlive.com/user/authenticate"
XSTS_URL = "https://xsts.auth.xboxlive.com/xsts/authorize"
MC_LOGIN_URL = "https://api.minecraftservices.com/authentication/login_with_xbox"
MC_PROFILE_URL = "https://api.minecraftservices.com/minecraft/profile"

SYSTEM = platform.system()
OS_NAME = {"Windows": "windows", "Darwin": "osx"}.get(SYSTEM, "linux")
MACHINE = platform.machine().lower()
IS_ARM = MACHINE in ("arm64", "aarch64")
IS_32 = (not IS_ARM) and sys.maxsize <= 2 ** 32
OS_ARCH = "x86" if IS_32 else ("arm64" if IS_ARM else "x86_64")


def default_data_dir() -> Path:
    if OS_NAME == "windows":
        return Path(os.environ.get("APPDATA", Path.home())) / ".deadsky"
    if OS_NAME == "osx":
        return Path.home() / "Library" / "Application Support" / "deadsky"
    return Path.home() / ".deadsky"


def pointer_file() -> Path:
    """Kleine Datei, die sich den gewählten Installationsordner merkt (liegt immer am selben Ort)."""
    if OS_NAME == "windows":
        return Path(os.environ.get("APPDATA", Path.home())) / "DeadSky-Ort.txt"
    return default_data_dir().parent / ".deadsky-ort"


def data_dir() -> Path:
    try:
        chosen = pointer_file().read_text(encoding="utf-8").strip()
        if chosen:
            return Path(chosen)
    except OSError:
        pass
    return default_data_dir()


def set_root(path: Path):
    """Setzt den Installationsordner (und alle davon abgeleiteten Pfade) neu."""
    g = globals()
    g["ROOT"] = path
    g["VERSIONS"], g["LIBS"], g["ASSETS"] = path / "versions", path / "libraries", path / "assets"
    g["RUNTIME"], g["INSTANCES"], g["CONFIG"] = path / "runtime", path / "instances", path / "launcher_config.json"


def app_dir() -> Path:
    """Ordner mit den mitgelieferten Dateien (ui/, bundled_mods/) - auch in der gebauten Programmdatei."""
    return Path(getattr(sys, "_MEIPASS", Path(__file__).resolve().parent))


ROOT = data_dir()
VERSIONS = ROOT / "versions"
LIBS = ROOT / "libraries"
ASSETS = ROOT / "assets"
RUNTIME = ROOT / "runtime"
INSTANCES = ROOT / "instances"
BUNDLED_MODS = app_dir() / "bundled_mods"
MOD_CACHE = ROOT / "modcache"
UI_DIR = app_dir() / "ui"
DEFAULT_VERSION = "1.21.1"
CONFIG = ROOT / "launcher_config.json"

DEFAULT_CFG = {
    "mode": "microsoft",     # immer Microsoft (kein Offline-Modus)
    "name": "Player",
    "version": "",
    "instance": "",
    "snapshots": False,
    "fabric": True,
    "ram": 3072,
    "java": "",
    "jvm_args": "",
    "ms_client_id": "",
    "onboarded": False,
    "setup_done": False,
    "ms_account": {},
    "cf_key": "",
    "allow_offline": None,   # None = automatisch (an, wenn Offline-Konto)
    "auto_update": True,
    "lang": "",              # "" = noch nicht gewählt, "de" oder "en"
    "theme": "violet",
    "auto_backup": False,
    "mod_enabled": True,     # DeadSky-Mod an/aus (nicht deinstallieren)
    "dark": True,            # False = helles Design
    "hub_addr": "",
    "hub_key": "",
    "hub_id": "",
    "hub_secret": "",
}


# --------------------------------------------------------------------------- Hilfsfunktionen
def load_cfg() -> dict:
    cfg = dict(DEFAULT_CFG)
    try:
        cfg.update(json.loads(CONFIG.read_text(encoding="utf-8")))
    except Exception:
        pass
    cfg["mode"] = "microsoft"          # alte Offline-Einstellungen werden übernommen
    cfg["allow_offline"] = False
    return cfg


def save_cfg(cfg: dict) -> None:
    ROOT.mkdir(parents=True, exist_ok=True)
    CONFIG.write_text(json.dumps(cfg, indent=2), encoding="utf-8")


def sha1_file(path) -> str:
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def valid(path: Path, sha1=None, size=None) -> bool:
    """Datei vorhanden und plausibel? (Größe reicht, sonst SHA1)"""
    if not path.is_file():
        return False
    if size is not None:
        return path.stat().st_size == size
    if sha1:
        return sha1_file(path) == sha1
    return True


def http_json(url, data=None, headers=None, form=False):
    h = {"User-Agent": UA, "Accept": "application/json"}
    if headers:
        h.update(headers)
    body = None
    if data is not None:
        if form:
            body = urllib.parse.urlencode(data).encode()
            h["Content-Type"] = "application/x-www-form-urlencoded"
        else:
            body = json.dumps(data).encode()
            h["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=body, headers=h)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            return json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", "replace")
        try:
            obj = json.loads(raw)
        except Exception:
            raise RuntimeError(f"HTTP {e.code} bei {url}")
        if isinstance(obj, dict):
            obj["_status"] = e.code
            return obj
        raise RuntimeError(f"HTTP {e.code} bei {url}")


def fetch_json(url):
    r = http_json(url)
    if isinstance(r, dict) and "_status" in r:
        raise RuntimeError(f"HTTP {r['_status']} bei {url}")
    return r


def download(url, dest: Path, sha1=None, retries=3):
    dest.parent.mkdir(parents=True, exist_ok=True)
    tmp = Path(str(dest) + ".part")
    last = None
    for i in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=30) as r, open(tmp, "wb") as f:
                shutil.copyfileobj(r, f)
            if sha1 and sha1_file(tmp) != sha1:
                raise IOError("SHA1 stimmt nicht überein")
            os.replace(tmp, dest)
            return
        except Exception as e:  # noqa: BLE001
            last = e
            time.sleep(1 + i)
    raise RuntimeError(f"Download fehlgeschlagen: {url} ({last})")


def maven_path(name: str) -> str:
    parts = name.split(":")
    group, art, ver = parts[0], parts[1], parts[2]
    classifier = parts[3] if len(parts) > 3 else None
    ext = "jar"
    if "@" in ver:
        ver, ext = ver.split("@")
    fn = f"{art}-{ver}" + (f"-{classifier}" if classifier else "") + "." + ext
    return f"{group.replace('.', '/')}/{art}/{ver}/{fn}"


def offline_uuid(name: str) -> str:
    h = bytearray(hashlib.md5(("OfflinePlayer:" + name).encode("utf-8")).digest())
    h[6] = (h[6] & 0x0F) | 0x30
    h[8] = (h[8] & 0x3F) | 0x80
    return str(uuid.UUID(bytes=bytes(h)))


# --------------------------------------------------------------------------- Regeln / Versions-JSON
def rule_matches(r: dict) -> bool:
    if "features" in r:  # wir aktivieren keine optionalen Features (Demo, Auflösung, ...)
        return False
    o = r.get("os")
    if o:
        if "name" in o and o["name"] != OS_NAME:
            return False
        if "arch" in o and o["arch"] != OS_ARCH:
            return False
        if "version" in o and not re.match(o["version"], platform.version()):
            return False
    return True


def rules_allow(rules) -> bool:
    if not rules:
        return True
    allowed = False
    for r in rules:
        if rule_matches(r):
            allowed = r.get("action") == "allow"
    return allowed


def load_version(vid: str) -> dict:
    data = json.loads((VERSIONS / vid / f"{vid}.json").read_text(encoding="utf-8"))
    if "inheritsFrom" not in data:
        data["_jar_id"] = data.get("jar", vid)
        return data
    parent = load_version(data["inheritsFrom"])
    merged = dict(parent)
    for k, v in data.items():
        if k not in ("libraries", "arguments"):
            merged[k] = v
    merged["libraries"] = data.get("libraries", []) + parent.get("libraries", [])
    if "arguments" in data or "arguments" in parent:
        args = {"game": [], "jvm": []}
        for src in (parent, data):
            for t in args:
                args[t] += (src.get("arguments") or {}).get(t, [])
        merged["arguments"] = args
    merged["_jar_id"] = parent["_jar_id"]
    return merged


def flatten_args(items) -> list:
    out = []
    for it in items:
        if isinstance(it, str):
            out.append(it)
        elif rules_allow(it.get("rules")):
            v = it["value"]
            out += [v] if isinstance(v, str) else list(v)
    return out


def substitute(s: str, variables: dict) -> str:
    return re.sub(r"\$\{(\w+)\}", lambda m: str(variables.get(m.group(1), m.group(0))), s)


def cf_builtin_key():
    """Vom Entwickler eingebauter CurseForge-Schlüssel (cf_key.txt in der Programmdatei oder Umgebungsvariable)."""
    key = os.environ.get("DEADSKY_CF_KEY", "").strip()
    if key:
        return key
    try:
        for line in (app_dir() / "cf_key.txt").read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line and not line.startswith("#"):
                return line
    except OSError:
        pass
    return ""


# --------------------------------------------------------------------------- Microsoft-Login
def ms_builtin_id():
    """Von dir (dem Entwickler) einmal registrierte App-Kennung, fest in der Programmdatei: ms_client_id.txt oder Umgebungsvariable."""
    cid = os.environ.get("DEADSKY_MS_CLIENT_ID", "").strip()
    if cid:
        return cid
    try:
        for line in (app_dir() / "ms_client_id.txt").read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line and not line.startswith("#"):
                return line
    except OSError:
        pass
    return ""


def ms_device_flow(client_id, log, prompt=None, cancelled=None):
    r = http_json(MS_DEVICE_URL, {"client_id": client_id, "scope": MS_SCOPE}, form=True)
    if "device_code" not in r:
        raise RuntimeError(f"Microsoft-Login nicht möglich: {r.get('error_description', r)}")
    log(f">>> Öffne {r['verification_uri']} und gib den Code ein: {r['user_code']}")
    if prompt:
        prompt({"url": r["verification_uri"], "code": r["user_code"]})
    try:
        webbrowser.open(r["verification_uri"])
    except Exception:
        pass
    interval = int(r.get("interval", 5))
    deadline = time.time() + int(r.get("expires_in", 900))
    while time.time() < deadline:
        time.sleep(interval)
        if cancelled and cancelled():
            if prompt:
                prompt(None)
            raise RuntimeError("Anmeldung abgebrochen.")
        t = http_json(MS_TOKEN_URL, {
            "grant_type": "urn:ietf:params:oauth:grant-type:device_code",
            "client_id": client_id, "device_code": r["device_code"]}, form=True)
        if "access_token" in t:
            if prompt:
                prompt(None)
            return t
        err = t.get("error")
        if err == "authorization_pending":
            continue
        if err == "slow_down":
            interval += 5
            continue
        if prompt:
            prompt(None)
        raise RuntimeError(f"Login abgebrochen: {t.get('error_description', err)}")
    if prompt:
        prompt(None)
    raise RuntimeError("Login-Code abgelaufen.")


def ms_login(cfg, log, prompt=None, cancelled=None):
    """Gibt (name, uuid, minecraft_token) zurück."""
    cid = ms_builtin_id()
    if not cid:
        raise RuntimeError("Die Microsoft-Anmeldung ist in dieser Version noch nicht freigeschaltet.")
    acc = cfg.setdefault("ms_account", {})
    tok = None
    if acc.get("refresh_token"):
        t = http_json(MS_TOKEN_URL, {"grant_type": "refresh_token", "client_id": cid,
                                     "refresh_token": acc["refresh_token"], "scope": MS_SCOPE}, form=True)
        if "access_token" in t:
            tok = t
    if tok is None:
        tok = ms_device_flow(cid, log, prompt, cancelled)
    acc["refresh_token"] = tok.get("refresh_token", acc.get("refresh_token", ""))

    xbl = http_json(XBL_URL, {"Properties": {"AuthMethod": "RPS", "SiteName": "user.auth.xboxlive.com",
                                             "RpsTicket": "d=" + tok["access_token"]},
                              "RelyingParty": "http://auth.xboxlive.com", "TokenType": "JWT"})
    if "Token" not in xbl:
        raise RuntimeError(f"Xbox-Login fehlgeschlagen: {xbl}")
    uhs = xbl["DisplayClaims"]["xui"][0]["uhs"]
    xsts = http_json(XSTS_URL, {"Properties": {"SandboxId": "RETAIL", "UserTokens": [xbl["Token"]]},
                                "RelyingParty": "rp://api.minecraftservices.com/", "TokenType": "JWT"})
    if "Token" not in xsts:
        raise RuntimeError("XSTS-Login fehlgeschlagen (Xbox-Profil/Alterseinstellung des Kontos prüfen): "
                           f"{xsts.get('XErr', xsts)}")
    mc = http_json(MC_LOGIN_URL, {"identityToken": f"XBL3.0 x={uhs};{xsts['Token']}"})
    if "access_token" not in mc:
        raise RuntimeError(f"Minecraft-Login fehlgeschlagen: {mc}")
    prof = http_json(MC_PROFILE_URL, headers={"Authorization": "Bearer " + mc["access_token"]})
    if "id" not in prof:
        raise RuntimeError("Dieses Konto besitzt kein Minecraft: Java Edition.")
    pid = prof["id"]
    pid = f"{pid[0:8]}-{pid[8:12]}-{pid[12:16]}-{pid[16:20]}-{pid[20:]}"
    acc["name"], acc["uuid"] = prof["name"], pid
    return prof["name"], pid, mc["access_token"]


# --------------------------------------------------------------------------- Mods (Modrinth / CurseForge)
MR_FABRIC_API = "P7dR8mSH"      # Modrinth-ID von Fabric API
CF_FABRIC_API = "306612"        # CurseForge-ID von Fabric API


def glob_escape(s: str) -> str:
    return re.sub(r"([\[\]*?])", r"[\1]", s)


def instance_dir(mc: str, fabric: bool) -> Path:
    return INSTANCES / f"{mc}-{'fabric' if fabric else 'vanilla'}"


# --------------------------------------------------------------------------- Instanzen
LOADERS = ("vanilla", "fabric", "quilt", "forge", "neoforge")
LOADER_TITLES = {"vanilla": "Vanilla", "fabric": "Fabric", "quilt": "Quilt", "forge": "Forge", "neoforge": "NeoForge"}


def slugify(text: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", str(text).lower()).strip("-")[:40] or "instanz"


def instance_load(iid: str):
    """Lädt eine Instanz anhand ihrer ID; None, wenn es sie nicht gibt."""
    iid = os.path.basename(str(iid or ""))
    f = INSTANCES / iid / "instance.json"
    if not iid or not f.is_file():
        return None
    try:
        data = json.loads(f.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
    data["id"] = iid
    data["dir"] = str(INSTANCES / iid)
    data.setdefault("loader", "vanilla")
    data.setdefault("loader_version", "")
    data.setdefault("deadsky", data.get("loader") == "fabric")
    data.setdefault("ram", 0)
    data.setdefault("playtime", 0)
    return data


def instance_save(inst: dict) -> None:
    d = INSTANCES / inst["id"]
    d.mkdir(parents=True, exist_ok=True)
    data = {k: v for k, v in inst.items() if k not in ("id", "dir")}
    (d / "instance.json").write_text(json.dumps(data, indent=1, ensure_ascii=False), encoding="utf-8")


def instance_list():
    out = []
    if INSTANCES.is_dir():
        for d in sorted(INSTANCES.iterdir(), key=lambda p: p.name.lower()):
            inst = instance_load(d.name) if d.is_dir() else None
            if inst:
                out.append(inst)
    return out


def instance_new(name, mc, loader="vanilla", loader_version="", **extra):
    if loader not in LOADERS:
        raise RuntimeError("Unbekannter Loader.")
    if not mc:
        raise RuntimeError("Bitte eine Minecraft-Version wählen.")
    base = slugify(name)
    iid, n = base, 2
    while (INSTANCES / iid).exists():
        iid, n = f"{base}-{n}", n + 1
    inst = {"id": iid, "name": str(name).strip()[:40] or "Instanz", "mc": mc, "loader": loader,
            "loader_version": loader_version, "created": int(time.time()), "source": "manuell",
            "deadsky": loader == "fabric", "ram": 0, "playtime": 0, "last_played": 0, "icon": ""}
    inst.update(extra)
    (INSTANCES / iid / "mods").mkdir(parents=True, exist_ok=True)
    instance_save(inst)
    return instance_load(iid)


def resolve_instance(cfg):
    """Die aktive Instanz - oder der "Schnellstart" aus Version + Fabric-Schalter (alte Ordner bleiben erhalten)."""
    inst = instance_load(cfg.get("instance", ""))
    if inst:
        return inst
    mc = cfg.get("version", "")
    fabric = bool(cfg.get("fabric", False))
    return {"id": "", "name": "Schnellstart", "mc": mc, "loader": "fabric" if fabric else "vanilla",
            "loader_version": "", "dir": str(instance_dir(mc, fabric)), "deadsky": fabric, "ram": 0,
            "playtime": 0, "source": "schnellstart"}


def safe_join(base: Path, rel: str):
    """Pfad innerhalb von base - verhindert, dass Archive außerhalb schreiben."""
    rel = str(rel).replace("\\", "/").lstrip("/")
    dest = (base / rel).resolve()
    root = base.resolve()
    if dest != root and root not in dest.parents:
        return None
    return dest


class ManualDownload(Exception):
    """CurseForge-Mod, den der Autor nicht über Launcher-APIs freigegeben hat."""

    def __init__(self, title, page):
        super().__init__(f"{title}: Der Autor erlaubt keinen Download über Launcher. "
                         f"Bitte manuell von {page} laden und in den Mods-Ordner legen.")
        self.page = page


def mr_search(query, mc, loader="fabric"):
    facets = [["project_type:mod"], [f"versions:{mc}"]]
    if loader != "vanilla":
        facets.append([f"categories:{loader}"])
    params = {"query": query, "facets": json.dumps(facets), "limit": 30,
              "index": "relevance" if query else "downloads"}
    r = fetch_json(f"{MODRINTH}/search?" + urllib.parse.urlencode(params))
    return [{"source": "modrinth", "id": h["project_id"], "title": h["title"],
             "author": h.get("author", ""), "desc": h.get("description", ""),
             "downloads": h.get("downloads", 0), "icon": h.get("icon_url") or "",
             "page": f"https://modrinth.com/mod/{h.get('slug', h['project_id'])}"} for h in r["hits"]]


PACK_KINDS = {"shader": ("shader", "shaderpacks"), "resourcepack": ("resourcepack", "resourcepacks")}


def mr_search_pack(query, mc, kind):
    ptype = PACK_KINDS[kind][0]
    facets = [[f"project_type:{ptype}"], [f"versions:{mc}"]]
    params = {"query": query, "facets": json.dumps(facets), "limit": 30,
              "index": "relevance" if query else "downloads"}
    r = fetch_json(f"{MODRINTH}/search?" + urllib.parse.urlencode(params))
    return [{"source": "modrinth", "id": h["project_id"], "title": h["title"],
             "author": h.get("author", ""), "desc": h.get("description", ""),
             "downloads": h.get("downloads", 0), "icon": h.get("icon_url") or "",
             "page": f"https://modrinth.com/{ptype}/{h.get('slug', h['project_id'])}"} for h in r["hits"]]


def mr_install_pack(pid, mc, dest: Path, log):
    """Laedt die passende Version eines Shader- oder Ressourcenpakets in den Zielordner."""
    params = {"game_versions": json.dumps([mc])}
    vs = fetch_json(f"{MODRINTH}/project/{pid}/version?" + urllib.parse.urlencode(params))
    if not vs:
        raise RuntimeError(f"Keine Version für Minecraft {mc} vorhanden.")
    v = next((x for x in vs if x.get("version_type") == "release"), vs[0])
    f = next((x for x in v["files"] if x.get("primary")), v["files"][0])
    fn = os.path.basename(f["filename"])
    if not fn or fn.startswith("."):
        raise RuntimeError("Ungültiger Dateiname in der Quelle.")
    dest.mkdir(parents=True, exist_ok=True)
    log(f"Lade {fn} ...")
    download(f["url"], dest / fn, f.get("hashes", {}).get("sha1"))
    return fn


def mr_pick(pid, mc, loader="fabric"):
    params = {"game_versions": json.dumps([mc]), "loaders": json.dumps([loader])}
    vs = fetch_json(f"{MODRINTH}/project/{pid}/version?" + urllib.parse.urlencode(params))
    if not vs:
        raise RuntimeError(f"Keine {loader.capitalize()}-Version für Minecraft {mc} vorhanden.")
    v = next((x for x in vs if x.get("version_type") == "release"), vs[0])
    f = next((x for x in v["files"] if x.get("primary")), v["files"][0])
    deps = []
    for d in v.get("dependencies", []):
        if d.get("dependency_type") != "required":
            continue
        dpid = d.get("project_id")
        if not dpid and d.get("version_id"):
            dpid = fetch_json(f"{MODRINTH}/version/{d['version_id']}")["project_id"]
        if dpid:
            deps.append({"source": "modrinth", "id": dpid})
    return {"filename": f["filename"], "url": f["url"], "sha1": f.get("hashes", {}).get("sha1"), "deps": deps}


def cf_json(path, params, key):
    if not key:
        raise RuntimeError("Für CurseForge wird ein (kostenloser) API-Key benötigt - Feld oben im Tab.")
    r = http_json(f"{CURSEFORGE}{path}?" + urllib.parse.urlencode(params), headers={"x-api-key": key})
    if isinstance(r, dict) and "_status" in r:
        raise RuntimeError(f"CurseForge: HTTP {r['_status']} (API-Key korrekt?)")
    return r


CF_LOADER = {"fabric": 4, "forge": 1, "quilt": 5, "neoforge": 6}


def cf_search(query, mc, key, loader="fabric"):
    params = {"gameId": 432, "classId": 6, "gameVersion": mc,
              "sortField": 2, "sortOrder": "desc", "pageSize": 30}
    if loader in CF_LOADER:
        params["modLoaderType"] = CF_LOADER[loader]
    if query:
        params["searchFilter"] = query
    r = cf_json("/mods/search", params, key)
    return [{"source": "curseforge", "id": m["id"], "title": m["name"],
             "author": ", ".join(a["name"] for a in m.get("authors", [])),
             "desc": m.get("summary", ""), "downloads": int(m.get("downloadCount", 0)),
             "icon": (m.get("logo") or {}).get("thumbnailUrl") or "",
             "page": m.get("links", {}).get("websiteUrl", "")} for m in r["data"]]


def cf_pick(mid, mc, key, page="", loader="fabric"):
    params = {"gameVersion": mc, "pageSize": 30}
    if loader in CF_LOADER:
        params["modLoaderType"] = CF_LOADER[loader]
    r = cf_json(f"/mods/{mid}/files", params, key)
    files = sorted(r["data"], key=lambda x: x["fileDate"], reverse=True)
    if not files:
        raise RuntimeError(f"Keine {loader.capitalize()}-Datei für Minecraft {mc} vorhanden.")
    f = next((x for x in files if x.get("releaseType") == 1), files[0])
    if not f.get("downloadUrl"):
        raise ManualDownload(f["fileName"], page or f"https://www.curseforge.com/projects/{mid}")
    sha1 = next((h["value"] for h in f.get("hashes", []) if h.get("algo") == 1), None)
    deps = [{"source": "curseforge", "id": d["modId"]}
            for d in f.get("dependencies", []) if d.get("relationType") == 3]
    return {"filename": f["fileName"], "url": f["downloadUrl"], "sha1": sha1, "deps": deps}


def meta_load(mods: Path) -> dict:
    try:
        return json.loads((mods / ".deadsky_mods.json").read_text(encoding="utf-8"))
    except Exception:
        return {}


def meta_save(mods: Path, meta: dict) -> None:
    mods.mkdir(parents=True, exist_ok=True)
    (mods / ".deadsky_mods.json").write_text(json.dumps(meta, indent=1), encoding="utf-8")


def is_installed(mods: Path, meta: dict, source: str, mid) -> bool:
    for fn, m in meta.items():
        if m.get("source") == source and str(m.get("id")) == str(mid) and (mods / fn).exists():
            return True
    fid = MR_FABRIC_API if source == "modrinth" else CF_FABRIC_API
    if str(mid) == fid and mods.is_dir():  # auch manuell abgelegtes Fabric API erkennen
        return any(p.name.lower().startswith("fabric-api") for p in mods.glob("*.jar"))
    return False


def install_mod(hit, mc, mods: Path, key, log, top=True, seen=None, loader="fabric"):
    """Installiert eine Mod samt benötigter Abhängigkeiten in den mods-Ordner."""
    seen = set() if seen is None else seen
    sid = (hit["source"], str(hit["id"]))
    if sid in seen:
        return
    seen.add(sid)
    mods.mkdir(parents=True, exist_ok=True)
    if not top and is_installed(mods, meta_load(mods), *sid):
        return
    if hit["source"] == "modrinth":
        pick = mr_pick(hit["id"], mc, loader)
    else:
        pick = cf_pick(hit["id"], mc, key, hit.get("page", ""), loader)
    fn = os.path.basename(pick["filename"])
    if not fn or fn.startswith("."):
        raise RuntimeError("Ungültiger Dateiname in der Mod-Quelle.")
    for dep in pick["deps"]:  # Abhängigkeiten zuerst
        try:
            install_mod(dep, mc, mods, key, log, False, seen, loader)
        except Exception as e:  # noqa: BLE001
            log(f"  Abhängigkeit {dep['id']} nicht installiert: {e}")
    log(f"Lade {fn} ...")
    download(pick["url"], mods / fn, pick["sha1"])
    meta = meta_load(mods)
    for old, m in list(meta.items()):  # alte Version derselben Mod ersetzen
        if (m.get("source"), str(m.get("id"))) == sid and old != fn:
            (mods / old).unlink(missing_ok=True)
            del meta[old]
    meta[fn] = {"source": hit["source"], "id": hit["id"], "title": hit.get("title", fn),
                "icon": str(hit.get("icon") or "")[:300]}
    meta_save(mods, meta)
    log(f"Installiert: {fn}")


# Welche Minecraft-Versionen eine mitgelieferte Mod-Jar abdeckt (Schlüssel = Version, gegen die sie gebaut wurde).
MOD_COVERS = {
    "1.19.2": ["1.19.1", "1.19.2"],
    "1.20.1": ["1.20", "1.20.1"],
    "1.20.4": ["1.20.2", "1.20.3", "1.20.4"],
    "1.20.6": ["1.20.5", "1.20.6"],
    "1.21.1": ["1.21", "1.21.1"],
    "1.21.3": ["1.21.2", "1.21.3"],
    "1.21.4": ["1.21.4"],
    "1.21.11": ["1.21.11"],
    "26.1": ["26.1", "26.1.1", "26.1.2"],
    "26.2": ["26.2"],
    "26.3": ["26.3"],
    "26.4": ["26.4"],
    "26.4.1": ["26.4.1"],
}


def _jar_key(p: Path):
    m = re.match(r"deadsky-client-(.+?)-\d", p.name)
    return m.group(1) if m else None


def _mod_dirs():
    """Orte, an denen DeadSky-Mod-Jars liegen: eingebaut (nur Entwickler-Builds) und der Nachlade-Ordner."""
    return [BUNDLED_MODS, MOD_CACHE]


def bundled_mod_jars(mc):
    """Vorhandene Jar(s), die zur Minecraft-Version passen (auch wenn sie für eine Nachbarversion gebaut wurde)."""
    keys = {k for k, covered in MOD_COVERS.items() if mc == k or mc in covered}
    keys.add(mc)
    out = []
    for d in _mod_dirs():
        if d.is_dir():
            out += [p for p in d.glob("deadsky-client-*.jar")
                    if _jar_key(p) in keys and "sources" not in p.name and "dev" not in p.name]
    return sorted(out, key=lambda p: p.name)


def bundled_versions():
    """Versionen mit DeadSky-Mod. Die Programmdatei ist nur die Startdatei: Die Mod wird beim ersten Start
    aus dem neuesten Release nachgeladen, daher gelten alle Versionen aus MOD_COVERS."""
    out = set()
    for covered in MOD_COVERS.values():
        out.update(covered)
    return out


def ensure_release_mod(mc, log):
    """Laedt die zur Minecraft-Version passende DeadSky-Mod aus dem neuesten Release nach (einmalig, danach
    nur wenn es eine neuere gibt). Ohne Internet bleibt eine schon geladene Jar nutzbar."""
    keys = {k for k, covered in MOD_COVERS.items() if mc == k or mc in covered}
    keys.add(mc)
    try:
        rel = fetch_json("https://api.github.com/repos/skydiamonds2612-bot/Deadskyclient/releases/latest")
    except Exception as e:  # noqa: BLE001
        if not bundled_mod_jars(mc):
            log(f"DeadSky-Mod konnte nicht geladen werden (kein Internet?): {e}")
        return
    hits = []
    for a in rel.get("assets", []):
        name = a.get("name", "")
        if name.startswith("deadsky-client-") and name.endswith(".jar") and "sources" not in name and "dev" not in name \
                and _jar_key(Path(name)) in keys:
            hits.append(a)
    if not hits:
        return
    a = sorted(hits, key=lambda x: x["name"])[-1]
    dest = MOD_CACHE / a["name"]
    want = str(a.get("digest") or "")
    want = want.removeprefix("sha256:").lower() if want.startswith("sha256:") else ""

    def sha256_of(path):
        h = hashlib.sha256()
        h.update(path.read_bytes())
        return h.hexdigest()

    if dest.exists() and (not want or sha256_of(dest) == want):
        return
    log(f"Lade DeadSky-Mod: {a['name']}")
    download(a["browser_download_url"], dest)
    if want and sha256_of(dest) != want:
        dest.unlink(missing_ok=True)
        raise RuntimeError("DeadSky-Mod: Prüfsumme stimmt nicht überein")
    for old in MOD_CACHE.glob("deadsky-client-*.jar"):
        if old.name != dest.name and _jar_key(old) == _jar_key(dest):
            old.unlink(missing_ok=True)


def _same_file(a: Path, b: Path):
    """Vergleicht den Inhalt (nicht nur die Groesse), damit eine neue Mod-Version immer ersetzt wird."""
    try:
        import hashlib
        return hashlib.sha1(a.read_bytes()).digest() == hashlib.sha1(b.read_bytes()).digest()
    except OSError:
        return None


MOD_ON = {"v": True}


def install_bundled_mods(mc, mods: Path, log):
    """Kopiert die mitgelieferte DeadSky-Mod (passend zur Minecraft-Version) in den mods-Ordner.
    Ist die Mod im Launcher ausgeschaltet, wird sie aus dem mods-Ordner genommen (bleibt aber im Launcher)."""
    if not MOD_ON["v"]:
        if mods.is_dir():
            meta = meta_load(mods)
            for old in mods.glob("deadsky-client-*.jar"):
                old.unlink(missing_ok=True)
                meta.pop(old.name, None)
            meta_save(mods, meta)
        return
    try:
        ensure_release_mod(mc, log)
    except Exception as e:  # noqa: BLE001
        log(f"DeadSky-Mod konnte nicht nachgeladen werden: {e}")
    jars = bundled_mod_jars(mc)
    if not jars:
        return
    jar = jars[-1]
    mods.mkdir(parents=True, exist_ok=True)
    meta = meta_load(mods)
    for old in mods.glob("deadsky-client-*.jar"):
        if old.name != jar.name:
            old.unlink(missing_ok=True)
            meta.pop(old.name, None)
    dest = mods / jar.name
    if not dest.exists() or dest.stat().st_size != jar.stat().st_size or _same_file(dest, jar) is False:
        shutil.copyfile(jar, dest)
        log(f"DeadSky-Mod installiert: {jar.name}")
    meta[jar.name] = {"source": "mitgeliefert", "id": "deadsky", "title": "DeadSky Client"}
    meta_save(mods, meta)


def is_deadsky_jar(fn: str) -> bool:
    return os.path.basename(fn).startswith("deadsky-client-")


def list_installed(mods: Path):
    """DeadSky-Mod steht immer ganz oben, danach der Rest."""
    meta = meta_load(mods)
    out = []
    for p in sorted(mods.glob("*.jar")) if mods.is_dir() else []:
        m = meta.get(p.name, {})
        out.append((p.name, m.get("title", ""), m.get("source", "manuell"), m.get("icon", "")))
    return sorted(out, key=lambda x: (not is_deadsky_jar(x[0]), x[0].lower()))


_BASE_TRIED = set()


def ensure_base_mods(mc, mods: Path, key, log):
    """Als Erstes: Fabric API und die DeadSky-Mod, damit sie immer vorhanden sind."""
    mods.mkdir(parents=True, exist_ok=True)
    try:
        if not is_installed(mods, meta_load(mods), "modrinth", MR_FABRIC_API) and (mc, str(mods)) not in _BASE_TRIED:
            _BASE_TRIED.add((mc, str(mods)))
            install_mod({"source": "modrinth", "id": MR_FABRIC_API, "title": "Fabric API"}, mc, mods, key, log)
    except Exception as e:  # noqa: BLE001
        log(f"Fabric API konnte nicht installiert werden: {e}")
    try:
        install_bundled_mods(mc, mods, log)
    except Exception as e:  # noqa: BLE001
        log(f"DeadSky-Mod konnte nicht installiert werden: {e}")


def remove_mod(mods: Path, fn: str) -> None:
    fn = os.path.basename(fn)
    if is_deadsky_jar(fn):
        raise RuntimeError("Die DeadSky-Mod gehört fest zum Client und kann nicht entfernt werden.")
    (mods / fn).unlink(missing_ok=True)
    meta = meta_load(mods)
    meta.pop(fn, None)
    meta_save(mods, meta)


# --------------------------------------------------------------------------- Kernlogik
# --------------------------------------------------------------------------- Modpacks
MRPACK_LOADERS = {"fabric-loader": "fabric", "quilt-loader": "quilt", "forge": "forge", "neoforge": "neoforge"}


def mr_search_packs(query):
    facets = [["project_type:modpack"]]
    params = {"query": query, "facets": json.dumps(facets), "limit": 30,
              "index": "relevance" if query else "downloads"}
    r = fetch_json(f"{MODRINTH}/search?" + urllib.parse.urlencode(params))
    return [{"source": "modrinth", "id": h["project_id"], "title": h["title"], "author": h.get("author", ""),
             "desc": h.get("description", ""), "downloads": h.get("downloads", 0), "icon": h.get("icon_url") or "",
             "page": f"https://modrinth.com/modpack/{h.get('slug', h['project_id'])}"} for h in r["hits"]]


def mr_pack_file(pid):
    vs = fetch_json(f"{MODRINTH}/project/{pid}/version")
    if not vs:
        raise RuntimeError("Dieses Modpack hat keine Dateien.")
    v = next((x for x in vs if x.get("version_type") == "release"), vs[0])
    f = next((x for x in v["files"] if x.get("primary")), v["files"][0])
    return f["url"], f["filename"], v.get("name", "")


def cf_search_packs(query, key):
    params = {"gameId": 432, "classId": 4471, "sortField": 2, "sortOrder": "desc", "pageSize": 30}
    if query:
        params["searchFilter"] = query
    r = cf_json("/mods/search", params, key)
    return [{"source": "curseforge", "id": m["id"], "title": m["name"],
             "author": ", ".join(a["name"] for a in m.get("authors", [])), "desc": m.get("summary", ""),
             "downloads": int(m.get("downloadCount", 0)), "icon": (m.get("logo") or {}).get("thumbnailUrl") or "",
             "page": m.get("links", {}).get("websiteUrl", "")} for m in r["data"]]


def cf_file_url(f):
    """Download-Adresse einer CurseForge-Datei; falls der Autor sie sperrt, hilft meist der CDN-Pfad."""
    if f.get("downloadUrl"):
        return f["downloadUrl"]
    fid = int(f["id"])
    return f"https://edge.forgecdn.net/files/{fid // 1000}/{fid % 1000}/{urllib.parse.quote(f['fileName'])}"


def cf_pack_file(mid, key):
    r = cf_json(f"/mods/{mid}/files", {"pageSize": 20}, key)
    files = sorted(r["data"], key=lambda x: x["fileDate"], reverse=True)
    if not files:
        raise RuntimeError("Dieses Modpack hat keine Dateien.")
    f = next((x for x in files if x.get("releaseType") == 1), files[0])
    return cf_file_url(f), f["fileName"], f.get("displayName", "")


def _extract_overrides(z: zipfile.ZipFile, prefixes, game: Path):
    for m in z.infolist():
        for pre in prefixes:
            if m.filename.startswith(pre + "/") and not m.is_dir():
                dest = safe_join(game, m.filename[len(pre) + 1:])
                if dest is None:
                    break
                dest.parent.mkdir(parents=True, exist_ok=True)
                with z.open(m) as src, open(dest, "wb") as out:
                    shutil.copyfileobj(src, out)
                break


def _download_many(jobs, label, progress, workers=8):
    """jobs: Liste (url, dest, sha1). Fehler einzelner Dateien werden gesammelt statt alles abzubrechen."""
    failed = []
    total = len(jobs)
    if not total:
        return failed
    progress(0, total, label)
    done = 0
    with ThreadPoolExecutor(workers) as ex:
        futs = {ex.submit(download, u, d, sh): (u, d) for u, d, sh in jobs}
        for f in as_completed(futs):
            try:
                f.result()
            except Exception as e:  # noqa: BLE001
                failed.append(f"{futs[f][1].name}: {e}")
            done += 1
            progress(done, total, label)
    return failed


def import_mrpack(path: Path, log, progress, name=None, icon=""):
    with zipfile.ZipFile(path) as z:
        index = json.loads(z.read("modrinth.index.json").decode("utf-8"))
        deps = index.get("dependencies", {})
        mc = deps.get("minecraft")
        loader, lver = "vanilla", ""
        for k, v in deps.items():
            if k in MRPACK_LOADERS:
                loader, lver = MRPACK_LOADERS[k], str(v)
        if not mc:
            raise RuntimeError("Das Modpack nennt keine Minecraft-Version.")
        inst = instance_new(name or index.get("name") or path.stem, mc, loader, lver, source="modrinth",
                            pack_version=str(index.get("versionId", "")), icon=icon)
        game = Path(inst["dir"])
        log(f"Modpack: {inst['name']} (Minecraft {mc}, {LOADER_TITLES[loader]} {lver})")
        jobs = []
        for f in index.get("files", []):
            if (f.get("env") or {}).get("client") == "unsupported":
                continue
            dest = safe_join(game, f.get("path", ""))
            urls = f.get("downloads") or []
            if dest is None or not urls:
                continue
            jobs.append((urls[0], dest, (f.get("hashes") or {}).get("sha1")))
        failed = _download_many(jobs, "Modpack-Dateien", progress)
        _extract_overrides(z, ("overrides", "client-overrides"), game)
    if failed:
        log(f"{len(failed)} Dateien konnten nicht geladen werden: " + "; ".join(failed[:5]))
    inst["deadsky"] = loader == "fabric"
    instance_save(inst)
    return inst


def import_cfpack(path: Path, key, log, progress, name=None, icon=""):
    with zipfile.ZipFile(path) as z:
        man = json.loads(z.read("manifest.json").decode("utf-8"))
        mc = man.get("minecraft", {}).get("version")
        loaders = man.get("minecraft", {}).get("modLoaders", [])
        pick = next((l for l in loaders if l.get("primary")), loaders[0] if loaders else None)
        loader, lver = "vanilla", ""
        if pick:
            kind, _, ver = str(pick.get("id", "")).partition("-")
            if kind in LOADERS:
                loader, lver = kind, ver
        if not mc:
            raise RuntimeError("Das Modpack nennt keine Minecraft-Version.")
        inst = instance_new(name or man.get("name") or path.stem, mc, loader, lver, source="curseforge",
                            pack_version=str(man.get("version", "")), icon=icon)
        game = Path(inst["dir"])
        log(f"Modpack: {inst['name']} (Minecraft {mc}, {LOADER_TITLES[loader]} {lver})")
        ids = [int(f["fileID"]) for f in man.get("files", []) if f.get("required", True)]
        pids = list({int(f["projectID"]) for f in man.get("files", []) if f.get("required", True)})
        infos = {}
        for i in range(0, len(ids), 100):
            r = http_json(f"{CURSEFORGE}/mods/files", data={"fileIds": ids[i:i + 100]}, headers={"x-api-key": key})
            if isinstance(r, dict) and "_status" in r:
                raise RuntimeError(f"CurseForge: HTTP {r['_status']} (API-Key korrekt?)")
            for f in r.get("data", []):
                infos[int(f["id"])] = f
        classes = {}
        for i in range(0, len(pids), 100):
            r = http_json(f"{CURSEFORGE}/mods", data={"modIds": pids[i:i + 100]}, headers={"x-api-key": key})
            for m in (r.get("data", []) if isinstance(r, dict) else []):
                classes[int(m["id"])] = m.get("classId")
        folders = {12: "resourcepacks", 6552: "shaderpacks", 6945: "datapacks"}
        jobs = []
        for f in infos.values():
            sub = folders.get(classes.get(int(f.get("modId", 0))), "mods")
            sha1 = next((h["value"] for h in f.get("hashes", []) if h.get("algo") == 1), None)
            jobs.append((cf_file_url(f), game / sub / os.path.basename(f["fileName"]), sha1))
        failed = _download_many(jobs, "Modpack-Dateien", progress)
        _extract_overrides(z, (man.get("overrides") or "overrides",), game)
    if failed:
        log(f"{len(failed)} Dateien konnten nicht geladen werden: " + "; ".join(failed[:5]))
    inst["deadsky"] = loader == "fabric"
    instance_save(inst)
    return inst


def import_pack_file(path: Path, key, log, progress, name=None, icon=""):
    with zipfile.ZipFile(path) as z:
        names = set(z.namelist())
    if "modrinth.index.json" in names:
        return import_mrpack(path, log, progress, name, icon)
    if "manifest.json" in names:
        return import_cfpack(path, key, log, progress, name, icon)
    raise RuntimeError("Das ist kein Modpack (weder .mrpack noch CurseForge-ZIP).")


def pick_file_dialog():
    """Datei-Auswahlfenster (nur auf dem eigenen Rechner); gibt den Pfad oder "" zurück."""
    try:
        import tkinter
        from tkinter import filedialog
        root = tkinter.Tk()
        root.withdraw()
        root.attributes("-topmost", True)
        p = filedialog.askopenfilename(title="Modpack wählen", filetypes=[("Modpack", "*.mrpack *.zip"), ("Alle", "*.*")])
        root.destroy()
        return p or ""
    except Exception:  # noqa: BLE001
        return ""


def forge_latest(mc):
    promos = fetch_json(FORGE_PROMOS).get("promos", {})
    v = promos.get(f"{mc}-recommended") or promos.get(f"{mc}-latest")
    if not v:
        raise RuntimeError(f"Für Minecraft {mc} gibt es kein Forge.")
    return v


def neoforge_latest(mc):
    parts = mc.split(".")
    if len(parts) < 2 or parts[0] != "1":
        raise RuntimeError(f"Für Minecraft {mc} gibt es kein NeoForge.")
    prefix = f"{parts[1]}.{parts[2] if len(parts) > 2 else '0'}."
    versions = fetch_json(NEOFORGE_VERSIONS).get("versions", [])
    cand = [v for v in versions if v.startswith(prefix)]
    stable = [v for v in cand if "-" not in v]
    pool = stable or cand
    if not pool:
        raise RuntimeError(f"Für Minecraft {mc} gibt es kein NeoForge.")
    return pool[-1]


class Core:
    def __init__(self, cfg, log, progress, extra_jvm=None):
        self.cfg, self.log, self.progress = cfg, log, progress
        self.extra_jvm = list(extra_jvm or [])
        self.on_login = None
        self.quick = ""
        self.inst = resolve_instance(cfg)
        self.game = Path(self.inst["dir"])

    def ensure_fabric_api(self):
        mods = self.game / "mods"
        mods.mkdir(parents=True, exist_ok=True)
        if is_installed(mods, meta_load(mods), "modrinth", MR_FABRIC_API):
            return
        try:
            self.log("Installiere Fabric API ...")
            install_mod({"source": "modrinth", "id": MR_FABRIC_API, "title": "Fabric API"},
                        self.inst["mc"], mods, "", self.log)
        except Exception as e:  # noqa: BLE001
            self.log(f"Fabric API konnte nicht installiert werden: {e}")

    # -- Downloads
    def download_all(self, tasks, label):
        todo = [t for t in tasks if not valid(t[1], t[2], t[3])]
        total = len(todo)
        if not total:
            return
        self.progress(0, total, label)
        done = 0
        with ThreadPoolExecutor(16) as ex:
            futs = [ex.submit(download, u, p, s) for u, p, s, _ in todo]
            for f in as_completed(futs):
                f.result()
                done += 1
                self.progress(done, total, label)

    # -- Versionen
    def install_version(self, mc, loader="vanilla", lver=""):
        self.log(f"Prüfe Version {mc} ...")
        vjson = VERSIONS / mc / f"{mc}.json"
        try:
            manifest = fetch_json(MANIFEST_URL)
            entry = next((v for v in manifest["versions"] if v["id"] == mc), None)
            if entry:
                if not valid(vjson, entry.get("sha1")):
                    download(entry["url"], vjson, entry.get("sha1"))
            elif not vjson.exists():
                raise RuntimeError(f"Version {mc} nicht gefunden.")
        except (OSError, RuntimeError) as e:
            if not vjson.exists():
                raise
            self.log(f"Kein Zugriff auf Mojang ({e}) - nutze die installierte Version.")
        if loader == "vanilla":
            return mc
        if loader in ("fabric", "quilt"):
            return self._install_fabric_like(mc, loader, lver)
        if loader in ("forge", "neoforge"):
            return self._install_forge_like(mc, loader, lver)
        raise RuntimeError(f"Unbekannter Loader: {loader}")

    def _install_fabric_like(self, mc, loader, lver):
        base = FABRIC_META if loader == "fabric" else QUILT_META
        title = LOADER_TITLES[loader]
        try:
            q = urllib.parse.quote(mc)
            loaders = fetch_json(f"{base}/versions/loader/{q}")
            if not loaders:
                raise RuntimeError(f"{title} unterstützt Minecraft {mc} nicht.")
            if lver:
                pick = lver
            else:
                stable = [l for l in loaders if l["loader"].get("stable", "-" not in l["loader"]["version"])]
                pick = (stable or loaders)[0]["loader"]["version"]
            prof = fetch_json(f"{base}/versions/loader/{q}/{pick}/profile/json")
            pdir = VERSIONS / prof["id"]
            pdir.mkdir(parents=True, exist_ok=True)
            (pdir / f"{prof['id']}.json").write_text(json.dumps(prof), encoding="utf-8")
            self.log(f"{title} Loader {pick}")
            return prof["id"]
        except (OSError, RuntimeError) as e:
            local = [d for d in VERSIONS.glob(f"{loader}-loader-*-{glob_escape(mc)}")
                     if (d / f"{d.name}.json").exists()]
            if not local:
                raise
            local.sort(key=lambda d: d.stat().st_mtime)
            self.log(f"{title}-Meta nicht erreichbar ({e}) - nutze {local[-1].name}.")
            return local[-1].name

    def _install_forge_like(self, mc, loader, lver):
        title = LOADER_TITLES[loader]
        if loader == "forge":
            fv = lver or forge_latest(mc)
            vid = f"{mc}-forge-{fv}"
            url = f"{FORGE_MAVEN}/{mc}-{fv}/forge-{mc}-{fv}-installer.jar"
        else:
            fv = lver or neoforge_latest(mc)
            vid = f"neoforge-{fv}"
            url = f"{NEOFORGE_MAVEN}/{fv}/neoforge-{fv}-installer.jar"
        if (VERSIONS / vid / f"{vid}.json").exists():
            return vid
        self.log(f"Installiere {title} {fv} (das dauert beim ersten Mal ein paar Minuten) ...")
        vanilla = load_version(mc)
        c = vanilla["downloads"]["client"]
        self.download_all([(c["url"], VERSIONS / mc / f"{mc}.jar", c.get("sha1"), c.get("size"))], "Client")
        java = self.get_java(vanilla)
        tmp = ROOT / "tmp"
        tmp.mkdir(parents=True, exist_ok=True)
        installer = tmp / f"{loader}-{fv}-installer.jar"
        download(url, installer)
        profiles = ROOT / "launcher_profiles.json"
        if not profiles.exists():
            profiles.write_text(json.dumps({"profiles": {}, "version": 3}), encoding="utf-8")
        flags = getattr(subprocess, "CREATE_NO_WINDOW", 0) if OS_NAME == "windows" else 0
        proc = subprocess.run([java, "-jar", str(installer), "--installClient", str(ROOT)], cwd=str(ROOT),
                              capture_output=True, text=True, errors="replace", timeout=1800, creationflags=flags)
        for line in (proc.stdout or "").splitlines()[-8:]:
            self.log(line)
        installer.unlink(missing_ok=True)
        if proc.returncode != 0:
            tail = " ".join((proc.stdout or proc.stderr or "").splitlines()[-3:])
            raise RuntimeError(f"{title}-Installation fehlgeschlagen: {tail}")
        if not (VERSIONS / vid / f"{vid}.json").exists():
            found = sorted((d for d in VERSIONS.glob(f"*{loader}*{glob_escape(fv)}*") if (d / f"{d.name}.json").exists()),
                           key=lambda d: d.stat().st_mtime)
            if not found:
                raise RuntimeError(f"{title} wurde installiert, aber die Versionsdatei fehlt.")
            vid = found[-1].name
        return vid

    def download_game(self, v):
        # Client-JAR
        jid = v["_jar_id"]
        c = v["downloads"]["client"]
        self.download_all([(c["url"], VERSIONS / jid / f"{jid}.jar", c.get("sha1"), c.get("size"))], "Client")

        # Bibliotheken
        cp, natives, tasks, seen = [], [], [], set()
        for lib in v["libraries"]:
            if not rules_allow(lib.get("rules")):
                continue
            parts = lib["name"].split(":")
            key = ":".join(parts[:2] + parts[3:4])
            if key in seen:
                continue
            seen.add(key)
            dl = lib.get("downloads")
            if dl and "artifact" in dl:
                a = dl["artifact"]
                if a.get("url"):
                    tasks.append((a["url"], LIBS / a["path"], a.get("sha1"), a.get("size")))
                cp.append(LIBS / a["path"])
            elif not dl:
                base = lib.get("url", "https://libraries.minecraft.net/").rstrip("/") + "/"
                p = maven_path(lib["name"])
                tasks.append((base + p, LIBS / p, lib.get("sha1"), lib.get("size")))
                cp.append(LIBS / p)
            nat = lib.get("natives")
            if nat and OS_NAME in nat:
                cls = nat[OS_NAME].replace("${arch}", "32" if IS_32 else "64")
                a = (dl or {}).get("classifiers", {}).get(cls)
                if a:
                    tasks.append((a["url"], LIBS / a["path"], a.get("sha1"), a.get("size")))
                    natives.append((LIBS / a["path"], lib.get("extract", {}).get("exclude", ["META-INF/"])))
        self.download_all(tasks, "Bibliotheken")
        classpath = cp + [VERSIONS / jid / f"{jid}.jar"]

        # Natives (nur ältere Versionen)
        ndir = VERSIONS / v["id"] / "natives"
        ndir.mkdir(parents=True, exist_ok=True)
        for path, excl in natives:
            with zipfile.ZipFile(path) as z:
                for m in z.infolist():
                    if m.is_dir() or any(m.filename.startswith(e) for e in excl):
                        continue
                    try:
                        z.extract(m, ndir)
                    except OSError:
                        pass

        # Assets
        ai = v["assetIndex"]
        idx_path = ASSETS / "indexes" / f"{ai['id']}.json"
        if not valid(idx_path, ai.get("sha1")):
            download(ai["url"], idx_path, ai.get("sha1"))
        idx = json.loads(idx_path.read_text(encoding="utf-8"))
        atasks = []
        for name, o in idx["objects"].items():
            h = o["hash"]
            atasks.append((f"{RESOURCES_URL}/{h[:2]}/{h}", ASSETS / "objects" / h[:2] / h, h, o["size"]))
        self.download_all(atasks, "Assets")
        game_assets = str(ASSETS)
        target = None
        if idx.get("virtual"):
            target = ASSETS / "virtual" / "legacy"
            game_assets = str(target)
        elif idx.get("map_to_resources"):
            target = self.game / "resources"
        if target:
            for name, o in idx["objects"].items():
                dst = target / name
                if not dst.exists():
                    dst.parent.mkdir(parents=True, exist_ok=True)
                    shutil.copyfile(ASSETS / "objects" / o["hash"][:2] / o["hash"], dst)
        return classpath, ndir, game_assets

    # -- Java
    @staticmethod
    def _runtime_platform():
        if OS_NAME == "windows":
            return "windows-arm64" if IS_ARM else ("windows-x86" if IS_32 else "windows-x64")
        if OS_NAME == "osx":
            return "mac-os-arm64" if IS_ARM else "mac-os"
        return "linux-i386" if IS_32 else "linux"

    @staticmethod
    def _java_exe(root: Path) -> Path:
        if OS_NAME == "windows":
            return root / "bin" / "java.exe"
        if OS_NAME == "osx":
            return root / "jre.bundle" / "Contents" / "Home" / "bin" / "java"
        return root / "bin" / "java"

    def get_java(self, v) -> str:
        custom = self.cfg.get("java", "").strip()
        if custom:
            return custom
        comp = v.get("javaVersion", {}).get("component", "jre-legacy")
        root = RUNTIME / comp
        mark = root / ".complete"
        exe = self._java_exe(root)
        if mark.exists() and exe.exists():
            return str(exe)
        try:
            self.log(f"Lade Java-Runtime ({comp}) ...")
            allr = fetch_json(RUNTIME_ALL_URL)
            entries = allr[self._runtime_platform()].get(comp)
            if not entries:
                raise RuntimeError("keine passende Runtime für dieses System")
            manifest = fetch_json(entries[0]["manifest"]["url"])
            tasks, links = [], []
            for rel, f in manifest["files"].items():
                dest = root / rel
                if f["type"] == "directory":
                    dest.mkdir(parents=True, exist_ok=True)
                elif f["type"] == "file":
                    raw = f["downloads"]["raw"]
                    tasks.append((raw["url"], dest, raw.get("sha1"), raw.get("size")))
                elif f["type"] == "link":
                    links.append((dest, f["target"]))
            self.download_all(tasks, "Java")
            for rel, f in manifest["files"].items():
                if f["type"] == "file" and f.get("executable") and OS_NAME != "windows":
                    os.chmod(root / rel, 0o755)
            if OS_NAME != "windows":
                for dest, target in links:
                    if not dest.exists():
                        dest.parent.mkdir(parents=True, exist_ok=True)
                        os.symlink(target, dest)
            mark.write_text("ok")
            return str(exe)
        except Exception as e:  # noqa: BLE001
            self.log(f"Java-Download nicht möglich ({e}) - nutze 'java' aus dem PATH.")
            return "java"

    # -- Login
    def set_login_prompt(self, info):
        if self.on_login:
            self.on_login(info)

    def auth(self):
        """Anmeldung mit Microsoft-Konto; ohne gültiges Konto mit Minecraft Java startet das Spiel nicht."""
        self.log("Microsoft-Login ...")
        name, uid, token = ms_login(self.cfg, self.log, self.set_login_prompt)
        save_cfg(self.cfg)
        self.log(f"Angemeldet als {name}")
        return name, uid, token, "msa"

    # -- Start
    def prepare(self):
        """Lädt/prüft alles, was zum Start nötig ist (Minecraft, Bibliotheken, Assets, Java, Fabric, DeadSky-Mod)."""
        inst = self.inst
        if not inst.get("mc"):
            raise RuntimeError("Bitte eine Version auswählen.")
        self.game = Path(inst["dir"])
        self.game.mkdir(parents=True, exist_ok=True)
        mods = self.game / "mods"
        mods.mkdir(exist_ok=True)
        vid = self.install_version(inst["mc"], inst["loader"], inst.get("loader_version", ""))
        v = load_version(vid)
        classpath, ndir, game_assets = self.download_game(v)
        java = self.get_java(v)
        if inst["loader"] == "fabric" and not MOD_ON["v"]:
            install_bundled_mods(inst["mc"], mods, self.log)
        if inst["loader"] == "fabric" and inst.get("deadsky", True):
            has_api = any(p.name.lower().startswith("fabric-api") for p in mods.glob("*.jar"))
            if inst.get("source") in ("schnellstart", "manuell") or has_api:
                self.ensure_fabric_api()
                install_bundled_mods(inst["mc"], mods, self.log)
        return vid, v, classpath, ndir, game_assets, java

    def launch(self):
        cfg = self.cfg
        if not self.inst.get("mc"):
            raise RuntimeError("Bitte eine Version auswählen.")
        name, uid, token, utype = self.auth()
        vid, v, classpath, ndir, game_assets, java = self.prepare()

        vars_ = {
            "auth_player_name": name, "version_name": vid, "game_directory": str(self.game),
            "assets_root": str(ASSETS), "assets_index_name": v["assetIndex"]["id"],
            "auth_uuid": uid, "auth_access_token": token, "clientid": "", "auth_xuid": "",
            "user_type": utype, "version_type": v.get("type", "release"),
            "natives_directory": str(ndir), "launcher_name": LAUNCHER_NAME,
            "launcher_version": LAUNCHER_VERSION, "classpath": os.pathsep.join(map(str, classpath)),
            "library_directory": str(LIBS), "classpath_separator": os.pathsep,
            "user_properties": "{}", "game_assets": game_assets, "auth_session": token,
        }
        if "arguments" in v:
            jvm = flatten_args(v["arguments"].get("jvm", []))
            game = flatten_args(v["arguments"].get("game", []))
        else:
            game = v["minecraftArguments"].split()
            jvm = ["-Djava.library.path=${natives_directory}", "-cp", "${classpath}"]
        ram = int(self.inst.get("ram") or cfg["ram"])
        cmd = [java, f"-Xmx{ram}M", "-Xms512M"]
        cmd += shlex.split(cfg.get("jvm_args", ""), posix=(OS_NAME != "windows"))
        cmd += [substitute(a, vars_) for a in jvm]
        cmd += self.extra_jvm
        if str((cfg.get("ms_account") or {}).get("name", "")).lower() in BETA_TESTERS:
            cmd.append("-Ddeadsky.beta=true")
        cmd += [v["mainClass"]]
        cmd += [substitute(a, vars_) for a in game]
        hp = extras.parse_hostport(self.quick) if self.quick else None
        if hp:
            if extras.mc_supports_quickplay(self.inst.get("mc")):
                cmd += ["--quickPlayMultiplayer", f"{hp[0]}:{hp[1]}"]
            else:
                cmd += ["--server", hp[0], "--port", str(hp[1])]

        self.log(f"Starte Minecraft {vid} ...")
        flags = getattr(subprocess, "CREATE_NO_WINDOW", 0) if OS_NAME == "windows" else 0
        return subprocess.Popen(cmd, cwd=str(self.game), stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                text=True, errors="replace", creationflags=flags)


# --------------------------------------------------------------------------- Web-Oberfläche
FEATURES = [
    {"title": "PvP-Anzeigen", "tag": "PvP", "desc": "Combo, Angriffs-Cooldown, Kampf-Timer, Kill-Statistik, eigener Vorrat, Perlen-Timer, Effekte und Low-HP-Warnung (nur Infos über dich selbst). Rechtsklick auf ein Modul öffnet seine Einstellungen."},
    {"title": "Bau- und Welt-Hilfen", "tag": "Bauen", "desc": "Chunk-Grenzen, Platzier-Vorschau, Linien-Hilfe, Licht-Overlay, Bau-Messer, Kompass, Wegpunkte u. v. m."},
    {"title": "Replay", "tag": "Neu", "desc": "Spiele aufnehmen und später mit freier Kamera ansehen. ReplayMod oder Flashback mit einem Klick installieren, eigene Oberfläche im Launcher und im Spiel."},
    {"title": "Eigener Ladebildschirm", "tag": "Neu", "desc": "DeadSky-Ladebalken beim Start und \"DeadSky Client\" über dem Minecraft-Logo."},
    {"title": "Ingame-Menü (Rechts-Shift)", "tag": "Menü", "desc": "Alle Funktionen per Klick ein- und ausschalten, mit HUD-Editor und Freundesliste."},
    {"title": "Rainbow-Effekte", "tag": "Render", "desc": "Block-Rahmen, Oberfläche, Spielernamen und HUD-Texte in Regenbogenfarben."},
    {"title": "Frei verschiebbares HUD", "tag": "HUD", "desc": "FPS, Koordinaten, CPS, Ping, Tasten, Rüstung und Items per Maus platzieren."},
    {"title": "Rüstungs- & Item-HUD", "tag": "HUD", "desc": "Haltbarkeit deiner Rüstung, Totems, Pfeile und Anzahl des Hand-Items."},
    {"title": "Info-Anzeigen", "tag": "Info", "desc": "Uhrzeit, Sitzung, RAM, Speed, Server, Weltzeit, Licht, Block-Info, Todespunkt."},
    {"title": "Fast Place & Fast Break", "tag": "Bauen", "desc": "Ohne Wartezeit bauen, Abbauen im Kreativmodus ohne Pause (auf Servern erlaubt?)."},
    {"title": "Freunde & Einladungen", "tag": "Social", "desc": "Lade Freunde in deine Welt ein - wie LAN, aber übers Internet."},
    {"title": "Komfort", "tag": "Render", "desc": "Zoom (C), Fullbright, Auto-Sprint, kein View-Bobbing, kein Schaden-Wackeln."},
]

THEMES = {"violet": ("#8b5cf6", "#22d3ee"), "ocean": ("#3b82f6", "#06b6d4"), "forest": ("#22c55e", "#a3e635"),
          "sunset": ("#f97316", "#ec4899"), "rose": ("#f43f5e", "#fb923c"), "gold": ("#eab308", "#f97316")}
CONFIG_TYPES = {"mode": str, "name": str, "version": str, "instance": str, "snapshots": bool, "fabric": bool, "ram": int,
                "java": str, "jvm_args": str, "ms_client_id": str, "onboarded": bool, "setup_done": bool, "cf_key": str, "hub_addr": str,
                "hub_key": str, "allow_offline": bool, "lang": str, "auto_update": bool, "theme": str, "auto_backup": bool, "mod_enabled": bool, "dark": bool}
SECRET_KEYS = ("ms_account", "hub_secret", "hub_id", "hub_admin_key")


def find_browser():
    """Sucht einen Chromium-Browser (Edge, Chrome, Brave), um die Oberfläche als App-Fenster zu öffnen."""
    cands = []
    if OS_NAME == "windows":
        for base in (os.environ.get("ProgramFiles(x86)"), os.environ.get("ProgramFiles"), os.environ.get("LOCALAPPDATA")):
            if base:
                cands += [Path(base) / "Microsoft/Edge/Application/msedge.exe",
                          Path(base) / "Google/Chrome/Application/chrome.exe",
                          Path(base) / "BraveSoftware/Brave-Browser/Application/brave.exe"]
    elif OS_NAME == "osx":
        cands = [Path("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"),
                 Path("/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge"),
                 Path("/Applications/Brave Browser.app/Contents/MacOS/Brave Browser"),
                 Path("/Applications/Chromium.app/Contents/MacOS/Chromium")]
    else:
        for n in ("google-chrome", "google-chrome-stable", "chromium", "chromium-browser", "microsoft-edge", "brave-browser"):
            found = shutil.which(n)
            if found:
                cands.append(Path(found))
    return next((str(c) for c in cands if c.exists()), None)


WEBVIEW2_GUID = "{F3017226-FE2A-4295-8BDF-00C3A9A7E4C5}"
WEBVIEW2_URL = "https://go.microsoft.com/fwlink/p/?LinkId=2124703"   # offizieller Evergreen-Bootstrapper von Microsoft


def webview2_installed():
    """Ist die WebView2-Runtime (Fensterkomponente von Windows) vorhanden?"""
    if OS_NAME != "windows":
        return True
    try:
        import winreg
        for hive, path in ((winreg.HKEY_LOCAL_MACHINE, r"SOFTWARE\WOW6432Node\Microsoft\EdgeUpdate\Clients"),
                           (winreg.HKEY_LOCAL_MACHINE, r"SOFTWARE\Microsoft\EdgeUpdate\Clients"),
                           (winreg.HKEY_CURRENT_USER, r"Software\Microsoft\EdgeUpdate\Clients")):
            try:
                with winreg.OpenKey(hive, path + "\\" + WEBVIEW2_GUID) as k:
                    version = winreg.QueryValueEx(k, "pv")[0]
                    if version and version != "0.0.0.0":
                        return True
            except OSError:
                continue
    except Exception:  # noqa: BLE001
        return True    # nicht prüfbar -> einfach versuchen
    return False


def install_webview2():
    """Lädt die WebView2-Runtime und installiert sie; zeigt dabei einen Fortschrittsbalken. True bei Erfolg."""
    state = {"text": "Wird heruntergeladen ...", "pct": 0.0, "done": False, "ok": False}

    def work():
        try:
            target = Path(tempfile.gettempdir()) / "deadsky-webview2-setup.exe"
            with urllib.request.urlopen(WEBVIEW2_URL, timeout=30) as r, open(target, "wb") as f:
                total = int(r.headers.get("Content-Length") or 0)
                got = 0
                while True:
                    chunk = r.read(65536)
                    if not chunk:
                        break
                    f.write(chunk)
                    got += len(chunk)
                    if total:
                        state["pct"] = min(60.0, got * 60.0 / total)
            state["text"], state["pct"] = "Wird installiert (bitte Windows-Rückfrage bestätigen) ...", 60.0
            subprocess.run(["powershell", "-NoProfile", "-Command",
                            f"Start-Process -FilePath '{target}' -ArgumentList '/silent','/install' -Verb RunAs -Wait"],
                           stdin=subprocess.DEVNULL, capture_output=True, timeout=900,
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            state["ok"] = webview2_installed()
            try:
                target.unlink()
            except OSError:
                pass
        except Exception:  # noqa: BLE001
            state["ok"] = False
        state["pct"], state["done"] = 100.0, True

    thread = threading.Thread(target=work, daemon=True)
    thread.start()
    try:
        import tkinter as tk
        from tkinter import ttk
        root = tk.Tk()
        root.title(LAUNCHER_NAME)
        root.geometry("420x130")
        root.resizable(False, False)
        root.configure(bg="#0b0820")
        tk.Label(root, text=f"{LAUNCHER_NAME}: einmalige Einrichtung", bg="#0b0820", fg="#ffffff",
                 font=("Segoe UI", 11, "bold")).pack(pady=(16, 2))
        label = tk.Label(root, text="", bg="#0b0820", fg="#b9b4e6", font=("Segoe UI", 9))
        label.pack()
        bar = ttk.Progressbar(root, length=360, maximum=100)
        bar.pack(pady=14)

        def tick():
            label.config(text=state["text"])
            bar["value"] = state["pct"]
            if state["done"]:
                root.destroy()
            else:
                root.after(150, tick)

        tick()
        root.mainloop()
    except Exception:  # noqa: BLE001
        pass
    thread.join(timeout=900)
    return state["ok"]


NATIVE_ERROR = ""
FROZEN = bool(getattr(sys, "frozen", False))   # True in der fertigen Programmdatei (.exe)


def native_window(url):
    """Eigenes App-Fenster über pywebview (Edge WebView2 / WebKit). Blockiert, bis das Fenster geschlossen wird.

    Gibt False zurück, wenn pywebview fehlt oder nicht starten kann (dann wird der Browser-Weg genutzt).
    """
    global NATIVE_ERROR
    if os.environ.get("DEADSKY_BROWSER") == "1":
        NATIVE_ERROR = "DEADSKY_BROWSER=1 gesetzt."
        return False
    try:
        import webview  # pywebview
        if not webview2_installed():
            install_webview2()
            if not webview2_installed():
                NATIVE_ERROR = ("Die Windows-Komponente WebView2 fehlt und konnte nicht installiert werden "
                                "(Windows-Rückfrage abgelehnt oder keine Internetverbindung?).")
                return False
        webview.create_window(LAUNCHER_NAME, url, width=1200, height=760, min_size=(960, 620),
                              background_color="#0b0820")
        store = ROOT / "webview"
        store.mkdir(parents=True, exist_ok=True)
        webview.start(storage_path=str(store))
        return True
    except Exception:  # noqa: BLE001
        import traceback
        NATIVE_ERROR = traceback.format_exc()
        return False


def open_window(url):
    """Öffnet die Oberfläche als eigenes App-Fenster (Edge/Chrome/Brave ohne Adressleiste)."""
    exe = find_browser()
    if exe:
        prof = ROOT / "webprofile"
        cache = Path(tempfile.gettempdir()) / "deadsky-webcache"
        for d in (prof, cache):
            try:
                d.mkdir(parents=True, exist_ok=True)
            except OSError:
                pass
        args = [exe, f"--app={url}", f"--user-data-dir={prof}", f"--disk-cache-dir={cache}",
                "--window-size=1200,760", "--no-first-run", "--no-default-browser-check",
                "--disable-features=Translate", "--disable-extensions"]
        try:
            proc = subprocess.Popen(args, stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            time.sleep(2.5)
            # Läuft der Browser nach kurzer Zeit nicht mehr (Fehler), wird der Standardbrowser genommen.
            if proc.poll() is None or proc.returncode == 0:
                return True
        except OSError:
            pass
    webbrowser.open(url)
    return False


# ---- Replay (bestehende Replay-Mods von Modrinth, mit eigener Oberfläche im Launcher) ----
REPLAY_BACKENDS = [("replaymod", "ReplayMod"), ("flashback", "Flashback")]


def replay_dirs(game: Path):
    return [game / "replay_recordings", game / "flashback" / "replays"]


def replay_installed(mods: Path):
    """Welche Replay-Mods liegen im Mods-Ordner? (Liste der Slugs)"""
    found = []
    for slug, _title in REPLAY_BACKENDS:
        meta = meta_load(mods)
        if is_installed(mods, meta, "modrinth", slug) or (
                mods.is_dir() and any(p.name.lower().startswith(slug) for p in mods.glob("*.jar"))):
            found.append(slug)
    return found


def replay_recordings(game: Path):
    out = []
    for d in replay_dirs(game):
        if d.is_dir():
            for p in d.iterdir():
                if p.is_file() and p.suffix.lower() in (".mcpr", ".zip"):
                    st = p.stat()
                    out.append({"name": p.name, "dir": d.name, "size": st.st_size, "time": int(st.st_mtime)})
    return sorted(out, key=lambda r: -r["time"])


def open_folder(path: Path):
    path.mkdir(parents=True, exist_ok=True)
    if OS_NAME == "windows":
        os.startfile(path)  # type: ignore[attr-defined]
    else:
        subprocess.Popen(["open" if OS_NAME == "osx" else "xdg-open", str(path)])


class LauncherApp:
    """Zustand des Launchers; wird von der Weboberfläche und von der Mod (Freunde) bedient."""

    def __init__(self):
        self.cfg = load_cfg()
        MOD_ON["v"] = self.cfg.get("mod_enabled", True) is not False
        self.token = secrets.token_urlsafe(24)
        self.lock = threading.RLock()
        self.logs = collections.deque(maxlen=4000)
        self.login = None          # {'url','code'} solange auf die Microsoft-Anmeldung gewartet wird
        self.login_busy = False
        self.login_error = ""
        self.login_cancel = False
        self.log_n = 0
        self.progress = {"label": "", "done": 0, "total": 0}
        self.phase = "idle"          # idle | preparing | running
        self.proc = None
        self.error = ""
        self.manifest, self.manifest_time = None, 0.0
        self.last_ping = time.time() + 60   # Schonfrist, bis das Fenster offen ist
        self.port = 0
        self.httpd = None
        self.hub = hub_client.HubClient(lambda: self.cfg, self._cfg_update, self.log)
        self.build = updater.current_build(app_dir())
        self.upd = {"state": "idle", "tag": "", "msg": "", "done": 0, "total": 0, "page": ""}

    # ------------------------------------------------------------------ Grundlagen
    def _cfg_update(self, upd):
        with self.lock:
            self.cfg.update(upd)
            save_cfg(self.cfg)

    def log(self, msg):
        with self.lock:
            self.log_n += 1
            self.logs.append((self.log_n, str(msg)))

    def _progress(self, done, total, label):
        self.progress = {"label": label, "done": done, "total": total}

    def is_admin(self):
        return str((self.cfg.get("ms_account") or {}).get("name", "")).lower() in ADMINS

    def admin_api(self, route, body):
        if not self.is_admin():
            return {"ok": False, "error": "Nur fuer Admins."}
        if route == "key":
            self._cfg_update({"hub_admin_key": str((body or {}).get("key", "")).strip()[:200]})
            return {"ok": True}
        if route == "stats":
            addr = self.cfg.get("hub_addr", "")
            key = self.cfg.get("hub_admin_key", "")
            if not addr:
                return {"ok": False, "error": "Kein Hub eingerichtet (Einstellungen oder Freunde)."}
            if not key:
                return {"ok": False, "error": "Admin-Schluessel fehlt."}
            try:
                sock = hub_client.open_socket(addr, timeout=8)
                try:
                    sock.sendall((json.dumps({"t": "stats", "admin": key}) + "\n").encode())
                    msg = hub_client.read_line(sock, timeout=8)
                finally:
                    sock.close()
            except Exception as e:  # noqa: BLE001
                return {"ok": False, "error": "Hub nicht erreichbar: %s" % e}
            if msg.get("t") != "stats":
                return {"ok": False, "error": msg.get("msg") or "Kein Zugriff (Admin-Schluessel falsch oder am Hub nicht gesetzt)."}
            return {"ok": True, "online": msg.get("online", 0), "registered": msg.get("registered", 0),
                    "rooms": msg.get("rooms", 0), "names": msg.get("names", []), "time": msg.get("time", 0)}
        return {"ok": False, "error": "Unbekannte Funktion."}

    def public_cfg(self):
        return {k: v for k, v in self.cfg.items() if k not in SECRET_KEYS}

    def start_server(self):
        app = self

        class Handler(http.server.BaseHTTPRequestHandler):
            protocol_version = "HTTP/1.1"

            def log_message(self, *a):
                pass

            def _send(self, code, body, ctype="application/json"):
                self.send_response(code)
                self.send_header("Content-Type", ctype)
                self.send_header("Content-Length", str(len(body)))
                self.send_header("Cache-Control", "no-store")
                self.end_headers()
                self.wfile.write(body)

            def do_GET(self):
                self._route("GET")

            def do_POST(self):
                self._route("POST")

            def _route(self, method):
                u = urllib.parse.urlparse(self.path)
                q = {k: v[0] for k, v in urllib.parse.parse_qs(u.query).items()}
                if self.headers.get("Host", "").split(":")[0] not in ("127.0.0.1", "localhost"):
                    return self._send(403, b"{}")
                if u.path == "/" and method == "GET":
                    if not hmac.compare_digest(q.get("t", ""), app.token):
                        return self._send(403, b"Zugriff verweigert")
                    try:
                        html = (UI_DIR / "index.html").read_text(encoding="utf-8")
                    except OSError:
                        return self._send(500, "ui/index.html fehlt".encode())
                    lang = app.cfg.get("lang", "")
                    i18n = "null"
                    if lang == "en":
                        try:
                            i18n = (UI_DIR / "lang_en.json").read_text(encoding="utf-8").replace("</", "<\\/")
                        except OSError:
                            i18n = "null"
                    # Beta-Optik (Politur) nur fuer eingetragene Tester, alle anderen bekommen sie noch nicht
                    if str((app.cfg.get("ms_account") or {}).get("name", "")).lower() not in BETA_TESTERS:
                        html = re.sub(r"/\*BETA-CSS\*/.*?/\*END-BETA-CSS\*/", "", html, flags=re.S)
                    html = html.replace("/*__I18N__*/null", i18n).replace("/*__LANG__*/\"\"", json.dumps(lang))
                    return self._send(200, html.replace("__TOKEN__", app.token).encode("utf-8"),
                                      "text/html; charset=utf-8")
                if u.path == "/shot" and method == "GET":
                    if not hmac.compare_digest(q.get("t", ""), app.token):
                        return self._send(403, b"Zugriff verweigert")
                    try:
                        inst = instance_load(q.get("i", "")) if q.get("i") else resolve_instance(app.cfg)
                        img = extras.screenshot_path(Path(inst["dir"]), q.get("n", ""))
                        if img.stat().st_size > 40 << 20:
                            raise RuntimeError("zu groß")
                        data = img.read_bytes()
                    except Exception:  # noqa: BLE001
                        return self._send(404, b"{}")
                    ct = "image/png" if img.suffix.lower() == ".png" else "image/jpeg"
                    return self._send(200, data, ct)
                if not u.path.startswith("/api/"):
                    return self._send(404, b"{}")
                if not hmac.compare_digest(self.headers.get("X-Token", ""), app.token):
                    return self._send(403, b'{"ok":false,"error":"token"}')
                body = {}
                if method == "POST":
                    n = int(self.headers.get("Content-Length") or 0)
                    if n > (1 << 20):
                        return self._send(413, b"{}")
                    raw = self.rfile.read(n) if n else b""
                    try:
                        body = json.loads(raw) if raw else {}
                    except ValueError:
                        return self._send(400, b'{"ok":false,"error":"json"}')
                try:
                    res = app.api(method, u.path[5:], q, body)
                except Exception as e:  # noqa: BLE001
                    res = {"ok": False, "error": str(e) or e.__class__.__name__}
                self._send(200, json.dumps(res).encode("utf-8"))

        class Server(http.server.ThreadingHTTPServer):
            daemon_threads = True

        self.httpd = Server(("127.0.0.1", 0), Handler)
        self.port = self.httpd.server_address[1]
        threading.Thread(target=self.httpd.serve_forever, daemon=True).start()

    # ------------------------------------------------------------------ API
    def api(self, method, route, q, body):
        if route == "ping":
            self.last_ping = time.time()
            return {"ok": True}
        if route == "state":
            return self.state(int(q.get("since", 0) or 0))
        if route == "versions":
            return self.versions(q.get("snapshots") == "1")
        if route == "config":
            return self.set_config(body) if method == "POST" else {"ok": True, "cfg": self.public_cfg()}
        if route == "login":
            return self.start_login()
        if route == "login_cancel":
            return self.cancel_login()
        if route == "logout":
            return self.logout()
        if route == "update/check":
            threading.Thread(target=self.update_flow, args=(True,), daemon=True).start()
            return {"ok": True}
        if route == "update/apply":
            threading.Thread(target=self.update_flow, args=(True, True), daemon=True).start()
            return {"ok": True}
        if route == "play":
            return self.play(str(body.get("server") or "") if method == "POST" else "")
        if route.startswith("servers"):
            return self.servers_api(route[8:], q, body)
        if route.startswith("worlds"):
            return self.worlds_api(route[7:], q, body)
        if route.startswith("shots"):
            return self.shots_api(route[6:], q, body)
        if route == "stats":
            return self.stats()
        if route.startswith("crashes"):
            return self.crashes_api(route[8:], q, body)
        if route.startswith("replay/"):
            return self.replay_api(route[7:], q, body)
        if route == "prepare":
            return self.prepare_only()
        if route == "stop":
            return self.stop_game()
        if route == "open/instance":
            open_folder(Path(self.active()["dir"]))
            return {"ok": True}
        if route == "open/mods":
            open_folder(self.mods_dir())
            return {"ok": True}
        if route.startswith("instances/"):
            return self.instances_api(route[10:], q, body)
        if route.startswith("packs/"):
            return self.packs_api(route[6:], q, body)
        if route.startswith("mods/"):
            return self.mods_api(route[5:], q, body)
        if route.startswith("admin/"):
            return self.admin_api(route[6:], body)
        if route == "friends":
            return {"ok": True, **self.hub.snapshot()}
        if route.startswith("friends/"):
            return self.friends_api(route[8:], body)
        if route == "quit":
            threading.Thread(target=lambda: (time.sleep(0.3), os._exit(0)), daemon=True).start()
            return {"ok": True}
        return {"ok": False, "error": "Unbekannte Funktion."}

    def set_login_prompt(self, info):
        self.login = info

    def start_login(self):
        """Meldet das Microsoft-Konto sofort an (Gerätecode-Fenster in der Oberfläche)."""
        with self.lock:
            if self.login_busy:
                return {"ok": True}
            self.login_busy, self.login_error, self.login_cancel = True, "", False

        def work():
            try:
                self.log("Microsoft-Login ...")
                name, _uid, _tok = ms_login(self.cfg, self.log, self.set_login_prompt, lambda: self.login_cancel)
                with self.lock:
                    self.cfg["onboarded"] = True
                    save_cfg(self.cfg)
                self.log(f"Angemeldet als {name}")
            except Exception as e:  # noqa: BLE001
                if not self.login_cancel:
                    self.login_error = str(e)
                    self.log(f"Microsoft-Login fehlgeschlagen: {e}")
            finally:
                self.login, self.login_busy = None, False

        threading.Thread(target=work, daemon=True).start()
        return {"ok": True}

    def cancel_login(self):
        """Anmeldung abbrechen. Gespielt werden kann erst nach erfolgreicher Anmeldung."""
        self.login_cancel = True
        self.login = None
        with self.lock:
            self.cfg["onboarded"] = True
            save_cfg(self.cfg)
        return {"ok": True, "cfg": self.public_cfg()}

    def logout(self):
        with self.lock:
            self.cfg.pop("ms_account", None)
            save_cfg(self.cfg)
        return {"ok": True}

    def state(self, since):
        with self.lock:
            logs = [[n, t] for n, t in self.logs if n > since]
            return {"ok": True, "phase": self.phase, "progress": self.progress, "error": self.error,
                    "log_n": self.log_n, "logs": logs, "cfg": self.public_cfg(), "hub": self.hub.snapshot(), "admin": self.is_admin(),
                    "bundled": sorted(bundled_versions()), "features": FEATURES, "version": LAUNCHER_VERSION,
                    "os": OS_NAME, "default_version": DEFAULT_VERSION, "build": ("v%d.%d.%d" % self.build) if self.build[0] else "", "update": dict(self.upd),
                    "login": self.login, "login_busy": self.login_busy, "login_error": self.login_error,
                    "instance": self.public_instance(self.active()),
                    "instances": [self.public_instance(i) for i in instance_list()],
                    "loaders": [[k, LOADER_TITLES[k]] for k in LOADERS],
                    "ms_builtin": bool(ms_builtin_id()), "cf_ready": bool(self.cf_key()), "ms_name": (self.cfg.get("ms_account") or {}).get("name", "")}


    # ------------------------------------------------------------------ Selbst-Update
    def _upd_set(self, **kw):
        with self.lock:
            self.upd.update(kw)

    def update_flow(self, manual=False, apply_now=False):
        """Sucht eine neuere Version und installiert sie (automatisch, wenn erlaubt und kein Spiel läuft)."""
        if self.upd["state"] in ("checking", "downloading", "restarting"):
            return
        if not manual and not self.cfg.get("auto_update", True):
            return
        self._upd_set(state="checking", msg="", done=0, total=0)
        try:
            info = updater.check(fetch_json, OS_NAME, self.build)
        except Exception as e:  # noqa: BLE001
            self._upd_set(state="error" if manual else "idle", msg=f"Update-Suche nicht möglich: {e}" if manual else "")
            return
        if not info["available"]:
            self._upd_set(state="uptodate" if manual else "idle", tag=info["tag"], msg="")
            return
        self._upd_set(tag=info["tag"], page=info.get("page", ""))
        if not FROZEN or OS_NAME not in updater.ASSETS or not info.get("url"):
            self._upd_set(state="manual", msg="Eine neue Version ist verfügbar. Bitte von der Download-Seite laden.")
            return
        if self.phase != "idle" and not apply_now:
            self._upd_set(state="available", msg="Update bereit - wird nach dem Spiel angeboten.")
            return
        if self.phase != "idle":
            self._upd_set(state="error", msg="Bitte erst das Spiel beenden.")
            return
        if not self.cfg.get("auto_update", True) and not apply_now:
            self._upd_set(state="available", msg="")
            return
        try:
            self._upd_set(state="downloading", msg="")
            exe = Path(sys.executable)
            updater.download_and_replace(info, exe, OS_NAME, UA,
                                         progress=lambda d, t: self._upd_set(done=d, total=t))
            self.log(f"Update {info['tag']} installiert - Neustart ...")
            self._upd_set(state="restarting", msg="")
            time.sleep(2)
            self.hub.stop()
            try:
                (ROOT / "instance.json").unlink()
            except OSError:
                pass
            updater.relaunch(exe)
            os._exit(0)
        except Exception as e:  # noqa: BLE001
            self._upd_set(state="error", msg=f"Update fehlgeschlagen: {e}")
            self.log(f"Update fehlgeschlagen: {e}")

    def manifest_cached(self):
        if self.manifest and time.time() - self.manifest_time < 600:
            return self.manifest
        try:
            self.manifest, self.manifest_time = fetch_json(MANIFEST_URL), time.time()
        except Exception:  # noqa: BLE001
            pass
        return self.manifest

    def versions(self, snapshots):
        m = self.manifest_cached()
        if m:
            kinds = {"release"} | ({"snapshot"} if snapshots else set())
            return {"ok": True, "offline": False, "latest": m["latest"]["release"],
                    "versions": [v["id"] for v in m["versions"] if v["type"] in kinds]}
        local = sorted((d.name for d in VERSIONS.glob("*")
                        if (d / f"{d.name}.json").exists() and not d.name.startswith("fabric-loader")), reverse=True)
        return {"ok": True, "offline": True, "latest": local[0] if local else "", "versions": local}

    def set_config(self, body):
        changed = set()
        for k, v in body.items():
            typ = CONFIG_TYPES.get(k)
            if typ is None:
                continue
            if typ is int:
                v = max(1024, min(65536, int(v)))
            elif typ is bool:
                v = None if (k == "allow_offline" and v is None) else bool(v)
            else:
                v = str(v).strip()
            if k in ("mode", "allow_offline"):
                continue                # Offline-Modus gibt es nicht
            if k == "lang" and v not in ("", "de", "en"):
                continue
            if k == "theme" and v not in THEMES:
                continue
            if self.cfg.get(k) != v:
                changed.add(k)
            self.cfg[k] = v
        MOD_ON["v"] = self.cfg.get("mod_enabled", True) is not False
        with self.lock:
            save_cfg(self.cfg)
        if changed & {"hub_addr", "hub_key", "name"}:
            if self.cfg.get("hub_addr"):
                self.hub.start()
            self.hub.reload()
        return {"ok": True, "cfg": self.public_cfg()}

    # ------------------------------------------------------------------ Spiel
    def play(self, server=""):
        if server and not extras.parse_hostport(server):
            return {"ok": False, "error": "Ungültige Serveradresse."}
        with self.lock:
            if self.phase != "idle":
                return {"ok": False, "error": "Das Spiel startet oder läuft bereits."}
            self.quick_server = server
            self.phase, self.error = "preparing", ""
            self.progress = {"label": "Vorbereitung", "done": 0, "total": 0}
        threading.Thread(target=self._run_game, daemon=True).start()
        return {"ok": True}

    def _run_game(self):
        try:
            cfg = dict(self.cfg)
            allow = False
            extra = [f"-Ddeadsky.api=http://127.0.0.1:{self.port}", f"-Ddeadsky.token={self.token}",
                     f"-Ddeadsky.offline={'true' if allow else 'false'}"]
            core = Core(cfg, self.log, self._progress, extra_jvm=extra)
            core.on_login = self.set_login_prompt
            core.quick = getattr(self, "quick_server", "") or ""
            self.quick_server = ""
            if cfg.get("auto_backup"):
                self.auto_backup(core.inst)
            proc = core.launch()
            self.proc = proc
            started = time.time()
            self.phase = "running"
            self.progress = {"label": "Spiel läuft", "done": 1, "total": 1}
            for line in proc.stdout:
                self.log(line.rstrip())
            self.log(f"Minecraft beendet (Exit-Code {proc.wait()}).")
            self._add_playtime(core.inst, int(time.time() - started))
        except Exception as e:  # noqa: BLE001
            self.error = str(e) or e.__class__.__name__
            self.log(f"FEHLER: {self.error}")
        finally:
            with self.lock:
                save_cfg(self.cfg)
            self.proc, self.phase = None, "idle"
            self.progress = {"label": "", "done": 0, "total": 0}
            try:
                self.hub.unhost()
                self.hub.leave()
            except Exception:  # noqa: BLE001
                pass

    # ------------------------------------------------------------------ Extras: Server, Welten, Fotos, Statistik
    def servers_path(self):
        return ROOT / "servers.json"

    def servers_api(self, what, q, body):
        path = self.servers_path()
        servers = extras.load_servers(path)
        if what in ("", "list"):
            return {"ok": True, "servers": servers}
        if what == "add":
            addr = str(body.get("addr", "")).strip()
            if not extras.parse_hostport(addr):
                return {"ok": False, "error": "Ungültige Serveradresse."}
            if any(x["addr"].lower() == addr.lower() for x in servers):
                return {"ok": False, "error": "Server ist schon in der Liste."}
            servers.append({"name": (str(body.get("name", "")).strip() or addr)[:40], "addr": addr})
            extras.save_servers(path, servers)
            return {"ok": True, "servers": servers}
        if what == "remove":
            addr = str(body.get("addr", ""))
            servers = [x for x in servers if x["addr"] != addr]
            extras.save_servers(path, servers)
            return {"ok": True, "servers": servers}
        if what == "ping":
            hp = extras.parse_hostport(q.get("addr", ""))
            if not hp:
                return {"ok": False, "error": "Ungültige Serveradresse."}
            return {"ok": True, **extras.ping_server(hp[0], hp[1])}
        return {"ok": False, "error": "Unbekannte Funktion."}

    def backups_dir(self, inst):
        return ROOT / "backups" / inst["id"]

    def auto_backup(self, inst):
        try:
            game = Path(inst["dir"])
            worlds = sorted(extras.worlds_list(game), key=lambda w: w["modified"], reverse=True)[:3]
            for w in worlds:
                self.log(f"Sicherung der Welt {w['name']} ...")
                extras.backup_world(game, w["name"], self.backups_dir(inst), keep=5)
        except Exception as e:  # noqa: BLE001
            self.log(f"Auto-Backup fehlgeschlagen: {e}")

    def worlds_api(self, what, q, body):
        inst = self.active()
        game, bdir = Path(inst["dir"]), self.backups_dir(inst)
        if what in ("", "list"):
            return {"ok": True, "instance": inst.get("name", ""), "worlds": extras.worlds_list(game),
                    "backups": extras.list_backups(bdir)}
        if self.phase == "running" and what in ("restore", "backup"):
            return {"ok": False, "error": "Bitte zuerst das Spiel beenden."}
        if what == "backup":
            name = str(body.get("world", ""))
            self.run_task("Welt sichern", lambda: self.log(f"Backup erstellt: {extras.backup_world(game, name, bdir).name}"),
                          "Backup fertig.")
            return {"ok": True}
        if what == "restore":
            f = str(body.get("file", ""))
            self.run_task("Backup wiederherstellen", lambda: self.log(f"Welt wiederhergestellt: {extras.restore_backup(game, bdir, f)}"),
                          "Welt wiederhergestellt.")
            return {"ok": True}
        if what == "delete":
            return {"ok": extras.delete_backup(bdir, str(body.get("file", "")))}
        if what == "open":
            open_folder(bdir if body.get("backups") else game / "saves")
            return {"ok": True}
        return {"ok": False, "error": "Unbekannte Funktion."}

    def shots_api(self, what, q, body):
        inst = self.active()
        game = Path(inst["dir"])
        if what in ("", "list"):
            return {"ok": True, "instance": inst["id"], "shots": extras.screenshots_list(game)}
        if what == "delete":
            extras.screenshot_path(game, str(body.get("name", ""))).unlink()
            return {"ok": True}
        if what == "open":
            open_folder(game / "screenshots")
            return {"ok": True}
        return {"ok": False, "error": "Unbekannte Funktion."}

    def crashes_api(self, what, q, body):
        game = Path(self.active()["dir"])
        if what in ("", "list"):
            return {"ok": True, "crashes": extras.crashes_list(game)}
        if what == "read":
            return {"ok": True, **extras.crash_read(game, q.get("name", ""))}
        if what == "open":
            open_folder(game / "crash-reports")
            return {"ok": True}
        return {"ok": False, "error": "Unbekannte Funktion."}

    def stats(self):
        rows, total = [], 0
        for i in instance_list():
            game = Path(i["dir"])
            mods = game / "mods"
            n_mods = len([f for f in mods.glob("*.jar")]) if mods.is_dir() else 0
            pt = int(i.get("playtime") or 0)
            total += pt
            rows.append({"id": i["id"], "name": i.get("name", ""), "mc": i.get("mc", ""), "playtime": pt,
                         "last_played": int(i.get("last_played") or 0), "worlds": len(extras.worlds_list(game)),
                         "mods": n_mods, "shots": len(extras.screenshots_list(game))})
        rows.sort(key=lambda r: r["playtime"], reverse=True)
        return {"ok": True, "total": total, "instances": rows}

    def prepare_only(self):
        """Ersteinrichtung: Standardversion samt Java, Fabric und Mod herunterladen, ohne das Spiel zu starten."""
        with self.lock:
            if self.phase != "idle":
                return {"ok": True}
            self.phase, self.error = "preparing", ""
            self.progress = {"label": "Ersteinrichtung", "done": 0, "total": 0}
            if not self.cfg.get("version"):
                self.cfg["version"] = DEFAULT_VERSION
        threading.Thread(target=self._run_prepare, daemon=True).start()
        return {"ok": True}

    def _run_prepare(self):
        try:
            self.log("Ersteinrichtung: Minecraft, Java und DeadSky-Mod werden installiert ...")
            Core(dict(self.cfg), self.log, self._progress).prepare()
            with self.lock:
                self.cfg["setup_done"] = True
                save_cfg(self.cfg)
            self.log("Ersteinrichtung abgeschlossen. Du kannst jetzt spielen.")
        except Exception as e:  # noqa: BLE001
            self.error = str(e) or e.__class__.__name__
            self.log(f"Ersteinrichtung nicht abgeschlossen: {self.error} (wird beim ersten Spielstart nachgeholt)")
        finally:
            self.phase = "idle"
            self.progress = {"label": "", "done": 0, "total": 0}

    def replay_api(self, what, q, body):
        inst = self.active()
        mc, loader = inst.get("mc") or DEFAULT_VERSION, inst.get("loader", "vanilla")
        game = Path(inst["dir"])
        mods = game / "mods"
        if what == "status":
            have = replay_installed(mods)
            return {"ok": True, "mc": mc, "loader": loader, "instance": inst.get("name", ""),
                    "backends": [{"slug": s_, "title": t, "installed": s_ in have} for s_, t in REPLAY_BACKENDS],
                    "recordings": replay_recordings(game)}
        if what == "install":
            want = str(body.get("slug") or "")
            order = [b for b in REPLAY_BACKENDS if not want or b[0] == want] or REPLAY_BACKENDS
            if loader == "vanilla":
                return {"ok": False, "error": "Für Replay braucht die Instanz einen Mod-Loader (Fabric oder Forge)."}
            errors = []
            for slug, title in order:
                try:
                    install_mod({"source": "modrinth", "id": slug, "title": title}, mc, mods, "", self.log, loader)
                    return {"ok": True, "title": title}
                except Exception as e:  # noqa: BLE001
                    errors.append(f"{title}: {e}")
            return {"ok": False, "error": "Kein Replay-Mod für Minecraft " + mc + " gefunden. " + " | ".join(errors)}
        if what == "folder":
            dirs = replay_dirs(game)
            open_folder(next((d for d in dirs if d.is_dir()), dirs[0]))
            return {"ok": True}
        if what == "delete":
            name = os.path.basename(str(body.get("name", "")))
            for d in replay_dirs(game):
                target = d / name
                if name and target.is_file() and target.suffix.lower() in (".mcpr", ".zip"):
                    target.unlink()
                    return {"ok": True}
            return {"ok": False, "error": "Aufnahme nicht gefunden."}
        return {"ok": False, "error": "Unbekannt."}

    def stop_game(self):
        proc = self.proc
        if proc and proc.poll() is None:
            proc.terminate()
            return {"ok": True}
        return {"ok": False, "error": "Das Spiel läuft nicht."}

    # ------------------------------------------------------------------ Mods
    def mods_dir(self, mc=None):
        return Path(self.active()["dir"]) / "mods"

    def mods_api(self, what, q, body):
        inst = self.active()
        mc, loader = inst.get("mc", ""), inst.get("loader", "vanilla")
        if not mc:
            return {"ok": False, "error": "Bitte zuerst eine Instanz oder Version wählen."}
        mods = self.mods_dir()
        if what in ("psearch", "pinstall", "pfolder", "plist", "premove"):
            kind = q.get("kind") or body.get("kind") or ""
            if kind not in PACK_KINDS:
                return {"ok": False, "error": "Unbekannte Art."}
            pdir = Path(inst["dir"]) / PACK_KINDS[kind][1]
            if what == "psearch":
                hits = mr_search_pack(q.get("q", "").strip(), mc, kind)
                have = {p.name for p in pdir.glob("*")} if pdir.exists() else set()
                for h in hits:
                    h["installed"] = False
                return {"ok": True, "hits": hits, "have": sorted(have)}
            if what == "pinstall":
                pid = body.get("id")
                if not pid:
                    return {"ok": False, "error": "Ungültiges Paket."}
                fn = mr_install_pack(pid, mc, pdir, self.log)
                return {"ok": True, "file": fn}
            if what == "pfolder":
                pdir.mkdir(parents=True, exist_ok=True)
                open_folder(pdir)
                return {"ok": True}
            if what == "plist":
                files = sorted(p.name for p in pdir.glob("*")) if pdir.exists() else []
                return {"ok": True, "files": files}
            name = os.path.basename(str(body.get("file", "")))
            target = pdir / name
            if name and target.exists() and target.parent == pdir:
                target.unlink() if target.is_file() else shutil.rmtree(target)
            return {"ok": True}
        if what in ("search", "install") and loader == "vanilla":
            return {"ok": False, "error": "Diese Instanz ist Vanilla. Erstelle eine Instanz mit Fabric, Quilt, Forge oder NeoForge, um Mods zu nutzen."}
        base = loader == "fabric" and inst.get("deadsky", True) and (
            inst.get("source") in ("schnellstart", "manuell")
            or any(p.name.lower().startswith("fabric-api") for p in mods.glob("*.jar")))
        if what in ("search", "install", "installed") and base:
            ensure_base_mods(mc, mods, self.cf_key(), self.log)
        if what == "search":
            source, query = q.get("source", "modrinth"), q.get("q", "").strip()
            if source == "modrinth":
                hits = mr_search(query, mc, loader)
            else:
                hits = cf_search(query, mc, self.cf_key(), loader)
            meta = meta_load(mods)
            for h in hits:
                h["installed"] = is_installed(mods, meta, h.get("source", source), h.get("id"))
            return {"ok": True, "hits": hits}
        if what == "install":
            hit = {k: body.get(k) for k in ("source", "id", "title", "page", "desc", "author", "icon")}
            if hit["source"] not in ("modrinth", "curseforge") or hit["id"] in (None, ""):
                return {"ok": False, "error": "Ungültige Mod."}
            try:
                install_mod(hit, mc, mods, self.cf_key(), self.log, loader)
            except ManualDownload as e:
                return {"ok": False, "error": str(e), "page": e.page}
            return {"ok": True}
        if what == "installed":
            items = [{"file": f, "title": t, "source": s_, "icon": ic, "locked": is_deadsky_jar(f)}
                     for f, t, s_, ic in list_installed(mods)]
            return {"ok": True, "mods": items, "mc": mc, "loader": loader, "instance": inst.get("name", "")}
        if what == "remove":
            try:
                remove_mod(mods, str(body.get("file", "")))
            except RuntimeError as e:
                return {"ok": False, "error": str(e)}
            return {"ok": True}
        return {"ok": False, "error": "Unbekannt."}

    # ------------------------------------------------------------------ Instanzen & Modpacks
    def active(self):
        return resolve_instance(self.cfg)

    def cf_key(self):
        """Eigener Schlüssel des Nutzers (falls eingetragen), sonst der eingebaute."""
        return (self.cfg.get("cf_key") or "").strip() or cf_builtin_key()

    @staticmethod
    def public_instance(inst):
        keys = ("id", "name", "mc", "loader", "loader_version", "source", "deadsky", "ram", "playtime",
                "last_played", "icon", "created")
        out = {k: inst.get(k) for k in keys}
        out["loader_title"] = LOADER_TITLES.get(inst.get("loader", "vanilla"), "")
        return out

    def _add_playtime(self, inst, seconds):
        if not inst.get("id") or seconds <= 0:
            return
        cur = instance_load(inst["id"])
        if cur:
            cur["playtime"] = int(cur.get("playtime", 0)) + seconds
            cur["last_played"] = int(time.time())
            instance_save(cur)

    def run_task(self, label, fn, done_msg=""):
        """Startet eine längere Aufgabe im Hintergrund (Anzeige wie beim Spielstart)."""
        with self.lock:
            if self.phase != "idle":
                return {"ok": False, "error": "Der Launcher ist gerade beschäftigt. Bitte kurz warten."}
            self.phase, self.error = "preparing", ""
            self.progress = {"label": label, "done": 0, "total": 0}

        def work():
            try:
                fn()
                if done_msg:
                    self.log(done_msg)
            except Exception as e:  # noqa: BLE001
                self.error = str(e) or e.__class__.__name__
                self.log(f"FEHLER: {self.error}")
            finally:
                self.phase = "idle"
                self.progress = {"label": "", "done": 0, "total": 0}
        threading.Thread(target=work, daemon=True).start()
        return {"ok": True}

    def _select(self, iid):
        with self.lock:
            inst = instance_load(iid) if iid else None
            self.cfg["instance"] = inst["id"] if inst else ""
            if inst:
                self.cfg["version"] = inst["mc"]
                self.cfg["fabric"] = inst["loader"] == "fabric"
            save_cfg(self.cfg)

    def _install_instance(self, iid):
        """Instanz auswählen und Minecraft/Loader/Java dafür herunterladen."""
        self._select(iid)
        self.log("Instanz wird installiert ...")
        try:
            Core(dict(self.cfg), self.log, self._progress).prepare()
            self.log("Instanz bereit. Du kannst jetzt spielen.")
        except Exception as e:  # noqa: BLE001
            self.log(f"Installation nicht abgeschlossen: {e} (wird beim Spielstart nachgeholt)")

    def instances_api(self, what, q, body):
        if what == "list":
            return {"ok": True, "instances": [self.public_instance(i) for i in instance_list()],
                    "active": self.cfg.get("instance", "")}
        if what == "folder":
            inst = instance_load(body.get("id", "")) if body.get("id") else self.active()
            open_folder(Path(inst["dir"]))
            return {"ok": True}
        if self.phase != "idle":
            return {"ok": False, "error": "Das geht erst, wenn das Spiel beendet bzw. der Launcher fertig ist."}
        if what == "select":
            iid = str(body.get("id", ""))
            if iid and not instance_load(iid):
                return {"ok": False, "error": "Instanz nicht gefunden."}
            self._select(iid)
            return {"ok": True}
        if what == "create":
            try:
                inst = instance_new(str(body.get("name") or "Neue Instanz"), str(body.get("mc", "")),
                                    str(body.get("loader", "vanilla")), str(body.get("loader_version", "")))
            except RuntimeError as e:
                return {"ok": False, "error": str(e)}
            r = self.run_task("Instanz wird installiert", lambda: self._install_instance(inst["id"]))
            return {**r, "id": inst["id"]}
        if what == "update":
            inst = instance_load(body.get("id", ""))
            if not inst:
                return {"ok": False, "error": "Instanz nicht gefunden."}
            if "name" in body:
                inst["name"] = str(body["name"]).strip()[:40] or inst["name"]
            if "ram" in body:
                inst["ram"] = max(0, min(65536, int(body["ram"] or 0)))
            if "deadsky" in body:
                inst["deadsky"] = bool(body["deadsky"])
            if "icon" in body:
                inst["icon"] = str(body["icon"])[:500]
            instance_save(inst)
            return {"ok": True}
        if what == "delete":
            iid = os.path.basename(str(body.get("id", "")))
            inst = instance_load(iid)
            if not inst:
                return {"ok": False, "error": "Instanz nicht gefunden."}
            target = (INSTANCES / iid).resolve()
            if target.parent != INSTANCES.resolve():
                return {"ok": False, "error": "Ungültiger Pfad."}
            shutil.rmtree(target, ignore_errors=True)
            if self.cfg.get("instance") == iid:
                self._select("")
            return {"ok": True}
        if what == "duplicate":
            src = instance_load(os.path.basename(str(body.get("id", ""))))
            if not src:
                return {"ok": False, "error": "Instanz nicht gefunden."}
            extra = {k: src.get(k) for k in ("source", "deadsky", "ram", "icon")}
            new = instance_new(str(body.get("name") or (src["name"] + " Kopie")), src["mc"], src.get("loader", "vanilla"),
                               src.get("loader_version", ""), **{k: v for k, v in extra.items() if v is not None})
            with_worlds = bool(body.get("worlds"))
            return self.run_task("Instanz wird kopiert",
                                 lambda: extras.copy_instance_files(Path(src["dir"]), Path(new["dir"]), with_worlds),
                                 "Instanz kopiert.") | {"id": new["id"]}
        if what == "loader_versions":
            return self.loader_versions(str(q.get("mc", "")), str(q.get("loader", "")))
        return {"ok": False, "error": "Unbekannt."}

    def loader_versions(self, mc, loader):
        """Verfügbare Loader-Versionen (die erste ist die empfohlene)."""
        try:
            if loader in ("fabric", "quilt"):
                meta = FABRIC_META if loader == "fabric" else QUILT_META
                data = fetch_json(f"{meta}/versions/loader/{urllib.parse.quote(mc)}")
                vers = [d["loader"]["version"] for d in data][:30]
            elif loader == "forge":
                promos = fetch_json(FORGE_PROMOS)["promos"]
                vers = [promos[k] for k in (f"{mc}-recommended", f"{mc}-latest") if k in promos]
                vers = list(dict.fromkeys(vers))
            elif loader == "neoforge":
                v = neoforge_latest(mc)
                vers = [v] if v else []
            else:
                vers = []
        except Exception as e:  # noqa: BLE001
            return {"ok": False, "error": f"Loader-Versionen nicht abrufbar: {e}"}
        return {"ok": True, "versions": vers}

    def packs_api(self, what, q, body):
        if what == "search":
            try:
                if q.get("source", "modrinth") == "modrinth":
                    hits = mr_search_packs(q.get("q", "").strip())
                else:
                    hits = cf_search_packs(q.get("q", "").strip(), self.cf_key())
            except RuntimeError as e:
                return {"ok": False, "error": str(e)}
            return {"ok": True, "hits": hits}
        if what == "pick_file":
            return {"ok": True, "path": pick_file_dialog()}
        if what == "install":
            source, pid = str(body.get("source", "")), body.get("id")
            title, icon = str(body.get("title", "")), str(body.get("icon", ""))
            if source not in ("modrinth", "curseforge") or pid in (None, ""):
                return {"ok": False, "error": "Ungültiges Modpack."}
            return self.run_task("Modpack wird installiert", lambda: self._install_pack(source, pid, title, icon))
        if what == "import_file":
            path = Path(str(body.get("path", "")))
            if not path.is_file() or path.suffix.lower() not in (".mrpack", ".zip"):
                return {"ok": False, "error": "Bitte eine .mrpack- oder .zip-Modpack-Datei wählen."}
            return self.run_task("Modpack wird installiert", lambda: self._finish_pack(
                lambda: import_pack_file(path, self.cf_key(), self.log, self._progress)))
        return {"ok": False, "error": "Unbekannt."}

    def _finish_pack(self, importer):
        before = {i["id"] for i in instance_list()}
        try:
            inst = importer()
        except Exception:
            for i in instance_list():           # halb angelegte Instanz wieder entfernen
                if i["id"] not in before:
                    shutil.rmtree(INSTANCES / i["id"], ignore_errors=True)
            raise
        self._install_instance(inst["id"])

    def _install_pack(self, source, pid, title, icon):
        tmp = ROOT / "cache"
        tmp.mkdir(parents=True, exist_ok=True)
        if source == "modrinth":
            url, fn, _ = mr_pack_file(pid)
        else:
            url, fn, _ = cf_pack_file(pid, self.cf_key())
        dest = tmp / ("pack_" + os.path.basename(fn))
        self.log(f"Lade Modpack {title or fn} ...")
        download(url, dest, None)
        try:
            self._finish_pack(lambda: import_pack_file(dest, self.cf_key(), self.log,
                                                       self._progress, name=title or None, icon=icon))
        finally:
            dest.unlink(missing_ok=True)

    # ------------------------------------------------------------------ Freunde
    def friends_api(self, what, body):
        h = self.hub
        if what == "add":
            return h.add(str(body.get("code", "")))
        if what in ("accept", "decline", "cancel", "remove"):
            return getattr(h, what)(str(body.get("id", "")))
        if what == "dismiss":
            return h.dismiss(str(body.get("iid", "")))
        if what == "invite":
            port = int(body.get("port") or 0)
            if not 1 <= port <= 65535:
                return {"ok": False, "error": "Die Welt ist nicht für LAN geöffnet."}
            return h.invite(str(body.get("friend", "")), str(body.get("world") or "Welt")[:40], port)
        if what == "unhost":
            return h.unhost()
        if what == "join":
            return h.join(str(body.get("iid", "")))
        if what == "leave":
            h.leave()
            return {"ok": True}
        return {"ok": False, "error": "Unbekannt."}

    # ------------------------------------------------------------------ Lebensdauer
    def idle_expired(self):
        busy = self.phase != "idle" or self.hub.room or self.hub.joined
        return (not busy) and time.time() - self.last_ping > 25


def existing_instance():
    """Läuft schon ein Launcher? Dann dessen Fenster nochmal öffnen statt einen zweiten zu starten."""
    try:
        info = json.loads((ROOT / "instance.json").read_text(encoding="utf-8"))
        req = urllib.request.Request(f"http://127.0.0.1:{info['port']}/api/ping", headers={"X-Token": info["token"]})
        with urllib.request.urlopen(req, timeout=1.5) as r:
            if json.loads(r.read()).get("ok"):
                return info
    except Exception:  # noqa: BLE001
        pass
    return None


def choose_install_dir():
    """Erster Start: Der Spieler wählt Laufwerk/Ordner für alle Daten (Minecraft, Java, Mods). Gibt Path oder None zurück."""
    try:
        import tkinter as tk
        from tkinter import filedialog, messagebox, ttk
    except Exception:  # noqa: BLE001
        return None
    drives = []
    if OS_NAME == "windows":
        for letter in "CDEFGHIJKLMNOPQRSTUVWXYZ":
            root_path = f"{letter}:\\"
            if os.path.exists(root_path):
                try:
                    free = shutil.disk_usage(root_path).free / 1e9
                    drives.append((root_path, f"{letter}:   ({free:.0f} GB frei)"))
                except OSError:
                    pass
    default = default_data_dir()
    if drives:
        default = Path(drives[0][0]) / "DeadSky"
        for d, _ in drives:
            if d.upper().startswith("C"):
                default = default_data_dir()
    result = {"path": None, "shortcut": True}
    win = tk.Tk()
    win.title(LAUNCHER_NAME + " - Installation")
    win.geometry("520x330")
    win.resizable(False, False)
    win.configure(bg="#0b0820")
    bg, fg, sub = "#0b0820", "#ffffff", "#b9b4e6"
    tk.Label(win, text=f"Willkommen bei {LAUNCHER_NAME}", bg=bg, fg=fg, font=("Segoe UI", 14, "bold")).pack(pady=(18, 2))
    tk.Label(win, text="Wo sollen Minecraft, Java und deine Mods gespeichert werden?\nPlanen: ca. 2-4 GB freier Platz.",
             bg=bg, fg=sub, font=("Segoe UI", 9), justify="center").pack()
    var = tk.StringVar(value=str(default))
    row = tk.Frame(win, bg=bg)
    row.pack(pady=(16, 4))
    if drives:
        combo = ttk.Combobox(row, state="readonly", width=18, values=[label for _, label in drives])
        combo.pack(side="left", padx=(0, 8))

        def pick_drive(_e=None):
            idx = combo.current()
            if idx >= 0:
                var.set(str(Path(drives[idx][0]) / "DeadSky"))
        combo.bind("<<ComboboxSelected>>", pick_drive)
    tk.Entry(win, textvariable=var, width=58).pack(pady=2)

    def browse():
        folder = filedialog.askdirectory(title="Ordner wählen")
        if folder:
            p = Path(folder)
            var.set(str(p if p.name.lower() == "deadsky" else p / "DeadSky"))
    ttk.Button(win, text="Ordner suchen ...", command=browse).pack(pady=6)
    short = tk.BooleanVar(value=True)
    if FROZEN and OS_NAME == "windows":
        tk.Checkbutton(win, text="Verknüpfung auf dem Desktop erstellen", variable=short, bg=bg, fg=sub,
                       selectcolor=bg, activebackground=bg, activeforeground=fg).pack()
    note = tk.Label(win, text="", bg=bg, fg="#ff8f8f", font=("Segoe UI", 9))
    note.pack()

    def accept():
        target = Path(var.get().strip())
        try:
            target.mkdir(parents=True, exist_ok=True)
            probe = target / ".schreibtest"
            probe.write_text("ok", encoding="utf-8")
            probe.unlink()
            free = shutil.disk_usage(target).free / 1e9
        except OSError as e:
            note.config(text=f"Hier kann nicht gespeichert werden: {e.strerror or e}")
            return
        if free < 2 and not messagebox.askyesno(LAUNCHER_NAME, f"Nur {free:.1f} GB frei. Trotzdem hier installieren?"):
            return
        result["path"], result["shortcut"] = target, bool(short.get())
        win.destroy()
    ttk.Button(win, text="Installieren", command=accept).pack(pady=8)
    win.protocol("WM_DELETE_WINDOW", win.destroy)
    win.mainloop()
    return (result["path"], result["shortcut"]) if result["path"] else None


def install_self(target: Path, shortcut: bool):
    """Kopiert die Programmdatei in den Installationsordner und legt auf Wunsch eine Desktop-Verknüpfung an."""
    if not FROZEN:
        return
    try:
        exe = Path(sys.executable)
        dest = target / exe.name
        if exe.resolve() != dest.resolve():
            shutil.copy2(exe, dest)
        if shortcut and OS_NAME == "windows":
            ps = ("$d=[Environment]::GetFolderPath('Desktop');"
                  "$s=(New-Object -ComObject WScript.Shell).CreateShortcut(\"$d\\DeadSky Client.lnk\");"
                  f"$s.TargetPath='{dest}';$s.WorkingDirectory='{target}';$s.Save()")
            subprocess.run(["powershell", "-NoProfile", "-Command", ps], capture_output=True, timeout=60,
                           stdin=subprocess.DEVNULL, creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    except Exception:  # noqa: BLE001
        pass


def first_run_setup(force=False):
    """Fragt beim ersten Start nach dem Installationsordner und merkt ihn sich."""
    if not force and (pointer_file().exists() or (default_data_dir() / "launcher_config.json").exists()):
        return
    picked = choose_install_dir()
    if picked is None:
        if force:
            return
        chosen, shortcut = default_data_dir(), False   # Fenster geschlossen oder tkinter fehlt: Standardordner
    else:
        chosen, shortcut = picked
    try:
        pointer_file().parent.mkdir(parents=True, exist_ok=True)
        pointer_file().write_text(str(chosen), encoding="utf-8")
    except OSError:
        return
    set_root(chosen)


def selftest():
    """Prüft für die Build-Pipeline, dass alle Teile in der Programmdatei stecken. Ergebnis in %TEMP%/deadsky-selftest.txt."""
    lines, ok = [], True

    def check(name, fn):
        nonlocal ok
        try:
            lines.append(f"OK     {name}: {fn() or ''}")
        except Exception as e:  # noqa: BLE001
            ok = False
            lines.append(f"FEHLER {name}: {e!r}")

    def need(path):
        if not path.exists():
            raise FileNotFoundError(path)
        return str(path)

    check("ui/index.html", lambda: need(UI_DIR / "index.html"))
    check("pywebview", lambda: __import__("webview").__name__)
    if OS_NAME == "windows":
        check("pythonnet (clr)", lambda: __import__("clr").__name__)
    check("hub_client", lambda: __import__("hub_client").__name__)
    check("updater", lambda: __import__("updater").__name__)
    jars = sorted(p.name for p in BUNDLED_MODS.glob("*.jar")) if BUNDLED_MODS.is_dir() else []
    lines.append("OK     bundled_mods: " + (", ".join(jars) if jars else "keine eingebaut - Mod wird beim ersten Start aus dem Release geladen"))
    check("ms_client_id", lambda: "vorhanden" if ms_builtin_id() else "nicht eingebaut (nur Hinweis)")
    out = Path(tempfile.gettempdir()) / "deadsky-selftest.txt"
    out.write_text("\n".join(lines) + f"\nERGEBNIS: {'OK' if ok else 'FEHLER'}\n", encoding="utf-8")
    return 0 if ok else 1


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    if "--selftest" in argv:
        sys.exit(selftest())
    if "--no-window" not in argv and not existing_instance():
        first_run_setup(force="--setup" in argv)
    ROOT.mkdir(parents=True, exist_ok=True)
    info = existing_instance()
    if info:
        if FROZEN:
            _message(f"{LAUNCHER_NAME} läuft bereits.", error=False)
        else:
            open_window(f"http://127.0.0.1:{info['port']}/?t={info['token']}")
        return
    app = LauncherApp()
    app.start_server()
    (ROOT / "instance.json").write_text(json.dumps({"port": app.port, "token": app.token}), encoding="utf-8")
    if app.cfg.get("hub_addr"):
        app.hub.start()
    if FROZEN and app.build[0]:
        updater.cleanup_old(Path(sys.executable))
        threading.Thread(target=app.update_flow, daemon=True).start()
    url = f"http://127.0.0.1:{app.port}/?t={app.token}"
    if "--no-window" in argv:
        if sys.stdout:
            print(url, flush=True)
    else:
        if native_window(url):
            app.last_ping = 0   # Fenster wurde geschlossen -> beenden, sobald nichts mehr läuft
        elif FROZEN:
            # Fertige Programmdatei: nie den Browser benutzen, sondern den Grund anzeigen.
            app.hub.stop()
            try:
                (ROOT / "instance.json").unlink()
            except OSError:
                pass
            _crash("Das Programmfenster konnte nicht geöffnet werden:\n" + NATIVE_ERROR)
            os._exit(1)
        else:
            open_window(url)
    try:
        while not app.idle_expired():
            time.sleep(1)
    except KeyboardInterrupt:
        pass
    finally:
        app.hub.stop()
        try:
            (ROOT / "instance.json").unlink()
        except OSError:
            pass


def _message(text, error=True):
    if OS_NAME == "windows":
        try:
            import ctypes
            ctypes.windll.user32.MessageBoxW(0, text, LAUNCHER_NAME, 0x10 if error else 0x40)
            return
        except Exception:  # noqa: BLE001
            pass
    if sys.stderr:
        print(text, file=sys.stderr)


def _crash(exc_text):
    """Fehler sichtbar machen (ohne Konsole würde ein Absturz sonst unbemerkt bleiben)."""
    try:
        ROOT.mkdir(parents=True, exist_ok=True)
        (ROOT / "launcher-fehler.log").write_text(exc_text, encoding="utf-8")
    except OSError:
        pass
    msg = "DeadSky Client konnte nicht starten:\n\n" + exc_text[-900:] + f"\n\n(Log: {ROOT / 'launcher-fehler.log'})"
    if OS_NAME == "windows":
        try:
            import ctypes
            ctypes.windll.user32.MessageBoxW(0, msg, "DeadSky Client", 0x10)
            return
        except Exception:  # noqa: BLE001
            pass
    if sys.stderr:
        print(msg, file=sys.stderr)


if __name__ == "__main__":
    try:
        if sys.version_info < (3, 9):
            raise RuntimeError("Python 3.9 oder neuer wird benötigt (installiert: %s)." % sys.version.split()[0])
        main()
    except SystemExit:
        raise
    except BaseException:  # noqa: BLE001
        import traceback
        _crash(traceback.format_exc())
        sys.exit(1)
