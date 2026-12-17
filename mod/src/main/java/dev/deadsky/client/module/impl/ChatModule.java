package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import dev.deadsky.client.module.Setting;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Chat+: Zeitstempel, gleiche Nachrichten buendeln (x2), Emojis und Kuerzel beim Schreiben. */
public final class ChatModule extends Module {
    public static ChatModule INSTANCE;
    private final Setting stamp = bool("Zeitstempel [HH:MM]", true);
    private final Setting seconds = bool("Sekunden im Zeitstempel", false);
    private final Setting spam = bool("Gleiche Nachrichten bündeln (x2)", true);
    private final Setting emoji = bool("Emojis (:heart: → ❤)", true);
    private final Setting macros = bool("Kürzel (/gg, /gl, /ty, /brb)", true);

    private static final String[][] EMOJI = {
            {":heart:", "\u2764"}, {":star:", "\u2605"}, {":sword:", "\u2694"}, {":check:", "\u2714"}, {":x:", "\u2716"},
            {":sun:", "\u2600"}, {":cloud:", "\u2601"}, {":smile:", "\u263A"}, {":skull:", "\u2620"}, {":music:", "\u266A"},
            {":arrow:", "\u279C"}, {":flag:", "\u2691"}, {":snow:", "\u2744"}, {":bolt:", "\u26A1"}, {":diamond:", "\u2666"},
            {":peace:", "\u262E"}, {":crown:", "\u265B"}, {":coffee:", "\u2615"}, {":shrug:", "\u00AF\\_(\u30C4)_/\u00AF"}};
    private static final String[][] MACROS = {{"/gg", "gg"}, {"/gl", "good luck"}, {"/ty", "thank you"}, {"/brb", "brb"}};

    private static String lastRaw = "";
    private static int lastCount = 1;

    public ChatModule() {
        super("Chat+", "Zeitstempel, gebündelte Spam-Nachrichten, Emojis und Kürzel im Chat.", false);
        this.category = "Chat";
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean wantStamp() {
        return active() && INSTANCE.stamp.bool();
    }

    public static boolean wantSpam() {
        return active() && INSTANCE.spam.bool();
    }

    public static String stampText() {
        return "[" + LocalTime.now().format(DateTimeFormatter.ofPattern(INSTANCE.seconds.bool() ? "HH:mm:ss" : "HH:mm")) + "] ";
    }

    /** Gibt die Anzahl zurueck, wie oft genau diese Nachricht direkt hintereinander kam (1 = neu). */
    public static int repeat(String raw) {
        if (raw.equals(lastRaw)) {
            lastCount++;
        } else {
            lastRaw = raw;
            lastCount = 1;
        }
        return lastCount;
    }

    /** Wandelt einen Text, den du abschickst, um. */
    public static String outgoing(String in) {
        if (!active() || in == null) {
            return in;
        }
        String s = in;
        if (INSTANCE.macros.bool()) {
            for (String[] m : MACROS) {
                if (s.equalsIgnoreCase(m[0])) {
                    return m[1];
                }
            }
        }
        if (INSTANCE.emoji.bool() && !s.startsWith("/")) {
            for (String[] e : EMOJI) {
                s = s.replace(e[0], e[1]);
            }
        }
        return s;
    }
}
