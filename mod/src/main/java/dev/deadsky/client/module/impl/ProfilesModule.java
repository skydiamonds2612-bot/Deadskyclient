package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.ModuleManager;
import dev.deadsky.client.module.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Wechselt mit einer Auswahl zwischen fertigen Modul-Zusammenstellungen. Nur HUD-Anzeigen, nichts Unfaires. */
public final class ProfilesModule extends Module {
    private static final String[] MINIMAL = {"FPS"};
    private static final String[] BUILD = {"FPS", "Koordinaten", "Kompass", "Blockvorrat", "Lichtstufe", "Block-Info",
            "Wegpunkte", "Bau-Messer", "Fall-Anzeige", "Haltbarkeits-Warnung", "Inventar-Warnung"};
    private static final String[] PVP = {"FPS", "CPS", "Ping", "Tasten-Anzeige", "Ruestungs-HUD", "Effekt-HUD",
            "Combo-Zähler", "Angriffs-Cooldown", "Low-HP-Warnung"};
    private static final String[] TRAVEL = {"FPS", "Koordinaten", "Kompass", "Geschwindigkeit", "Strecke (Sitzung)",
            "Wetter", "Uhrzeit", "Weltzeit", "Todespunkt", "Wegpunkte"};

    private final Setting profile = mode("Profil", "Keins", "Keins", "Minimal", "Bauen", "Kampf-Infos", "Reisen", "Aufnahme");
    private String applied;

    public ProfilesModule() {
        super("Profile", "Wechselt mit einem Klick zwischen Modul-Zusammenstellungen (Bauen, Kampf-Infos, Reisen, ...).", false);
        this.category = "HUD";
    }

    private static String[] names(String p) {
        switch (p) {
            case "Minimal":
                return MINIMAL;
            case "Bauen":
                return BUILD;
            case "Kampf-Infos":
                return PVP;
            case "Reisen":
                return TRAVEL;
            default:
                return new String[0];     // Aufnahme: alle HUD-Anzeigen aus
        }
    }

    @Override
    public void tick(MinecraftClient mc) {
        String p = profile.modeName();
        if (applied == null) {
            applied = p;                  // gespeicherte Auswahl beim Start nicht erneut anwenden
            return;
        }
        if (p.equals(applied)) {
            return;
        }
        applied = p;
        if (p.equals("Keins")) {
            return;
        }
        Set<String> on = new HashSet<>(Arrays.asList(names(p)));
        for (Module m : ModuleManager.all()) {
            if (m != this && m.isHud()) {
                m.setEnabled(on.contains(m.name));
            }
        }
    }
}
