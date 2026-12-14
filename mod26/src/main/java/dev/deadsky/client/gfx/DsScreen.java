package dev.deadsky.client.gfx;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Basis aller DeadSky-Bildschirme; kapselt die versionsabhaengige render-Methode. */
public abstract class DsScreen extends Screen {
    protected DsScreen(Component title) {
        super(title);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        draw(new Gfx(context), mouseX, mouseY, delta);
    }

    protected abstract void draw(Gfx g, int mouseX, int mouseY, float delta);

    /** Zeichnet die Standard-Bedienelemente (Knoepfe, Textfelder). */
    protected final void widgets(Gfx g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g.c, mouseX, mouseY, delta);
    }

    // Eingabe-Haken (versionsneutral): Unterklassen ueberschreiben diese statt der Minecraft-Methoden.
    protected boolean onClick(double mx, double my, int button) {
        return false;
    }

    protected boolean onDrag(double mx, double my, int button, double dx, double dy) {
        return false;
    }

    protected boolean onRelease(double mx, double my, int button) {
        return false;
    }

    protected boolean onKey(int key, int scan, int mods) {
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        return onClick(click.x(), click.y(), click.button()) || super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
        return onDrag(click.x(), click.y(), click.button(), dx, dy) || super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        return onRelease(click.x(), click.y(), click.button()) || super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        return onKey(input.key(), input.scancode(), input.modifiers()) || super.keyPressed(input);
    }
}
