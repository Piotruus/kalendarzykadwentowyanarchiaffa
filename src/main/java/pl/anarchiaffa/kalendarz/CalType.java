package pl.anarchiaffa.kalendarz;

public enum CalType {
    NORMAL("normal", "Normalny"),
    PREMIUM("premium", "Premium");

    private final String key;
    private final String label;

    CalType(String key, String label) {
        this.key = key;
        this.label = label;
    }

    public String key() { return key; }
    public String label() { return label; }

    public static CalType parse(String s) {
        if (s == null) return null;
        for (CalType t : values()) if (t.key.equalsIgnoreCase(s)) return t;
        return null;
    }
}
