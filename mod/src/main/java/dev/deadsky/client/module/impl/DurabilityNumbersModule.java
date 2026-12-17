package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;

/** Zeigt an beschaedigten Items die Haltbarkeit als Zahl. Nur ab 1.20 (Yarn-Versionen). */
public final class DurabilityNumbersModule extends Module {
    public static DurabilityNumbersModule INSTANCE;
    private final Setting fmt = mode("Anzeige", "Prozent", "Prozent", "Restwert");

    public DurabilityNumbersModule() {
        super("Haltbarkeits-Zahlen", "Zeigt an Werkzeug und Ruestung im Inventar und in der Hotbar die Haltbarkeit als Zahl (ab 1.20, nicht in 26.x).", false);
        this.category = "Inventar";
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static String text(int left, int max) {
        if (INSTANCE.fmt.modeIndex() == 1) {
            return String.valueOf(left);
        }
        return Math.max(0, Math.round(left * 100f / Math.max(1, max))) + "%";
    }

    public static int color(int left, int max) {
        float f = left / (float) Math.max(1, max);
        return f > 0.5f ? 0xFF55FF55 : f > 0.2f ? 0xFFFFFF55 : 0xFFFF5555;
    }
}
