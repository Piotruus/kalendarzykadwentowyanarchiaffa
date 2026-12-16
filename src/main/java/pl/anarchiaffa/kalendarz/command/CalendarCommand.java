package pl.anarchiaffa.kalendarz.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pl.anarchiaffa.kalendarz.CalType;
import pl.anarchiaffa.kalendarz.KalendarzPlugin;
import pl.anarchiaffa.kalendarz.gui.CalendarGui;

import java.util.List;

public final class CalendarCommand implements CommandExecutor, TabCompleter {
    private final KalendarzPlugin plugin;

    public CalendarCommand(KalendarzPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            plugin.send(sender, "player-only");
            return true;
        }
        if (!plugin.service().enabled()) {
            plugin.send(p, "disabled");
            return true;
        }
        if (!p.hasPermission("kalendarz.use")) {
            plugin.send(p, "no-permission");
            return true;
        }
        CalType t = CalType.NORMAL;
        if (args.length > 0 && args[0].equalsIgnoreCase("premium") && plugin.service().premiumEnabled()) {
            t = CalType.PREMIUM;
        }
        new CalendarGui(plugin, t).open(p);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1 && plugin.service().premiumEnabled()) return List.of("normal", "premium");
        return List.of();
    }
}
