package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.TextHudModule;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;

public class CpsModule extends TextHudModule {
    private final Deque<Long> left = new ArrayDeque<>();
    private final Deque<Long> right = new ArrayDeque<>();
    private boolean lastLeft;
    private boolean lastRight;

    public CpsModule() {
        super("CPS", "Zeigt Klicks pro Sekunde (links | rechts).", true, 40);
    }

    @Override
    public void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.keyAttack.isDown();
        boolean r = mc.options.keyUse.isDown();
        if (l && !lastLeft) {
            left.addLast(now);
        }
        if (r && !lastRight) {
            right.addLast(now);
        }
        lastLeft = l;
        lastRight = r;
    }

    @Override
    protected void lines(Minecraft mc, List<String> out, boolean preview) {
        long now = System.currentTimeMillis();
        prune(left, now);
        prune(right, now);
        out.add(preview ? "CPS: 8 | 3" : "CPS: " + left.size() + " | " + right.size());
    }

    private static void prune(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) {
            clicks.removeFirst();
        }
    }
}
