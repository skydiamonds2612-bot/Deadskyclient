package dev.deadsky.client.module.impl;

import dev.deadsky.client.mixin.SimpleOptionAccessor;
import dev.deadsky.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

public class FullbrightModule extends Module {
    private static final double FULLBRIGHT = 16.0;

    private boolean active;
    private double oldGamma = 0.5;

    public FullbrightModule() {
        super("Fullbright", "Alles ist hell, auch in Hoehlen. Auf manchen Servern verboten.", false);
    }

    @Override
    protected void onEnable() {
        OptionInstance<Double> gamma = Minecraft.getInstance().options.gamma();
        if (!active) {
            double current = gamma.get();
            oldGamma = current > 1.0 ? 0.5 : current;
            active = true;
        }
        setUnchecked(gamma, FULLBRIGHT);
    }

    @Override
    protected void onDisable() {
        if (active) {
            active = false;
            Minecraft.getInstance().options.gamma().set(oldGamma);
        }
    }

    @SuppressWarnings("unchecked")
    private static void setUnchecked(OptionInstance<Double> option, double value) {
        ((SimpleOptionAccessor<Double>) (Object) option).deadsky$setValue(value);
    }
}
