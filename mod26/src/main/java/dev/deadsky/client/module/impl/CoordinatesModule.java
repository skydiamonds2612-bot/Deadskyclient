package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.TextHudModule;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;

public class CoordinatesModule extends TextHudModule {
    public CoordinatesModule() {
        super("Koordinaten", "Zeigt Position und Blickrichtung.", true, 16);
    }

    @Override
    protected void lines(Minecraft mc, List<String> out, boolean preview) {
        if (preview || mc.player == null) {
            out.add("XYZ: 0 / 64 / 0");
            out.add("Blick: North");
            return;
        }
        out.add(String.format(Locale.ROOT, "XYZ: %d / %d / %d",
                mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()));
        String facing = mc.player.getDirection().getSerializedName();
        out.add("Blick: " + facing.substring(0, 1).toUpperCase(Locale.ROOT) + facing.substring(1));
    }
}
