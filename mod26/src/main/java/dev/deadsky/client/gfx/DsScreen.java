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
        diag(context, mouseX, mouseY);
    }

    private String lastEvent = "noch kein Klick";

    private double trackX = -1, trackY = -1;

    private void diag(GuiGraphicsExtractor context, int mx, int my) {
        trackX = mx;
        trackY = my;
        // Diagnose-Zeile (Testphase): zeigt Mausposition und den letzten Klick, die dieses Menue erhalten hat.
        try {
            context.text(net.minecraft.client.Minecraft.getInstance().font,
                    "Maus " + mx + "," + my + " | " + lastEvent, 2, 2, 0x88FFFFFF, false);
        } catch (Throwable t) {
            // ignorieren
        }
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
        lastEvent = "Klick " + (int) click.x() + "," + (int) click.y() + " Taste " + click.button();
        // Position aus dem Zeichnen verwenden (immer in Menue-Koordinaten), falls vorhanden
        double cx = trackX >= 0 ? trackX : click.x();
        double cy = trackY >= 0 ? trackY : click.y();
        boolean r = onClick(cx, cy, click.button());
        lastEvent += r ? " -> verarbeitet" : " -> nicht getroffen";
        return r || super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
        double cx = trackX >= 0 ? trackX : click.x();
        double cy = trackY >= 0 ? trackY : click.y();
        return onDrag(cx, cy, click.button(), dx, dy) || super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        return onRelease(trackX >= 0 ? trackX : click.x(), trackY >= 0 ? trackY : click.y(), click.button()) || super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        return onKey(input.key(), input.scancode(), input.modifiers()) || super.keyPressed(input);
    }
}
