package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.GameMode;

/** Tageszeit und Wetter nur fuer dich (rein optisch, der Server und die Spielregeln bleiben unveraendert). */
public final class ClientWorldModule extends Module {
    public static ClientWorldModule INSTANCE;
    private final Setting time = mode("Tageszeit", "Tag", "Tag", "Sonnenaufgang", "Sonnenuntergang", "Nacht");
    private final Setting noRain = bool("Regen ausblenden", true);

    public ClientWorldModule() {
        super("Zeit und Wetter", "Aendert Tageszeit und Wetter nur optisch, und nur in einer eigenen Survival-Welt (nie auf Servern).", false);
        this.category = "Render";
        INSTANCE = this;
    }

    /** Nur im Render-Thread und nur in einer eigenen Einzelspieler-Welt im Survival-Modus, nie auf Servern. */
    private static boolean allowed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.isOnThread() && mc.isInSingleplayer() && mc.interactionManager != null
                && mc.interactionManager.getCurrentGameMode() == GameMode.SURVIVAL;
    }

    /** Ersetzt die Zeit, die fuers Zeichnen des Himmels benutzt wird (nur im Render-Thread). */
    public static long timeOverride(long real) {
        ClientWorldModule m = INSTANCE;
        if (m == null || !m.isEnabled() || !allowed()) {
            return real;
        }
        switch (m.time.modeIndex()) {
            case 1:
                return 23000L;
            case 2:
                return 12500L;
            case 3:
                return 18000L;
            default:
                return 6000L;
        }
    }

    public static boolean hideRain(Object world) {
        ClientWorldModule m = INSTANCE;
        return m != null && m.isEnabled() && m.noRain.bool() && allowed()
                && world == MinecraftClient.getInstance().world;
    }
}
