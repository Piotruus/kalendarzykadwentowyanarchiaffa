package pl.anarchiaffa.kalendarz;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Proste pobieranie tekstu z czatu (dla panelu admina). */
public final class ChatInput implements Listener {
    private final KalendarzPlugin plugin;
    private final Map<UUID, Consumer<String>> pending = new ConcurrentHashMap<>();

    public ChatInput(KalendarzPlugin plugin) {
        this.plugin = plugin;
    }

    public void prompt(Player p, String info, Consumer<String> handler) {
        p.closeInventory();
        pending.put(p.getUniqueId(), handler);
        p.sendMessage(Util.c(plugin.prefix() + info));
        p.sendMessage(Util.c("&7Wpisz &canuluj&7, aby przerwać."));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent e) {
        Consumer<String> handler = pending.remove(e.getPlayer().getUniqueId());
        if (handler == null) return;
        e.setCancelled(true);
        String text = Util.plain(e.message());
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (text.equalsIgnoreCase("anuluj")) {
                p.sendMessage(Util.c(plugin.prefix() + "Anulowano."));
            } else {
                handler.accept(text);
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pending.remove(e.getPlayer().getUniqueId());
    }
}
