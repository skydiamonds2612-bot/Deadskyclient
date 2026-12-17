package dev.deadsky.client.module.impl;

import dev.deadsky.client.DeadSkyClient;
import dev.deadsky.client.module.Module;
import net.minecraft.client.MinecraftClient;

public class ZoomModule extends Module {
    private static final int ZOOM_FOV = 30;

    private static boolean zoomingNow;
    private static double zoomFov = ZOOM_FOV;
    private boolean zooming;
    private int oldFov;
    private double oldSensitivity;

    public ZoomModule() {
        super("Zoom", "Taste C halten zum Heranzoomen (Taste im Menue der Steuerung aenderbar).", true);
    }

    @Override
    public void tick(MinecraftClient mc) {
        boolean down = DeadSkyClient.zoomKey != null && DeadSkyClient.zoomKey.isPressed();
        if (down && !zooming) {
            zooming = true;
            zoomingNow = true;
            oldFov = mc.options.getFov().getValue();
            oldSensitivity = mc.options.getMouseSensitivity().getValue();
            mc.options.getFov().setValue((int) zoomFov);
            mc.options.getMouseSensitivity().setValue(oldSensitivity * 0.4);
        } else if (down && zooming) {
            mc.options.getFov().setValue((int) zoomFov);
        } else if (!down && zooming) {
            restore(mc);
        }
    }

    /** Mausrad waehrend des Zoomens: Stufen zwischen 5 und 70 Grad. true = Scroll verbraucht. */
    public static boolean onScroll(double dy) {
        if (!zoomingNow || dy == 0) {
            return false;
        }
        zoomFov = Math.max(5, Math.min(70, zoomFov - Math.signum(dy) * 4));
        return true;
    }

    @Override
    protected void onDisable() {
        if (zooming) {
            restore(MinecraftClient.getInstance());
        }
    }

    private void restore(MinecraftClient mc) {
        zooming = false;
        zoomingNow = false;
        mc.options.getFov().setValue(oldFov);
        mc.options.getMouseSensitivity().setValue(oldSensitivity);
    }
}
