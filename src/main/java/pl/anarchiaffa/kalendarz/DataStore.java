package pl.anarchiaffa.kalendarz;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/** data.yml - kto odebral ktory dzien. */
public final class DataStore {
    private final KalendarzPlugin plugin;
    private final File file;
    private YamlConfiguration cfg = new YamlConfiguration();
    private boolean dirty;

    public DataStore(KalendarzPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        plugin.getDataFolder().mkdirs();
        cfg = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized void save() {
        try {
            cfg.save(file);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().severe("Nie udalo sie zapisac data.yml: " + e.getMessage());
        }
    }

    public void saveIfDirty() {
        if (dirty) save();
    }

    private static String path(UUID u, CalType t, int day) {
        return "players." + u + "." + t.key() + "." + day;
    }

    public boolean isCollected(UUID u, CalType t, int day) {
        return cfg.contains(path(u, t, day));
    }

    public long collectedAt(UUID u, CalType t, int day) {
        return cfg.getLong(path(u, t, day), 0L);
    }

    public void mark(UUID u, String name, CalType t, int day) {
        cfg.set("players." + u + ".name", name);
        cfg.set(path(u, t, day), System.currentTimeMillis());
        dirty = true;
    }

    public void unmark(UUID u, CalType t, int day) {
        cfg.set(path(u, t, day), null);
        dirty = true;
    }

    public void resetAll(UUID u, CalType t) {
        cfg.set("players." + u + "." + t.key(), null);
        dirty = true;
    }

    public int count(UUID u, CalType t) {
        ConfigurationSection s = cfg.getConfigurationSection("players." + u + "." + t.key());
        return s == null ? 0 : s.getKeys(false).size();
    }

    public boolean premiumFlag(UUID u) {
        return cfg.getBoolean("players." + u + ".premium-granted", false);
    }

    public void setPremiumFlag(UUID u, String name, boolean value) {
        cfg.set("players." + u + ".name", name);
        cfg.set("players." + u + ".premium-granted", value ? true : null);
        dirty = true;
    }

    // ---- statystyki ----
    public int totalPlayers() {
        ConfigurationSection s = cfg.getConfigurationSection("players");
        return s == null ? 0 : s.getKeys(false).size();
    }

    public int totalClaims(CalType t) {
        ConfigurationSection s = cfg.getConfigurationSection("players");
        if (s == null) return 0;
        int n = 0;
        for (String u : s.getKeys(false)) {
            ConfigurationSection c = s.getConfigurationSection(u + "." + t.key());
            if (c != null) n += c.getKeys(false).size();
        }
        return n;
    }

    public int claimsOnDay(CalType t, int day) {
        ConfigurationSection s = cfg.getConfigurationSection("players");
        if (s == null) return 0;
        int n = 0;
        for (String u : s.getKeys(false)) if (s.contains(u + "." + t.key() + "." + day)) n++;
        return n;
    }
}
