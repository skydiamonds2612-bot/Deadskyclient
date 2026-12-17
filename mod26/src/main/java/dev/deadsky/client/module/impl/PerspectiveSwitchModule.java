package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Perspektiven-Umschalter: eine Taste wechselt zwischen Ego-, Rueck- und Frontansicht. */
public class PerspectiveSwitchModule extends Module {
    private KeyMapping key;

    public PerspectiveSwitchModule() {
        super("Perspektiven-Taste", "Taste B: wechselt zwischen Ego-Ansicht, Ansicht von hinten und von vorn.", false);
        this.category = "Kamera";
        key = dev.deadsky.client.gfx.KeyCompat.bind("key.deadsky.perspective", GLFW.GLFW_KEY_B);
    }

    @Override
    public void tick(Minecraft mc) {
        while (key.consumeClick()) {
            if (mc.player == null || mc.screen != null) {
                continue;
            }
            CameraType cur = mc.options.getCameraType();
            CameraType next = cur == CameraType.FIRST_PERSON ? CameraType.THIRD_PERSON_BACK : cur == CameraType.THIRD_PERSON_BACK ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON;
            mc.options.setCameraType(next);
        }
    }
}
