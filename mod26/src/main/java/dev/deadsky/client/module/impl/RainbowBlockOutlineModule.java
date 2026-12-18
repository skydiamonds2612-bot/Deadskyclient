package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;

public class RainbowBlockOutlineModule extends Module {
    public static boolean active;

    public RainbowBlockOutlineModule() {
        super("Rainbow Block Outline", "Der Rahmen um den angeschauten Block wechselt die Farben.", true);
    }

    @Override
    protected void onEnable() {
        active = true;
    }

    @Override
    protected void onDisable() {
        active = false;
    }
}
