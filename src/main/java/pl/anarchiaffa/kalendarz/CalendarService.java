package pl.anarchiaffa.kalendarz;

import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/** Cala logika: ktory dzien jest dostepny, odbieranie nagrod, zalegle dni. */
public final class CalendarService {
    public enum State { COLLECTED, READY, LOCKED, MISSED, NO_ACCESS }
    public enum Result { OK, DISABLED, NO_ACCESS, LOCKED, ALREADY, MISSED }

    private final KalendarzPlugin plugin;
    private ZoneId zone = ZoneId.of("Europe/Warsaw");
    private LocalDate start;
    private int total = 24;
    private Integer simDay; // tryb testowy admina (tylko w pamieci)

    public CalendarService(KalendarzPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration c = plugin.getConfig();
        try {
            zone = ZoneId.of(c.getString("timezone", "Europe/Warsaw"));
        } catch (DateTimeException e) {
            zone = ZoneId.of("Europe/Warsaw");
        }
        try {
            start = LocalDate.parse(c.getString("start-date", "2026-12-01"));
        } catch (Exception e) {
            start = LocalDate.of(LocalDate.now(zone).getYear(), 12, 1);
        }
        total = Math.max(1, Math.min(24, c.getInt("total-days", 24)));
    }

    public ZoneId zone() { return zone; }
    public int total() { return total; }
    public boolean enabled() { return plugin.getConfig().getBoolean("enabled", true); }
    public boolean catchUp() { return plugin.getConfig().getBoolean("catch-up", true); }
    public boolean premiumEnabled() { return plugin.getConfig().getBoolean("premium.enabled", false); }

    public Integer simDay() { return simDay; }
    public void setSimDay(Integer d) { this.simDay = d; }

    public LocalDate dateOf(int day) { return start.plusDays(day - 1L); }

    /** Numer dzisiejszego dnia kalendarza (0 = jeszcze przed startem, max = total). */
    public int currentDay() {
        if (simDay != null) return Math.max(0, Math.min(total, simDay));
        long d = ChronoUnit.DAYS.between(start, LocalDate.now(zone)) + 1;
        if (d < 1) return 0;
        return (int) Math.min(d, total);
    }

    public boolean hasAccess(Player p, CalType t) {
        if (t == CalType.NORMAL) return p.hasPermission("kalendarz.use");
        if (!premiumEnabled()) return false;
        String perm = plugin.getConfig().getString("premium.permission", "kalendarz.premium");
        return (perm != null && !perm.isBlank() && p.hasPermission(perm)) || plugin.data().premiumFlag(p.getUniqueId());
    }

    public State stateOf(Player p, CalType t, int day) {
        if (plugin.data().isCollected(p.getUniqueId(), t, day)) return State.COLLECTED;
        if (!hasAccess(p, t)) return State.NO_ACCESS;
        int cur = currentDay();
        if (day > cur) return State.LOCKED;
        if (!catchUp() && day < cur) return State.MISSED;
        return State.READY;
    }

    public Result claim(Player p, CalType t, int day) {
        if (!enabled()) return Result.DISABLED;
        State st = stateOf(p, t, day);
        switch (st) {
            case COLLECTED: return Result.ALREADY;
            case NO_ACCESS: return Result.NO_ACCESS;
            case LOCKED: return Result.LOCKED;
            case MISSED: return Result.MISSED;
            default: break;
        }
        plugin.data().mark(p.getUniqueId(), p.getName(), t, day);
        give(p, t, day);
        feedback(p, day);
        return Result.OK;
    }

    /** Odbiera wszystkie aktualnie dostepne dni. Zwraca liczbe odebranych nagrod. */
    public int claimAll(Player p, CalType t) {
        if (!enabled()) return 0;
        int n = 0;
        for (int d = 1; d <= total; d++) {
            if (stateOf(p, t, d) == State.READY) {
                plugin.data().mark(p.getUniqueId(), p.getName(), t, d);
                give(p, t, d);
                n++;
            }
        }
        if (n > 0 && plugin.getConfig().getBoolean("sounds", true)) {
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        }
        return n;
    }

    /** Wydaje nagrode dnia (bez sprawdzania warunkow i bez oznaczania). */
    public void give(Player p, CalType t, int day) {
        Reward r = plugin.rewards().get(t, day);
        for (ItemStack it : r.items()) {
            Map<Integer, ItemStack> left = p.getInventory().addItem(it.clone());
            for (ItemStack l : left.values()) p.getWorld().dropItemNaturally(p.getLocation(), l);
        }
        for (String c : r.commands()) {
            String cmd = c.replace("{player}", p.getName()).replace("{day}", String.valueOf(day));
            if (cmd.startsWith("/")) cmd = cmd.substring(1);
            if (!cmd.isBlank()) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        }
    }

    private void feedback(Player p, int day) {
        if (plugin.getConfig().getBoolean("sounds", true)) {
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        }
        if (plugin.getConfig().getBoolean("announce-title", true)) {
            p.showTitle(Title.title(
                    Util.c(plugin.raw("title-main")),
                    Util.c(plugin.raw("title-sub").replace("{day}", String.valueOf(day)))));
        }
        plugin.send(p, "claimed", "{day}", String.valueOf(day));
    }
}
