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
        // Nur gueltige Positionen merken (26.4 liefert "Maus aus dem Bild", wenn die Maus unterdrueckt ist)
        if (mx >= 0 && my >= 0 && mx <= this.width && my <= this.height) {
            trackX = mx;
            trackY = my;
        }
        // Diagnose-Zeile (Testphase): zeigt Mausposition und den letzten Klick, die dieses Menue erhalten hat.
        // Nur im Beta-Modus sichtbar, normale Spieler sehen sie nicht.
        if (!dev.deadsky.client.Beta.enabled()) {
            return;
        }
        try {
            context.text(net.minecraft.client.Minecraft.getInstance().font,
                    "Maus " + mx + "," + my + " | " + lastEvent, 2, 2, 0x88FFFFFF, false);
        } catch (Throwable t) {
            // ignorieren
        }
    }

    /**
     * Klickposition in Menue-Koordinaten. Das Ereignis selbst ist am genauesten (es ist die Stelle, an der wirklich geklickt wurde);
     * die zuletzt gezeichnete Mausposition kann einen Frame alt sein und bei schnellen Mausbewegungen knapp danebenliegen.
     * Nur wenn das Ereignis keine gueltige Position hat (26.4 meldet das, wenn die Maus unterdrueckt ist), gilt die gemerkte
     * Position, zuletzt die auf GUI-Skalierung umgerechnete Ereignisposition.
     */
    private double[] resolve(double ex, double ey) {
        if (ex >= 0 && ey >= 0 && ex <= this.width && ey <= this.height) {
            trackX = ex;
            trackY = ey;
            return new double[] {ex, ey};
        }
        if (trackX >= 0 && trackY >= 0) {
            return new double[] {trackX, trackY};
        }
        double sc = 1.0;
        try {
            sc = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
        } catch (Throwable t) {
            // ignorieren
        }
        return new double[] {ex / sc, ey / sc};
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

    /** Maustaste in der klassischen Zaehlweise (0 links, 1 rechts, 2 Mitte). Ab 26.4 zaehlt Minecraft anders, dort ersetzt der Build den Rumpf. */
    private static int btn(MouseButtonEvent c) {
        return c.button();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        lastEvent = "Klick " + (int) click.x() + "," + (int) click.y() + " (Fenster " + this.width + "x" + this.height + ") Taste " + btn(click) + " (roh " + click.button() + ")";
        // Position aus dem Zeichnen verwenden (immer in Menue-Koordinaten), falls vorhanden
        double[] p = resolve(click.x(), click.y());
        boolean r = onClick(p[0], p[1], btn(click));
        lastEvent += r ? " -> verarbeitet" : " -> nicht getroffen";
        return r || super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
        double[] p = resolve(click.x(), click.y());
        return onDrag(p[0], p[1], btn(click), dx, dy) || super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        double[] p = resolve(click.x(), click.y());
        return onRelease(p[0], p[1], btn(click)) || super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        return onKey(input.key(), input.scancode(), input.modifiers()) || super.keyPressed(input);
    }
}
