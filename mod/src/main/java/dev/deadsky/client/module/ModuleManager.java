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
                module.applyOnStart();
            }
        }
        for (Module module : MODULES) {
            if (module.isEnabled()) {
                module.tick(mc);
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
                module.renderHud(context, mc, module.hudX(mc, sw, sh), module.hudY(mc, sw, sh));
            }
        }
    }

    /** Zeichnet die 3D-Hilfen aller eingeschalteten Welt-Module. */
    public static void renderWorld(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) {
            return;
        }
        for (Module module : MODULES) {
            if (module.isEnabled() && module instanceof WorldRenderable w) {
                try {
                    w.renderWorld(ctx, mc);
                } catch (RuntimeException ignored) {
                    // eine kaputte Hilfe darf das Spiel nie blockieren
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
