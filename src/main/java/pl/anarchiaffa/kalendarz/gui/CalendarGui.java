package pl.anarchiaffa.kalendarz.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.anarchiaffa.kalendarz.CalType;
import pl.anarchiaffa.kalendarz.CalendarService;
import pl.anarchiaffa.kalendarz.KalendarzPlugin;
import pl.anarchiaffa.kalendarz.Util;

/** Glowne okno gracza - uklad 1:1 jak na screenach (6 rzedow). */
public final class CalendarGui implements Gui {
    /** Dni 1-7, 8-14, 15-21 w srodku, dni 22-24 wysrodkowane w nastepnym rzedzie. */
    public static final int[] DAY_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            39, 40, 41
    };
    public static final int SLOT_BUY = 4;
    public static final int SLOT_COLLECT_ALL = 45;
    public static final int SLOT_CLOSE = 49;
    public static final int SLOT_SWITCH = 53;

    private final KalendarzPlugin plugin;
    private final CalType type;
    private final Inventory inv;

    public CalendarGui(KalendarzPlugin plugin, CalType type) {
        this.plugin = plugin;
        this.type = type;
        String key = type == CalType.PREMIUM ? "gui.title-premium" : "gui.title";
        this.inv = Bukkit.createInventory(this, 54, Util.c(plugin.getConfig().getString(key, "&8Kalendarz adwentowy")));
    }

    @Override
    public Inventory getInventory() { return inv; }

    public static int dayOfSlot(int slot) {
        for (int i = 0; i < DAY_SLOTS.length; i++) if (DAY_SLOTS[i] == slot) return i + 1;
        return -1;
    }

    public void open(Player p) {
        render(p);
        p.openInventory(inv);
    }

    public void render(Player p) {
        inv.clear();
        String filler = plugin.getConfig().getString("gui.filler", "");
        if (filler != null && !filler.isBlank()) {
            Material fm = Material.matchMaterial(filler);
            if (fm != null) {
                ItemStack f = Util.item(fm, " ", null);
                for (int i = 0; i < 54; i++) inv.setItem(i, f);
            }
        }
        CalendarService svc = plugin.service();
        for (int day = 1; day <= svc.total(); day++) {
            CalendarService.State st = svc.stateOf(p, type, day);
            long at = plugin.data().collectedAt(p.getUniqueId(), type, day);
            inv.setItem(DAY_SLOTS[day - 1], plugin.items().dayItem(type, day, st, at));
        }
        inv.setItem(SLOT_CLOSE, plugin.items().closeButton());
        inv.setItem(SLOT_COLLECT_ALL, plugin.items().collectAllButton());
        if (svc.premiumEnabled()) {
            if (type == CalType.NORMAL) {
                inv.setItem(SLOT_SWITCH, plugin.items().premiumButton(svc.hasAccess(p, CalType.PREMIUM)));
            } else {
                inv.setItem(SLOT_SWITCH, plugin.items().normalButton());
                if (!svc.hasAccess(p, CalType.PREMIUM)) inv.setItem(SLOT_BUY, plugin.items().buyItem());
            }
        }
    }

    @Override
    public void onClick(InventoryClickEvent e) {
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != inv) return;
        CalendarService svc = plugin.service();
        int slot = e.getRawSlot();

        if (slot == SLOT_CLOSE) {
            p.closeInventory();
            return;
        }
        if (slot == SLOT_COLLECT_ALL) {
            if (!svc.enabled()) { plugin.send(p, "disabled"); return; }
            if (!svc.hasAccess(p, type)) { plugin.send(p, type == CalType.PREMIUM ? "no-premium" : "no-permission"); return; }
            int n = svc.claimAll(p, type);
            if (n == 0) plugin.send(p, "nothing-to-claim");
            else plugin.send(p, "claimed-all", "{count}", String.valueOf(n));
            render(p);
            return;
        }
        if (slot == SLOT_SWITCH && svc.premiumEnabled()) {
            CalType other = type == CalType.NORMAL ? CalType.PREMIUM : CalType.NORMAL;
            Bukkit.getScheduler().runTask(plugin, () -> new CalendarGui(plugin, other).open(p));
            return;
        }
        if (slot == SLOT_BUY && type == CalType.PREMIUM && svc.premiumEnabled() && !svc.hasAccess(p, CalType.PREMIUM)) {
            purchase(p);
            return;
        }

        int day = dayOfSlot(slot);
        if (day < 1 || day > svc.total()) return;
        CalendarService.Result r = svc.claim(p, type, day);
        switch (r) {
            case DISABLED -> plugin.send(p, "disabled");
            case NO_ACCESS -> plugin.send(p, type == CalType.PREMIUM ? "no-premium" : "no-permission");
            case LOCKED -> plugin.send(p, "locked", "{date}", Util.date(svc.dateOf(day)));
            case ALREADY -> plugin.send(p, "already");
            case MISSED -> plugin.send(p, "missed");
            case OK -> { }
        }
        render(p);
    }

    private void purchase(Player p) {
        String pc = plugin.getConfig().getString("premium.purchase-command", "");
        String cc = plugin.getConfig().getString("premium.purchase-console-command", "");
        if (cc != null && !cc.isBlank()) {
            String cmd = cc.replace("{player}", p.getName());
            Bukkit.getScheduler().runTask(plugin, () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd));
        }
        if (pc != null && !pc.isBlank()) {
            String cmd = pc.replace("{player}", p.getName());
            Bukkit.getScheduler().runTask(plugin, () -> p.performCommand(cmd));
        }
        if ((pc == null || pc.isBlank()) && (cc == null || cc.isBlank())) {
            plugin.send(p, "premium-purchase");
        }
    }
}
