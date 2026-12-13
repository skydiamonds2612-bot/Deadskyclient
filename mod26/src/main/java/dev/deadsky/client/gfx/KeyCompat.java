package dev.deadsky.client.gfx;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Tasten-Hilfen fuer Minecraft 1.21.11 (Tasten-Kategorien sind jetzt Objekte). */
public final class KeyCompat {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("deadsky", "main"));

    private KeyCompat() {
    }

    public static KeyMapping bind(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, InputConstants.Type.KEYSYM, code, CATEGORY));
    }

    public static boolean isDown(Minecraft mc, int code) {
        return InputConstants.isKeyDown(mc.getWindow(), code);
    }

    public static boolean shift() {
        Minecraft mc = Minecraft.getInstance();
        return isDown(mc, GLFW.GLFW_KEY_LEFT_SHIFT) || isDown(mc, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }
}
