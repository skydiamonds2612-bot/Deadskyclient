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
