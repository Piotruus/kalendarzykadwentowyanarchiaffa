package pl.anarchiaffa.kalendarz.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import pl.anarchiaffa.kalendarz.CalType;
import pl.anarchiaffa.kalendarz.CalendarService;
import pl.anarchiaffa.kalendarz.KalendarzPlugin;
import pl.anarchiaffa.kalendarz.Util;

import java.util.List;

/** Glowny panel administratora. */
public final class AdminPanelGui implements Gui {
    private final KalendarzPlugin plugin;
    private final Inventory inv;

    public AdminPanelGui(KalendarzPlugin plugin) {
        this.plugin = plugin;
        this.inv = Bukkit.createInventory(this, 36, Util.c("&8Panel admina - Kalendarz"));
    }

    @Override
    public Inventory getInventory() { return inv; }

    public void open(Player p) {
        render();
        p.openInventory(inv);
    }

    private static String onoff(boolean b) { return b ? "&aWŁĄCZONE" : "&cWYŁĄCZONE"; }

    public void render() {
        CalendarService s = plugin.service();
        inv.clear();
        inv.setItem(10, Util.item(Material.CHEST, "&aEdytuj nagrody &7(Normalny)",
                List.of("", "&7Ustaw przedmioty, komendy i opisy", "&7dla każdego dnia.", "", "&eKliknij, aby otworzyć")));
        inv.setItem(11, Util.item(Material.ENDER_CHEST, "&dEdytuj nagrody &7(Premium)",
                List.of("", "&7Nagrody kalendarza Premium.", "", "&eKliknij, aby otworzyć")));
        inv.setItem(13, Util.item(Material.PLAYER_HEAD, "&bGracze",
                List.of("", "&7Podgląd i zarządzanie odebranymi", "&7nagrodami graczy online.", "", "&eKliknij, aby otworzyć")));
        inv.setItem(15, Util.item(Material.COMMAND_BLOCK, "&6Przeładuj konfigurację",
                List.of("", "&7Wczytuje config.yml i rewards.yml.", "", "&eKliknij, aby przeładować")));
        inv.setItem(16, Util.item(s.enabled() ? Material.LIME_DYE : Material.GRAY_DYE, "&fKalendarz: " + onoff(s.enabled()),
                List.of("", "&7Wyłączony kalendarz nie wydaje nagród.", "", "&eKliknij, aby przełączyć")));
        String sim = s.simDay() == null ? "&7brak (prawdziwa data)" : "&e" + s.simDay();
        inv.setItem(19, Util.item(Material.CLOCK, "&fSymulowany dzień: " + sim,
                List.of("", "&7Do testów - udaje, że jest dany dzień.", "&7Dzisiaj (wg daty): &e" + s.currentDay(),
                        "", "&eLPM: &f+1   &ePPM: &f-1", "&eShift+klik: &fwyłącz")));
        inv.setItem(20, Util.item(Material.HOPPER, "&fZaległe nagrody: " + onoff(s.catchUp()),
                List.of("", "&7Włączone: w dniu 18 odbierzesz", "&7wszystkie dni od 1 do 18.", "&7Wyłączone: tylko dzisiejszy dzień.",
                        "", "&eKliknij, aby przełączyć")));
        inv.setItem(21, Util.item(Material.NETHER_STAR, "&fKalendarz Premium: " + onoff(s.premiumEnabled()),
                List.of("", "&7Włącza drugi kalendarz (Premium).", "", "&eKliknij, aby przełączyć")));

        int normal = plugin.data().totalClaims(CalType.NORMAL);
        int premium = plugin.data().totalClaims(CalType.PREMIUM);
        inv.setItem(22, Util.item(Material.BOOK, "&eStatystyki", List.of("",
                "&7Dziś: &f" + Util.date(java.time.LocalDate.now(s.zone())),
                "&7Dzień kalendarza: &f" + s.currentDay() + "&7/&f" + s.total(),
                "&7Graczy w bazie: &f" + plugin.data().totalPlayers(),
                "&7Odebrane (Normalny): &f" + normal,
                "&7Odebrane (Premium): &f" + premium)));
        inv.setItem(31, plugin.items().closeButton());
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != inv) return;
        if (!p.hasPermission("kalendarz.admin")) return;
        CalendarService s = plugin.service();
        switch (e.getRawSlot()) {
            case 10 -> new DaySelectGui(plugin, CalType.NORMAL).open(p);
            case 11 -> new DaySelectGui(plugin, CalType.PREMIUM).open(p);
            case 13 -> new PlayerListGui(plugin).open(p);
            case 15 -> {
                plugin.reload();
                plugin.msg(p, "&aPrzeładowano konfigurację.");
                render();
            }
            case 16 -> toggle("enabled", s.enabled());
            case 20 -> toggle("catch-up", s.catchUp());
            case 21 -> toggle("premium.enabled", s.premiumEnabled());
            case 19 -> {
                if (e.isShiftClick()) s.setSimDay(null);
                else {
                    int cur = s.simDay() == null ? s.currentDay() : s.simDay();
                    int next = e.isRightClick() ? cur - 1 : cur + 1;
                    s.setSimDay(Math.max(0, Math.min(s.total(), next)));
                }
                render();
            }
            case 31 -> p.closeInventory();
            default -> { }
        }
    }

    private void toggle(String path, boolean current) {
        plugin.getConfig().set(path, !current);
        plugin.saveConfig();
        render();
    }
}
