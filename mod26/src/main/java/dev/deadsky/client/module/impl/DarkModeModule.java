package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;

/** Dunkle Menues: legt ueber Hauptmenue, Optionen, Inventar usw. eine dunkle Schicht. */
public class DarkModeModule extends Module {
    public static boolean active;
    private static Setting strengthSetting;

    public DarkModeModule() {
        super("Darkmode", "Macht Menüs und Oberflächen dunkel (Hauptmenü, Optionen, Inventar, Pausemenü).", true);
        strengthSetting = num("Stärke %", 35, 10, 80, 5);
    }

    /** Deckkraft der dunklen Schicht, 0 bis 255. */
    public static int alpha() {
        double pct = strengthSetting == null ? 35 : strengthSetting.num();
        return (int) Math.round(Math.max(0, Math.min(100, pct)) * 2.55);
    }

    @Override
    protected void onEnable() {
        active = true;
    }

    @Override
    protected void onDisable() {
        active = false;
    }
}
