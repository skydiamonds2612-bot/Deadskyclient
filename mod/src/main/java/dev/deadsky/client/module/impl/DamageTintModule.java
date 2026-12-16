package dev.deadsky.client.module.impl;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import net.minecraft.client.MinecraftClient;

/** Roter Bildschirmrand bei wenig Leben (rein optisch, nur die eigenen Herzen). */
public final class DamageTintModule extends Module {
    private final Setting hearts = num("Ab Herzen", 4, 1, 10, 1);
    private final Setting strength = num("Staerke %", 60, 10, 100, 5);
    private final Setting color = colorSetting("Farbe", 0xFFE01818);

    public DamageTintModule() {
        super("Damage-Tint", "Faerbt den Bildschirmrand rot, wenn deine Herzen unter den Schwellenwert fallen.", false);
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
        if (mc.player == null) {
            return;
        }
        float hp = mc.player.getHealth();
        float limit = hearts.intValue() * 2f;
        if (hp <= 0f || hp > limit) {
            return;
        }
        float need = 1f - hp / limit;
        float pulse = 0.75f + 0.25f * (float) Math.sin(System.currentTimeMillis() / 250.0);
        float a = (float) (strength.num() / 100.0) * (0.35f + 0.65f * need) * pulse;
        int rgb = color.color() & 0x00FFFFFF;
        int w = g.scaledWidth();
        int h = g.scaledHeight();
        int rings = 14;
        int step = Math.max(2, Math.min(w, h) / 40);
        for (int i = 0; i < rings; i++) {
            float f = 1f - i / (float) rings;
            int al = Math.min(255, (int) (255 * a * f * f * 0.5f));
            if (al <= 0) {
                continue;
            }
            int c = (al << 24) | rgb;
            int o = i * step;
            g.fill(o, o, w - o, o + step, c);
            g.fill(o, h - o - step, w - o, h - o, c);
            g.fill(o, o + step, o + step, h - o - step, c);
            g.fill(w - o - step, o + step, w - o, h - o - step, c);
        }
    }
}
