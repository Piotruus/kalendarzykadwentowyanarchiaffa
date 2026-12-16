package pl.anarchiaffa.kalendarz.command;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pl.anarchiaffa.kalendarz.CalType;
import pl.anarchiaffa.kalendarz.KalendarzPlugin;
import pl.anarchiaffa.kalendarz.gui.AdminPanelGui;
import pl.anarchiaffa.kalendarz.gui.DayEditorGui;
import pl.anarchiaffa.kalendarz.gui.PlayerManagerGui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AdminCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBS = List.of("panel", "help", "reload", "edit", "addcmd", "clearcmds",
            "give", "reset", "premium", "simday", "player", "stats");
    private final KalendarzPlugin plugin;

    public AdminCommand(KalendarzPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!s.hasPermission("kalendarz.admin")) {
            plugin.send(s, "no-permission");
            return true;
        }
        if (a.length == 0 || a[0].equalsIgnoreCase("panel")) {
            if (s instanceof Player p) new AdminPanelGui(plugin).open(p);
            else help(s);
            return true;
        }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "help" -> help(s);
            case "reload" -> {
                plugin.reload();
                plugin.msg(s, "&aPrzeładowano config.yml i rewards.yml.");
            }
            case "edit" -> {
                if (!(s instanceof Player p)) { plugin.send(s, "player-only"); return true; }
                CalType t = type(a, 1);
                Integer d = day(a, 2);
                if (t == null || d == null) { plugin.msg(s, "&cUżycie: /kadmin edit <normal|premium> <dzień>"); return true; }
                new DayEditorGui(plugin, t, d).open(p);
            }
            case "addcmd" -> {
                CalType t = type(a, 1);
                Integer d = day(a, 2);
                if (t == null || d == null || a.length < 4) {
                    plugin.msg(s, "&cUżycie: /kadmin addcmd <normal|premium> <dzień> <komenda>");
                    return true;
                }
                String c = String.join(" ", java.util.Arrays.copyOfRange(a, 3, a.length));
                plugin.rewards().get(t, d).commands().add(c);
                plugin.rewards().save();
                plugin.msg(s, "&aDodano komendę do dnia #" + d + ": &f" + c);
            }
            case "clearcmds" -> {
                CalType t = type(a, 1);
                Integer d = day(a, 2);
                if (t == null || d == null) { plugin.msg(s, "&cUżycie: /kadmin clearcmds <normal|premium> <dzień>"); return true; }
                plugin.rewards().get(t, d).commands().clear();
                plugin.rewards().save();
                plugin.msg(s, "&aWyczyszczono komendy dnia #" + d + ".");
            }
            case "give" -> {
                // /kadmin give <gracz> <dzień> [typ]
                if (a.length < 3) { plugin.msg(s, "&cUżycie: /kadmin give <gracz> <dzień> [normal|premium]"); return true; }
                Player t = Bukkit.getPlayerExact(a[1]);
                Integer d = day(a, 2);
                CalType ct = a.length > 3 ? type(a, 3) : CalType.NORMAL;
                if (t == null || d == null || ct == null) { plugin.msg(s, "&cNieprawidłowe dane (gracz musi być online)."); return true; }
                plugin.data().mark(t.getUniqueId(), t.getName(), ct, d);
                plugin.service().give(t, ct, d);
                plugin.msg(s, "&aWydano nagrodę dnia #" + d + " graczowi &f" + t.getName() + "&a.");
            }
            case "reset" -> {
                // /kadmin reset <gracz> [dzień|all] [typ]
                if (a.length < 2) { plugin.msg(s, "&cUżycie: /kadmin reset <gracz> [dzień|all] [normal|premium]"); return true; }
                OfflinePlayer op = Bukkit.getOfflinePlayer(a[1]);
                if (!op.isOnline() && !op.hasPlayedBefore()) { plugin.msg(s, "&cNieznany gracz."); return true; }
                CalType ct = a.length > 3 ? type(a, 3) : CalType.NORMAL;
                if (ct == null) { plugin.msg(s, "&cNieprawidłowy typ."); return true; }
                if (a.length < 3 || a[2].equalsIgnoreCase("all")) {
                    plugin.data().resetAll(op.getUniqueId(), ct);
                    plugin.msg(s, "&aZresetowano cały kalendarz (" + ct.label() + ") gracza &f" + a[1] + "&a.");
                } else {
                    Integer d = day(a, 2);
                    if (d == null) { plugin.msg(s, "&cNieprawidłowy dzień."); return true; }
                    plugin.data().unmark(op.getUniqueId(), ct, d);
                    plugin.msg(s, "&aCofnięto odbiór dnia #" + d + " dla &f" + a[1] + "&a.");
                }
            }
            case "premium" -> {
                // /kadmin premium <gracz> <give|remove>
                if (a.length < 3) { plugin.msg(s, "&cUżycie: /kadmin premium <gracz> <give|remove>"); return true; }
                OfflinePlayer op = Bukkit.getOfflinePlayer(a[1]);
                if (!op.isOnline() && !op.hasPlayedBefore()) { plugin.msg(s, "&cNieznany gracz."); return true; }
                boolean give = a[2].equalsIgnoreCase("give");
                plugin.data().setPremiumFlag(op.getUniqueId(), a[1], give);
                plugin.msg(s, (give ? "&aNadano" : "&cZabrano") + " dostęp Premium: &f" + a[1]);
            }
            case "simday" -> {
                if (a.length < 2) { plugin.msg(s, "&cUżycie: /kadmin simday <dzień|off>"); return true; }
                if (a[1].equalsIgnoreCase("off")) {
                    plugin.service().setSimDay(null);
                    plugin.msg(s, "&aWyłączono symulację - działa prawdziwa data.");
                } else {
                    Integer d = day(a, 1);
                    if (d == null) { plugin.msg(s, "&cNieprawidłowy dzień."); return true; }
                    plugin.service().setSimDay(d);
                    plugin.msg(s, "&aSymulowany dzień: &e" + d + " &7(tylko do restartu)");
                }
            }
            case "player" -> {
                if (!(s instanceof Player p)) { plugin.send(s, "player-only"); return true; }
                if (a.length < 2) { plugin.msg(s, "&cUżycie: /kadmin player <nick>"); return true; }
                OfflinePlayer op = Bukkit.getOfflinePlayer(a[1]);
                if (!op.isOnline() && !op.hasPlayedBefore()) { plugin.msg(s, "&cNieznany gracz."); return true; }
                new PlayerManagerGui(plugin, op.getUniqueId(), a[1], CalType.NORMAL).open(p);
            }
            case "stats" -> {
                var svc = plugin.service();
                plugin.msg(s, "&eStatystyki: &7dzień &f" + svc.currentDay() + "&7/&f" + svc.total()
                        + "&7, graczy: &f" + plugin.data().totalPlayers()
                        + "&7, odebrane N/P: &f" + plugin.data().totalClaims(CalType.NORMAL)
                        + "&7/&f" + plugin.data().totalClaims(CalType.PREMIUM));
            }
            default -> help(s);
        }
        return true;
    }

    private CalType type(String[] a, int i) {
        return a.length > i ? CalType.parse(a[i]) : null;
    }

    private Integer day(String[] a, int i) {
        if (a.length <= i) return null;
        try {
            int d = Integer.parseInt(a[i]);
            return (d >= 0 && d <= plugin.service().total()) ? d : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void help(CommandSender s) {
        plugin.msg(s, "&6Komendy administracyjne:");
        String[] lines = {
                "/kadmin &8- &7panel (GUI)",
                "/kadmin reload &8- &7przeładuj",
                "/kadmin edit <normal|premium> <dzień> &8- &7edytor nagrody",
                "/kadmin addcmd <typ> <dzień> <komenda> &8- &7dodaj komendę",
                "/kadmin clearcmds <typ> <dzień>",
                "/kadmin give <gracz> <dzień> [typ] &8- &7wydaj nagrodę",
                "/kadmin reset <gracz> [dzień|all] [typ]",
                "/kadmin premium <gracz> <give|remove>",
                "/kadmin simday <dzień|off> &8- &7symulacja daty (test)",
                "/kadmin player <nick> &8- &7zarządzanie graczem",
                "/kadmin stats"
        };
        for (String l : lines) plugin.msg(s, "&e" + l);
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] a) {
        List<String> out = new ArrayList<>();
        if (!s.hasPermission("kalendarz.admin")) return out;
        if (a.length == 1) {
            for (String x : SUBS) if (x.startsWith(a[0].toLowerCase(Locale.ROOT))) out.add(x);
            return out;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        if (a.length == 2) {
            switch (sub) {
                case "edit", "addcmd", "clearcmds" -> out.addAll(List.of("normal", "premium"));
                case "give", "reset", "premium", "player" -> Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
                case "simday" -> out.add("off");
                default -> { }
            }
        } else if (a.length == 3) {
            switch (sub) {
                case "premium" -> out.addAll(List.of("give", "remove"));
                case "reset" -> out.add("all");
                default -> { }
            }
        } else if (a.length == 4 && (sub.equals("give") || sub.equals("reset"))) {
            out.addAll(List.of("normal", "premium"));
        }
        String last = a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
