package pl.ulepszenia;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Edycja jednej kategorii w GUI. */
public class CategoryEditorMenu extends Menu {

    private final String catId;

    public CategoryEditorMenu(UlepszeniaPlugin plugin, Player player, String catId) {
        super(plugin, player);
        this.catId = catId;
    }

    @Override
    public void open() {
        if (!player.hasPermission("ulepszenia.admin")) {
            player.sendMessage(plugin.msg("brak-uprawnien"));
            return;
        }
        Category c = plugin.categories().get(catId);
        if (c == null) {
            say("&cTa kategoria już nie istnieje.");
            new EditorMenu(plugin, player, 0).open();
            return;
        }
        create(45, Format.c("&8Edytor: &f" + c.id()));
        render(c);
        player.openInventory(inv);
    }

    private void render(Category c) {
        fillFrame(5);
        String name = Gradient.apply(c.display(), c.gradFrom(), c.gradTo(), true);

        inv.setItem(4, item(c.icon(), name,
                "&8id: " + c.id(),
                "&7Slot: &f" + c.slot(),
                "&7Dopasowanie: &f" + (c.exact() ? "dokładnie" : "klasa " + c.klasa()),
                "&7Poziomy: &f" + c.maxLevel()));

        inv.setItem(10, item(Material.HOPPER, "&eZmień item kategorii",
                "&7Trzymaj nowy item w ręce i kliknij.", "&7Ustawia ikonę i klasę dopasowania."));
        inv.setItem(11, item(Material.COMPASS, "&eZmień slot", "&7Obecny: &f" + c.slot()));
        inv.setItem(12, item(Material.NAME_TAG, "&eZmień nazwę", "&7Obecna: &f" + c.display()));
        inv.setItem(13, item(Material.LIGHT_BLUE_DYE, "&eZmień gradient",
                "&7Obecny: &f" + c.gradFrom() + " &7→ &f" + c.gradTo(), "&7Wpisz: &f#od #do"));
        inv.setItem(14, item(Material.COMPARATOR, "&eTryb dopasowania",
                "&7Teraz: &f" + (c.exact() ? "dokładnie " + c.icon().name() : "klasa " + c.klasa()),
                "&7Klasa = np. wszystkie miecze,", "&7dokładnie = tylko ten materiał.", "", "&eKliknij, aby przełączyć"));
        inv.setItem(15, item(Material.REPEATER, "&eKrok enchantów",
                "&7Obecny: &f+" + c.step() + " &7na poziom"));

        List<String> el = new ArrayList<>();
        for (Map.Entry<String, Integer> e : c.enchants().entrySet()) el.add("&8• &f" + e.getKey() + " &7= &a" + e.getValue());
        if (c.enchants().isEmpty()) el.add("&8(brak enchantów)");
        el.add("");
        el.add("&eKliknij i wpisz: &f<enchant> <baza>");
        el.add("&7lub: &fusun <enchant>");
        inv.setItem(16, itemL(Material.ENCHANTED_BOOK, "&eEnchanty (poziom 1)", el));

        inv.setItem(28, item(Material.CHEST, "&6Poziomy i ceny", "&7Liczba poziomów: &f" + c.maxLevel(), "", "&eKliknij, aby edytować"));
        inv.setItem(30, item(Material.EMERALD, "&aDodaj poziom",
                "&7Doda poziom &f" + (c.maxLevel() + 1), "&7Wpisz cenę (np. 5000, 4.1M)."));
        inv.setItem(32, item(Material.TNT, "&c&lUsuń kategorię", "&7Wymaga potwierdzenia na czacie."));
        inv.setItem(40, item(Material.ARROW, "&7Powrót"));
    }

    private void refresh() {
        Category c = plugin.categories().get(catId);
        if (c == null) {
            later(() -> new EditorMenu(plugin, player, 0).open());
            return;
        }
        render(c);
    }

    private void reopen() {
        new CategoryEditorMenu(plugin, player, catId).open();
    }

    @Override
    public void click(InventoryClickEvent e) {
        if (!requireAdmin()) return;
        Category c = plugin.categories().get(catId);
        if (c == null) {
            later(() -> new EditorMenu(plugin, player, 0).open());
            return;
        }

        switch (e.getRawSlot()) {
            case 10 -> {
                ItemStack held = player.getInventory().getItemInMainHand();
                if (held.getType().isAir() || !held.getType().isItem()) {
                    say("&cTrzymaj item w ręce.");
                    return;
                }
                c.setIcon(held.getType());
                c.setKlasa(Category.classOf(held.getType()));
                plugin.categories().save();
                say("&aUstawiono item: &f" + held.getType().name() + " &7(klasa " + c.klasa() + ")");
                refresh();
            }
            case 11 -> prompt("&eWpisz nowy slot (0-53, bez 49):", text -> {
                Integer s = Format.parseInt(text);
                String err = s == null ? "Slot musi być liczbą." : plugin.categories().setSlot(c, s);
                say(err == null ? "&aUstawiono slot." : "&c" + err);
                reopen();
            });
            case 12 -> prompt("&eWpisz nową nazwę wyświetlaną:", text -> {
                String clean = ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', text)).trim();
                if (clean.isEmpty() || clean.length() > 32) {
                    say("&cNazwa: 1-32 znaki.");
                } else {
                    c.setDisplay(clean);
                    plugin.categories().save();
                    say("&aZmieniono nazwę.");
                }
                reopen();
            });
            case 13 -> prompt("&eWpisz gradient w formacie &f#od #do &e(np. &f#ff0000 #ffaa00&e):", text -> {
                String[] a = text.trim().split("\\s+");
                if (a.length == 2 && Gradient.isHex(a[0]) && Gradient.isHex(a[1])) {
                    c.setGradient(a[0], a[1]);
                    plugin.categories().save();
                    say("&aZmieniono gradient.");
                } else {
                    say("&cFormat: #RRGGBB #RRGGBB");
                }
                reopen();
            });
            case 14 -> {
                c.setExact(!c.exact());
                plugin.categories().save();
                say("&aTryb: &f" + (c.exact() ? "dokładnie " + c.icon().name() : "klasa " + c.klasa()));
                refresh();
            }
            case 15 -> prompt("&eWpisz krok enchantów na poziom (0-1000):", text -> {
                Integer v = Format.parseInt(text);
                if (v == null || v < 0 || v > 1000) {
                    say("&cPodaj liczbę 0-1000.");
                } else {
                    c.setStep(v);
                    plugin.categories().save();
                    say("&aKrok: +" + v);
                }
                reopen();
            });
            case 16 -> prompt("&eWpisz &f<enchant> <baza> &e(np. &fsharpness 25&e) albo &fusun <enchant>&e:", text -> {
                String[] a = text.trim().split("\\s+");
                String err;
                if (a.length == 2 && a[0].equalsIgnoreCase("usun")) {
                    err = plugin.categories().removeEnchant(c, a[1]);
                } else if (a.length == 2) {
                    Integer base = Format.parseInt(a[1]);
                    err = base == null ? "Baza musi być liczbą." : plugin.categories().setEnchant(c, a[0], base);
                } else {
                    err = "Użycie: <enchant> <baza> albo usun <enchant>";
                }
                say(err == null ? "&aZapisano enchanty." : "&c" + err);
                reopen();
            });
            case 28 -> later(() -> new LevelEditorMenu(plugin, player, catId, 0).open());
            case 30 -> prompt("&eWpisz cenę poziomu &f" + (c.maxLevel() + 1) + " &e(np. 5000 lub 4.1M):", text -> {
                Double price = Format.parseMoney(text);
                String err = price == null ? "Podaj poprawną cenę." : plugin.categories().setLevel(c, c.maxLevel() + 1, price);
                say(err == null ? "&aDodano poziom &f" + c.maxLevel() + "&a." : "&c" + err);
                reopen();
            });
            case 32 -> prompt("&cAby usunąć kategorię &f" + c.id() + "&c wpisz &fTAK&c:", text -> {
                if (text.equalsIgnoreCase("tak")) {
                    plugin.categories().removeCategory(c.id());
                    say("&aUsunięto kategorię &f" + c.id() + "&a.");
                    new EditorMenu(plugin, player, 0).open();
                } else {
                    say("&7Anulowano.");
                    reopen();
                }
            });
            case 40 -> later(() -> new EditorMenu(plugin, player, 0).open());
            default -> { }
        }
    }
}
