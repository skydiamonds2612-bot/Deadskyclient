package dev.deadsky.client.gfx;

import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.util.Rainbow;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Zeichen-Schicht fuer Minecraft ab 1.20 (DrawContext). */
public final class Gfx {
    public final GuiGraphicsExtractor c;

    public Gfx(GuiGraphicsExtractor c) {
        this.c = c;
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        c.fill(x1, y1, x2, y2, color);
    }

    public void drawTextWithShadow(Font f, String s, int x, int y, int color) {
        c.text(f, s, x, y, color);
    }

    public void drawTextWithShadow(Font f, Component s, int x, int y, int color) {
        c.text(f, s, x, y, color);
    }

    public void drawCenteredTextWithShadow(Font f, String s, int cx, int y, int color) {
        c.centeredText(f, s, cx, y, color);
    }

    public void drawCenteredTextWithShadow(Font f, Component s, int cx, int y, int color) {
        c.centeredText(f, s, cx, y, color);
    }

    public void drawItem(ItemStack stack, int x, int y) {
        c.item(stack, x, y);
    }

    public void push() {
        c.pose().pushMatrix();
    }

    public void pop() {
        c.pose().popMatrix();
    }

    public void translate(float x, float y) {
        c.pose().translate(x, y);
    }

    public void scale(float x, float y) {
        c.pose().scale(x, y);
    }

    public int scaledWidth() {
        return c.guiWidth();
    }

    public int scaledHeight() {
        return c.guiHeight();
    }

    public static Button button(String label, int x, int y, int w, int h, Runnable action) {
        return Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, h).build();
    }

    private static boolean brandingBroken = false;

    public static void registerHud() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("deadsky", "hud"), (context, tickCounter) -> ModuleManager.renderHud(new Gfx(context)));
    }

    /** "DeadSky Client" ueber dem Minecraft-Logo im Hauptmenue. */
    public static void registerTitleBranding(net.minecraft.client.gui.screens.Screen screen) {
        if (!(screen instanceof TitleScreen)) {
            return;
        }
        ScreenEvents.afterExtract(screen).register((scr, ctx, mx, my, d) -> {
            Gfx g = new Gfx(ctx);
            if (brandingBroken) {
                return;
            }
            g.push();
            try {
                g.translate(scr.width / 2f, 6f);
                g.scale(2f, 2f);
                g.drawCenteredTextWithShadow(Minecraft.getInstance().font, "DeadSky Client", 0, 0,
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
    public static void registerDarkMode(net.minecraft.client.gui.screens.Screen screen) {
        if (screen.getClass().getName().startsWith("dev.deadsky")) {
            return;
        }
        ScreenEvents.beforeExtract(screen).register((scr, ctx, mx, my, d) -> {
            if (Minecraft.getInstance().level != null) {
                darken(new Gfx(ctx));
            }
        });
        ScreenEvents.afterExtract(screen).register((scr, ctx, mx, my, d) -> {
            if (Minecraft.getInstance().level == null) {
                darken(new Gfx(ctx));
            }
        });
    }
}
