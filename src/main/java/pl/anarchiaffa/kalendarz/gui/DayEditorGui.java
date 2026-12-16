package pl.anarchiaffa.kalendarz.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.anarchiaffa.kalendarz.CalType;
import pl.anarchiaffa.kalendarz.KalendarzPlugin;
import pl.anarchiaffa.kalendarz.Reward;
import pl.anarchiaffa.kalendarz.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * Edytor nagrody jednego dnia. Sloty 0-35 = przedmioty nagrody (wrzucasz/wyciagasz normalnie),
 * dolne rzedy = przyciski. Przedmioty zapisuja sie przy zamknieciu okna.
 */
public final class DayEditorGui implements Gui {
    private static final int ITEM_SLOTS = 36;
    private static final int BACK = 45, ADD_CMD = 46, CLEAR_CMD = 47, ADD_DESC = 48, INFO = 49, CLEAR_DESC = 50, SAVE = 53;

    private final KalendarzPlugin plugin;
    private final CalType type;
    private final int day;
    private final Inventory inv;

    public DayEditorGui(KalendarzPlugin plugin, CalType type, int day) {
        this.plugin = plugin;
        this.type = type;
        this.day = day;
        this.inv = Bukkit.createInventory(this, 54, Util.c("&8Dzień #" + day + " - " + type.label()));
    }

    @Override
    public Inventory getInventory() { return inv; }

    public void open(Player p) {
        inv.clear();
        Reward r = plugin.rewards().get(type, day);
        int i = 0;
        for (ItemStack it : r.items()) {
            if (i >= ITEM_SLOTS) break;
            inv.setItem(i++, it.clone());
        }
        ItemStack glass = Util.item(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int s = ITEM_SLOTS; s < 54; s++) inv.setItem(s, glass);
        inv.setItem(BACK, Util.item(Material.ARROW, "&7« Wróć", Util.lines("", "&7Zapisuje i wraca do listy dni.")));
        inv.setItem(ADD_CMD, Util.item(Material.COMMAND_BLOCK, "&aDodaj komendę",
                Util.lines("", "&7Komenda wykonywana przez konsolę.", "&7Placeholdery: &f{player} {day}", "", "&eKliknij i wpisz na czacie")));
        inv.setItem(CLEAR_CMD, Util.item(Material.TNT, "&cWyczyść komendy", Util.lines("", "&eKliknij, aby usunąć wszystkie")));
        inv.setItem(ADD_DESC, Util.item(Material.WRITABLE_BOOK, "&aDodaj linię opisu",
                Util.lines("", "&7Własny opis nagrody w lore (kody &).", "&7Bez opisu - generuje się automatycznie", "&7z przedmiotów.", "", "&eKliknij i wpisz na czacie")));
        inv.setItem(CLEAR_DESC, Util.item(Material.LAVA_BUCKET, "&cWyczyść opis", Util.lines("", "&eKliknij, aby wrócić do auto-opisu")));
        inv.setItem(SAVE, Util.item(Material.EMERALD, "&aZapisz i zamknij", null));
        refreshInfo();
        p.openInventory(inv);
    }

    private void refreshInfo() {
        Reward r = plugin.rewards().get(type, day);
        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add("&7Komendy (&f" + r.commands().size() + "&7):");
        int n = 0;
        for (String c : r.commands()) {
            if (n++ >= 8) { lore.add("&8...i więcej"); break; }
            lore.add("&8- &f" + c);
        }
        lore.add("");
        lore.add("&7Opis (&f" + r.description().size() + "&7 linii):");
        for (String d : r.description()) lore.add("&8- &r" + d);
        inv.setItem(INFO, Util.item(Material.PAPER, "&eDzień #" + day + " &7(" + type.label() + ")", lore));
    }

    private void saveItems() {
        Reward r = plugin.rewards().get(type, day);
        r.items().clear();
        for (int i = 0; i < ITEM_SLOTS; i++) {
            ItemStack s = inv.getItem(i);
            if (s != null && s.getType() != Material.AIR) r.items().add(s.clone());
        }
        plugin.rewards().save();
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        if (e.getAction() == InventoryAction.COLLECT_TO_CURSOR) { e.setCancelled(true); return; }
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!p.hasPermission("kalendarz.admin")) { e.setCancelled(true); return; }
        if (e.getClickedInventory() != inv) return;           // dolny ekwipunek gracza - wolno
        int slot = e.getRawSlot();
        if (slot < ITEM_SLOTS) return;                         // sloty przedmiotow - wolno
        e.setCancelled(true);

        Reward r = plugin.rewards().get(type, day);
        switch (slot) {
            case BACK -> {
                saveItems();
                Bukkit.getScheduler().runTask(plugin, () -> new DaySelectGui(plugin, type).open(p));
            }
            case SAVE -> {
                saveItems();
                plugin.msg(p, "&aZapisano nagrodę dnia #" + day + ".");
                p.closeInventory();
            }
            case ADD_CMD -> {
                saveItems();
                plugin.chatInput().prompt(p, "Wpisz komendę (bez /), np. &egive {player} diamond 5&7:", text -> {
                    String c = text.startsWith("/") ? text.substring(1) : text;
                    r.commands().add(c);
                    plugin.rewards().save();
                    plugin.msg(p, "&aDodano komendę: &f" + c);
                    new DayEditorGui(plugin, type, day).open(p);
                });
            }
            case ADD_DESC -> {
                saveItems();
                plugin.chatInput().prompt(p, "Wpisz linię opisu (kody &), np. &e&e» 5x Diament&7:", text -> {
                    r.description().add(text);
                    plugin.rewards().save();
                    plugin.msg(p, "&aDodano linię opisu.");
                    new DayEditorGui(plugin, type, day).open(p);
                });
            }
            case CLEAR_CMD -> { r.commands().clear(); refreshInfo(); }
            case CLEAR_DESC -> { r.description().clear(); refreshInfo(); }
            default -> { }
        }
    }

    @Override
    public void onDrag(InventoryDragEvent e) {
        for (int raw : e.getRawSlots()) {
            if (raw >= ITEM_SLOTS && raw < 54) { e.setCancelled(true); return; }
        }
    }

    @Override
    public void onClose(InventoryCloseEvent e) {
        saveItems();
    }
}
