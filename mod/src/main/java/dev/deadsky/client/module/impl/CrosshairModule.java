package dev.deadsky.client.module.impl;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import net.minecraft.client.MinecraftClient;

/** Zusaetzliches, frei einstellbares Fadenkreuz (Punkt oder vier Striche). Das normale Fadenkreuz bleibt unveraendert. */
public final class CrosshairModule extends Module {
    private final Setting style = mode("Stil", "Punkt", "Punkt", "Vier Striche", "Kreis", "Kreuz mit Punkt", "PvP-V", "Pfeil", "Quadrat");
    private final Setting size = num("Groesse", 3, 1, 12, 1);
    private final Setting gap = num("Abstand", 6, 2, 16, 1);
    private final Setting color = colorSetting("Farbe", 0xFFFFFFFF);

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

    @Override
    public void renderHud(Gfx g, MinecraftClient mc, int x, int y) {
        int cx = g.scaledWidth() / 2;
        int cy = g.scaledHeight() / 2;
        int c = color.color();
        int s = size.intValue();
        if (style.modeIndex() == 0) {
            g.fill(cx - 1, cy - 1, cx + 1, cy + 1, c);
            return;
        }
        int sty = style.modeIndex();
        if (sty >= 2) {
            int r = Math.max(2, s + 2);
            switch (sty) {
                case 2: // Kreis
                    for (int yy = -r; yy <= r; yy++) {
                        int xx = (int) Math.round(Math.sqrt(Math.max(0, r * r - yy * yy)));
                        g.fill(cx - xx - 1, cy + yy, cx - xx + 1, cy + yy + 1, c);
                        g.fill(cx + xx - 1, cy + yy, cx + xx + 1, cy + yy + 1, c);
                    }
                    for (int xx = -r; xx <= r; xx++) {
                        int yy = (int) Math.round(Math.sqrt(Math.max(0, r * r - xx * xx)));
                        g.fill(cx + xx, cy - yy - 1, cx + xx + 1, cy - yy + 1, c);
                        g.fill(cx + xx, cy + yy - 1, cx + xx + 1, cy + yy + 1, c);
                    }
                    return;
                case 3: // Kreuz mit Punkt
                    g.fill(cx - 1, cy - 1, cx + 1, cy + 1, c);
                    g.fill(cx - 1, cy - r - 3, cx + 1, cy - 3, c);
                    g.fill(cx - 1, cy + 3, cx + 1, cy + r + 3, c);
                    g.fill(cx - r - 3, cy - 1, cx - 3, cy + 1, c);
                    g.fill(cx + 3, cy - 1, cx + r + 3, cy + 1, c);
                    return;
                case 4: // PvP-V: zwei schraege Striche, die nach unten zusammenlaufen
                    for (int i = 0; i <= r + 2; i++) {
                        g.fill(cx - r - 2 + i, cy - r + i - 1, cx - r - 1 + i, cy - r + i + 1, c);
                        g.fill(cx + r + 1 - i, cy - r + i - 1, cx + r + 2 - i, cy - r + i + 1, c);
                    }
                    return;
                case 5: // Pfeil nach oben
                    for (int i = 0; i <= r; i++) {
                        g.fill(cx - i - 1, cy - r + i - 1, cx - i, cy - r + i, c);
                        g.fill(cx + i, cy - r + i - 1, cx + i + 1, cy - r + i, c);
                    }
                    g.fill(cx - 1, cy - r, cx + 1, cy + r, c);
                    return;
                default: // Quadrat
                    g.fill(cx - r, cy - r, cx + r + 1, cy - r + 1, c);
                    g.fill(cx - r, cy + r, cx + r + 1, cy + r + 1, c);
                    g.fill(cx - r, cy - r, cx - r + 1, cy + r + 1, c);
                    g.fill(cx + r, cy - r, cx + r + 1, cy + r + 1, c);
                    return;
            }
        }
        int gp = gap.intValue();
        g.fill(cx - 1, cy - gp - s, cx + 1, cy - gp, c);
        g.fill(cx - 1, cy + gp, cx + 1, cy + gp + s, c);
        g.fill(cx - gp - s, cy - 1, cx - gp, cy + 1, c);
        g.fill(cx + gp, cy - 1, cx + gp + s, cy + 1, c);
    }
}
