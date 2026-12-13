package dev.deadsky.client.gfx;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Tasten-Hilfen fuer Minecraft 1.21.11 (Tasten-Kategorien sind jetzt Objekte). */
public final class KeyCompat {
    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of("deadsky", "main"));

    private KeyCompat() {
    }

    public static KeyBinding bind(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, InputUtil.Type.KEYSYM, code, CATEGORY));
    }

    public static boolean isDown(MinecraftClient mc, int code) {
        return InputUtil.isKeyPressed(mc.getWindow(), code);
    }

    public static boolean shift() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return isDown(mc, GLFW.GLFW_KEY_LEFT_SHIFT) || isDown(mc, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }
}
