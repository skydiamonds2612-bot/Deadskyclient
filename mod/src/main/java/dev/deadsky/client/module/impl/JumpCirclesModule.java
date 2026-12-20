package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import dev.deadsky.client.module.WorldRenderable;
import dev.deadsky.client.util.Mc;
import dev.deadsky.client.util.WorldDraw;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

/** Sprung-Kreise: beim Springen laeuft ein Ring vom Boden nach aussen, mit dem DeadSky-Krone-Logo in der Mitte. Rein optisch. */
public final class JumpCirclesModule extends Module implements WorldRenderable {
    private final Setting radius = num("Radius (Bloecke)", 3, 1, 8, 1);
    private final Setting duration = num("Dauer (ms)", 900, 300, 2500, 100);
    private final Setting rings = num("Ringe", 2, 1, 3, 1);
    private final Setting dots = num("Punkte pro Ring", 36, 16, 96, 4);
    private final Setting logo = bool("DeadSky-Logo zeigen", true);
    private final Setting col = colorSetting("Farbe", 0xFFA78BFA, true);

    private static final class Ring {
        final double x, y, z;
        final long t0;
        final float yaw;

        Ring(double x, double y, double z, long t0, float yaw) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.t0 = t0;
            this.yaw = yaw;
        }
    }

    private final List<Ring> list = new ArrayList<>();
    private boolean wasOnGround = true;
    private double gx, gy, gz;
    private float gyaw;
    private long lastSpawn;

    /** Krone als Linienzug (x nach rechts, z nach vorn), Einheit = Radius des Logos. */
    private static final double[][] CROWN = {{-1, -0.55}, {1, -0.55}, {1, 0.45}, {0.5, 0.0}, {0, 0.7}, {-0.5, 0.0}, {-1, 0.45}, {-1, -0.55}};

    public JumpCirclesModule() {
        super("Sprung-Kreise", "Beim Springen entsteht ein Ring auf dem Boden, der nach aussen wandert. Mit DeadSky-Logo in der Mitte. Rein optisch.", false);
        this.category = "Render";
    }

    @Override
    public void renderWorld(WorldRenderContext ctx, MinecraftClient mc) {
        if (!Mc.ready(mc)) {
            list.clear();
            return;
        }
        long now = System.currentTimeMillis();
        boolean ground = Mc.onGround(mc);
        if (ground) {
            // letzte Bodenposition merken: so sitzt der Ring auch auf Platten/Treppen exakt am Boden
            gx = Mc.x(mc);
            gy = Mc.y(mc);
            gz = Mc.z(mc);
            gyaw = Mc.yaw(mc);
        }
        if (wasOnGround && !ground && Mc.velY(mc) > 0.1 && now - lastSpawn > 300) {
            list.add(new Ring(gx, gy + 0.02, gz, now, gyaw));
            lastSpawn = now;
            if (list.size() > 6) {
                list.remove(0);
            }
        }
        wasOnGround = ground;
        long dur = (long) duration.num();
        list.removeIf(r -> now - r.t0 > dur);
        int c = col.color();
        float[] rgb = WorldDraw.rgb(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f);
        boolean chroma = col.chroma();
        int n = (int) dots.num();
        int nr = (int) rings.num();
        for (Ring r : list) {
            double p = (now - r.t0) / (double) dur;
            double ease = 1 - (1 - p) * (1 - p);
            for (int k = 0; k < nr; k++) {
                double rad = radius.num() * ease * (1.0 - 0.28 * k);
                if (rad < 0.15) {
                    continue;
                }
                double sz = 0.045;
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n;
                    double px = r.x + Math.cos(a) * rad, pz = r.z + Math.sin(a) * rad;
                    // Regenbogen: der Farbton laeuft einmal um den Ring herum
                    float[] dc = chroma ? dev.deadsky.client.util.Rainbow.floats((float) (i / (double) n + k * 0.15 + p * 0.5)) : rgb;
                    WorldDraw.box(ctx, px - sz, r.y, pz - sz, px + sz, r.y + sz * 2, pz + sz, dc);
                }
            }
            if (logo.bool()) {
                double scale = 0.45 * Math.min(1.0, p * 5) * (1 - Math.max(0, (p - 0.75) * 4));
                double yawR = Math.toRadians(-r.yaw + 180);
                double cs = Math.cos(yawR), sn = Math.sin(yawR);
                for (int s = 0; s + 1 < CROWN.length; s++) {
                    double ax = CROWN[s][0], az = CROWN[s][1], bx = CROWN[s + 1][0], bz = CROWN[s + 1][1];
                    int steps = Math.max(2, (int) (Math.hypot(bx - ax, bz - az) / 0.18));
                    for (int j = 0; j <= steps; j++) {
                        double u = j / (double) steps;
                        double lx = (ax + (bx - ax) * u) * scale * 2, lz = (az + (bz - az) * u) * scale * 2;
                        double wx = r.x + lx * cs - lz * sn, wz = r.z + lx * sn + lz * cs;
                        double sz = 0.035;
                        WorldDraw.box(ctx, wx - sz, r.y, wz - sz, wx + sz, r.y + sz * 2, wz + sz, rgb);
                    }
                }
            }
        }
    }
}
