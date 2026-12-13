package dev.deadsky.client.gfx;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Tasten-Hilfen, die sich je Minecraft-Version unterscheiden. */
public final class KeyCompat {
    private KeyCompat() {
    }

    public static KeyBinding bind(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, InputUtil.Type.KEYSYM, code, "category.deadsky"));
    }

    public static boolean isDown(MinecraftClient mc, int code) {
        return InputUtil.isKeyPressed(mc.getWindow().getHandle(), code);
    }

    public static boolean shift() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return isDown(mc, GLFW.GLFW_KEY_LEFT_SHIFT) || isDown(mc, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }
}
