# Funktionsübersicht DeadSky Client (Mod)

Stand: v3. Grundregel: **fair und erlaubt**. Alles, was Gegner automatisch trifft, Informationen durch Wände liefert
oder Eingaben automatisiert, ist bewusst nicht dabei.

## Schon vorhanden
| Wunsch | Stand |
|---|---|
| Modulares System mit Settings (Schalter, Zahl, Auswahl) | vorhanden |
| Config speichern/laden (JSON), HUD-Positionen | vorhanden (`config/deadsky.json`) |
| Profile (Minimal, Bauen, Kampf-Infos, Reisen, Aufnahme) | neu in v3 (Modul „Profile“) |
| ClickGUI mit Kategorien | vorhanden |
| Drag-and-Drop HUD-Editor | vorhanden |
| FPS, CPS, Ping, Tasten-Anzeige, Rüstungs-HUD, Effekt-HUD | vorhanden |
| Koordinaten, Blickrichtung, Biom (Kompass) | vorhanden |
| Geschwindigkeit, Combo-Zähler, Server-Adresse, Uhrzeit | vorhanden |
| Auto-Sprint, Bewegungs-Status (Sprinten/Schleichen) | vorhanden / neu |
| Zoom (C), Fullbright, No Hurt Cam, Block-Umrandung (Regenbogen) | vorhanden |
| Fadenkreuz anpassbar (Punkt, Striche, Größe, Abstand, Farbe) | neu in v3 („Fadenkreuz+“) |
| Wetter-Anzeige, Strecke, Partikel-Limit (FPS) | neu in v3 |
| HUD-Editor mit Magnet-Hilfslinien (Ränder, Mitte, andere Elemente) | neu, alle 12 Versionen |
| ClickGUI: Suche (einfach tippen), Favoriten (Stern), Farbwähler mit RGB, Deckkraft und Chroma | neu, alle 12 Versionen |
| Scoreboard verschieben, skalieren, ausblenden | neu, 1.19.2 bis 1.21.11 (26.x folgt) |
| Bossbar verschieben, skalieren, ausblenden | neu, alle 12 Versionen |
| Low Fire (Feuer tiefer oder aus) | neu, 1.19.2 bis 1.21.11 |
| Zeit und Wetter nur optisch (Tag, Sonnenaufgang, Sonnenuntergang, Nacht, Regen aus), nur in eigener Survival-Welt, nie auf Servern | neu, 1.19.2 bis 1.21.4 (Zeit), Wetter bis 1.21.11 |

## Geplant (kommt in Runden)
Scoreboard auf 26.x, rote Scoreboard-Zahlen ausblenden, Zeit-Changer auf 1.21.11 und 26.x, Hit-Color, Block-Overlay mit Füllung,
Item Physics, Partikel-Multiplikator, Chat-Verbesserungen (Anti-Spam, langer Verlauf, transparenter Hintergrund,
Nachricht kopieren), Nick-Hider, Sound-Regler, Screenshot-Vorschau mit Kopieren, ClickGUI-Suche/Favoriten/Farbwähler,
HUD-Editor mit Magnet-Hilfslinien, einheitliche HUD-Designoptionen (Rahmen, Präfix/Suffix), Entity-Culling,
1.7-Animationen, Motion Blur, Clear Glass.

## Bewusst nicht dabei
- **Reach-Anzeige:** zeigt zwar nur Informationen, steht aber nah an dem, was Anti-Cheat-Regeln und Spieler als
  Cheat-Modul sehen. Wurde früher schon auf Wunsch entfernt.
- **AutoGG / AutoTip:** schickt Chatnachrichten automatisch. Der Client automatisiert keine Eingaben.
- **Freelook / 360-Grad-Kamera:** auf vielen Servern verboten (Sichtvorteil im Kampf), auch mit Auto-Abschaltung zu fehleranfällig.
- **Raw Input / Borderless:** gibt es im Spiel bereits als normale Option (Optionen → Steuerung/Video), ein eigenes Modul bringt nichts.
