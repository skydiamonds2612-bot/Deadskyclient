package dev.deadsky.client.module;

/** Eine einstellbare Option eines Moduls: Schalter, Zahl oder Auswahl. */
public final class Setting {
    public enum Type { BOOL, NUM, MODE }

    public final String name;
    public final Type type;
    private boolean bool;
    private double num;
    private double min;
    private double max;
    private double step;
    private int mode;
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
