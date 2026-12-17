package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Snap-Look: Taste halten = kurz in die Front- oder Rueckansicht (F5), loslassen = zurueck. Erlaubt auf allen Servern. */
public class SnapLookModule extends Module {
    private final Setting view = mode("Ansicht", "Front", "Front", "Rueck");
    private KeyMapping key;
    private boolean active;
    private CameraType before;

    public SnapLookModule() {
        super("Snap-Look", "Taste V halten: kurz in die Front- oder Rueckansicht, loslassen: zurueck in die Ego-Ansicht.", false);
        this.category = "Kamera";
        key = dev.deadsky.client.gfx.KeyCompat.bind("key.deadsky.snaplook", GLFW.GLFW_KEY_V);
    }

    @Override
    public void tick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        boolean down = key.isDown() && mc.screen == null;
        if (down && !active) {
            active = true;
            before = mc.options.getCameraType();
            mc.options.setCameraType(view.modeIndex() == 0 ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
        } else if (!down && active) {
            active = false;
            mc.options.setCameraType(before == null ? CameraType.FIRST_PERSON : before);
        }
    }
}
