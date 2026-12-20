package dev.deadsky.client.module.impl;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import dev.deadsky.client.util.Mc;
import net.minecraft.client.MinecraftClient;

/** Speed-Vision: beim schnellen Drehen der Kamera blendet sich ein Gitternetz ein, das mit der Welt mitwandert. Rein optisch. */
public final class SpeedVisionModule extends Module {
    private final Setting spacing = num("Maschenweite", 36, 16, 96, 2);
    private final Setting strength = num("Staerke %", 70, 10, 100, 5);
    private final Setting threshold = num("Ab Drehtempo", 4, 1, 30, 1);
    private final Setting fade = num("Ausblenden (ms)", 350, 100, 1500, 50);
    private final Setting color = colorSetting("Farbe", 0xFF8B5CF6, true);

    private float lastYaw, lastPitch;
    private boolean init;
    private double wx, wy;      // wandernde Gitterverschiebung
    private float level;        // aktuelle Sichtbarkeit 0..1
    private long lastTime;

    public SpeedVisionModule() {
        super("Speed-Vision", "Beim schnellen Drehen der Kamera erscheint ein Gitternetz ueber dem Bild, das mit der Bewegung mitwandert. Rein optisch.", false);
        this.category = "Render";
        this.beta();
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
        if (!Mc.ready(mc)) {
            init = false;
            return;
        }
        long now = System.currentTimeMillis();
        float yaw = Mc.yaw(mc), pitch = Mc.pitch(mc);
        if (!init) {
            lastYaw = yaw;
            lastPitch = pitch;
            lastTime = now;
            init = true;
            return;
        }
        float dy = yaw - lastYaw;
        while (dy > 180f) {
            dy -= 360f;
        }
        while (dy < -180f) {
            dy += 360f;
        }
        float dp = pitch - lastPitch;
        lastYaw = yaw;
        lastPitch = pitch;
        float dt = Math.max(1, now - lastTime);
        lastTime = now;
        double ppd = g.scaledWidth() / 90.0;   // Pixel pro Grad: ungefaehr so wie die Welt wandert
        wx -= dy * ppd;
        wy -= dp * ppd;
        float speed = (float) Math.hypot(dy, dp);                       // Grad pro Frame
        float want = Math.min(1f, speed / (float) threshold.num());
        if (want > level) {
            level = want;
        } else {
            level = Math.max(0f, level - dt / (float) fade.num());
        }
        if (level <= 0.01f) {
            return;
        }
        int sp = (int) spacing.num();
        int w = g.scaledWidth(), h = g.scaledHeight();
        int al = Math.min(255, (int) (255 * level * strength.num() / 100.0 * 0.55));
        int rgb = color.color() & 0x00FFFFFF;
        int ox = (int) Math.floorMod(Math.round(wx), (long) sp);
        int oy = (int) Math.floorMod(Math.round(wy), (long) sp);
        int c = (al << 24) | rgb;
        int cs = ((al / 3) << 24) | rgb;
        for (int px = ox - sp; px < w; px += sp) {
            g.fill(px, 0, px + 1, h, c);
            g.fill(px + 1, 0, px + 2, h, cs);
        }
        for (int py = oy - sp; py < h; py += sp) {
            g.fill(0, py, w, py + 1, c);
            g.fill(0, py + 1, w, py + 2, cs);
        }
    }
}
