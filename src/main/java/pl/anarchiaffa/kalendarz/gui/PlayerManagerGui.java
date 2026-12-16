package pl.anarchiaffa.kalendarz.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import pl.anarchiaffa.kalendarz.CalType;
import pl.anarchiaffa.kalendarz.KalendarzPlugin;
import pl.anarchiaffa.kalendarz.Util;

/** Zarzadzanie odebranymi nagrodami jednego gracza. */
public final class PlayerManagerGui implements Gui {
    private final KalendarzPlugin plugin;
    private final java.util.UUID target;
    private final String name;
    private final CalType type;
    private final Inventory inv;

    public PlayerManagerGui(KalendarzPlugin plugin, java.util.UUID target, String name, CalType type) {
        this.plugin = plugin;
        this.target = target;
        this.name = name;
        this.type = type;
        this.inv = Bukkit.createInventory(this, 54, Util.c("&8" + name + " - " + type.label()));
    }

    @Override
    public Inventory getInventory() { return inv; }

    public void open(Player viewer) {
        render();
        viewer.openInventory(inv);
    }

    private void render() {
        inv.clear();
        for (int d = 1; d <= plugin.service().total(); d++) {
            boolean got = plugin.data().isCollected(target, type, d);
            if (got) {
                inv.setItem(CalendarGui.DAY_SLOTS[d - 1], Util.item(Material.LIME_STAINED_GLASS_PANE, d, "&aDzień #" + d,
                        Util.lines("", "&7Odebrano: &f" + Util.dateTime(plugin.data().collectedAt(target, type, d), plugin.service().zone()),
                                "", "&eLPM: &fcofnij odbiór")));
            } else {
                inv.setItem(CalendarGui.DAY_SLOTS[d - 1], Util.item(Material.RED_STAINED_GLASS_PANE, d, "&cDzień #" + d,
                        Util.lines("", "&7Nie odebrano.", "", "&eLPM: &fwydaj nagrodę i oznacz",
                                "&eShift+LPM: &foznacz jako odebrane (bez nagrody)")));
            }
        }
        inv.setItem(45, Util.item(Material.ENDER_CHEST, "&fKalendarz: &e" + type.label(), Util.lines("", "&eKliknij, aby przełączyć")));
        boolean flag = plugin.data().premiumFlag(target);
        inv.setItem(47, Util.item(Material.NETHER_STAR, "&dPremium (ręcznie): " + (flag ? "&aTAK" : "&cNIE"),
                Util.lines("", "&7Nadaje dostęp do Premium bez karnetu.", "", "&eKliknij, aby przełączyć")));
        inv.setItem(49, Util.item(Material.ARROW, "&7« Wróć", null));
        inv.setItem(51, Util.item(Material.CHEST, "&aWydaj wszystkie brakujące", Util.lines("", "&eKliknij (gracz musi być online)")));
        inv.setItem(53, Util.item(Material.TNT, "&cZresetuj cały kalendarz gracza", Util.lines("", "&7Dla: &f" + type.label(), "", "&eShift+klik, aby potwierdzić")));
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != inv) return;
        if (!p.hasPermission("kalendarz.admin")) return;
        Player online = Bukkit.getPlayer(target);
        int slot = e.getRawSlot();

        switch (slot) {
            case 45 -> {
                CalType other = type == CalType.NORMAL ? CalType.PREMIUM : CalType.NORMAL;
                new PlayerManagerGui(plugin, target, name, other).open(p);
                return;
            }
            case 47 -> {
                plugin.data().setPremiumFlag(target, name, !plugin.data().premiumFlag(target));
                render();
                return;
            }
            case 49 -> { new PlayerListGui(plugin).open(p); return; }
            case 51 -> {
                if (online == null) { plugin.msg(p, "&cGracz jest offline."); return; }
                for (int d = 1; d <= plugin.service().total(); d++) {
                    if (!plugin.data().isCollected(target, type, d)) {
                        plugin.data().mark(target, name, type, d);
                        plugin.service().give(online, type, d);
                    }
                }
                render();
                return;
            }
            case 53 -> {
                if (e.isShiftClick()) { plugin.data().resetAll(target, type); render(); }
                return;
            }
            default -> { }
        }

        int day = CalendarGui.dayOfSlot(slot);
        if (day < 1 || day > plugin.service().total()) return;
        if (plugin.data().isCollected(target, type, day)) {
            plugin.data().unmark(target, type, day);
        } else {
            plugin.data().mark(target, name, type, day);
            if (!e.isShiftClick()) {
                if (online != null) plugin.service().give(online, type, day);
                else plugin.msg(p, "&eGracz offline - oznaczono bez wydania nagrody.");
            }
        }
        render();
    }
}
