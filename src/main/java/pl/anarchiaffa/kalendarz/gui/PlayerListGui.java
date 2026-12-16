package pl.anarchiaffa.kalendarz.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.anarchiaffa.kalendarz.CalType;
import pl.anarchiaffa.kalendarz.KalendarzPlugin;
import pl.anarchiaffa.kalendarz.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Lista graczy online (max 45). */
public final class PlayerListGui implements Gui {
    private final KalendarzPlugin plugin;
    private final Inventory inv;
    private final List<UUID> slots = new ArrayList<>();

    public PlayerListGui(KalendarzPlugin plugin) {
        this.plugin = plugin;
        this.inv = Bukkit.createInventory(this, 54, Util.c("&8Gracze online"));
    }

    @Override
    public Inventory getInventory() { return inv; }

    public void open(Player viewer) {
        inv.clear();
        slots.clear();
        int i = 0;
        for (Player t : Bukkit.getOnlinePlayers()) {
            if (i >= 45) break;
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta m = (SkullMeta) head.getItemMeta();
            m.setOwningPlayer(t);
            m.displayName(Util.c("&b" + t.getName()));
            m.lore(Util.c(Util.lines("",
                    "&7Normalny: &f" + plugin.data().count(t.getUniqueId(), CalType.NORMAL) + "&7/&f" + plugin.service().total(),
                    "&7Premium: &f" + plugin.data().count(t.getUniqueId(), CalType.PREMIUM) + "&7/&f" + plugin.service().total(),
                    "", "&eKliknij, aby zarządzać")));
            head.setItemMeta(m);
            inv.setItem(i, head);
            slots.add(t.getUniqueId());
            i++;
        }
        inv.setItem(49, Util.item(Material.ARROW, "&7« Wróć", null));
        viewer.openInventory(inv);
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != inv) return;
        if (!p.hasPermission("kalendarz.admin")) return;
        int slot = e.getRawSlot();
        if (slot == 49) { new AdminPanelGui(plugin).open(p); return; }
        if (slot >= 0 && slot < slots.size()) {
            Player t = Bukkit.getPlayer(slots.get(slot));
            if (t != null) new PlayerManagerGui(plugin, t.getUniqueId(), t.getName(), CalType.NORMAL).open(p);
        }
    }
}
