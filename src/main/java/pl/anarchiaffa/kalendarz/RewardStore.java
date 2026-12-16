package pl.anarchiaffa.kalendarz;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** rewards.yml - nagrody wszystkich dni (edytowane panelem admina). */
public final class RewardStore {
    private final KalendarzPlugin plugin;
    private final File file;
    private final Map<String, Reward> map = new HashMap<>();

    public RewardStore(KalendarzPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "rewards.yml");
    }

    private static String key(CalType t, int day) { return t.key() + ":" + day; }

    public Reward get(CalType t, int day) {
        return map.computeIfAbsent(key(t, day), k -> new Reward());
    }

    public void load() {
        map.clear();
        if (!file.exists()) {
            writeDefaults();
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (CalType t : CalType.values()) {
            ConfigurationSection sec = y.getConfigurationSection(t.key());
            if (sec == null) continue;
            for (String k : sec.getKeys(false)) {
                int day;
                try { day = Integer.parseInt(k); } catch (NumberFormatException e) { continue; }
                Reward r = new Reward();
                r.description().addAll(sec.getStringList(k + ".description"));
                r.commands().addAll(sec.getStringList(k + ".commands"));
                java.util.List<?> list = sec.getList(k + ".items");
                if (list != null) {
                    for (Object o : list) if (o instanceof ItemStack is) r.items().add(is);
                }
                map.put(key(t, day), r);
            }
        }
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<String, Reward> e : map.entrySet()) {
            String[] p = e.getKey().split(":");
            String base = p[0] + "." + p[1];
            Reward r = e.getValue();
            y.set(base + ".description", r.description());
            y.set(base + ".commands", r.commands());
            y.set(base + ".items", r.items());
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Nie udalo sie zapisac rewards.yml: " + ex.getMessage());
        }
    }

    /** Przykladowe nagrody - zmienisz je w /kadmin. */
    private void writeDefaults() {
        for (int d = 1; d <= 24; d++) {
            Reward n = get(CalType.NORMAL, d);
            n.items().add(new ItemStack(Material.COOKED_BEEF, 8 + d));
            if (d % 6 == 0) n.items().add(new ItemStack(Material.DIAMOND, d / 6));

            Reward p = get(CalType.PREMIUM, d);
            p.items().add(new ItemStack(Material.GOLD_INGOT, d));
            p.items().add(new ItemStack(Material.EMERALD, 2));
        }
        get(CalType.NORMAL, 24).items().add(new ItemStack(Material.NETHERITE_INGOT, 1));
        get(CalType.PREMIUM, 24).items().add(new ItemStack(Material.NETHERITE_INGOT, 2));
        save();
    }
}
