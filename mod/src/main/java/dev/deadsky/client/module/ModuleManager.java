package dev.deadsky.client.module;

import dev.deadsky.client.Config;
import dev.deadsky.client.module.impl.ArmorHudModule;
import dev.deadsky.client.module.impl.BuildModules;
import dev.deadsky.client.module.impl.PvpModules;
import dev.deadsky.client.module.impl.CoordinatesModule;
import dev.deadsky.client.module.impl.DarkModeModule;
import dev.deadsky.client.module.impl.FastBreakModule;
import dev.deadsky.client.module.impl.FastPlaceModule;
import dev.deadsky.client.module.impl.CpsModule;
import dev.deadsky.client.module.impl.ClientWorldModule;
import dev.deadsky.client.module.impl.CrosshairModule;
import dev.deadsky.client.module.impl.FireOverlayModule;
import dev.deadsky.client.module.impl.LayoutModule;
import dev.deadsky.client.module.impl.ParticleLimiterModule;
import dev.deadsky.client.module.impl.DamageTintModule;
import dev.deadsky.client.module.impl.SpeedVisionModule;
import dev.deadsky.client.module.impl.ChatModule;
import dev.deadsky.client.module.impl.JumpCirclesModule;
import dev.deadsky.client.module.impl.NoOverlaysModule;
import dev.deadsky.client.module.impl.DurabilityNumbersModule;
import dev.deadsky.client.module.impl.SnapLookModule;
import dev.deadsky.client.module.impl.PerspectiveSwitchModule;
import dev.deadsky.client.module.impl.ToggleSneakModule;
import dev.deadsky.client.module.impl.FeatureModule;
import dev.deadsky.client.module.impl.ProfilesModule;
import dev.deadsky.client.module.impl.FpsModule;
import dev.deadsky.client.module.impl.FullbrightModule;
import dev.deadsky.client.module.impl.HudBackgroundModule;
import dev.deadsky.client.module.impl.InfoModules;
import dev.deadsky.client.module.impl.ItemHudModule;
import dev.deadsky.client.module.impl.NoBobbingModule;
import dev.deadsky.client.module.impl.NoHurtCamModule;
import dev.deadsky.client.module.impl.RainbowHudTextModule;
import dev.deadsky.client.module.impl.KeystrokesModule;
import dev.deadsky.client.module.impl.PingModule;
import dev.deadsky.client.module.impl.RainbowBlockOutlineModule;
import dev.deadsky.client.module.impl.RainbowGuiModule;
import dev.deadsky.client.module.impl.RainbowNamesModule;
import dev.deadsky.client.module.impl.ToggleSprintModule;
import dev.deadsky.client.module.impl.ZoomModule;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import dev.deadsky.client.gfx.Gfx;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static boolean applied;
    private static final java.util.Set<String> FAVORITES = new java.util.LinkedHashSet<>();

    private static int frames;
    private static long lastFpsUpdate = System.currentTimeMillis();
    private static int fps;

    private ModuleManager() {
    }

    public static void init() {
        MODULES.add(new FpsModule());
        MODULES.add(new CoordinatesModule());
        MODULES.add(new CpsModule());
        MODULES.add(new PingModule());
        MODULES.add(new KeystrokesModule());
        MODULES.add(new ArmorHudModule());
        MODULES.add(new ItemHudModule());
        MODULES.add(InfoModules.clock());
        MODULES.add(InfoModules.session());
        MODULES.add(InfoModules.ram());
        MODULES.add(new InfoModules.Speed());
        MODULES.add(InfoModules.server());
        MODULES.add(InfoModules.worldTime());
        MODULES.add(InfoModules.weather());
        MODULES.add(new InfoModules.Distance());
        MODULES.add(InfoModules.light());
        MODULES.add(InfoModules.blockInfo());
        MODULES.add(new InfoModules.DeathPoint());
        MODULES.add(new InfoModules.ArmorWarning());
        MODULES.add(new PvpModules.Combo());
        MODULES.add(new PvpModules.AttackCooldown());
        MODULES.add(new PvpModules.CombatTimer());
        MODULES.add(new PvpModules.KillStats());
        MODULES.add(new PvpModules.Consumables());
        MODULES.add(new PvpModules.PearlTimer());
        MODULES.add(new PvpModules.Effects());
        MODULES.add(new PvpModules.LowHealth());
        MODULES.add(new BuildModules.ChunkBorders());
        MODULES.add(new BuildModules.PlacePreview());
        MODULES.add(new BuildModules.BlockOverlay());
        MODULES.add(new BuildModules.LineGuide());
        MODULES.add(new BuildModules.LightOverlay());
        MODULES.add(new BuildModules.Measure());
        MODULES.add(new BuildModules.DurabilityWarning());
        MODULES.add(new BuildModules.InventoryWarning());
        MODULES.add(new BuildModules.Compass());
        MODULES.add(new BuildModules.BlockSupply());
        MODULES.add(new BuildModules.FallInfo());
        MODULES.add(new BuildModules.Waypoints());
        MODULES.add(new FastPlaceModule().cat("Bauen"));
        MODULES.add(new FastBreakModule().cat("Bauen"));
        MODULES.add(new ToggleSprintModule().cat("Bewegung"));
        MODULES.add(new ZoomModule().cat("Bewegung"));
        MODULES.add(new CrosshairModule());
        MODULES.add(new DamageTintModule());
        MODULES.add(new SpeedVisionModule());
        MODULES.add(new ChatModule());
        MODULES.add(new JumpCirclesModule());
        MODULES.add(new NoOverlaysModule());
        MODULES.add(new DurabilityNumbersModule());
        MODULES.add(new SnapLookModule());
        MODULES.add(new PerspectiveSwitchModule());
        MODULES.add(new ToggleSneakModule());
        MODULES.add(new FeatureModule("facing", "Blickrichtung", "Himmelsrichtung und Grad, in die du schaust.", 130));
        MODULES.add(new FeatureModule("angles", "Blickwinkel", "Yaw und Pitch deiner Blickrichtung.", 142));
        MODULES.add(new FeatureModule("axis", "Achsen-Hinweis", "Zeigt, auf welche Achse (+X, -Z ...) du schaust.", 154));
        MODULES.add(new FeatureModule("biome", "Biom", "Name des Bioms, in dem du stehst.", 166));
        MODULES.add(new FeatureModule("dimension", "Dimension", "Overworld, Nether oder Ende.", 178));
        MODULES.add(new FeatureModule("nether", "Nether-Rechner", "Rechnet deine Koordinaten zwischen Overworld und Nether um (8:1).", 190));
        MODULES.add(new FeatureModule("hunger", "Hunger-Zahlen", "Hunger und Saettigung als Zahlen.", 202));
        MODULES.add(new FeatureModule("health", "Leben-Zahl", "Deine Lebenspunkte als Zahl.", 214));
        MODULES.add(new FeatureModule("xp", "XP-Anzeige", "XP-Level und Fortschritt in Prozent.", 226));
        MODULES.add(new FeatureModule("air", "Luft-Anzeige", "Zeigt unter Wasser, wie lange du noch Luft hast.", 238));
        MODULES.add(new FeatureModule("gamemode", "Spielmodus", "Zeigt deinen aktuellen Spielmodus.", 250));
        MODULES.add(new FeatureModule("moon", "Mondphase", "Zeigt die aktuelle Mondphase.", 262));
        MODULES.add(new FeatureModule("daycount", "Tag-Nacht-Timer", "Zeit bis zur Nacht oder bis zum Morgen.", 274));
        MODULES.add(new FeatureModule("sleep", "Schlaf-Hinweis", "Zeigt, ob du gerade schlafen kannst.", 286));
        MODULES.add(new FeatureModule("sun", "Sonnenstand", "Sonne steigt, sinkt oder Nacht.", 298));
        MODULES.add(new FeatureModule("chunk", "Chunk-Position", "Chunk-Koordinaten und Position im Chunk.", 310));
        MODULES.add(new FeatureModule("height", "Hoehen-Anzeige", "Y-Hoehe und Abstand zum Meeresspiegel.", 322));
        MODULES.add(new FeatureModule("below", "Block unter dir", "Name des Blocks, auf dem du stehst.", 334));
        MODULES.add(new FeatureModule("frametime", "Frame-Zeit", "Zeit pro Bild in Millisekunden.", 346));
        MODULES.add(new FeatureModule("fpsstats", "FPS-Statistik", "Niedrigste, durchschnittliche und hoechste FPS.", 358));
        MODULES.add(new FeatureModule("system", "System-Info", "Java-Version, Betriebssystem und Prozessorkerne.", 370));
        MODULES.add(new FeatureModule("date", "Datum", "Das heutige Datum.", 382));
        MODULES.add(new FeatureModule("held", "Hand-Item", "Name und Anzahl des Items in deiner Hand.", 394));
        MODULES.add(new FeatureModule("slots", "Freie Slots", "Wie viele Inventarplaetze noch frei sind.", 406));
        MODULES.add(new FeatureModule("tps", "Server-TPS (geschaetzt)", "Schaetzt die Server-Ticks pro Sekunde aus der Weltzeit.", 418));
        MODULES.add(new FeatureModule("stopwatch", "Stoppuhr", "Laeuft, sobald du das Modul einschaltest.", 430));
        MODULES.add(new FeatureModule("timer", "Countdown-Timer", "Zaehlt ab dem Einschalten herunter. Minuten einstellbar.", 442).option("Minuten", 10, 1, 120, 1));
        MODULES.add(new FeatureModule("deaths", "Todes-Zaehler", "Zaehlt deine Tode in dieser Sitzung.", 454));
        MODULES.add(new FeatureModule("yrange", "Y-Bereich", "Tiefste und hoechste Y-Hoehe dieser Sitzung.", 466));
        MODULES.add(new FeatureModule("break", "Pausen-Erinnerung", "Erinnert dich nach einstellbar vielen Minuten an eine Pause.", 478).option("Minuten", 45, 5, 180, 5));
        MODULES.add(new FeatureModule("worldage", "Welt-Alter", "Wie viele Minecraft-Tage die Welt alt ist.", 490));
        MODULES.add(new FeatureModule("mount", "Reittier-HUD", "Beim Reiten: Reittier, dessen Leben, Tempo (BPS) sowie dein Hunger und XP gleichzeitig.", 520));
        MODULES.add(new FeatureModule("tnt", "TNT-Countdown", "Zeigt bei gezuendetem, sichtbarem TNT in deiner Naehe die Restzeit bis zur Explosion (nur Sichtlinie, bis 32 Bloecke).", 532));
        MODULES.add(new FeatureModule("gametime", "Spiel-Uhrzeit", "Die Minecraft-Tageszeit als Uhrzeit (6:00 = Sonnenaufgang).", 544));
        MODULES.add(new FeatureModule("realclock", "Echte Uhrzeit", "Deine echte Uhrzeit mit Sekunden.", 556));
        MODULES.add(new FeatureModule("playtime", "Spielzeit-Anzeige", "Wie lange du in dieser Sitzung schon spielst.", 568));
        MODULES.add(new FeatureModule("gameday", "Spieltag", "Die Nummer des aktuellen Minecraft-Tages.", 580));
        MODULES.add(new FeatureModule("fallspeed", "Fallgeschwindigkeit", "Vertikale Geschwindigkeit in Bloecken pro Sekunde.", 592));
        MODULES.add(new FeatureModule("xpneeded", "XP bis Level-Up", "Wie viele XP-Punkte dir bis zum naechsten Level fehlen.", 604));
        MODULES.add(new FeatureModule("totalxp", "XP-Gesamt", "Deine gesamten XP-Punkte als Zahl.", 616));
        MODULES.add(new FeatureModule("healthbar", "Herzen-Leiste", "Deine Herzen als einfache Textleiste.", 628));
        MODULES.add(new FeatureModule("spawndist", "Abstand zum Start", "Entfernung zu der Stelle, an der du das Modul eingeschaltet hast.", 640));
        MODULES.add(new FeatureModule("walked", "Lauf-Zaehler", "Zaehlt, wie viele Bloecke du seit dem Einschalten gelaufen bist.", 652));
        MODULES.add(new FeatureModule("jumps", "Sprung-Zaehler", "Zaehlt deine Spruenge.", 664));
        MODULES.add(new FeatureModule("memory", "Speicher-Anzeige", "Genutzter und maximaler Java-Speicher.", 676));
        MODULES.add(new FeatureModule("dayphase", "Tageszeit-Text", "Morgen, Mittag, Abend oder Nacht als Wort.", 688));
        MODULES.add(new FeatureModule("rain", "Wetter-Text", "Zeigt klar, Regen oder Gewitter.", 502));
        MODULES.add(new FireOverlayModule());
        MODULES.add(new ClientWorldModule());
        MODULES.add(new LayoutModule("Scoreboard", "Scoreboard verschieben, skalieren oder ausblenden.", true));
        MODULES.add(new LayoutModule("Bossbar", "Bossbar verschieben, skalieren oder ausblenden.", false));
        MODULES.add(new ParticleLimiterModule());
        MODULES.add(InfoModules.moveStatus());
        MODULES.add(new ProfilesModule());
        MODULES.add(new FullbrightModule().cat("Render"));
        MODULES.add(new RainbowBlockOutlineModule().cat("Render"));
        MODULES.add(new RainbowGuiModule().cat("Render"));
        MODULES.add(new DarkModeModule().cat("Render"));
        MODULES.add(new RainbowNamesModule().cat("Render"));
        MODULES.add(new RainbowHudTextModule().cat("Render"));
        MODULES.add(new HudBackgroundModule().cat("Render"));
        MODULES.add(new NoBobbingModule().cat("Render"));
        MODULES.add(new NoHurtCamModule().cat("Render"));

        if (!dev.deadsky.client.Beta.enabled()) {
            MODULES.removeIf(m -> m.beta);
        }

        Config.Data saved = Config.load();
        FAVORITES.addAll(saved.favorites);
        for (Module module : MODULES) {
            module.loadState(saved.enabled.getOrDefault(module.name, module.defaultEnabled));
            module.loadHudPos(saved.positions.get(module.name));
            Map<String, String> values = saved.settings.get(module.name);
            if (values != null) {
                for (Setting st : module.settings()) {
                    if (values.containsKey(st.name)) {
                        st.load(values.get(st.name));
                    }
                }
            }
        }
    }


    private static final java.util.Map<String, Integer> FAILS = new HashMap<>();

    /** Ein kaputtes Modul darf das Spiel nicht abstuerzen lassen: nach 3 Fehlern wird es abgeschaltet. */
    private static void fail(Module module, Throwable e) {
        int c = FAILS.merge(module.name, 1, Integer::sum);
        if (c == 1) {
            System.err.println("[DeadSky] Fehler in Modul " + module.name + ": " + e);
        }
        if (c >= 3) {
            try { module.setEnabled(false); } catch (Throwable ignored) { }
        }
    }

    public static List<Module> all() {
        return Collections.unmodifiableList(MODULES);
    }

    /** Findet ein Layout-Modul (Scoreboard, Bossbar) fuer die Mixins. */
    public static LayoutModule layout(String name) {
        for (Module m : MODULES) {
            if (m instanceof LayoutModule && m.name.equals(name)) {
                return (LayoutModule) m;
            }
        }
        return null;
    }

    public static boolean isFavorite(String name) {
        return FAVORITES.contains(name);
    }

    public static void toggleFavorite(String name) {
        if (!FAVORITES.remove(name)) {
            FAVORITES.add(name);
        }
        save();
    }

    public static int getFps() {
        return fps;
    }

    public static void tick(MinecraftClient mc) {
        if (!applied) {
            applied = true;
            for (Module module : MODULES) {
                try { module.applyOnStart(); } catch (Throwable e) { fail(module, e); }
            }
        }
        for (Module module : MODULES) {
            if (module.isEnabled()) {
                try { module.tick(mc); } catch (Throwable e) { fail(module, e); }
            }
        }
    }

    public static void renderHud(Gfx context) {
        frames++;
        long now = System.currentTimeMillis();
        if (now - lastFpsUpdate >= 1000) {
            fps = frames;
            frames = 0;
            lastFpsUpdate = now;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) {
            return;
        }

        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        for (Module module : MODULES) {
            if (module.isEnabled() && module.isHud()) {
                try {
                    module.renderHud(context, mc, module.hudX(mc, sw, sh), module.hudY(mc, sw, sh));
                } catch (Throwable e) {
                    fail(module, e);
                }
            }
        }
    }

    /** Zeichnet die 3D-Hilfen aller eingeschalteten Welt-Module. */
    private static boolean worldErrShown;

    public static void renderWorld(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) {
            return;
        }
        for (Module module : MODULES) {
            if (module.isEnabled() && module instanceof WorldRenderable w) {
                try {
                    w.renderWorld(ctx, mc);
                } catch (RuntimeException e) {
                    // eine kaputte Hilfe darf das Spiel nie blockieren; der erste Fehler wird im Chat gemeldet
                    if (!worldErrShown) {
                        worldErrShown = true;
                        Throwable r = e;
                        while (r.getCause() != null) {
                            r = r.getCause();
                        }
                        try {
                            String m = "\u00a7b[DeadSky 3D] \u00a7c" + module.name + ": " + r;
                            mc.inGameHud.getChatHud().addMessage(net.minecraft.text.Text.literal(m));
                        } catch (Throwable ignored) {
                            // Diagnose
                        }
                    }
                }
            }
        }
    }

    public static void save() {
        Config.Data data = new Config.Data();
        data.favorites.addAll(FAVORITES);
        for (Module module : MODULES) {
            data.enabled.put(module.name, module.isEnabled());
            if (!module.settings().isEmpty()) {
                Map<String, String> values = new HashMap<>();
                for (Setting st : module.settings()) {
                    values.put(st.name, st.serialize());
                }
                data.settings.put(module.name, values);
            }
            if (module.hudPosOrNull() != null) {
                data.positions.put(module.name, module.hudPosOrNull());
            }
        }
        Config.save(data);
    }

    public static void shutdown() {
        for (Module module : MODULES) {
            module.shutdown();
        }
    }
}
