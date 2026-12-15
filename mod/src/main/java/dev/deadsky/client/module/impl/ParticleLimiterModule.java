package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;

/**
 * Weniger Partikel fuer mehr FPS (setzt die normale Partikel-Option und stellt sie beim Ausschalten wieder her).
 * Der Aufzaehlungstyp wird per Reflection angesprochen, weil er in neueren Versionen in ein anderes Paket gewandert ist.
 */
public final class ParticleLimiterModule extends Module {
    private final Setting level = mode("Stufe", "Reduziert", "Reduziert", "Minimal");
    private Object old;
    private boolean active;

    public ParticleLimiterModule() {
        super("Partikel-Limit", "Reduziert Partikel fuer mehr FPS.", false);
        this.category = "Render";
    }

    @SuppressWarnings("unchecked")
    private static SimpleOption<Object> option() {
        return (SimpleOption<Object>) (Object) MinecraftClient.getInstance().options.getParticles();
    }

    private void apply() {
        SimpleOption<Object> o = option();
        Object cur = o.getValue();
        if (!active) {
            old = cur;
            active = true;
        }
        if (!(cur instanceof Enum<?> e)) {
            return;
        }
        Object[] all = e.getDeclaringClass().getEnumConstants();    // ALL, DECREASED, MINIMAL
        int idx = level.modeIndex() == 0 ? 1 : 2;
        if (all.length > idx && cur != all[idx]) {
            o.setValue(all[idx]);
        }
    }

    @Override
    protected void onEnable() {
        apply();
    }

    @Override
    public void tick(MinecraftClient mc) {
        apply();
    }

    @Override
    protected void onDisable() {
        if (active && old != null) {
            option().setValue(old);
        }
        active = false;
    }
}
