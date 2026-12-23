# DeadSky Client (v4)

🇩🇪 Deutsch · [🇬🇧 English](README.en.md)

Ein kostenloser Community-Launcher für Minecraft Java mit Mod-Manager (Modrinth + CurseForge), Instanzen und Modpacks,
einem eigenen fairen Fabric-Client-Mod (Ingame-Menü, HUD, Replay, Bau-Hilfen) und einer Freundesliste mit Fake-LAN.

> Du brauchst ein Microsoft-Konto, das Minecraft: Java Edition besitzt. Der Launcher prüft den Besitz über die offiziellen Minecraft-Dienste, ein Offline-Modus ist nicht vorhanden.
> DeadSky Client ist ein Fan-Projekt und steht in keiner Verbindung zu Mojang, Microsoft oder anderen Marken.

## Download (eine Datei)
Im Repo unter **Releases** liegt nach jedem Build `DeadSky-Client.exe`. Nur diese eine Datei herunterladen und starten:
1. Beim ersten Start wählst du den Speicherort (C:, D:, E: ...) und ob eine Desktop-Verknüpfung entstehen soll.
2. Der Launcher legt dort den Ordner `DeadSky` an und kopiert sich selbst hinein. Dort liegt alles: Minecraft, Java, Mods, Einstellungen.
3. Fehlende Windows-Komponenten (WebView2) und Minecraft samt Java, Fabric und DeadSky-Mod werden automatisch installiert.
4. Beim ersten Start wählst du die Sprache (Deutsch oder English) und meldest dich mit Microsoft an.

Danach kannst du die heruntergeladene `.exe` löschen und über die Verknüpfung oder die `.exe` im `DeadSky`-Ordner starten.
Für Mac und Linux gibt es `DeadSky-Client-macos.zip` und `DeadSky-Client-linux`.

## Neu in v4
- **Ingame-Menü:** neues Design mit Farbverläufen und Glow, 15 Module pro Seite, neue Menü-Knöpfe „Freunde“ und „Menü“ im Haupt- und Pausemenü, DeadSky-Krone über dem Hauptmenü.
- **Über 80 Module:** viele neue Info-Anzeigen (XP bis Level-Up, Herzen-Leiste, Spieltag, Spiel-Uhrzeit, Lauf- und Sprung-Zähler, Speicher, TNT-Countdown, Reittier-HUD, Effekt-Restzeit und mehr), Chat+ (Zeitstempel, Spam-Falten, Emoji, Makros), Snap-Look, Perspektiv-Wechsel, Toggle-Sneak, Zoom mit Scrollrad, Haltbarkeits-Zahlen, Scoreboard-Optionen, Low Fire, Damage-Tint, Block-Overlay und **Sprung-Kreise** mit DeadSky-Krone.
- **Eigenes Fadenkreuz:** neue Formen und **eigene PNG-Bilder**. Lege Bilder in `config/deadsky/crosshairs` (im Instanz-Ordner), wähle im Modul „Fadenkreuz+“ den Stil „Eigene Textur“ und stelle Nummer, Größe und Einfärben ein.
- **Launcher:** Shader und Ressourcenpakete über Modrinth, **DeadSky-Mod an/aus** (ohne Deinstallation), **Dunkles Design** an/aus, der CurseForge-Key ist fest eingebaut (keine Eingabe nötig).
- **3D-Hilfen** (Block-Rahmen, Sprung-Kreise, Wegpunkte, Chunk-Grenzen) werden für 1.21.11 und 26.x neu angebunden und sind noch in der Testphase. Bei einem Fehler zeigt der Client eine blaue Zeile „[DeadSky 3D]“ im Chat.

## Neu in v3
- **Automatische Updates:** Der Launcher aktualisiert sich selbst, du musst nie wieder eine neue `.exe` herunterladen.
- **Sprache:** Deutsch oder English, Auswahl beim ersten Start.
- **Minecraft 26.x:** Mod für 26.1 bis 26.4.1, zusätzlich zu 1.19.2 bis 1.21.11.
- **Server:** eigene Serverliste mit Live-Ping, Spielerzahl und Version. „Beitreten“ startet Minecraft und verbindet direkt.
- **Welten und Backups:** Welten mit einem Klick sichern und wiederherstellen (eine vorhandene Welt wird dabei nie gelöscht), optional automatisch vor dem Spielstart.
- **Fotos:** Screenshot-Galerie mit Großansicht und Löschen.
- **Statistik:** Spielzeit, Welten, Mods und Fotos je Instanz auf der Startseite.
- **Absturzberichte** direkt im Launcher ansehen und kopieren, Instanzen **kopieren** (mit oder ohne Welten).
- **Design:** sechs Farbthemen unter Einstellungen.
- **Nur Microsoft-Login:** kein Offline-Modus mehr, der Betreiber hinterlegt die App-ID, Spieler tragen nichts ein.
- **Darkmode** im Ingame-Menü und eine Überraschung in der Mod-Suche. Tipp: such einmal nach „Verity“.

## Für Spieler
- **Home:** Instanz oder Version wählen, **SPIELEN**.
- **Instanzen:** eigene Mods, Welten und Einstellungen pro Instanz (Fabric, Quilt, Forge, NeoForge).
- **Modpacks:** Suche in Modrinth und CurseForge, Installation mit einem Klick, oder `.mrpack` / CurseForge-ZIP importieren.
- **Mods:** Modrinth / CurseForge / Installiert, Abhängigkeiten werden mitinstalliert.
- **Server**, **Welten**, **Fotos**, **Replay**, **Freunde**, **Konsole**, **Einstellungen** (Sprache, Design, Backup, RAM, Java, Hub).

Standard-Ort ohne Auswahl: `%APPDATA%\.deadsky` (Windows), `~/Library/Application Support/deadsky` (macOS), `~/.deadsky` (Linux).
Mit `DeadSky-Client.exe --setup` kann man den Ort neu wählen (vorhandene Daten werden nicht verschoben).

### Im Spiel (DeadSky-Mod, Fabric)
Die Mod gibt es für Minecraft 1.19.2, 1.20.1, 1.20.4, 1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.11 sowie 26.1, 26.2, 26.3, 26.4 und 26.4.1 (Nachbarversionen werden mit abgedeckt, siehe `MOD_COVERS` in `launcher.py`).
- **Rechts-Shift** öffnet das DeadSky-Menü. Rechtsklick auf ein Modul öffnet dessen Einstellungen.
- **HUD und Info:** FPS, Koordinaten, CPS, Ping, Tasten, Rüstung mit Haltbarkeit, Items, Uhrzeit, Biom, Lichtstufe und mehr; verschiebbar im **HUD-Editor**.
- **PvP (fair):** Combo-Zähler, Angriffs-Cooldown, Kampf-Timer, Kill-Statistik, Vorrats-Anzeige, Perlen-Timer, Effekt-Anzeige, Warnung bei wenig Leben.
- **Bauen:** Chunk-Grenzen, Platzier-Vorschau, Linien-Hilfe, Licht-Overlay, Messwerkzeug, Haltbarkeits- und Inventar-Warnung, Kompass, Block-Vorrat, Fall-Info, Wegpunkte.
- **Render und Bewegung:** Zoom, Fullbright, Auto-Sprint, **Darkmode** (dunkle Menüs), Rainbow-Optionen, Replay.
- Der Client enthält bewusst **keine Cheats** (kein KillAura, Reach, Scaffold, X-Ray, Radar). Fast Place und Fast Break sind standardmäßig aus; viele Server verbieten solche Funktionen.
- 3D-Hilfen für 1.21.11 und 26.x sind neu angebunden und in der Testphase (siehe „Neu in v4“).

### Freunde & Fake-LAN
Ein kleiner Relay-Server („Hub“) verbindet alle Spieler. Der Launcher hält die Verbindung, ein Freund tritt über
einen lokalen Port bei, der im Multiplayer-Menü als LAN-Welt erscheint.
1. Einer hostet den Hub auf einem öffentlich erreichbaren Rechner/VPS: `python hub_server.py`
   (Port 25800; optional `--key GEHEIMNIS`, `--tls-cert/--tls-key` für Verschlüsselung).
2. Alle tragen im Launcher unter **Freunde** die Hub-Adresse ein (`host:25800`, mit TLS `tls://host:25800`).
3. Freundescodes tauschen. Im Spiel Welt öffnen → **DeadSky Freunde → Einladen**; der Freund klickt **Beitreten**.

Hinweis: Das ist ein Relay, kein echtes VPN. Ohne TLS laufen die Daten unverschlüsselt über den Hub. Nur Spieler mit Microsoft-Konto können beitreten.

### Microsoft-Anmeldung
Spieler müssen nichts eintragen: Es erscheint ein Fenster mit einem Code und einem Knopf zur Microsoft-Anmeldeseite.
Danach merkt sich der Launcher das Konto.

**Für den Betreiber (einmalig):** Eine Azure-App registrieren und ihre *Application (client) ID* in `ms_client_id.txt` eintragen
(oder als GitHub-Secret `MS_CLIENT_ID`):
1. https://portal.azure.com → App-Registrierungen → Neue Registrierung (Kontotyp: auch persönliche Microsoft-Konten).
2. Einstellungen → *Öffentliche Clientflows zulassen* = Ja.
3. Die App von Mojang freischalten lassen: https://aka.ms/mce-reviewappid (sonst meldet die Anmeldung „Invalid app registration“).

### CurseForge
Für Spieler ist nichts nötig: Der Key ist im Build fest eingebaut. Betreiber legen ihn als GitHub-Secret `CF_API_KEY` an
(Settings → Secrets and variables → Actions), lokal geht auch `cf_key.txt` neben `launcher.py`. Den Key niemals ins Repository schreiben.
Modrinth braucht keinen Key.

## Entwickler
- Mod bauen: über den GitHub-Workflow (eine Jar pro Minecraft-Version, siehe Matrix in `build.yml`). Versionsabhängiger Code liegt in `mod/compat/`.
- Neue Version: Eintrag in der Matrix von `build.yml` ergänzen und passende `compat`-Ordner wählen oder anlegen.
- Programmdatei: `pip install pyinstaller certifi`, `python build.py`.
- Alle drei Systeme und die Mod automatisch: `.github/workflows/build.yml` (Push auf `main` oder „Run workflow“).
- Skript-Start ohne Exe: `python launcher.py` (Python 3.9+).

- **Sprache:** Beim ersten Start wählst du Deutsch oder English (später unter Einstellungen → Sprache änderbar).

- **Automatische Updates:** Der Launcher sucht beim Start nach einer neueren Version in den GitHub-Releases, lädt nur die neue Programmdatei (mit Prüfsumme), ersetzt sich selbst und startet neu. Abschaltbar unter Einstellungen → Updates. Unter macOS wird nur auf die neue Version hingewiesen.

## Beta-Modus
Noch nicht freigegebene Funktionen sind im Mod als „Beta“ markiert und nur für eingetragene Beta-Tester (Minecraft-Name, siehe `BETA_TESTERS` in `launcher.py`) sichtbar. Der Launcher startet das Spiel dafür mit `-Ddeadsky.beta=true`. Sobald eine Funktion freigegeben ist, wird die Markierung entfernt und alle haben sie. Das ist eine Bequemlichkeits-Sperre, kein Sicherheitsmechanismus.

## Admin-Panel
Für Admin-Konten (`ADMINS` in `launcher.py`) erscheint im Launcher der Menüpunkt **Admin** mit der Zahl der gerade online befindlichen Spieler, der registrierten Nutzer und der offenen Welten. Die Zahlen kommen vom Hub: Starte ihn mit `--admin-key MEINSCHLUESSEL` (oder `DEADSKY_ADMIN_KEY`) und trage denselben Schlüssel im Admin-Panel ein. Ohne den Schlüssel liefert der Hub keine Statistik. Gezählt werden nur Spieler, die mit dem Hub verbunden sind (Freunde-Funktion). Es werden keine Daten von Spielern ohne Hub erhoben.

## Neu (Beta): Speed-Vision
Beim schnellen Drehen der Kamera blendet sich ein Gitternetz ein, das mit der Bewegung mitwandert (Maschenweite, Stärke, Drehtempo und Farbe einstellbar). Rein optisch, ohne Vorteil im Spiel. Sprung-Kreise haben unter 26.x zusätzlich den Stil „Scheibe“ (gefüllte, ausblendende Scheibe).

## Fehlerbehebung: „Failed to extract entry“ beim Start
Die Einzeldatei entpackt sich beim Start in einen Temp-Ordner. Virenscanner und Overlays (Defender, Medal, Epic) können das stören. Ausweg: Lade **DeadSky-Client-Windows-Ordner.zip** aus dem Release, entpacke den Ordner und starte darin `DeadSky-Client.exe`. Dort wird beim Start nichts entpackt. Weitere Hilfe: Ordner `_MEI…` in `%TEMP%` löschen und die Datei nicht aus dem ZIP heraus starten.
