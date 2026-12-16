package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Setting;
import dev.deadsky.client.module.TextHudModule;
import net.minecraft.client.MinecraftClient;

import java.util.List;

/** Ein Info-Modul aus {@link Features}: Name, Beschreibung, Kennung und optional eine Zahl-Einstellung. */
public final class FeatureModule extends TextHudModule {
    private final String id;
    private final String title;
    private Setting opt;

    public FeatureModule(String id, String name, String desc, int y) {
        super(name, desc, false, y);
        this.id = id;
        this.title = name;
        this.category = "Info";
    }

    public FeatureModule option(String label, int def, int min, int max, int step) {
        this.opt = num(label, def, min, max, step);
        return this;
    }

    private double arg() {
        return opt == null ? 0 : opt.num();
    }

    @Override
    protected void lines(MinecraftClient mc, List<String> out, boolean preview) {
        Features.fill(id, title, mc, out, preview, arg());
    }

    @Override
    protected void onEnable() {
        Features.reset(id, arg());
    }
}
