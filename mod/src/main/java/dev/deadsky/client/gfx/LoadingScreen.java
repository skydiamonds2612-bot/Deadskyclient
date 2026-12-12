package dev.deadsky.client.gfx;

import dev.deadsky.client.util.Rainbow;
import net.minecraft.client.MinecraftClient;

/** Gemeinsame Zeichenlogik des DeadSky-Ladebildschirms. */
public final class LoadingScreen {
    private static long start = 0L;

    private LoadingScreen() {
    }

    private static boolean broken = false;

    /** Sicher: bei jedem Fehler wird der eigene Ladebildschirm abgeschaltet, nie das Spiel blockiert. */
    public static void draw(Gfx g) {
        if (broken) {
            return;
        }
        try {
            if (start != 0L && System.currentTimeMillis() - start > 90_000L) {
                broken = true;
                return;
            }
            paint(g);
        } catch (Throwable t) {
            broken = true;
        }
    }

    private static void paint(Gfx g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (start == 0L) {
            start = System.currentTimeMillis();
        }
        int w = g.scaledWidth(), h = g.scaledHeight();
        long t = System.currentTimeMillis() - start;
        // Sanfte Anzeige aus der Zeit (kein Zugriff auf interne Felder noetig).
        float p = Math.min(0.95f, 1f - (float) Math.exp(-t / 2500.0));
        g.fill(0, 0, w, h, 0xFF0B0820);
        g.push();
        try {
            g.translate(w / 2f, h / 2f - 30f);
            g.scale(3f, 3f);
            g.drawCenteredTextWithShadow(mc.textRenderer, "DeadSky Client", 0, 0, 0xFF000000 | Rainbow.rgb(0f));
        } finally {
            g.pop();
        }
        g.drawCenteredTextWithShadow(mc.textRenderer, "Wird geladen ...", w / 2, h / 2 + 4, 0xFF8A86B0);
        int bw = Math.min(260, w - 40), bx = (w - bw) / 2, by = h / 2 + 24;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 9, 0xFF3A3560);
        g.fill(bx, by, bx + bw, by + 8, 0xFF181332);
        int fw = (int) (bw * p);
        for (int i = 0; i < fw; i++) {
            g.fill(bx + i, by, bx + i + 1, by + 8, 0xFF000000 | Rainbow.hsv(i / (float) bw * 0.6f));
        }
    }
}
