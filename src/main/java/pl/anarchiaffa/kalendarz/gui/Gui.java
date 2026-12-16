package pl.anarchiaffa.kalendarz.gui;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

/** Wspolny interfejs wszystkich okien pluginu. */
public interface Gui extends InventoryHolder {
    void onClick(InventoryClickEvent e);

    default void onDrag(InventoryDragEvent e) {
        e.setCancelled(true);
    }

    default void onClose(InventoryCloseEvent e) {}
}
