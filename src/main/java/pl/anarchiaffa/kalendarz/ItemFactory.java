package pl.anarchiaffa.kalendarz;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Buduje przedmioty GUI: wyglad z CustomModelData, opisy z config.yml. */
public final class ItemFactory {
    private final KalendarzPlugin plugin;

    public ItemFactory(KalendarzPlugin plugin) {
        this.plugin = plugin;
    }

    /** Tworzy przedmiot z sekcji configu (material / custom-model-data / item-model / texture / glow). */
    public ItemStack fromSection(ConfigurationSection s, Material fallback, int amount) {
        Material m = fallback;
        if (s != null) {
            Material parsed = Material.matchMaterial(s.getString("material", fallback.name()));
            if (parsed != null && parsed.isItem()) m = parsed;
        }
        ItemStack it = new ItemStack(m, Math.max(1, Math.min(64, amount)));
        ItemMeta meta = it.getItemMeta();
        if (s != null) {
            int cmd = s.getInt("custom-model-data", 0);
            if (cmd > 0) meta.setCustomModelData(cmd);

            String model = s.getString("item-model", "");
            if (model != null && !model.isBlank()) {
                NamespacedKey k = NamespacedKey.fromString(model.trim());
                if (k != null) meta.setItemModel(k);
            }
            String texture = s.getString("texture", "");
            if (m == Material.PLAYER_HEAD && texture != null && !texture.isBlank() && meta instanceof SkullMeta sm) {
                PlayerProfile profile = Bukkit.createProfile(UUID.nameUUIDFromBytes(texture.getBytes()), "adwent");
                profile.setProperty(new ProfileProperty("textures", texture.trim()));
                sm.setPlayerProfile(profile);
            }
            if (s.getBoolean("glow", false)) meta.setEnchantmentGlintOverride(true);
        }
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    private ConfigurationSection stateSection(CalType t, String key) {
        FileConfiguration c = plugin.getConfig();
        if (t == CalType.PREMIUM) {
            ConfigurationSection s = c.getConfigurationSection("items-premium." + key);
            if (s != null) return s;
        }
        return c.getConfigurationSection("items." + key);
    }

    /** Opis nagrod: wlasny z rewards.yml albo wygenerowany z przedmiotow. */
    public List<String> describe(Reward r) {
        if (!r.description().isEmpty()) return new ArrayList<>(r.description());
        List<String> out = new ArrayList<>();
        for (ItemStack it : r.items()) {
            ItemMeta m = it.getItemMeta();
            String name = (m != null && m.hasDisplayName()) ? Util.plain(m.displayName()) : Util.pretty(it.getType());
            out.add("&e» " + it.getAmount() + "x " + name);
        }
        if (out.isEmpty() && !r.commands().isEmpty()) out.add("&e» Nagroda specjalna");
        if (out.isEmpty()) out.add("&7» (brak - ustaw w panelu admina)");
        return out;
    }

    public ItemStack dayItem(CalType t, int day, CalendarService.State st, long collectedAt) {
        String key;
        String textKey;
        switch (st) {
            case COLLECTED -> { key = "collected"; textKey = "collected"; }
            case READY -> { key = "ready"; textKey = "ready"; }
            case MISSED -> { key = "missed"; textKey = "missed"; }
            case NO_ACCESS -> { key = "locked"; textKey = "noaccess"; }
            default -> { key = "locked"; textKey = "locked"; }
        }
        ItemStack it = fromSection(stateSection(t, key), Material.PAPER, day);
        ItemMeta meta = it.getItemMeta();

        FileConfiguration c = plugin.getConfig();
        String date = Util.date(plugin.service().dateOf(day));
        String collected = collectedAt > 0 ? Util.dateTime(collectedAt, plugin.service().zone()) : "-";

        String title = c.getString("text." + textKey + "-title", "&eDzień #{day}");
        meta.displayName(Util.c(title.replace("{day}", String.valueOf(day))));

        List<String> lore = new ArrayList<>();
        for (String line : c.getStringList("text." + textKey + "-lore")) {
            if (line.equals("{rewards}")) {
                lore.addAll(describe(plugin.rewards().get(t, day)));
            } else {
                lore.add(line.replace("{day}", String.valueOf(day))
                        .replace("{date}", date)
                        .replace("{collected}", collected));
            }
        }
        meta.lore(Util.c(lore));
        it.setItemMeta(meta);
        return it;
    }

    private List<String> placeholders(List<String> lines) {
        FileConfiguration c = plugin.getConfig();
        List<String> out = new ArrayList<>();
        for (String l : lines) {
            out.add(l.replace("{cena}", c.getString("premium.cena", ""))
                    .replace("{stara-cena}", c.getString("premium.stara-cena", ""))
                    .replace("{znizka}", c.getString("premium.znizka", "")));
        }
        return out;
    }

    private ItemStack named(ConfigurationSection s, Material fb, String name, List<String> lore) {
        ItemStack it = fromSection(s, fb, 1);
        ItemMeta m = it.getItemMeta();
        m.displayName(Util.c(name));
        m.lore(Util.c(lore));
        it.setItemMeta(m);
        return it;
    }

    public ItemStack closeButton() {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("gui.close");
        return named(s, Material.BARRIER, plugin.getConfig().getString("gui.close.name", "&cZamknij"), List.of());
    }

    public ItemStack collectAllButton() {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("gui.collect-all");
        return named(s, Material.CHEST, plugin.getConfig().getString("gui.collect-all.name", "&aOdbierz wszystkie"),
                plugin.getConfig().getStringList("gui.collect-all.lore"));
    }

    public ItemStack premiumButton(boolean owned) {
        FileConfiguration c = plugin.getConfig();
        ConfigurationSection s = c.getConfigurationSection("premium.button");
        List<String> lore = c.getStringList(owned ? "premium.button.lore-owned" : "premium.button.lore");
        return named(s, Material.PURPLE_SHULKER_BOX, c.getString("premium.button.name", "&d&lPremium"), placeholders(lore));
    }

    public ItemStack buyItem() {
        FileConfiguration c = plugin.getConfig();
        ConfigurationSection s = c.getConfigurationSection("premium.buy");
        return named(s, Material.NETHER_STAR, c.getString("premium.buy.name", "&d&lPremium"),
                placeholders(c.getStringList("premium.buy.lore")));
    }

    public ItemStack normalButton() {
        FileConfiguration c = plugin.getConfig();
        ConfigurationSection s = c.getConfigurationSection("normal-button");
        return named(s, Material.LIME_SHULKER_BOX, c.getString("normal-button.name", "&aKalendarz Normalny"),
                c.getStringList("normal-button.lore"));
    }
}
