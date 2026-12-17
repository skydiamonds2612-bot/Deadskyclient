package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;

/** Snap-Look: Taste halten = kurz in die Front- oder Rueckansicht (F5), loslassen = zurueck. Erlaubt auf allen Servern. */
public class SnapLookModule extends Module {
    private final Setting view = mode("Ansicht", "Front", "Front", "Rueck");
    private KeyBinding key;
    private boolean active;
    private Perspective before;

    public SnapLookModule() {
        super("Snap-Look", "Taste V halten: kurz in die Front- oder Rueckansicht, loslassen: zurueck in die Ego-Ansicht.", false);
        this.category = "Kamera";
        key = dev.deadsky.client.gfx.KeyCompat.bind("key.deadsky.snaplook", GLFW.GLFW_KEY_V);
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null) {
            return;
        }
        boolean down = key.isPressed() && mc.currentScreen == null;
        if (down && !active) {
            active = true;
            before = mc.options.getPerspective();
            mc.options.setPerspective(view.modeIndex() == 0 ? Perspective.THIRD_PERSON_FRONT : Perspective.THIRD_PERSON_BACK);
        } else if (!down && active) {
            active = false;
            mc.options.setPerspective(before == null ? Perspective.FIRST_PERSON : before);
        }
    }
}
