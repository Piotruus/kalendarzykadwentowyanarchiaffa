package pl.anarchiaffa.kalendarz.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import pl.anarchiaffa.kalendarz.CalType;
import pl.anarchiaffa.kalendarz.KalendarzPlugin;
import pl.anarchiaffa.kalendarz.Reward;
import pl.anarchiaffa.kalendarz.Util;

import java.util.ArrayList;
import java.util.List;

/** Wybor dnia do edycji. */
public final class DaySelectGui implements Gui {
    private final KalendarzPlugin plugin;
    private final CalType type;
    private final Inventory inv;

    public DaySelectGui(KalendarzPlugin plugin, CalType type) {
        this.plugin = plugin;
        this.type = type;
        this.inv = Bukkit.createInventory(this, 54, Util.c("&8Edycja nagród - " + type.label()));
    }

    @Override
    public Inventory getInventory() { return inv; }

    public void open(Player p) {
        inv.clear();
        for (int d = 1; d <= plugin.service().total(); d++) {
            Reward r = plugin.rewards().get(type, d);
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add("&7Przedmiotów: &f" + r.items().size());
            lore.add("&7Komend: &f" + r.commands().size());
            lore.add("&7Własny opis: &f" + (r.description().isEmpty() ? "nie (auto)" : "tak"));
            lore.add("&7Odebrało: &f" + plugin.data().claimsOnDay(type, d) + " graczy");
            lore.add("");
            lore.add("&eKliknij, aby edytować");
            Material m = (r.items().isEmpty() && r.commands().isEmpty()) ? Material.RED_SHULKER_BOX : Material.LIME_SHULKER_BOX;
            inv.setItem(CalendarGui.DAY_SLOTS[d - 1], Util.item(m, d, "&eDzień #" + d, lore));
        }
        inv.setItem(49, Util.item(Material.ARROW, "&7« Wróć", null));
        p.openInventory(inv);
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != inv) return;
        if (!p.hasPermission("kalendarz.admin")) return;
        int slot = e.getRawSlot();
        if (slot == 49) { new AdminPanelGui(plugin).open(p); return; }
        int day = CalendarGui.dayOfSlot(slot);
        if (day >= 1 && day <= plugin.service().total()) new DayEditorGui(plugin, type, day).open(p);
    }
}
