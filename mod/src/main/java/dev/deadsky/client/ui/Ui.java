package dev.deadsky.client.ui;

import dev.deadsky.client.gfx.Gfx;

/** Gemeinsame Zeichenhilfen fuer das DeadSky-Menue: runde Ecken, Farbverlaeufe, Glow, Schalter. Nutzt nur Gfx.fill. */
public final class Ui {
    private Ui() {
    }

    private static int lerp(int a, int b, float t) {
        int aa = (a >>> 24), ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24), br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    /** Wie viele Pixel die Zeile i (0 = oberste) bei Eckenradius r eingerueckt wird. */
    private static int inset(int i, int h, int r) {
        int d = Math.min(i, h - 1 - i);
        if (d >= r) {
            return 0;
        }
        double dy = r - d - 0.5;
        return (int) Math.ceil(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    /** Senkrechter Verlauf mit runden Ecken. */
    public static void gradient(Gfx g, int x, int y, int w, int h, int r, int top, int bottom) {
        for (int i = 0; i < h; i++) {
            int in = inset(i, h, r);
            g.fill(x + in, y + i, x + w - in, y + i + 1, lerp(top, bottom, h <= 1 ? 0f : i / (float) (h - 1)));
        }
    }

    public static void round(Gfx g, int x, int y, int w, int h, int r, int color) {
        gradient(g, x, y, w, h, r, color, color);
    }

    /** Runder Rahmen (1 px) um ein Rechteck. */
    public static void border(Gfx g, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < h; i++) {
            int in = inset(i, h, r);
            if (i == 0 || i == h - 1) {
                g.fill(x + in, y + i, x + w - in, y + i + 1, color);
            } else {
                int in2 = Math.max(in, 1);
                g.fill(x + in, y + i, x + in2 + 0 + (in == 0 ? 1 : 1), y + i + 1, color);
                g.fill(x + w - in2 - 1 + (in == 0 ? 0 : 0), y + i, x + w - in, y + i + 1, color);
            }
        }
    }

    /** Sanfter Schein ausserhalb eines Rechtecks. */
    public static void glow(Gfx g, int x, int y, int w, int h, int r, int rgb, int strength) {
        for (int k = 3; k >= 1; k--) {
            int a = Math.max(0, strength / (k * 2));
            border(g, x - k, y - k, w + 2 * k, h + 2 * k, r + k, (a << 24) | (rgb & 0xFFFFFF));
        }
    }

    /** Knopf mit Verlauf, heller Oberkante und Schein beim Ueberfahren. rgb = Grundfarbe ohne Alpha. */
    public static void button(Gfx g, int x, int y, int w, int h, int rgb, boolean hover, boolean enabled) {
        int base = rgb & 0xFFFFFF;
        if (!enabled) {
            round(g, x, y, w, h, 3, 0xFF1B1735);
            return;
        }
        if (hover) {
            glow(g, x, y, w, h, 3, base, 150);
        }
        int top = lerp(0xFF000000 | base, 0xFFFFFFFF, hover ? 0.28f : 0.16f);
        int bot = lerp(0xFF000000 | base, 0xFF0E0B1E, hover ? 0.15f : 0.45f);
        gradient(g, x, y, w, h, 3, top, bot);
        border(g, x, y, w, h, 3, 0x33FFFFFF);
    }

    /** Schalter (Pille) mit rundem Knopf. */
    public static void toggle(Gfx g, int x, int y, boolean on, int accent) {
        round(g, x, y, 26, 12, 6, on ? accent : 0xFF3A3560);
        int kx = on ? x + 15 : x + 1;
        round(g, kx, y + 1, 10, 10, 5, 0xFFFFFFFF);
    }

    /** Hintergrund-Tafel: Verlauf, heller Rahmen, farbige Oberkante. */
    public static void panel(Gfx g, int x, int y, int w, int h, int accent) {
        glow(g, x, y, w, h, 7, accent & 0xFFFFFF, 90);
        gradient(g, x, y, w, h, 7, 0xF21A1438, 0xF20A0818);
        border(g, x, y, w, h, 7, 0x4436306A);
        gradient(g, x + 7, y, w - 14, 2, 0, accent, accent);
    }
}
