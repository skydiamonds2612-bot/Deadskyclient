package dev.deadsky.client.module;

/** Eine einstellbare Option eines Moduls: Schalter, Zahl oder Auswahl. */
public final class Setting {
    public enum Type { BOOL, NUM, MODE, COLOR }

    public final String name;
    public final Type type;
    private boolean bool;
    private double num;
    private double min;
    private double max;
    private double step;
    private int mode;
    private int argb = 0xFFFFFFFF;
    private boolean chroma;
    private String[] options = new String[0];

    private Setting(String name, Type type) {
        this.name = name;
        this.type = type;
    }

    static Setting ofBool(String name, boolean def) {
        Setting s = new Setting(name, Type.BOOL);
        s.bool = def;
        return s;
    }

    static Setting ofNum(String name, double def, double min, double max, double step) {
        Setting s = new Setting(name, Type.NUM);
        s.num = def;
        s.min = min;
        s.max = max;
        s.step = step;
        return s;
    }

    static Setting ofMode(String name, String def, String... options) {
        Setting s = new Setting(name, Type.MODE);
        s.options = options;
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(def)) {
                s.mode = i;
            }
        }
        return s;
    }

    static Setting ofColor(String name, int argb, boolean chroma) {
        Setting s = new Setting(name, Type.COLOR);
        s.argb = argb;
        s.chroma = chroma;
        return s;
    }

    /** Aktuelle Farbe (ARGB); bei Chroma ein Regenbogen mit der eingestellten Deckkraft. */
    public int color() {
        if (chroma) {
            return (argb & 0xFF000000) | (dev.deadsky.client.util.Rainbow.argb(0f) & 0x00FFFFFF);
        }
        return argb;
    }

    public boolean chroma() {
        return chroma;
    }

    /** channel: 0 = Rot, 1 = Gruen, 2 = Blau, 3 = Deckkraft. */
    public int channel(int channel) {
        return (argb >>> (channel == 3 ? 24 : 16 - 8 * channel)) & 0xFF;
    }

    public void adjustChannel(int channel, int direction) {
        int shift = channel == 3 ? 24 : 16 - 8 * channel;
        int v = Math.max(0, Math.min(255, channel(channel) + direction * 15));
        argb = (argb & ~(0xFF << shift)) | (v << shift);
        ModuleManager.save();
    }

    public void toggleChroma() {
        chroma = !chroma;
        ModuleManager.save();
    }

    public boolean bool() {
        return bool;
    }

    public double num() {
        return num;
    }

    public int intValue() {
        return (int) Math.round(num);
    }

    public int modeIndex() {
        return mode;
    }

    public String modeName() {
        return options.length == 0 ? "" : options[mode];
    }

    /** Text fuer die Anzeige im Einstellungs-Menue. */
    public String display() {
        switch (type) {
            case BOOL:
                return bool ? "AN" : "AUS";
            case COLOR:
                return chroma ? "Chroma" : String.format(java.util.Locale.ROOT, "#%06X", argb & 0xFFFFFF);
            case NUM:
                return step >= 1 ? String.valueOf((long) Math.round(num)) : String.format(java.util.Locale.ROOT, "%.1f", num);
            default:
                return modeName();
        }
    }

    /** Klick auf den Wert: Schalter umlegen oder naechste Auswahl. */
    public void cycle() {
        if (type == Type.BOOL) {
            bool = !bool;
        } else if (type == Type.MODE && options.length > 0) {
            mode = (mode + 1) % options.length;
        }
        ModuleManager.save();
    }

    /** Zahl um einen Schritt aendern (direction = -1 oder +1). */
    public void adjust(int direction) {
        if (type != Type.NUM) {
            return;
        }
        double v = num + direction * step;
        num = Math.max(min, Math.min(max, Math.round(v / step) * step));
        ModuleManager.save();
    }

    public String serialize() {
        switch (type) {
            case BOOL:
                return String.valueOf(bool);
            case NUM:
                return String.valueOf(num);
            case COLOR:
                return Integer.toHexString(argb) + ":" + chroma;
            default:
                return modeName();
        }
    }

    public void load(String value) {
        try {
            switch (type) {
                case BOOL:
                    bool = Boolean.parseBoolean(value);
                    break;
                case NUM:
                    num = Math.max(min, Math.min(max, Double.parseDouble(value)));
                    break;
                case COLOR:
                    if (!value.contains(":")) {
                        break;      // alte Konfiguration (Farb-Auswahl als Zahl): Standardfarbe behalten
                    }
                    String[] p = value.split(":");
                    argb = (int) Long.parseLong(p[0], 16);
                    chroma = p.length > 1 && Boolean.parseBoolean(p[1]);
                    break;
                default:
                    for (int i = 0; i < options.length; i++) {
                        if (options[i].equals(value)) {
                            mode = i;
                        }
                    }
                    break;
            }
        } catch (NumberFormatException ignored) {
            // kaputter Wert: Standard behalten
        }
    }
}
