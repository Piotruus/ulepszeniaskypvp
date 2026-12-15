package pl.ulepszenia;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Edytor admina (/au edytor): lista kategorii, dodawanie kategorii, szanse. */
public class EditorMenu extends Menu {

    private static final int PREV = 45;
    private static final int NEXT = 53;
    private static final int CHANCES = 46;
    private static final int ADD = 49;
    private static final int RELOAD = 52;

    private int page;

    public EditorMenu(UlepszeniaPlugin plugin, Player player, int page) {
        super(plugin, player);
        this.page = page;
    }

    @Override
    public void open() {
        if (!player.hasPermission("ulepszenia.admin")) {
            player.sendMessage(plugin.msg("brak-uprawnien"));
            return;
        }
        create(54, Gradient.apply("Edytor ulepszeń", "#ff4b4b", "#ffd700", true));
        render();
        player.openInventory(inv);
    }

    private List<Category> list() {
        return new ArrayList<>(plugin.categories().all());
    }

    private void render() {
        fillFrame(6);
        List<Category> cats = list();
        int pages = Math.max(1, (cats.size() + GRID.length - 1) / GRID.length);
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = 0; i < GRID.length; i++) {
            int ci = page * GRID.length + i;
            if (ci >= cats.size()) break;
            Category c = cats.get(ci);
            String name = Gradient.apply(c.display(), c.gradFrom(), c.gradTo(), true);
            List<String> lore = new ArrayList<>();
            lore.add("&8id: " + c.id());
            lore.add("&7Slot w menu: &f" + c.slot());
            lore.add("&7Dopasowanie: &f" + (c.exact() ? "dokładnie " + c.icon().name() : "klasa " + c.klasa()));
            lore.add("&7Poziomy: &f" + c.maxLevel() + " &7| Krok: &f+" + c.step());
            lore.add("&7Enchanty: &f" + (c.enchants().isEmpty() ? "brak" : String.join(", ", c.enchants().keySet())));
            lore.add("");
            lore.add("&eKliknij, aby edytować");
            inv.setItem(GRID[i], itemL(c.icon(), name, lore));
        }

        inv.setItem(4, item(Material.PAPER, "&6Kategorie: &f" + cats.size(), "&7Strona &f" + (page + 1) + "&7/&f" + pages));
        inv.setItem(CHANCES, itemL(Material.CLOCK, "&eSzanse powodzenia", chanceLore()));
        inv.setItem(ADD, item(Material.EMERALD, "&a&lNowa kategoria",
                "&7Kliknij i podaj nazwę oraz slot.",
                "&7Item kategorii = to, co trzymasz",
                "&7w ręce w chwili podania slotu."));
        inv.setItem(RELOAD, item(Material.COMPARATOR, "&bPrzeładuj pliki", "&7Wczytuje config.yml i kategorie.yml"));
        if (page > 0) inv.setItem(PREV, item(Material.SPECTRAL_ARROW, "&e« Poprzednia strona"));
        if (page < pages - 1) inv.setItem(NEXT, item(Material.SPECTRAL_ARROW, "&eNastępna strona »"));
    }

    private List<String> chanceLore() {
        List<String> l = new ArrayList<>();
        l.add("&7Opcje w menu potwierdzenia:");
        for (CategoryManager.Chance ch : plugin.categories().chances()) {
            l.add("&8• &f" + ch.percent() + "% &7= cena x&f" + ch.multiplier());
        }
        l.add("");
        l.add("&eKliknij, aby zmienić");
        l.add("&7Wpisz: &f<procent> <mnożnik> &7(dodaj/zmień)");
        l.add("&7lub: &fusun <procent>");
        return l;
    }

    @Override
    public void click(InventoryClickEvent e) {
        if (!requireAdmin()) return;
        int slot = e.getRawSlot();

        if (slot == PREV && page > 0) {
            page--;
            render();
            return;
        }
        if (slot == NEXT) {
            page++;
            render();
            return;
        }
        if (slot == RELOAD) {
            plugin.reload();
            say("&aPrzeładowano konfigurację.");
            render();
            return;
        }
        if (slot == CHANCES) {
            prompt("&eWpisz &f<procent> <mnożnik ceny> &e(np. &f50 0.5&e) albo &fusun <procent>&e:", text -> {
                String[] a = text.trim().split("\\s+");
                String err;
                if (a.length == 2 && a[0].equalsIgnoreCase("usun")) {
                    Integer p = Format.parseInt(a[1]);
                    err = p == null ? "Podaj liczbę." : plugin.categories().removeChance(p);
                } else if (a.length == 2) {
                    Integer p = Format.parseInt(a[0]);
                    Double m = Format.parseMoney(a[1]);
                    err = (p == null || m == null) ? "Użycie: <procent> <mnożnik>" : plugin.categories().setChance(p, m);
                } else {
                    err = "Użycie: <procent> <mnożnik> albo usun <procent>";
                }
                say(err == null ? "&aZapisano szanse." : "&c" + err);
                new EditorMenu(plugin, player, page).open();
            });
            return;
        }
        if (slot == ADD) {
            prompt("&eWpisz nazwę nowej kategorii (a-z, 0-9, _ -):", name -> {
                String id = name.toLowerCase(Locale.ROOT);
                if (!CategoryManager.validId(id) || plugin.categories().get(id) != null) {
                    say("&cZła lub zajęta nazwa.");
                    new EditorMenu(plugin, player, page).open();
                    return;
                }
                plugin.prompts().ask(player, "&eTrzymaj item kategorii w ręce i wpisz slot (0-53, bez 49):", slotText -> {
                    Integer s = Format.parseInt(slotText);
                    ItemStack held = player.getInventory().getItemInMainHand();
                    String err = s == null ? "Slot musi być liczbą." : plugin.categories().createCategory(id, s, held.getType());
                    if (err != null) {
                        say("&c" + err);
                        new EditorMenu(plugin, player, page).open();
                        return;
                    }
                    say("&aDodano kategorię &f" + id + "&a. Dodaj poziomy i enchanty.");
                    new CategoryEditorMenu(plugin, player, id).open();
                });
            });
            return;
        }

        int gi = -1;
        for (int i = 0; i < GRID.length; i++) if (GRID[i] == slot) gi = i;
        if (gi < 0) return;
        List<Category> cats = list();
        int ci = page * GRID.length + gi;
        if (ci >= cats.size()) return;
        String id = cats.get(ci).id();
        later(() -> new CategoryEditorMenu(plugin, player, id).open());
    }
}
