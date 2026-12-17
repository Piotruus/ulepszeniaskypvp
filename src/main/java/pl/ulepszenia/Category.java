package pl.ulepszenia;

import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Kategoria ulepszen (np. miecz, hełm). Dane edytowalne komendami i w GUI. */
public class Category {

    /** Poziom: cena, opcjonalna nazwa, gradient nazwy, kolor skorzanej zbroi, model, tekstura glowy (base64). */
    public record Level(double price, String name, String from, String to, String dye, Integer model, String head, String itemModel) {
        public Level(double price, String name) {
            this(price, name, null, null, null, null, null, null);
        }

        public Level withPrice(double p) {
            return new Level(p, name, from, to, dye, model, head, itemModel);
        }

        public Level withName(String n) {
            return new Level(price, n, from, to, dye, model, head, itemModel);
        }
    }

    private final String id;
    private String display;
    private int slot;
    private Material icon;
    private final Set<String> classes = new LinkedHashSet<>();
    private boolean exact;
    private int step = 2;
    private String gradFrom = "#ffffff";
    private String gradTo = "#aaaaaa";
    private final Map<String, Integer> enchants = new LinkedHashMap<>();
    private final TreeMap<Integer, Level> levels = new TreeMap<>();

    public Category(String id, String display, int slot, Material icon) {
        this.id = id;
        this.display = display;
        this.slot = slot;
        this.icon = icon;
        setKlasa(classOf(icon));
    }

    /** Klasa przedmiotu = ostatni czlon nazwy materialu (DIAMOND_SWORD -> SWORD). */
    public static String classOf(Material m) {
        String n = m.name();
        int i = n.lastIndexOf('_');
        return i < 0 ? n : n.substring(i + 1);
    }

    public boolean matches(Material m) {
        if (m == null || m.isAir()) return false;
        return exact ? m == icon : classes.contains(classOf(m));
    }

    public int maxLevel() {
        return levels.isEmpty() ? 0 : levels.lastKey();
    }

    /** Pierwszy zdefiniowany poziom (np. 11); 1 gdy brak poziomow. */
    public int firstLevel() {
        return levels.isEmpty() ? 1 : levels.firstKey();
    }

    /** Nastepny poziom dla przedmiotu o poziomie cur (0 = nieulepszony) albo null gdy brak. */
    public Integer nextLevel(int cur) {
        if (levels.isEmpty()) return null;
        if (cur < levels.firstKey()) return levels.firstKey();
        return levels.containsKey(cur + 1) ? Integer.valueOf(cur + 1) : null;
    }

    public Level level(int lvl) {
        return levels.get(lvl);
    }

    /** Wartosc enchantu: baza + krok * (poziom - pierwszy poziom), z ograniczeniem cap. */
    public Map<String, Integer> enchantsFor(int level, int cap) {
        Map<String, Integer> out = new LinkedHashMap<>();
        long add = (long) step * (Math.max(level, firstLevel()) - firstLevel());
        for (Map.Entry<String, Integer> e : enchants.entrySet()) {
            long v = e.getValue() + add;
            out.put(e.getKey(), (int) Math.max(1, Math.min(cap, v)));
        }
        return out;
    }

    public String id() { return id; }
    public String display() { return display; }
    public void setDisplay(String display) { this.display = display; }
    public int slot() { return slot; }
    public void setSlot(int slot) { this.slot = slot; }
    public Material icon() { return icon; }
    public void setIcon(Material icon) { this.icon = icon; }
    /** Klasy dopasowania oddzielone przecinkami, np. "HEAD,HELMET". */
    public String klasa() { return String.join(",", classes); }
    public void setKlasa(String klasa) {
        classes.clear();
        if (klasa == null) return;
        for (String p : klasa.split(",")) {
            String t = p.trim().toUpperCase(Locale.ROOT);
            if (!t.isEmpty()) classes.add(t);
        }
    }
    public boolean exact() { return exact; }
    public void setExact(boolean exact) { this.exact = exact; }
    public int step() { return step; }
    public void setStep(int step) { this.step = Math.max(0, step); }
    public String gradFrom() { return gradFrom; }
    public String gradTo() { return gradTo; }
    public void setGradient(String from, String to) {
        if (Gradient.isHex(from)) this.gradFrom = from;
        if (Gradient.isHex(to)) this.gradTo = to;
    }
    public Map<String, Integer> enchants() { return enchants; }
    public TreeMap<Integer, Level> levels() { return levels; }
}
