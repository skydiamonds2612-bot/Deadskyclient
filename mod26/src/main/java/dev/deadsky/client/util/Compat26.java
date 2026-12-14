package dev.deadsky.client.util;

import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Kleine Helfer, die ab Minecraft 26.3 anders gebaut werden muessen (Datei oeffnen, Overlay-Meldung). */
public final class Compat26 {
    private Compat26() {
    }

    public static void openFile(File f) {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            String[] cmd = os.contains("win") ? new String[] {"explorer", f.getAbsolutePath()}
                    : os.contains("mac") ? new String[] {"open", f.getAbsolutePath()}
                    : new String[] {"xdg-open", f.getAbsolutePath()};
            new ProcessBuilder(cmd).start();
        } catch (Exception ignored) {
        }
    }

    public static void overlay(Minecraft mc, Component text, boolean tinted) {
        if (mc.player != null) {
            mc.player.sendOverlayMessage(text);
        }
    }
}
