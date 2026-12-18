package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.util.Mc;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Viele kleine Info-Anzeigen. Rein lesend, nur Daten, die du ohnehin siehst (wie F3). Fuer alle Versionen gleich. */
public final class Features {
    private Features() {
    }

    private static final String[] DIR8 = {"Sued", "Suedwest", "West", "Nordwest", "Nord", "Nordost", "Ost", "Suedost"};
    private static final String[] MOON = {"Vollmond", "Abnehmend (3/4)", "Halbmond abnehmend", "Abnehmend (1/4)", "Neumond",
            "Zunehmend (1/4)", "Halbmond zunehmend", "Zunehmend (3/4)"};
    private static final long START = System.currentTimeMillis();

    private static long stopStart;
    private static long timerEnd;
    private static int minFps = Integer.MAX_VALUE, maxFps, sumFps, nFps;
    private static int deaths;
    private static boolean wasDead;
    private static double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
    private static long lastTicks = -1, lastReal;
    private static double tps = 20.0;
    private static boolean sessionSet, wasGround;
    private static double sessionX, sessionZ, walked, lastWx = Double.NaN, lastWz;
    private static int jumpCount;
    private static long worldStartTicks = -1;

    public static void reset(String id, double arg) {
        long now = System.currentTimeMillis();
        switch (id) {
            case "stopwatch":
                stopStart = now;
                break;
            case "timer":
                timerEnd = now + (long) (arg * 60_000L);
                break;
            case "fpsstats":
                minFps = Integer.MAX_VALUE;
                maxFps = 0;
                sumFps = 0;
                nFps = 0;
                break;
            case "walked":
                walked = 0;
                lastWx = Double.NaN;
                break;
            case "jumps":
                jumpCount = 0;
                break;
            case "spawndist":
                sessionSet = false;
                break;
            case "yrange":
                minY = Double.MAX_VALUE;
                maxY = -Double.MAX_VALUE;
                break;
            default:
                break;
        }
    }

    private static String mmss(long sec) {
        sec = Math.max(0, sec);
        return sec >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", sec / 3600, (sec / 60) % 60, sec % 60)
                : String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60);
    }

    public static void fill(String id, String title, Object mc, List<String> out, boolean preview, double arg) {
        if (preview || mc == null || !Mc.ready(mc)) {
            out.add(title);
            return;
        }
        long now = System.currentTimeMillis();
        switch (id) {
            case "facing": {
                float yaw = ((Mc.yaw(mc) % 360f) + 360f) % 360f;
                out.add(String.format(Locale.ROOT, "Blick: %s (%.0f°)", DIR8[(int) ((yaw + 22.5f) / 45f) % 8], yaw));
                break;
            }
            case "angles":
                out.add(String.format(Locale.ROOT, "Yaw %.1f / Pitch %.1f", Mc.yaw(mc), Mc.pitch(mc)));
                break;
            case "axis": {
                float yaw = ((Mc.yaw(mc) % 360f) + 360f) % 360f;
                String[] ax = {"+Z (Sued)", "-X (West)", "-Z (Nord)", "+X (Ost)"};
                out.add("Achse: " + ax[(int) ((yaw + 45f) / 90f) % 4]);
                break;
            }
            case "biome":
                out.add("Biom: " + Mc.biome(mc).replace('_', ' '));
                break;
            case "dimension":
                out.add("Dimension: " + Mc.dimension(mc).replace('_', ' '));
                break;
            case "nether": {
                String d = Mc.dimension(mc);
                if (d.contains("nether")) {
                    out.add(String.format(Locale.ROOT, "Overworld: %d / %d", (int) Math.floor(Mc.x(mc) * 8), (int) Math.floor(Mc.z(mc) * 8)));
                } else if (d.contains("overworld")) {
                    out.add(String.format(Locale.ROOT, "Nether: %d / %d", (int) Math.floor(Mc.x(mc) / 8), (int) Math.floor(Mc.z(mc) / 8)));
                } else {
                    out.add("Umrechnung nur Overworld/Nether");
                }
                break;
            }
            case "hunger":
                out.add(String.format(Locale.ROOT, "Hunger %d/20, Saettigung %.1f", Mc.food(mc), Mc.saturation(mc)));
                break;
            case "health":
                out.add(String.format(Locale.ROOT, "Leben: %.1f", Mc.health(mc)));
                break;
            case "xp":
                out.add(String.format(Locale.ROOT, "XP: Level %d (%d%%)", Mc.xpLevel(mc), Math.round(Mc.xpProgress(mc) * 100)));
                break;
            case "air":
                if (Mc.air(mc) < Mc.maxAir(mc)) {
                    out.add(String.format(Locale.ROOT, "Luft: %.1f s", Math.max(0, Mc.air(mc)) / 20.0));
                }
                break;
            case "gamemode":
                out.add("Modus: " + Mc.gameMode(mc));
                break;
            case "moon":
                out.add("Mond: " + MOON[(int) ((Mc.dayTime(mc) / 24000L) % 8)]);
                break;
            case "daycount": {
                long t = Mc.dayTime(mc);
                long inDay = t % 24000;
                long left = inDay < 12542 ? 12542 - inDay : 24000 - inDay;
                String what = inDay < 12542 ? "Nacht" : "Morgen";
                out.add(String.format(Locale.ROOT, "%s in %s", what, mmss(left / 20)));
                break;
            }
            case "sleep": {
                long inDay = Mc.dayTime(mc) % 24000;
                boolean night = inDay >= 12542 && inDay <= 23459;
                out.add(night || Mc.thundering(mc) ? "Schlafen: moeglich" : "Schlafen: erst abends");
                break;
            }
            case "sun": {
                long inDay = Mc.dayTime(mc) % 24000;
                out.add(inDay < 6000 ? "Sonne: steigt" : inDay < 12000 ? "Sonne: sinkt" : inDay < 13000 ? "Sonne: Dämmerung" : "Sonne: Nacht");
                break;
            }
            case "chunk": {
                int bx = (int) Math.floor(Mc.x(mc)), bz = (int) Math.floor(Mc.z(mc));
                out.add(String.format(Locale.ROOT, "Chunk %d, %d (%d/%d)", bx >> 4, bz >> 4, bx & 15, bz & 15));
                break;
            }
            case "height": {
                int y = (int) Math.floor(Mc.y(mc));
                out.add("Hoehe: Y " + y + " (" + (y >= 63 ? "+" : "") + (y - 63) + " zum Meer)");
                break;
            }
            case "below":
                out.add("Unter dir: " + Mc.blockBelow(mc).replace('_', ' '));
                break;
            case "frametime": {
                int f = Math.max(1, ModuleManager.getFps());
                out.add(String.format(Locale.ROOT, "Frame: %.1f ms", 1000.0 / f));
                break;
            }
            case "fpsstats": {
                int f = ModuleManager.getFps();
                if (f > 0) {
                    minFps = Math.min(minFps, f);
                    maxFps = Math.max(maxFps, f);
                    sumFps += f;
                    nFps++;
                }
                out.add(String.format(Locale.ROOT, "FPS min %d / ø %d / max %d", minFps == Integer.MAX_VALUE ? 0 : minFps,
                        nFps == 0 ? 0 : sumFps / nFps, maxFps));
                break;
            }
            case "system":
                out.add("Java " + System.getProperty("java.version") + " · " + System.getProperty("os.name"));
                out.add("Kerne: " + Runtime.getRuntime().availableProcessors());
                break;
            case "date":
                out.add(LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
                break;
            case "held": {
                String n = Mc.heldItem(mc);
                out.add(n.equals("air") ? "Hand: leer" : "Hand: " + n.replace('_', ' ') + " x" + Mc.heldCount(mc));
                break;
            }
            case "slots":
                out.add("Freie Slots: " + Mc.freeSlots(mc));
                break;
            case "tps": {
                long t = Mc.gameTicks(mc);
                if (lastTicks < 0 || now - lastReal > 5000) {
                    lastTicks = t;
                    lastReal = now;
                } else if (now - lastReal >= 1000) {
                    double d = (t - lastTicks) * 1000.0 / (now - lastReal);
                    tps = tps * 0.7 + Math.min(20.0, Math.max(0.0, d)) * 0.3;
                    lastTicks = t;
                    lastReal = now;
                }
                out.add(String.format(Locale.ROOT, "TPS: %.1f", tps));
                break;
            }
            case "stopwatch": {
                if (stopStart == 0) {
                    stopStart = now;
                }
                out.add("Stoppuhr: " + mmss((now - stopStart) / 1000));
                break;
            }
            case "timer": {
                if (timerEnd == 0) {
                    timerEnd = now + (long) (arg * 60_000L);
                }
                long left = (timerEnd - now) / 1000;
                out.add(left > 0 ? "Timer: " + mmss(left) : ((now / 500) % 2 == 0 ? "Timer: ABGELAUFEN" : "Timer:"));
                break;
            }
            case "deaths": {
                boolean dead = Mc.health(mc) <= 0f;
                if (dead && !wasDead) {
                    deaths++;
                }
                wasDead = dead;
                out.add("Tode: " + deaths);
                break;
            }
            case "yrange": {
                double y = Mc.y(mc);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
                out.add(String.format(Locale.ROOT, "Y-Bereich: %d bis %d", (int) Math.floor(minY), (int) Math.floor(maxY)));
                break;
            }
            case "break": {
                long min = (now - START) / 60000;
                if (min >= (long) arg) {
                    out.add((now / 700) % 2 == 0 ? "Zeit fuer eine Pause!" : "");
                } else {
                    out.add("Pause in " + ((long) arg - min) + " min");
                }
                break;
            }
            case "worldage": {
                long t = Mc.gameTicks(mc);
                if (worldStartTicks < 0) {
                    worldStartTicks = t;
                }
                out.add(String.format(Locale.ROOT, "Welt: %d Tage alt", t / 24000));
                break;
            }
            case "mount":
                if (Mc.riding(mc)) {
                    out.add(String.format(Locale.ROOT, "Reittier: %s", Mc.vehicleName(mc).replace('_', ' ')));
                    if (Mc.vehicleMaxHealth(mc) > 0) {
                        out.add(String.format(Locale.ROOT, "Reittier-Leben: %.1f/%.1f", Mc.vehicleHealth(mc), Mc.vehicleMaxHealth(mc)));
                    }
                    out.add(String.format(Locale.ROOT, "Tempo: %.1f BPS", Mc.vehicleSpeed(mc)));
                    out.add(String.format(Locale.ROOT, "Hunger %d/20, XP-Level %d", Mc.food(mc), Mc.xpLevel(mc)));
                }
                break;
            case "tnt": {
                String f = Mc.tntFuse(mc);
                if (f != null) {
                    out.add("TNT: " + f);
                }
                break;
            }
            case "gametime": {
                long inDay = (Mc.dayTime(mc) + 6000) % 24000;
                out.add(String.format(Locale.ROOT, "Spielzeit: %02d:%02d", inDay / 1000, (inDay % 1000) * 60 / 1000));
                break;
            }
            case "realclock":
                out.add("Uhrzeit: " + java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
                break;
            case "playtime":
                out.add("Online seit: " + mmss((now - START) / 1000));
                break;
            case "gameday":
                out.add("Spieltag: " + (Mc.dayTime(mc) / 24000L + 1));
                break;
            case "fallspeed": {
                double v = Math.abs(Mc.velY(mc)) * 20.0;
                out.add(String.format(Locale.ROOT, "Vertikal: %.1f Bloecke/s", v));
                break;
            }
            case "xpneeded": {
                int lv = Mc.xpLevel(mc);
                int need = lv <= 15 ? 2 * lv + 7 : lv <= 30 ? 5 * lv - 38 : 9 * lv - 158;
                out.add(String.format(Locale.ROOT, "Bis Level %d: %d XP", lv + 1, Math.round(need * (1f - Mc.xpProgress(mc)))));
                break;
            }
            case "totalxp": {
                int lv = Mc.xpLevel(mc);
                double base = lv <= 16 ? lv * lv + 6.0 * lv : lv <= 31 ? 2.5 * lv * lv - 40.5 * lv + 360 : 4.5 * lv * lv - 162.5 * lv + 2220;
                int need = lv <= 15 ? 2 * lv + 7 : lv <= 30 ? 5 * lv - 38 : 9 * lv - 158;
                out.add("XP gesamt: " + Math.round(base + need * Mc.xpProgress(mc)));
                break;
            }
            case "healthbar": {
                int hp = Math.max(0, Math.min(20, Math.round(Mc.health(mc))));
                int full = hp / 2;
                StringBuilder sb = new StringBuilder("\u00a7c");
                for (int i = 0; i < 10; i++) {
                    if (i == full + hp % 2) {
                        sb.append("\u00a78");
                    }
                    sb.append("\u2665");
                }
                out.add(sb.toString());
                break;
            }
            case "spawndist": {
                if (!sessionSet) {
                    sessionX = Mc.x(mc);
                    sessionZ = Mc.z(mc);
                    sessionSet = true;
                }
                out.add(String.format(Locale.ROOT, "Vom Start: %d Bloecke", Math.round(Math.hypot(Mc.x(mc) - sessionX, Mc.z(mc) - sessionZ))));
                break;
            }
            case "walked": {
                double x = Mc.x(mc), z = Mc.z(mc);
                if (lastWx == lastWx) {
                    double d = Math.hypot(x - lastWx, z - lastWz);
                    if (d < 10) {
                        walked += d;
                    }
                }
                lastWx = x;
                lastWz = z;
                out.add(String.format(Locale.ROOT, "Gelaufen: %d Bloecke", Math.round(walked)));
                break;
            }
            case "jumps": {
                boolean g = Mc.onGround(mc);
                if (wasGround && !g && Mc.velY(mc) > 0.2) {
                    jumpCount++;
                }
                wasGround = g;
                out.add("Spruenge: " + jumpCount);
                break;
            }
            case "memory": {
                Runtime rt = Runtime.getRuntime();
                long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
                out.add("Speicher: " + used + " / " + (rt.maxMemory() / 1048576L) + " MB");
                break;
            }
            case "dayphase": {
                long t = Mc.dayTime(mc) % 24000;
                String p = t < 1000 ? "Sonnenaufgang" : t < 6000 ? "Morgen" : t < 9000 ? "Mittag" : t < 12000 ? "Nachmittag"
                        : t < 13000 ? "Abend" : t < 23000 ? "Nacht" : "Daemmerung";
                out.add("Tageszeit: " + p);
                break;
            }
            case "rain":
                out.add(Mc.thundering(mc) ? "Wetter: Gewitter" : Mc.raining(mc) ? "Wetter: Regen" : "Wetter: klar");
                break;
            default:
                out.add(title);
                break;
        }
    }
}
