package dev.deadsky.client.module.impl;

import dev.deadsky.client.gfx.Gfx;
import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;

/** Verschieben, Skalieren und Ausblenden eines Vanilla-HUD-Teils (Scoreboard, Bossbar). */
public class LayoutModule extends Module {
    private final boolean anchorRight;
    private final Setting hide = bool("Ausblenden", false);
    private final Setting size = num("Groesse (%)", 100, 40, 160, 10);
    private final Setting hideNums = bool("Zahlen ausblenden", false);
    private static boolean numbersOff;
    private final Setting dx = num("X-Versatz", 0, -400, 400, 10);
    private final Setting dy = num("Y-Versatz", 0, -300, 300, 10);

    /** anchorRight = true: Scoreboard (rechts, mittig); false: Bossbar (oben, mittig). */
    public LayoutModule(String name, String description, boolean anchorRight) {
        super(name, description, false);
        this.anchorRight = anchorRight;
        this.category = "HUD";
    }

    /** true, solange die Scoreboard-Seitenleiste gezeichnet wird und die roten Zahlen weg sollen. */
    public static boolean numbersOff() {
        return numbersOff;
    }

    public boolean hidden() {
        return hide.bool();
    }

    /** Aendert die Zeichen-Matrix; danach muss end() folgen. */
    public void begin(Gfx g) {
        numbersOff = anchorRight && hideNums.bool();
        g.push();
        float s = (float) (size.num() / 100.0);
        float ax = anchorRight ? g.scaledWidth() : g.scaledWidth() / 2f;
        float ay = anchorRight ? g.scaledHeight() / 2f : 0f;
        g.translate((float) dx.num(), (float) dy.num());
        g.translate(ax, ay);
        g.scale(s, s);
        g.translate(-ax, -ay);
    }

    public void end(Gfx g) {
        numbersOff = false;
        g.pop();
    }
}
