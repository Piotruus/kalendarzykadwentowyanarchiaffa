package pl.anarchiaffa.kalendarz;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import pl.anarchiaffa.kalendarz.command.AdminCommand;
import pl.anarchiaffa.kalendarz.command.CalendarCommand;
import pl.anarchiaffa.kalendarz.gui.GuiListener;

public final class KalendarzPlugin extends JavaPlugin {
    private RewardStore rewards;
    private DataStore data;
    private CalendarService service;
    private ItemFactory items;
    private ChatInput chatInput;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        rewards = new RewardStore(this);
        rewards.load();
        data = new DataStore(this);
        data.load();
        items = new ItemFactory(this);
        service = new CalendarService(this);
        chatInput = new ChatInput(this);

        CalendarCommand cal = new CalendarCommand(this);
        bind("kalendarz", cal, cal);
        AdminCommand adm = new AdminCommand(this);
        bind("kalendarzadmin", adm, adm);

        Bukkit.getPluginManager().registerEvents(new GuiListener(), this);
        Bukkit.getPluginManager().registerEvents(chatInput, this);
        Bukkit.getScheduler().runTaskTimer(this, () -> data.saveIfDirty(), 1200L, 1200L);
        getLogger().info("Kalendarz Adwentowy wlaczony.");
    }

    @Override
    public void onDisable() {
        if (data != null) data.save();
    }

    private void bind(String name, org.bukkit.command.CommandExecutor ex, org.bukkit.command.TabCompleter tc) {
        PluginCommand c = getCommand(name);
        if (c == null) return;
        c.setExecutor(ex);
        c.setTabCompleter(tc);
    }

    public void reload() {
        reloadConfig();
        service.reload();
        rewards.load();
    }

    public RewardStore rewards() { return rewards; }
    public DataStore data() { return data; }
    public CalendarService service() { return service; }
    public ItemFactory items() { return items; }
    public ChatInput chatInput() { return chatInput; }

    public String prefix() { return getConfig().getString("prefix", "&6[Adwent] &7"); }

    /** Wiadomosc z config.yml bez prefixu. */
    public String raw(String key) {
        return getConfig().getString("messages." + key, "&cBrak wiadomosci: " + key);
    }

    /** Wysyla wiadomosc z config.yml z prefixem. Pary: placeholder, wartosc. */
    public void send(CommandSender to, String key, String... kv) {
        String m = raw(key);
        for (int i = 0; i + 1 < kv.length; i += 2) m = m.replace(kv[i], kv[i + 1]);
        to.sendMessage(Util.c(prefix() + m));
    }

    public void msg(CommandSender to, String text) {
        to.sendMessage(Util.c(prefix() + text));
    }
}
