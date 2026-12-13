package dev.deadsky.client.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.deadsky.client.module.Module;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class ToggleSprintModule extends Module {
    private boolean forced;

    public ToggleSprintModule() {
        super("Auto-Sprint", "Du sprintest automatisch, sobald du vorwaerts laeufst.", true);
    }

    @Override
    public void tick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        KeyMapping sprint = mc.options.keySprint;
        if (mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown()) {
            sprint.setDown(true);
            forced = true;
        } else if (forced) {
            release(mc);
        }
    }

    @Override
    protected void onDisable() {
        if (forced) {
            release(Minecraft.getInstance());
        }
    }

    /** Setzt die Sprint-Taste auf den Zustand der echten Taste zurueck. */
    private void release(Minecraft mc) {
        forced = false;
        KeyMapping sprint = mc.options.keySprint;
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(sprint);
        boolean physical = key.getType() == InputConstants.Type.KEYSYM
                && dev.deadsky.client.gfx.KeyCompat.isDown(mc, key.getValue());
        sprint.setDown(physical);
    }
}
