# DeadSky Client (v4)

[🇩🇪 Deutsch](README.md) · 🇬🇧 English

A free community launcher for Minecraft: Java Edition with a mod manager (Modrinth + CurseForge), instances and modpacks,
its own fair Fabric client mod (in-game menu, HUD, replay, building helpers) and a friends list with fake LAN.

> You need a Microsoft account that owns Minecraft: Java Edition. The launcher verifies ownership through the official Minecraft services; there is no offline mode.
> DeadSky Client is a fan project and is not affiliated with Mojang, Microsoft or any other brand.

## Download (one file)
After every build, `DeadSky-Client.exe` is published under **Releases**. Download that single file and run it:
1. On first start you choose where to store everything (C:, D:, E: ...) and whether to create a desktop shortcut.
2. The launcher creates a `DeadSky` folder there and copies itself into it. Minecraft, Java, mods and settings all live in that folder.
3. Missing Windows components (WebView2) as well as Minecraft, Java, Fabric and the DeadSky mod are installed automatically.
4. On first start you pick your language (English or German) and sign in with Microsoft.

Afterwards you can delete the downloaded `.exe` and start the launcher from the shortcut or from the `DeadSky` folder.
Mac and Linux builds are available as `DeadSky-Client-macos.zip` and `DeadSky-Client-linux`.

## New in v4
- **In-game menu:** new design with gradients and glow, 15 modules per page, new menu buttons "Friends" and "Menu" in the main and pause menu, DeadSky crown above the main menu.
- **80+ modules:** many new info displays (XP to next level, hearts bar, day counter, in-game clock, walk and jump counters, memory, TNT countdown, mount HUD, effect time left and more), Chat+ (timestamps, spam folding, emoji, macros), snap look, perspective toggle, toggle sneak, scroll-wheel zoom, durability numbers, scoreboard options, low fire, damage tint, block overlay and **jump circles** with the DeadSky crown.
- **Custom crosshair:** new shapes and **your own PNG images**. Put images into `config/deadsky/crosshairs` (inside the instance folder), choose the style "Eigene Textur" in the "Fadenkreuz+" module and set number, size and tint.
- **Launcher:** shaders and resource packs via Modrinth, **DeadSky mod on/off** (without uninstalling), **dark theme** on/off, the CurseForge key is built in (nothing to enter).
- **3D helpers** (block outline, jump circles, waypoints, chunk borders) are being reconnected for 1.21.11 and 26.x and are still in testing. On an error the client shows a blue "[DeadSky 3D]" line in chat.

## New in v3
- **Automatic updates:** the launcher updates itself, no more downloading a new `.exe`.
- **Language:** Deutsch or English, chosen on first start.
- **Minecraft 26.x:** mod for 26.1 to 26.4.1, in addition to 1.19.2 to 1.21.11.
- **Servers:** your own server list with live ping, player count and version. “Join” starts Minecraft and connects directly.
- **Worlds and backups:** back up and restore worlds with one click (an existing world is never deleted), optionally automatic before launch.
- **Photos:** screenshot gallery with full-size view and delete.
- **Statistics:** playtime, worlds, mods and photos per instance on the home page.
- **Crash reports** viewable and copyable in the launcher, instances can be **duplicated** (with or without worlds).
- **Design:** six colour themes under Settings.
- **Microsoft login only:** no offline mode, the operator embeds the app ID, players enter nothing.
- **Dark mode** in the in-game menu and a surprise in the mod search. Hint: search for "Verity".

## For players
- **Home:** choose an instance or version, press **PLAY**.
- **Instances:** separate mods, worlds and settings per instance (Fabric, Quilt, Forge, NeoForge).
- **Modpacks:** search Modrinth and CurseForge and install with one click, or import a `.mrpack` / CurseForge ZIP.
- **Mods:** Modrinth / CurseForge / Installed; dependencies are installed automatically.
- **Servers**, **Worlds**, **Photos**, **Replay**, **Friends**, **Console**, **Settings** (language, design, backup, RAM, Java, hub).

Default location if you don't choose one: `%APPDATA%\.deadsky` (Windows), `~/Library/Application Support/deadsky` (macOS), `~/.deadsky` (Linux).
Run `DeadSky-Client.exe --setup` to choose a new location (existing data is not moved).

### In game (DeadSky mod, Fabric)
The mod is built for Minecraft 1.19.2, 1.20.1, 1.20.4, 1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.11 and 26.1, 26.2, 26.3, 26.4, 26.4.1 (neighbouring versions are covered too, see `MOD_COVERS` in `launcher.py`).
- **Right Shift** opens the DeadSky menu. Right-click a module to open its settings.
- **HUD and info:** FPS, coordinates, CPS, ping, keystrokes, armor with durability, items, clock, biome, light level and more; movable in the **HUD editor**.
- **PvP (fair):** combo counter, attack cooldown, combat timer, kill stats, supply display, ender pearl timer, effect display, low-health warning.
- **Building:** chunk borders, placement preview, line guide, light overlay, measuring tool, durability and inventory warnings, compass, block supply, fall info, waypoints.
- **Render and movement:** zoom, fullbright, auto sprint, **Dark mode** (dark menus), rainbow options, replay.
- The client deliberately contains **no cheats** (no KillAura, reach, scaffold, X-ray, radar). Fast Place and Fast Break are off by default; many servers forbid such features.
- 3D helpers for 1.21.11 and 26.x have been reconnected and are in testing (see "New in v4").

### Friends and fake LAN
A small relay server (the "hub") connects the players. The launcher keeps the connection; a friend joins through a local
port that shows up as a LAN world in the multiplayer menu.
1. One person runs the hub on a publicly reachable machine/VPS: `python hub_server.py`
   (port 25800; optional `--key SECRET`, `--tls-cert/--tls-key` for encryption).
2. Everyone enters the hub address under **Friends** in the launcher (`host:25800`, or `tls://host:25800` with TLS).
3. Exchange friend codes. In game open your world → **DeadSky Friends → Invite**; your friend clicks **Join**.

Note: this is a relay, not a real VPN. Without TLS the data travels unencrypted through the hub. Only players with a Microsoft account can join.

### Microsoft sign-in
Players don't have to enter anything: a window shows a code and a button that opens the Microsoft sign-in page.
The launcher remembers the account afterwards.

**For the operator (one time):** register an Azure app and put its *Application (client) ID* into `ms_client_id.txt`
(or into the GitHub secret `MS_CLIENT_ID`):
1. https://portal.azure.com → App registrations → New registration (account type: include personal Microsoft accounts).
2. Settings → *Allow public client flows* = Yes.
3. Have Mojang approve the app: https://aka.ms/mce-reviewappid (otherwise sign-in reports "Invalid app registration").

### CurseForge
Players do not need to do anything: the key is built into the release. Operators store it as the GitHub secret `CF_API_KEY`
(Settings → Secrets and variables → Actions); locally `cf_key.txt` next to `launcher.py` works too. Never commit the key to the repository.
Modrinth needs no key.

## Developers
- Build the mod via the GitHub workflow (one jar per Minecraft version, see the matrix in `build.yml`). Version-specific code lives in `mod/compat/`.
- New version: add an entry to the matrix in `build.yml` and pick or create matching `compat` folders.
- Executable: `pip install pyinstaller certifi`, `python build.py`.
- All three platforms and the mod automatically: `.github/workflows/build.yml` (push to `main` or "Run workflow").
- Run from source: `python launcher.py` (Python 3.9+).

- **Language:** On first start you choose English or Deutsch (changeable later under Settings → Language).

- **Automatic updates:** On start the launcher looks for a newer version in the GitHub releases, downloads only the new program file (checksum verified), replaces itself and restarts. Can be switched off under Settings → Updates. On macOS it only points you to the new version.

## Beta mode
Features that aren't released yet are flagged "beta" in the mod and are only visible to listed beta testers (Minecraft name, see `BETA_TESTERS` in `launcher.py`). The launcher starts the game with `-Ddeadsky.beta=true` for them. Once a feature is released, the flag is removed and everyone gets it. This is a convenience gate, not a security mechanism.

## Admin panel
Admin accounts (`ADMINS` in `launcher.py`) get an **Admin** entry in the launcher showing how many players are online right now, registered users and open worlds. The numbers come from the hub: start it with `--admin-key YOURKEY` (or `DEADSKY_ADMIN_KEY`) and enter the same key in the admin panel. Without the key the hub returns no statistics. Only players connected to the hub (friends feature) are counted. No data is collected from players without the hub.

## Troubleshooting: "Failed to extract entry" at startup
The single file unpacks itself into a temp folder at startup, and antivirus tools and overlays (Defender, Medal, Epic) can interfere. Workaround: download **DeadSky-Client-Windows-Ordner.zip** from the release, extract the folder and start `DeadSky-Client.exe` inside it. Nothing is unpacked at startup there. Also try deleting the `_MEI…` folders in `%TEMP%` and don't run the file from inside a ZIP.
