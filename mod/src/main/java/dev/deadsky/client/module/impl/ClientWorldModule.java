package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import net.minecraft.client.MinecraftClient;

/** Tageszeit und Wetter nur fuer dich (rein optisch, der Server und die Spielregeln bleiben unveraendert). */
public final class ClientWorldModule extends Module {
    public static ClientWorldModule INSTANCE;
    private final Setting time = mode("Tageszeit", "Tag", "Tag", "Sonnenaufgang", "Sonnenuntergang", "Nacht");
    private final Setting noRain = bool("Regen ausblenden", true);

    public ClientWorldModule() {
        super("Zeit und Wetter", "Aendert Tageszeit und Wetter nur optisch fuer dich.", false);
        this.category = "Render";
        INSTANCE = this;
    }

    private static boolean renderThread() {
        return MinecraftClient.getInstance().isOnThread();
    }

    /** Ersetzt die Zeit, die fuers Zeichnen des Himmels benutzt wird (nur im Render-Thread). */
    public static long timeOverride(long real) {
        ClientWorldModule m = INSTANCE;
        if (m == null || !m.isEnabled() || !renderThread()) {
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
        return m != null && m.isEnabled() && m.noRain.bool() && renderThread()
                && world == MinecraftClient.getInstance().world;
    }
}
