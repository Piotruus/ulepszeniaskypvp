package pl.ulepszenia;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

/** Przechowuje kategorie, poziomy i ceny. Zapis w kategorie.yml. */
public class CategoryManager {

    private static final Pattern ID = Pattern.compile("[a-z0-9_-]{1,24}");

    private final UlepszeniaPlugin plugin;
    private final Map<String, Category> categories = new LinkedHashMap<>();
    private final List<Chance> chances = new ArrayList<>();
    private File file;

    /** Opcja szansy powodzenia: procent (1-100) i mnoznik ceny poziomu (cena * mnoznik). */
    public record Chance(int percent, double mult) {}

    public CategoryManager(UlepszeniaPlugin plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------ zapis / odczyt

    public synchronized void load() {
        file = new File(plugin.getDataFolder(), "kategorie.yml");
        if (!file.exists()) plugin.saveResource("kategorie.yml", false);
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);

        categories.clear();
        loadChances(cfg);

        ConfigurationSection root = cfg.getConfigurationSection("kategorie");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                try {
                    Category c = parse(key, root.getConfigurationSection(key));
                    if (c != null) categories.put(c.id(), c);
                } catch (Exception ex) {
                    plugin.getLogger().warning("Nie udalo sie wczytac kategorii '" + key + "': " + ex.getMessage());
                }
            }
        }
    }

    private Category parse(String key, ConfigurationSection s) {
        String id = key.toLowerCase(Locale.ROOT);
        if (s == null || !ID.matcher(id).matches()) {
            plugin.getLogger().warning("Pomijam kategorie o blednej nazwie: " + key);
            return null;
        }
        Material icon = Material.matchMaterial(s.getString("ikona", "STONE"));
        if (icon == null || !icon.isItem() || icon.isAir()) {
            plugin.getLogger().warning("Kategoria " + id + ": zla ikona, uzywam STONE.");
            icon = Material.STONE;
        }
        Category c = new Category(id, s.getString("nazwa", id), s.getInt("slot", 0), icon);
        c.setKlasa(s.getString("klasa", Category.classOf(icon)));
        c.setExact("dokladnie".equalsIgnoreCase(s.getString("tryb", "klasa")));
        c.setStep(s.getInt("krok", 2));
        c.setGradient(s.getString("gradient.od", "#ffffff"), s.getString("gradient.do", "#aaaaaa"));

        ConfigurationSection es = s.getConfigurationSection("enchanty");
        if (es != null) {
            for (String k : es.getKeys(false)) {
                int v = es.getInt(k);
                if (v > 0) c.enchants().put(k.toLowerCase(Locale.ROOT), v);
            }
        }
        ConfigurationSection ls = s.getConfigurationSection("poziomy");
        if (ls != null) {
            for (String k : ls.getKeys(false)) {
                Integer lvl = Format.parseInt(k);
                if (lvl == null || lvl < 1) continue;
                double price = Math.max(0, ls.getDouble(k + ".cena", 0));
                String name = ls.getString(k + ".nazwa", null);
                String from = ls.getString(k + ".od", null);
                String to = ls.getString(k + ".do", null);
                String dye = ls.getString(k + ".dye", null);
                String head = ls.getString(k + ".glowa", null);
                String itemModel = ls.getString(k + ".itemmodel", null);
                Integer model = null;
                if (ls.contains(k + ".model")) model = ls.getInt(k + ".model");
                if (!Gradient.isHex(from) || !Gradient.isHex(to)) { from = null; to = null; }
                if (!Gradient.isHex(dye)) dye = null;
                c.levels().put(lvl, new Category.Level(price, name, from, to, dye, model, head, itemModel));
            }
        }
        return c;
    }

    public synchronized void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Chance ch : chances) cfg.set("szanse." + ch.percent(), ch.mult());
        for (Category c : categories.values()) {
            String b = "kategorie." + c.id();
            cfg.set(b + ".nazwa", c.display());
            cfg.set(b + ".slot", c.slot());
            cfg.set(b + ".ikona", c.icon().name());
            cfg.set(b + ".klasa", c.klasa());
            cfg.set(b + ".tryb", c.exact() ? "dokladnie" : "klasa");
            cfg.set(b + ".krok", c.step());
            cfg.set(b + ".gradient.od", c.gradFrom());
            cfg.set(b + ".gradient.do", c.gradTo());
            for (Map.Entry<String, Integer> e : c.enchants().entrySet()) {
                cfg.set(b + ".enchanty." + e.getKey(), e.getValue());
            }
            for (Map.Entry<Integer, Category.Level> e : c.levels().entrySet()) {
                String lb = b + ".poziomy." + e.getKey();
                Category.Level lv = e.getValue();
                cfg.set(lb + ".cena", lv.price());
                if (lv.name() != null) cfg.set(lb + ".nazwa", lv.name());
                if (lv.from() != null) cfg.set(lb + ".od", lv.from());
                if (lv.to() != null) cfg.set(lb + ".do", lv.to());
                if (lv.dye() != null) cfg.set(lb + ".dye", lv.dye());
                if (lv.model() != null) cfg.set(lb + ".model", lv.model());
                if (lv.head() != null) cfg.set(lb + ".glowa", lv.head());
                if (lv.itemModel() != null) cfg.set(lb + ".itemmodel", lv.itemModel());
            }
        }
        try {
            cfg.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Nie udalo sie zapisac kategorie.yml: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------ szanse

    /** Wczytuje sekcje 'szanse' (klucz = procent, wartosc = mnoznik ceny). Brak sekcji = 50/75/100. */
    private void loadChances(YamlConfiguration cfg) {
        chances.clear();
        ConfigurationSection cs = cfg.getConfigurationSection("szanse");
        if (cs != null) {
            for (String k : cs.getKeys(false)) {
                Integer pct = Format.parseInt(k);
                if (pct == null || pct < 1 || pct > 100) continue;
                double mult = cs.getDouble(k, pct / 100.0);
                if (mult < 0) mult = 0;
                chances.add(new Chance(pct, mult));
            }
        }
        if (chances.isEmpty()) {
            chances.add(new Chance(50, 0.5));
            chances.add(new Chance(75, 0.75));
            chances.add(new Chance(100, 1.0));
        }
        chances.sort(Comparator.comparingInt(Chance::percent));
    }

    /** Dostepne szanse, od najnizszej do najwyzszej. */
    public List<Chance> chances() {
        return Collections.unmodifiableList(chances);
    }

    /** Cena ulepszenia dla wybranej szansy. */
    public double price(double base, Chance ch) {
        if (ch == null) return base;
        return Math.round(base * ch.mult() * 100.0) / 100.0;
    }

    public synchronized String setChance(int percent, double mult) {
        if (percent < 1 || percent > 100) return "Szansa musi być z zakresu 1-100.";
        if (mult < 0) return "Mnożnik ceny nie może być ujemny.";
        chances.removeIf(c -> c.percent() == percent);
        chances.add(new Chance(percent, mult));
        chances.sort(Comparator.comparingInt(Chance::percent));
        save();
        return null;
    }

    public synchronized String removeChance(int percent) {
        if (chances.size() <= 1) return "Musi zostać co najmniej jedna szansa.";
        if (!chances.removeIf(c -> c.percent() == percent)) return "Nie ma szansy " + percent + "%.";
        save();
        return null;
    }

    // ------------------------------------------------------------ odczyt

    public Collection<Category> all() {
        return Collections.unmodifiableCollection(categories.values());
    }

    public Category get(String id) {
        return id == null ? null : categories.get(id.toLowerCase(Locale.ROOT));
    }

    public Category bySlot(int slot) {
        for (Category c : categories.values()) if (c.slot() == slot) return c;
        return null;
    }

    /** Pierwsza kategoria pasujaca do materialu (kategorie 'dokladnie' maja pierwszenstwo). */
    public Category findFor(Material m) {
        for (Category c : categories.values()) if (c.exact() && c.matches(m)) return c;
        for (Category c : categories.values()) if (c.matches(m)) return c;
        return null;
    }

    public static boolean validId(String id) {
        return id != null && ID.matcher(id).matches();
    }

    // ------------------------------------------------------------ kategorie

    private String checkSlot(int slot, Category self) {
        if (slot < 0 || slot > 53) return "Slot musi być w zakresie 0-53.";
        if (slot == Menu.CLOSE_SLOT) return "Slot 49 jest zarezerwowany na przycisk zamknięcia.";
        for (Category c : categories.values()) {
            if (c != self && c.slot() == slot) return "Slot " + slot + " zajmuje już kategoria " + c.id() + ".";
        }
        return null;
    }

    /** Zwraca null gdy OK, w przeciwnym razie tekst bledu. */
    public String createCategory(String id, int slot, Material icon) {
        id = id == null ? "" : id.toLowerCase(Locale.ROOT);
        if (!validId(id)) return "Nazwa kategorii: a-z, 0-9, _ i - (maks. 24 znaki).";
        if (categories.containsKey(id)) return "Kategoria " + id + " już istnieje.";
        if (icon == null || icon.isAir() || !icon.isItem()) return "Musisz trzymać przedmiot w ręce.";
        String err = checkSlot(slot, null);
        if (err != null) return err;
        String display = Character.toUpperCase(id.charAt(0)) + id.substring(1);
        Category c = new Category(id, display, slot, icon);
        categories.put(id, c);
        save();
        return null;
    }

    public String setSlot(Category c, int slot) {
        String err = checkSlot(slot, c);
        if (err != null) return err;
        c.setSlot(slot);
        save();
        return null;
    }

    public boolean removeCategory(String id) {
        boolean ok = categories.remove(id.toLowerCase(Locale.ROOT)) != null;
        if (ok) save();
        return ok;
    }

    // ------------------------------------------------------------ poziomy

    /** Pierwszy poziom moze byc dowolny (np. 11), kolejne musza isc po kolei (max+1). */
    public String setLevel(Category c, int lvl, double price) {
        if (lvl < 1) return "Poziom musi być większy od 0.";
        if (!c.levels().isEmpty() && (lvl < c.firstLevel() || lvl > c.maxLevel() + 1)) {
            return "Poziom musi być z zakresu " + c.firstLevel() + "-" + (c.maxLevel() + 1) + ".";
        }
        if (price < 0) return "Cena nie może być ujemna.";
        Category.Level old = c.level(lvl);
        c.levels().put(lvl, old == null ? new Category.Level(price, null) : old.withPrice(price));
        save();
        return null;
    }

    /** Usuwa tylko najwyzszy poziom. */
    public String removeLevel(Category c, int lvl) {
        if (lvl < 1 || lvl != c.maxLevel()) return "Można usunąć tylko najwyższy poziom (teraz: " + c.maxLevel() + ").";
        c.levels().remove(lvl);
        save();
        return null;
    }

    public String setLevelName(Category c, int lvl, String name) {
        Category.Level old = c.level(lvl);
        if (old == null) return "Taki poziom nie istnieje.";
        c.levels().put(lvl, old.withName(name == null || name.isBlank() ? null : name));
        save();
        return null;
    }

    // ------------------------------------------------------------ enchanty

    public String setEnchant(Category c, String key, int base) {
        key = key == null ? "" : key.toLowerCase(Locale.ROOT);
        if (UpgradeManager.enchantment(key) == null) return "Nieznany enchant: " + key + " (użyj nazw vanilla, np. sharpness).";
        if (base < 1 || base > 255) return "Wartość bazowa: 1-255.";
        c.enchants().put(key, base);
        save();
        return null;
    }

    public String removeEnchant(Category c, String key) {
        key = key == null ? "" : key.toLowerCase(Locale.ROOT);
        if (c.enchants().remove(key) == null) return "Kategoria nie ma enchantu " + key + ".";
        save();
        return null;
    }
}
