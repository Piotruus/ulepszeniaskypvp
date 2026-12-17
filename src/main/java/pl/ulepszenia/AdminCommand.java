package pl.ulepszenia;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.stream.Collectors;

public class AdminCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of(
            "pomoc", "edytor", "kategorie", "dodajkategorie", "usunkategorie", "kategoria",
            "dodaj", "usun", "nazwa", "lista", "enchant", "enchantusun", "grafika", "testpack", "paczka",
            "szansa", "szansausun", "szanse", "ustawpoziom", "przeladuj");

    private static final List<String> KAT_OPTS = List.of("item", "klasa", "slot", "nazwa", "gradient", "tryb", "krok");

    private final UlepszeniaPlugin plugin;

    public AdminCommand(UlepszeniaPlugin plugin) {
        this.plugin = plugin;
    }

    private void say(CommandSender s, String m) {
        s.sendMessage(plugin.prefix() + Format.c(m));
    }

    private Category cat(CommandSender s, String id) {
        Category c = plugin.categories().get(id);
        if (c == null) say(s, "&cNie ma kategorii &f" + id + "&c. Lista: &f/au kategorie");
        return c;
    }

    private void result(CommandSender s, String err, String ok) {
        say(s, err == null ? "&a" + ok : "&c" + err);
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!s.hasPermission("ulepszenia.admin")) {
            s.sendMessage(plugin.msg("brak-uprawnien"));
            return true;
        }
        if (a.length == 0) {
            help(s);
            return true;
        }
        try {
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "pomoc" -> help(s);
                case "edytor" -> {
                    if (s instanceof Player p) new EditorMenu(plugin, p, 0).open();
                    else say(s, "&cTylko dla graczy.");
                }
                case "kategorie" -> listCategories(s);
                case "dodajkategorie" -> addCategory(s, a);
                case "usunkategorie" -> removeCategory(s, a);
                case "kategoria" -> editCategory(s, a);
                case "dodaj" -> addLevel(s, a);
                case "usun" -> removeLevel(s, a);
                case "nazwa" -> levelName(s, a);
                case "lista" -> listLevels(s, a);
                case "enchant" -> enchant(s, a);
                case "enchantusun" -> enchantRemove(s, a);
                case "szansa" -> chance(s, a);
                case "szansausun" -> chanceRemove(s, a);
                case "szanse" -> listChances(s);
                case "ustawpoziom" -> setLevel(s, a);
                case "testpack" -> testPack(s);
                case "paczka" -> {
                    if (!(s instanceof Player p)) {
                        say(s, "&cTylko dla graczy.");
                        return true;
                    }
                    String err = plugin.packSender().send(p);
                    say(s, err == null ? "&aWysłano paczkę - zaakceptuj ją w oknie gry." : "&c" + err);
                }
                case "grafika" -> {
                    if (a.length < 2 || !(a[1].equalsIgnoreCase("on") || a[1].equalsIgnoreCase("off"))) {
                        say(s, "&cUżycie: /au grafika <on|off> &7(obecnie: " + (plugin.getConfig().getBoolean("gui.grafika", false) ? "on" : "off") + ")");
                        return true;
                    }
                    boolean on = a[1].equalsIgnoreCase("on");
                    plugin.getConfig().set("gui.grafika", on);
                    plugin.saveConfig();
                    say(s, on ? "&aWłączono menu z grafiką (wymaga paczki zasobów)." : "&aWyłączono grafikę - menu w stylu szyb.");
                }
                case "przeladuj" -> {
                    plugin.reload();
                    say(s, "&aPrzeładowano konfigurację i kategorie.");
                }
                default -> help(s);
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Blad komendy /au: " + ex);
            ex.printStackTrace();
            say(s, "&cWystąpił błąd: " + ex.getClass().getSimpleName());
        }
        return true;
    }

    private void help(CommandSender s) {
        String[] lines = {
                "&6&lUlepszenia &7- komendy admina &8(/au)",
                "&e/au edytor &7- edytor w GUI",
                "&e/au kategorie &7- lista kategorii",
                "&e/au dodajkategorie <nazwa> <slot> &7- trzymaj item w ręce",
                "&e/au usunkategorie <nazwa> potwierdz",
                "&e/au kategoria <nazwa> item &7- ustaw item z ręki",
                "&e/au kategoria <nazwa> klasa <KLASA[,KLASA]> &7- np. HEAD,HELMET",
                "&e/au kategoria <nazwa> slot <0-53>",
                "&e/au kategoria <nazwa> nazwa <tekst>",
                "&e/au kategoria <nazwa> gradient <#od> <#do>",
                "&e/au kategoria <nazwa> tryb <klasa|dokladnie>",
                "&e/au kategoria <nazwa> krok <liczba> &7- +ile na poziom",
                "&e/au dodaj <kategoria> <poziom> <cena> &7- pierwszy poziom dowolny (np. 11), cena np. 5000, 4.1M",
                "&e/au usun <kategoria> <poziom> &7- tylko najwyższy",
                "&e/au nazwa <kategoria> <poziom> [nazwa] &7- własna nazwa poziomu",
                "&e/au lista [kategoria] &7- poziomy i ceny",
                "&e/au enchant <kategoria> <enchant> <baza> &7- np. sharpness 25",
                "&e/au enchantusun <kategoria> <enchant>",
                "&e/au szansa <procent> <mnożnik ceny> &7- np. 50 0.5",
                "&e/au szansausun <procent> &8| &e/au szanse",
                "&e/au ustawpoziom <poziom> &7- ustaw poziom itemowi z ręki",
                "&e/au grafika <on|off> &7- menu z tablicą z paczki zasobów",
                "&e/au testpack &7- test paczki (miecze + menu z grafiką tylko dla Ciebie)",
                "&e/au paczka &7- wyślij sobie paczkę z paczka.url",
                "&e/au przeladuj"
        };
        for (String l : lines) s.sendMessage(Format.c(l));
    }

    private void listCategories(CommandSender s) {
        if (plugin.categories().all().isEmpty()) {
            say(s, "&7Brak kategorii. Dodaj: &f/au dodajkategorie <nazwa> <slot>");
            return;
        }
        for (Category c : plugin.categories().all()) {
            s.sendMessage(Format.c("&6» &f" + c.id() + " &7slot &f" + c.slot() + " &7| " + c.icon().name()
                    + " &7| " + (c.exact() ? "dokładnie" : "klasa " + c.klasa())
                    + " &7| poziomy &f" + c.maxLevel() + " &7| krok &f+" + c.step()));
        }
    }

    private void addCategory(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            say(s, "&cTylko dla graczy (trzeba trzymać item).");
            return;
        }
        if (a.length < 3) {
            say(s, "&cUżycie: /au dodajkategorie <nazwa> <slot> &7(trzymaj item w ręce)");
            return;
        }
        Integer slot = Format.parseInt(a[2]);
        if (slot == null) {
            say(s, "&cSlot musi być liczbą 0-53.");
            return;
        }
        ItemStack held = p.getInventory().getItemInMainHand();
        String err = plugin.categories().createCategory(a[1], slot, held.getType());
        result(s, err, "Dodano kategorię &f" + a[1].toLowerCase(Locale.ROOT)
                + "&a (" + held.getType().name() + ", klasa " + Category.classOf(held.getType())
                + "). Dodaj poziomy: &f/au dodaj " + a[1].toLowerCase(Locale.ROOT) + " 1 <cena>");
    }

    private void removeCategory(CommandSender s, String[] a) {
        if (a.length < 2) {
            say(s, "&cUżycie: /au usunkategorie <nazwa> potwierdz");
            return;
        }
        Category c = cat(s, a[1]);
        if (c == null) return;
        if (a.length < 3 || !a[2].equalsIgnoreCase("potwierdz")) {
            say(s, "&eAby usunąć &f" + c.id() + "&e wpisz: &f/au usunkategorie " + c.id() + " potwierdz");
            return;
        }
        plugin.categories().removeCategory(c.id());
        say(s, "&aUsunięto kategorię &f" + c.id() + "&a.");
    }

    private void editCategory(CommandSender s, String[] a) {
        if (a.length < 3) {
            say(s, "&cUżycie: /au kategoria <nazwa> <item|slot|nazwa|gradient|tryb|krok> [wartość]");
            return;
        }
        Category c = cat(s, a[1]);
        if (c == null) return;
        String opt = a[2].toLowerCase(Locale.ROOT);
        switch (opt) {
            case "item" -> {
                if (!(s instanceof Player p)) {
                    say(s, "&cTylko dla graczy.");
                    return;
                }
                Material m = p.getInventory().getItemInMainHand().getType();
                if (m.isAir() || !m.isItem()) {
                    say(s, "&cTrzymaj item w ręce.");
                    return;
                }
                c.setIcon(m);
                c.setKlasa(Category.classOf(m));
                plugin.categories().save();
                say(s, "&aUstawiono item &f" + m.name() + "&a (klasa " + c.klasa() + ").");
            }
            case "klasa" -> {
                if (a.length < 4 || !a[3].toUpperCase(Locale.ROOT).matches("[A-Z0-9_,]+")) {
                    say(s, "&cUżycie: /au kategoria " + c.id() + " klasa <KLASA[,KLASA]> &7(np. HEAD,HELMET)");
                    return;
                }
                c.setKlasa(a[3]);
                plugin.categories().save();
                say(s, "&aKlasy dopasowania: &f" + c.klasa());
            }
            case "slot" -> {
                Integer v = a.length > 3 ? Format.parseInt(a[3]) : null;
                if (v == null) say(s, "&cUżycie: /au kategoria " + c.id() + " slot <0-53>");
                else result(s, plugin.categories().setSlot(c, v), "Ustawiono slot " + v + ".");
            }
            case "nazwa" -> {
                if (a.length < 4) {
                    say(s, "&cUżycie: /au kategoria " + c.id() + " nazwa <tekst>");
                    return;
                }
                String text = String.join(" ", Arrays.copyOfRange(a, 3, a.length)).trim();
                text = org.bukkit.ChatColor.stripColor(org.bukkit.ChatColor.translateAlternateColorCodes('&', text));
                if (text == null || text.isEmpty() || text.length() > 32) {
                    say(s, "&cNazwa: 1-32 znaki.");
                    return;
                }
                c.setDisplay(text);
                plugin.categories().save();
                say(s, "&aZmieniono nazwę na &f" + text + "&a.");
            }
            case "gradient" -> {
                if (a.length < 5 || !Gradient.isHex(a[3]) || !Gradient.isHex(a[4])) {
                    say(s, "&cUżycie: /au kategoria " + c.id() + " gradient #RRGGBB #RRGGBB");
                    return;
                }
                c.setGradient(a[3], a[4]);
                plugin.categories().save();
                say(s, "&aZmieniono gradient.");
            }
            case "tryb" -> {
                if (a.length < 4 || !(a[3].equalsIgnoreCase("klasa") || a[3].equalsIgnoreCase("dokladnie"))) {
                    say(s, "&cUżycie: /au kategoria " + c.id() + " tryb <klasa|dokladnie>");
                    return;
                }
                c.setExact(a[3].equalsIgnoreCase("dokladnie"));
                plugin.categories().save();
                say(s, "&aTryb: &f" + (c.exact() ? "dokładnie " + c.icon().name() : "klasa " + c.klasa()));
            }
            case "krok" -> {
                Integer v = a.length > 3 ? Format.parseInt(a[3]) : null;
                if (v == null || v < 0 || v > 1000) {
                    say(s, "&cUżycie: /au kategoria " + c.id() + " krok <0-1000>");
                    return;
                }
                c.setStep(v);
                plugin.categories().save();
                say(s, "&aKrok enchantów: +" + v + " na poziom.");
            }
            default -> say(s, "&cNieznana opcja. Dostępne: " + String.join(", ", KAT_OPTS));
        }
    }

    private void addLevel(CommandSender s, String[] a) {
        if (a.length < 4) {
            say(s, "&cUżycie: /au dodaj <kategoria> <poziom> <cena>");
            return;
        }
        Category c = cat(s, a[1]);
        if (c == null) return;
        Integer lvl = Format.parseInt(a[2]);
        Double price = Format.parseMoney(a[3]);
        if (lvl == null || price == null) {
            say(s, "&cPoziom i cena muszą być liczbami (cena np. 5000, 4.1M).");
            return;
        }
        result(s, plugin.categories().setLevel(c, lvl, price),
                "Poziom &f" + lvl + " &akategorii &f" + c.id() + " &a= &e" + Format.money(price) + "&a.");
    }

    private void removeLevel(CommandSender s, String[] a) {
        if (a.length < 3) {
            say(s, "&cUżycie: /au usun <kategoria> <poziom>");
            return;
        }
        Category c = cat(s, a[1]);
        Integer lvl = Format.parseInt(a[2]);
        if (c == null) return;
        if (lvl == null) {
            say(s, "&cPoziom musi być liczbą.");
            return;
        }
        result(s, plugin.categories().removeLevel(c, lvl), "Usunięto poziom " + lvl + ".");
    }

    private void levelName(CommandSender s, String[] a) {
        if (a.length < 3) {
            say(s, "&cUżycie: /au nazwa <kategoria> <poziom> [nazwa] &7(puste = reset)");
            return;
        }
        Category c = cat(s, a[1]);
        Integer lvl = Format.parseInt(a[2]);
        if (c == null) return;
        if (lvl == null) {
            say(s, "&cPoziom musi być liczbą.");
            return;
        }
        String name = a.length > 3 ? String.join(" ", Arrays.copyOfRange(a, 3, a.length)) : null;
        result(s, plugin.categories().setLevelName(c, lvl, name), "Ustawiono nazwę poziomu " + lvl + ".");
    }

    private void listLevels(CommandSender s, String[] a) {
        Collection<Category> list = a.length > 1 && plugin.categories().get(a[1]) != null
                ? List.of(plugin.categories().get(a[1])) : plugin.categories().all();
        for (Category c : list) {
            s.sendMessage(Format.c("&6» &f" + c.id() + " &7(max: " + c.maxLevel() + ", enchanty: "
                    + (c.enchants().isEmpty() ? "brak" : c.enchants().toString()) + ")"));
            for (Map.Entry<Integer, Category.Level> e : c.levels().entrySet()) {
                String nm = e.getValue().name() == null ? "" : " &8\"" + e.getValue().name() + "\"";
                s.sendMessage(Format.c("&7  " + e.getKey() + ": &a" + Format.money(e.getValue().price()) + nm));
            }
        }
    }

    private void enchant(CommandSender s, String[] a) {
        if (a.length < 4) {
            say(s, "&cUżycie: /au enchant <kategoria> <enchant> <baza>");
            return;
        }
        Category c = cat(s, a[1]);
        Integer base = Format.parseInt(a[3]);
        if (c == null) return;
        if (base == null) {
            say(s, "&cBaza musi być liczbą.");
            return;
        }
        result(s, plugin.categories().setEnchant(c, a[2], base),
                "Enchant &f" + a[2].toLowerCase(Locale.ROOT) + " &a= " + base + " (poziom 1).");
    }

    private void enchantRemove(CommandSender s, String[] a) {
        if (a.length < 3) {
            say(s, "&cUżycie: /au enchantusun <kategoria> <enchant>");
            return;
        }
        Category c = cat(s, a[1]);
        if (c == null) return;
        result(s, plugin.categories().removeEnchant(c, a[2]), "Usunięto enchant.");
    }

    private void chance(CommandSender s, String[] a) {
        if (a.length < 3) {
            say(s, "&cUżycie: /au szansa <procent> <mnożnik ceny> &7(np. 50 0.5)");
            return;
        }
        Integer p = Format.parseInt(a[1]);
        Double m = Format.parseMoney(a[2]);
        if (p == null || m == null) {
            say(s, "&cPodaj liczby.");
            return;
        }
        result(s, plugin.categories().setChance(p, m), "Szansa " + p + "% = cena x" + m + ".");
    }

    private void chanceRemove(CommandSender s, String[] a) {
        Integer p = a.length > 1 ? Format.parseInt(a[1]) : null;
        if (p == null) {
            say(s, "&cUżycie: /au szansausun <procent>");
            return;
        }
        result(s, plugin.categories().removeChance(p), "Usunięto szansę " + p + "%.");
    }

    private void listChances(CommandSender s) {
        for (CategoryManager.Chance ch : plugin.categories().chances()) {
            s.sendMessage(Format.c("&7  &f" + ch.percent() + "% &7= cena bazowa x&f" + ch.multiplier()));
        }
    }

    /** Test paczki: daje miecze bogow (item_model) i otwiera menu z grafika tylko dla tego gracza. */
    private void testPack(CommandSender s) {
        if (!(s instanceof Player p)) {
            say(s, "&cTylko dla graczy.");
            return;
        }
        Category c = plugin.categories().get("miecz");
        if (c == null || c.levels().isEmpty()) {
            say(s, "&cBrak kategorii 'miecz' z poziomami.");
            return;
        }
        int given = 0;
        for (Integer lvl : c.levels().keySet()) {
            Category.Level data = c.level(lvl);
            if (data == null || (data.itemModel() == null && data.model() == null)) continue;
            ItemStack it = new ItemStack(Material.NETHERITE_SWORD);
            if (plugin.upgrades().apply(it, c, lvl)) {
                p.getInventory().addItem(it);
                given++;
            }
        }
        say(s, "&7Dostałeś &f" + given + " &7mieczy. Jeśli wyglądają jak ZWYKŁE netherytowe miecze, paczka nie jest załadowana");
        say(s, "&7(klient musi być 1.21.4+ i mieć włączoną paczkę; wyślij ją: &f/au paczka&7).");
        plugin.artForced().add(p.getUniqueId());
        say(s, "&7Otwieram menu z grafiką tylko dla Ciebie. Jeśli widzisz kwadraciki/brak tła = paczka nie działa.");
        new MainMenu(plugin, p).open();
    }

    private void setLevel(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            say(s, "&cTylko dla graczy.");
            return;
        }
        Integer lvl = a.length > 1 ? Format.parseInt(a[1]) : null;
        if (lvl == null) {
            say(s, "&cUżycie: /au ustawpoziom <poziom> &7(trzymaj item w ręce)");
            return;
        }
        ItemStack held = p.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            say(s, "&cTrzymaj item w ręce.");
            return;
        }
        Category c = plugin.categories().findFor(held.getType());
        if (c == null) {
            say(s, "&cŻadna kategoria nie pasuje do tego itemu.");
            return;
        }
        if (c.level(lvl) == null) {
            say(s, "&cPoziom " + lvl + " nie istnieje w kategorii " + c.id() + " (max " + c.maxLevel() + ").");
            return;
        }
        ItemStack copy = held.clone();
        copy.setAmount(1);
        if (!plugin.upgrades().apply(copy, c, lvl)) {
            say(s, "&cNie udało się nałożyć ulepszenia.");
            return;
        }
        if (held.getAmount() > 1) {
            say(s, "&cTrzymaj pojedynczy przedmiot.");
            return;
        }
        p.getInventory().setItemInMainHand(copy);
        say(s, "&aUstawiono poziom &f" + lvl + " &a(kategoria " + c.id() + ").");
    }

    // ------------------------------------------------------------ tab

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        if (!s.hasPermission("ulepszenia.admin")) return List.of();
        List<String> out = new ArrayList<>();
        List<String> catIds = plugin.categories().all().stream().map(Category::id).collect(Collectors.toList());

        if (a.length == 1) {
            out.addAll(SUBS);
        } else if (a.length == 2 && a[0].equalsIgnoreCase("grafika")) {
            out.addAll(List.of("on", "off"));
        } else {
            String sub = a[0].toLowerCase(Locale.ROOT);
            if (a.length == 2) {
                switch (sub) {
                    case "usunkategorie", "kategoria", "dodaj", "usun", "nazwa", "lista", "enchant", "enchantusun" -> out.addAll(catIds);
                    default -> { }
                }
            } else if (a.length == 3) {
                Category c = plugin.categories().get(a[1]);
                switch (sub) {
                    case "usunkategorie" -> out.add("potwierdz");
                    case "kategoria" -> out.addAll(KAT_OPTS);
                    case "dodaj" -> { if (c != null) out.add(c.levels().isEmpty() ? "1" : String.valueOf(c.maxLevel() + 1)); }
                    case "usun" -> { if (c != null) out.add(String.valueOf(c.maxLevel())); }
                    case "nazwa" -> { if (c != null) c.levels().keySet().forEach(k -> out.add(String.valueOf(k))); }
                    case "enchant" -> out.addAll(List.of("sharpness", "unbreaking", "protection", "efficiency", "fortune", "looting", "mending"));
                    case "enchantusun" -> { if (c != null) out.addAll(c.enchants().keySet()); }
                    default -> { }
                }
            } else if (a.length == 4 && sub.equals("kategoria") && a[2].equalsIgnoreCase("tryb")) {
                out.addAll(List.of("klasa", "dokladnie"));
            }
        }
        String last = a[a.length - 1].toLowerCase(Locale.ROOT);
        return out.stream().filter(x -> x.toLowerCase(Locale.ROOT).startsWith(last)).collect(Collectors.toList());
    }
}
