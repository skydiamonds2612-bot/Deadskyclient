package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;

/** Perspektiven-Umschalter: eine Taste wechselt zwischen Ego-, Rueck- und Frontansicht. */
public class PerspectiveSwitchModule extends Module {
    private KeyBinding key;

    public PerspectiveSwitchModule() {
        super("Perspektiven-Taste", "Taste B: wechselt zwischen Ego-Ansicht, Ansicht von hinten und von vorn.", false);
        this.category = "Kamera";
        key = dev.deadsky.client.gfx.KeyCompat.bind("key.deadsky.perspective", GLFW.GLFW_KEY_B);
    }

    @Override
    public void tick(MinecraftClient mc) {
        while (key.wasPressed()) {
            if (mc.player == null || mc.currentScreen != null) {
                continue;
            }
            Perspective cur = mc.options.getPerspective();
            Perspective next = cur == Perspective.FIRST_PERSON ? Perspective.THIRD_PERSON_BACK : cur == Perspective.THIRD_PERSON_BACK ? Perspective.THIRD_PERSON_FRONT : Perspective.FIRST_PERSON;
            mc.options.setPerspective(next);
        }
    }
}
