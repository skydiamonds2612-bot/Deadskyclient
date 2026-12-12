package dev.deadsky.client.gfx;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Basis aller DeadSky-Bildschirme; kapselt die versionsabhaengige render-Methode. */
public abstract class DsScreen extends Screen {
    protected DsScreen(Text title) {
        super(title);
    }

    @Override
    public final void render(DrawContext context, int mouseX, int mouseY, float delta) {
        draw(new Gfx(context), mouseX, mouseY, delta);
    }

    protected abstract void draw(Gfx g, int mouseX, int mouseY, float delta);

    /** Zeichnet die Standard-Bedienelemente (Knoepfe, Textfelder). */
    protected final void widgets(Gfx g, int mouseX, int mouseY, float delta) {
        super.render(g.c, mouseX, mouseY, delta);
    }
}
