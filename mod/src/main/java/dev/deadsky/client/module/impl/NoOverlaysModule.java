package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;

/** Kein-Kuerbis-Overlay: blendet das Kuerbis-Bild aus, wenn du einen Kuerbis auf dem Kopf traegst. */
public final class NoOverlaysModule extends Module {
    public static NoOverlaysModule INSTANCE;

    public NoOverlaysModule() {
        super("Kein-Kuerbis-Overlay", "Blendet das dunkle Kuerbis-Bild vor deinem Gesicht aus (nicht in 26.x).", false);
        this.category = "Render";
        INSTANCE = this;
    }

    public static boolean hidePumpkin(String path) {
        return INSTANCE != null && INSTANCE.isEnabled() && path != null && path.contains("pumpkinblur");
    }
}
