package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.option.ParticlesMode;

/** Weniger Partikel fuer mehr FPS (setzt die normale Partikel-Option und stellt sie beim Ausschalten wieder her). */
public final class ParticleLimiterModule extends Module {
    private final dev.deadsky.client.module.Setting level = mode("Stufe", "Reduziert", "Reduziert", "Minimal");
    private option.ParticlesMode old;
    private boolean active;

    public ParticleLimiterModule() {
        super("Partikel-Limit", "Reduziert Partikel fuer mehr FPS.", false);
        this.category = "Render";
    }

    private static option.SimpleOption<option.ParticlesMode> option() {
        return MinecraftClient.getInstance().options.getParticles();
    }

    private void apply() {
        option.SimpleOption<option.ParticlesMode> o = option();
        if (!active) {
            old = o.getValue();
            active = true;
        }
        option.ParticlesMode want = level.modeIndex() == 0 ? option.ParticlesMode.DECREASED : option.ParticlesMode.MINIMAL;
        if (o.getValue() != want) {
            o.setValue(want);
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
