package dev.deadsky.client.util;

import net.fabricmc.loader.api.FabricLoader;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

/** Laedt eigene Fadenkreuz-Bilder (PNG) aus config/deadsky/crosshairs und skaliert sie auf Pixelgroesse. */
public final class CrosshairImage {
    private CrosshairImage() {
    }

    private static int[] pixels;
    private static int pw, ph;
    private static String key = "";

    public static File folder() {
        File d = FabricLoader.getInstance().getConfigDir().resolve("deadsky").resolve("crosshairs").toFile();
        d.mkdirs();
        return d;
    }

    public static String[] names() {
        File[] fs = folder().listFiles((dir, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".png"));
        if (fs == null) {
            return new String[0];
        }
        String[] out = new String[fs.length];
        for (int i = 0; i < fs.length; i++) {
            out[i] = fs[i].getName();
        }
        Arrays.sort(out);
        return out;
    }

    /** Gibt true zurueck, wenn ein Bild (Nummer ab 1) in der Zielgroesse bereitsteht. */
    public static boolean load(int index, int target) {
        String[] n = names();
        if (n.length == 0) {
            pixels = null;
            return false;
        }
        String name = n[Math.max(0, Math.min(n.length - 1, index - 1))];
        File f = new File(folder(), name);
        String k = name + "|" + f.lastModified() + "|" + target;
        if (k.equals(key)) {
            return pixels != null;
        }
        key = k;
        pixels = null;
        try {
            BufferedImage img = javax.imageio.ImageIO.read(f);
            if (img == null) {
                return false;
            }
            double sc = (double) target / Math.max(img.getWidth(), img.getHeight());
            pw = Math.max(1, (int) Math.round(img.getWidth() * sc));
            ph = Math.max(1, (int) Math.round(img.getHeight() * sc));
            pixels = new int[pw * ph];
            for (int y = 0; y < ph; y++) {
                for (int x = 0; x < pw; x++) {
                    int sx = Math.min(img.getWidth() - 1, (int) ((x + 0.5) / sc));
                    int sy = Math.min(img.getHeight() - 1, (int) ((y + 0.5) / sc));
                    pixels[y * pw + x] = img.getRGB(sx, sy);
                }
            }
        } catch (Throwable t) {
            pixels = null;
        }
        return pixels != null;
    }

    public static int width() {
        return pw;
    }

    public static int height() {
        return ph;
    }

    public static int pixel(int x, int y) {
        return pixels[y * pw + x];
    }
}
