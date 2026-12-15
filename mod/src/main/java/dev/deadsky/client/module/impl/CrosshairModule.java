package dev.deadsky.client.module.impl;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import net.minecraft.client.MinecraftClient;

/** Zusaetzliches, frei einstellbares Fadenkreuz (Punkt oder vier Striche). Das normale Fadenkreuz bleibt unveraendert. */
public final class CrosshairModule extends Module {
    private final Setting style = mode("Stil", "Punkt", "Punkt", "Vier Striche");
    private final Setting size = num("Groesse", 3, 1, 12, 1);
    private final Setting gap = num("Abstand", 6, 2, 16, 1);
    private final Setting color = mode("Farbe", "Weiss", "Weiss", "Gruen", "Cyan", "Rot", "Gelb");

    public CrosshairModule() {
        super("Fadenkreuz+", "Zusaetzlicher Punkt oder Striche in der Bildschirmmitte.", false);
        this.category = "Render";
    }

    @Override
    public boolean isHud() {
        return true;
    }

    @Override
    public int hudWidth(MinecraftClient mc) {
        return 1;
    }

    @Override
    public int hudHeight(MinecraftClient mc) {
        return 1;
    }

    private int argb() {
        switch (color.modeName()) {
            case "Gruen":
                return 0xFF55FF55;
            case "Cyan":
                return 0xFF55FFFF;
            case "Rot":
                return 0xFFFF5555;
            case "Gelb":
                return 0xFFFFFF55;
            default:
                return 0xFFFFFFFF;
        }
    }

    @Override
    public void renderHud(Gfx g, MinecraftClient mc, int x, int y) {
        int cx = g.scaledWidth() / 2;
        int cy = g.scaledHeight() / 2;
        int c = argb();
        int s = size.intValue();
        if (style.modeIndex() == 0) {
            g.fill(cx - 1, cy - 1, cx + 1, cy + 1, c);
            return;
        }
        int gp = gap.intValue();
        g.fill(cx - 1, cy - gp - s, cx + 1, cy - gp, c);
        g.fill(cx - 1, cy + gp, cx + 1, cy + gp + s, c);
        g.fill(cx - gp - s, cy - 1, cx - gp, cy + 1, c);
        g.fill(cx + gp, cy - 1, cx + gp + s, cy + 1, c);
    }
}
