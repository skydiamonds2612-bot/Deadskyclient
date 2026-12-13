package dev.deadsky.client.module.impl;

import dev.deadsky.client.DeadSkyClient;
import dev.deadsky.client.module.Module;
import net.minecraft.client.Minecraft;

public class ZoomModule extends Module {
    private static final int ZOOM_FOV = 30;

    private boolean zooming;
    private int oldFov;
    private double oldSensitivity;

    public ZoomModule() {
        super("Zoom", "Taste C halten zum Heranzoomen (Taste im Menue der Steuerung aenderbar).", true);
    }

    @Override
    public void tick(Minecraft mc) {
        boolean down = DeadSkyClient.zoomKey != null && DeadSkyClient.zoomKey.isDown();
        if (down && !zooming) {
            zooming = true;
            oldFov = mc.options.fov().get();
            oldSensitivity = mc.options.sensitivity().get();
            mc.options.fov().set(ZOOM_FOV);
            mc.options.sensitivity().set(oldSensitivity * 0.4);
        } else if (!down && zooming) {
            restore(mc);
        }
    }

    @Override
    protected void onDisable() {
        if (zooming) {
            restore(Minecraft.getInstance());
        }
    }

    private void restore(Minecraft mc) {
        zooming = false;
        mc.options.fov().set(oldFov);
        mc.options.sensitivity().set(oldSensitivity);
    }
}
