package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import net.minecraft.client.util.math.MatrixStack;

/** Low Fire: das Feuer am unteren Bildschirmrand wird tiefer gesetzt oder ganz ausgeblendet. */
public final class FireOverlayModule extends Module {
    public static FireOverlayModule INSTANCE;
    private final Setting style = mode("Stil", "Niedrig", "Niedrig", "Aus");
    private static boolean pushed;

    public FireOverlayModule() {
        super("Low Fire", "Feuer-Overlay tiefer setzen oder ausblenden, damit die Sicht frei bleibt.", false);
        this.category = "Render";
        INSTANCE = this;
    }

    /** Vor dem Zeichnen. true = Zeichnen ganz abbrechen. */
    public static boolean head(MatrixStack m) {
        pushed = false;
        FireOverlayModule f = INSTANCE;
        if (f == null || !f.isEnabled()) {
            return false;
        }
        if (f.style.modeIndex() == 1) {
            return true;
        }
        m.push();
        m.translate(0f, -0.35f, 0f);
        pushed = true;
        return false;
    }

    public static void tail(MatrixStack m) {
        if (pushed) {
            pushed = false;
            m.pop();
        }
    }
}
