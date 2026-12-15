package dev.deadsky.client.ui;

import java.util.List;

/** Magnet-Hilfslinien fuer den HUD-Editor: rastet Kanten und Mitten an Bildschirmraendern und anderen Elementen ein. */
public final class SnapHelper {
    public static final int THRESHOLD = 6;

    /** Ergebnis: neue Position und die Hilfslinien (-1 = keine). */
    public static final class Result {
        public int x, y, lineX = -1, lineY = -1;
    }

    private SnapHelper() {
    }

    /** others: je {x, y, breite, hoehe} der anderen Elemente. */
    public static Result snap(int x, int y, int w, int h, int sw, int sh, List<int[]> others) {
        Result r = new Result();
        r.x = x;
        r.y = y;
        int[] tx = new int[3 + others.size() * 3];
        int[] ty = new int[3 + others.size() * 3];
        tx[0] = 0;
        tx[1] = sw / 2;
        tx[2] = sw;
        ty[0] = 0;
        ty[1] = sh / 2;
        ty[2] = sh;
        int n = 3;
        for (int[] o : others) {
            tx[n] = o[0];
            tx[n + 1] = o[0] + o[2] / 2;
            tx[n + 2] = o[0] + o[2];
            ty[n] = o[1];
            ty[n + 1] = o[1] + o[3] / 2;
            ty[n + 2] = o[1] + o[3];
            n += 3;
        }
        int[] ex = {x, x + w / 2, x + w};
        int[] ey = {y, y + h / 2, y + h};
        int best = THRESHOLD + 1;
        for (int e : ex) {
            for (int t : tx) {
                int d = t - e;
                if (Math.abs(d) < best) {
                    best = Math.abs(d);
                    r.x = x + d;
                    r.lineX = t;
                }
            }
        }
        best = THRESHOLD + 1;
        for (int e : ey) {
            for (int t : ty) {
                int d = t - e;
                if (Math.abs(d) < best) {
                    best = Math.abs(d);
                    r.y = y + d;
                    r.lineY = t;
                }
            }
        }
        r.x = Math.max(0, Math.min(r.x, Math.max(0, sw - w)));
        r.y = Math.max(0, Math.min(r.y, Math.max(0, sh - h)));
        return r;
    }
}
