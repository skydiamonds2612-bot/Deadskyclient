package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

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
    public void tick(Minecraft mc) {
        if (mc.player == null || mc.screen != null) {
            return;
        }
        KeyMapping k = mc.options.keyShift;
        boolean physical = dev.deadsky.client.gfx.KeyCompat.isDown(mc, net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(k).getValue());
        if (physical && !wasDown) {
            on = !on;
        }
        wasDown = physical;
        if (on) {
            k.setDown(true);
            forced = true;
        } else if (forced) {
            forced = false;
            k.setDown(physical);
        }
    }

    @Override
    protected void onDisable() {
        on = false;
    }
}
