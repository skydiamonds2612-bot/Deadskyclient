package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;

/** Toggle-Sneak: Ducken-Taste einmal druecken = dauerhaft ducken, nochmal = aufstehen. */
public class ToggleSneakModule extends Module {
    private boolean on;
    private boolean wasDown;
    private boolean forced;

    public ToggleSneakModule() {
        super("Toggle-Sneak", "Ducken-Taste einmal druecken schaltet Ducken ein oder aus, statt sie zu halten.", false);
        this.category = "Bewegung";
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null || mc.currentScreen != null) {
            return;
        }
        KeyBinding k = mc.options.sneakKey;
        boolean physical = dev.deadsky.client.gfx.KeyCompat.isDown(mc, net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(k).getCode());
        if (physical && !wasDown) {
            on = !on;
        }
        wasDown = physical;
        if (on) {
            k.setPressed(true);
            forced = true;
        } else if (forced) {
            forced = false;
            k.setPressed(physical);
        }
    }

    @Override
    protected void onDisable() {
        on = false;
    }
}
