package pl.anarchiaffa.kalendarz;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Nagroda jednego dnia: przedmioty + komendy konsoli + opcjonalny wlasny opis. */
public final class Reward {
    private final List<ItemStack> items = new ArrayList<>();
    private final List<String> commands = new ArrayList<>();
    private final List<String> description = new ArrayList<>();

    public List<ItemStack> items() { return items; }
    public List<String> commands() { return commands; }
    public List<String> description() { return description; }
}
