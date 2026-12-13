package dev.deadsky.client.gfx;

import dev.deadsky.client.util.Rainbow;

/**
 * Gemeinsame Zeichenlogik des DeadSky-Ladebildschirms.
 * Zeichnet NUR Flaechen (fill) mit eigener Pixelschrift: waehrend des Ladens sind Schrift und
 * Text-Shader von Minecraft noch nicht geladen, Text wuerde das Rendern stoeren (schwarzer Bildschirm).
 */
public final class LoadingScreen {
    private static long start = 0L;
    private static boolean broken = false;

    private static final String TITLE = "DEADSKY CLIENT";
    private static final String[] CHARS = {"D", "E", "A", "S", "K", "Y", "C", "L", "I", "N", "T"};
    private static final String[][] GLYPHS = {
        {"11110", "10001", "10001", "10001", "10001", "10001", "11110"},
        {"11111", "10000", "10000", "11110", "10000", "10000", "11111"},
        {"01110", "10001", "10001", "11111", "10001", "10001", "10001"},
        {"01111", "10000", "10000", "01110", "00001", "00001", "11110"},
        {"10001", "10010", "10100", "11000", "10100", "10010", "10001"},
        {"10001", "10001", "01010", "00100", "00100", "00100", "00100"},
        {"01110", "10001", "10000", "10000", "10000", "10001", "01110"},
        {"10000", "10000", "10000", "10000", "10000", "10000", "11111"},
        {"11111", "00100", "00100", "00100", "00100", "00100", "11111"},
        {"10001", "11001", "10101", "10101", "10011", "10001", "10001"},
        {"11111", "00100", "00100", "00100", "00100", "00100", "00100"},
    };

    private LoadingScreen() {
    }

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
        if (start == 0L) {
            start = System.currentTimeMillis();
        }
        int w = g.scaledWidth(), h = g.scaledHeight();
        long t = System.currentTimeMillis() - start;
        float p = Math.min(0.95f, 1f - (float) Math.exp(-t / 2500.0));
        g.fill(0, 0, w, h, 0xFF0B0820);

        int px = Math.max(1, Math.min(4, (w - 40) / (TITLE.length() * 6)));
        int total = TITLE.length() * 6 * px - px;
        int x0 = (w - total) / 2;
        int y0 = h / 2 - 7 * px - 16;
        for (int i = 0; i < TITLE.length(); i++) {
            int idx = CHARS.length;
            for (int c = 0; c < CHARS.length; c++) {
                if (CHARS[c].charAt(0) == TITLE.charAt(i)) {
                    idx = c;
                    break;
                }
            }
            if (idx == CHARS.length) {
                continue;
            }
            int col = 0xFF000000 | Rainbow.hsv(i / (float) TITLE.length() * 0.8f);
            String[] rows = GLYPHS[idx];
            int gx = x0 + i * 6 * px;
            for (int r = 0; r < 7; r++) {
                int run = -1;
                for (int c = 0; c <= 5; c++) {
                    boolean on = c < 5 && rows[r].charAt(c) == '1';
                    if (on && run < 0) {
                        run = c;
                    } else if (!on && run >= 0) {
                        g.fill(gx + run * px, y0 + r * px, gx + c * px, y0 + (r + 1) * px, col);
                        run = -1;
                    }
                }
            }
        }

        int bw = Math.min(260, w - 40), bx = (w - bw) / 2, by = h / 2 + 12;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 9, 0xFF3A3560);
        g.fill(bx, by, bx + bw, by + 8, 0xFF181332);
        int fw = (int) (bw * p);
        for (int i = 0; i < fw; i += 2) {
            g.fill(bx + i, by, bx + Math.min(fw, i + 2), by + 8, 0xFF000000 | Rainbow.hsv(i / (float) bw * 0.6f));
        }
    }
}
