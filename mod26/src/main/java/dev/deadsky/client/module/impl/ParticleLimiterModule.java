package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.server.level.ParticleStatus;

/** Weniger Partikel fuer mehr FPS (setzt die normale Partikel-Option und stellt sie beim Ausschalten wieder her). */
public final class ParticleLimiterModule extends Module {
    private final dev.deadsky.client.module.Setting level = mode("Stufe", "Reduziert", "Reduziert", "Minimal");
    private ParticleStatus old;
    private boolean active;

    public ParticleLimiterModule() {
        super("Partikel-Limit", "Reduziert Partikel fuer mehr FPS.", false);
        this.category = "Render";
    }

    private static OptionInstance<ParticleStatus> option() {
        return Minecraft.getInstance().options.particles();
    }

    private void apply() {
        OptionInstance<ParticleStatus> o = option();
        if (!active) {
            old = o.get();
            active = true;
        }
        ParticleStatus want = level.modeIndex() == 0 ? ParticleStatus.DECREASED : ParticleStatus.MINIMAL;
        if (o.get() != want) {
            o.set(want);
        }
    }

    @Override
    protected void onEnable() {
        apply();
    }

    @Override
    public void tick(Minecraft mc) {
        apply();
    }

    @Override
    protected void onDisable() {
        if (active && old != null) {
            option().set(old);
        }
        active = false;
    }
}
