package dev.deadsky.client.gfx;

import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.util.Rainbow;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** Zeichen-Schicht fuer Minecraft 1.19.x (MatrixStack statt DrawContext). */
public final class Gfx {
    public final MatrixStack m;

    public Gfx(MatrixStack m) {
        this.m = m;
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        DrawableHelper.fill(m, x1, y1, x2, y2, color);
    }

    public void drawTextWithShadow(TextRenderer f, String s, int x, int y, int color) {
        f.drawWithShadow(m, s, (float) x, (float) y, color);
    }

    public void drawTextWithShadow(TextRenderer f, Text s, int x, int y, int color) {
        f.drawWithShadow(m, s, (float) x, (float) y, color);
    }

    public void drawCenteredTextWithShadow(TextRenderer f, String s, int cx, int y, int color) {
        f.drawWithShadow(m, s, cx - f.getWidth(s) / 2f, (float) y, color);
    }

    public void drawCenteredTextWithShadow(TextRenderer f, Text s, int cx, int y, int color) {
        f.drawWithShadow(m, s, cx - f.getWidth(s) / 2f, (float) y, color);
    }

    public void drawItem(ItemStack stack, int x, int y) {
        MinecraftClient.getInstance().getItemRenderer().renderGuiItemIcon(stack, x, y);
    }

    public void push() {
        m.push();
    }

    public void pop() {
        m.pop();
    }

    public void translate(float x, float y) {
        m.translate(x, y, 0f);
    }

    public void scale(float x, float y) {
        m.scale(x, y, 1f);
    }

    public int scaledWidth() {
        return MinecraftClient.getInstance().getWindow().getScaledWidth();
    }

    public int scaledHeight() {
        return MinecraftClient.getInstance().getWindow().getScaledHeight();
    }

    public static ButtonWidget button(String label, int x, int y, int w, int h, Runnable action) {
        return new ButtonWidget(x, y, w, h, Text.literal(label), b -> action.run());
    }

    private static boolean brandingBroken = false;

    public static void registerHud() {
        HudRenderCallback.EVENT.register((matrices, tickDelta) -> ModuleManager.renderHud(new Gfx(matrices)));
    }

    /** "DeadSky Client" ueber dem Minecraft-Logo im Hauptmenue. */
    public static void registerTitleBranding(net.minecraft.client.gui.screen.Screen screen) {
        if (!(screen instanceof TitleScreen)) {
            return;
        }
        ScreenEvents.afterRender(screen).register((scr, matrices, mx, my, d) -> {
            Gfx g = new Gfx(matrices);
            if (brandingBroken) {
                return;
            }
            g.push();
            try {
                g.translate(scr.width / 2f, 6f);
                g.scale(2f, 2f);
                g.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, "DeadSky Client", 0, 0,
                        0xFF000000 | Rainbow.rgb(0f));
            } catch (Throwable t) {
                brandingBroken = true;
            } finally {
                g.pop();
            }
        });
    }


    private static boolean skinBroken = false;

    private static int skinW(String s) {
        return net.minecraft.client.MinecraftClient.getInstance().textRenderer.getWidth(s);
    }

    private static void skinBtn(Gfx g, int x, int y, int w, int h, int rgb, String label, int mx, int my) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
        dev.deadsky.client.ui.Ui.button(g, x, y, w, h, rgb, hov, true);
        g.drawTextWithShadow(net.minecraft.client.MinecraftClient.getInstance().textRenderer, label, x + (w - skinW(label)) / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    /** Krone (DeadSky-Logo) aus gefuellten Zeilen, mittig bei cx, Oberkante y. */
    private static void crown(Gfx g, int cx, int y) {
        int[] centers = {cx - 11, cx, cx + 11};
        for (int r = 0; r < 9; r++) {
            float t = r / 8f;
            int col = 0xFF000000 | ((int) (0x5B + (0x2F - 0x5B) * (1 - t)) & 0xFF) << 16
                    | ((int) (0xB5 + (0x6C - 0xB5) * (1 - t)) & 0xFF) << 8 | 0xFF;
            for (int c : centers) {
                int half = (r * 6) / 8;
                g.fill(c - half, y + r, c + half + 1, y + r + 1, col);
            }
            if (r > 3) {
                g.fill(cx - 14 + (r - 3), y + r, cx + 15 - (r - 3), y + r + 1, col);
            }
        }
        dev.deadsky.client.ui.Ui.gradient(g, cx - 17, y + 9, 35, 5, 2, 0xFF7DF2FF, 0xFF4A55E8);
        g.fill(cx - 1, y + 10, cx + 2, y + 13, 0xFFFFFFFF);
    }

    /** Eigene Knoepfe und Krone fuer Hauptmenue und Pausemenue (liegen ueber den Standardknoepfen). */
    public static void registerMenuSkin(net.minecraft.client.gui.screen.Screen screen) {
        final boolean title = screen instanceof net.minecraft.client.gui.screen.TitleScreen;
        if (!title && !(screen instanceof net.minecraft.client.gui.screen.GameMenuScreen)) {
            return;
        }
        ScreenEvents.afterRender(screen).register((scr, matrices, mx, my, d) -> {
            if (skinBroken) {
                return;
            }
            try {
                Gfx g = new Gfx(matrices);
                int x = scr.width - 112;
                skinBtn(g, x, 6, 106, 20, 0x2FB5C9, "Freunde", mx, my);
                skinBtn(g, x, 30, 106, 20, 0x5B6CFF, "Menü", mx, my);
                if (title) {
                    int cx = scr.width / 2;
                    dev.deadsky.client.ui.Ui.glow(g, cx - 18, 3, 36, 12, 3, 0x5B6CFF, 90);
                    crown(g, cx, 3);
                    g.push();
                    g.translate(cx, 18f);
                    g.scale(1.4f, 1.4f);
                    g.drawCenteredTextWithShadow(net.minecraft.client.MinecraftClient.getInstance().textRenderer, "DEADSKY CLIENT", 0, 0, 0xFFBFE9FF);
                    g.pop();
                }
            } catch (Throwable t) {
                skinBroken = true;
            }
        });
    }

    private static boolean darkBroken = false;

    private static void darken(Gfx g) {
        if (darkBroken || !dev.deadsky.client.module.impl.DarkModeModule.active) {
            return;
        }
        try {
            int a = dev.deadsky.client.module.impl.DarkModeModule.alpha();
            if (a > 0) {
                g.fill(0, 0, g.scaledWidth(), g.scaledHeight(), (a << 24) | 0x05060C);
            }
        } catch (Throwable t) {
            darkBroken = true;
        }
    }

    /** Darkmode: in der Welt vor dem Menue (Widgets bleiben hell), im Hauptmenue darueber. */
    public static void registerDarkMode(net.minecraft.client.gui.screen.Screen screen) {
        if (screen.getClass().getName().startsWith("dev.deadsky")) {
            return;
        }
        ScreenEvents.beforeRender(screen).register((scr, matrices, mx, my, d) -> {
            if (MinecraftClient.getInstance().world != null) {
                darken(new Gfx(matrices));
            }
        });
        ScreenEvents.afterRender(screen).register((scr, matrices, mx, my, d) -> {
            if (MinecraftClient.getInstance().world == null) {
                darken(new Gfx(matrices));
            }
        });
    }
}
