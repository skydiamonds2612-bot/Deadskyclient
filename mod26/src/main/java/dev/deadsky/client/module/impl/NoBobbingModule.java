package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import net.minecraft.client.Minecraft;

public class NoBobbingModule extends Module {
    private boolean changed;
    private boolean old = true;

    public NoBobbingModule() {
        super("Kein View-Bobbing", "Die Kamera wackelt beim Laufen nicht mehr.", false);
    }

    @Override
    protected void onEnable() {
        var option = Minecraft.getInstance().options.bobView();
        if (!changed) {
            old = option.get();
            changed = true;
        }
        option.set(false);
    }

    @Override
    protected void onDisable() {
        if (changed) {
            changed = false;
            Minecraft.getInstance().options.bobView().set(old);
        }
    }
}
