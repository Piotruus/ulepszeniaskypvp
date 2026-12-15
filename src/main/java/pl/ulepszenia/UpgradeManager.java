package pl.ulepszenia;

import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Logika przedmiotow. Kategoria i poziom sa zapisane w samym przedmiocie (PersistentDataContainer):
 *  - przedmiot zniknie (smierc / usuniecie) -> ulepszasz od nowa,
 *  - schowasz do enderchesta -> zachowuje poziom.
 */
public class UpgradeManager {

    private final UlepszeniaPlugin plugin;
    private final NamespacedKey keyCat;
    private final NamespacedKey keyLevel;
    private final NamespacedKey keyEnch;

    public UpgradeManager(UlepszeniaPlugin plugin) {
        this.plugin = plugin;
        this.keyCat = new NamespacedKey(plugin, "kategoria");
        this.keyLevel = new NamespacedKey(plugin, "poziom");
        this.keyEnch = new NamespacedKey(plugin, "enchanty");
    }

    public static Enchantment enchantment(String key) {
        if (key == null || key.isEmpty()) return null;
        try {
            return Enchantment.getByKey(NamespacedKey.minecraft(key.toLowerCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private int cap() {
        return Math.max(1, Math.min(32767, plugin.getConfig().getInt("max-enchant", 255)));
    }

    // ------------------------------------------------------------ poziomy

    public int getLevel(ItemStack item, Category cat) {
        if (item == null || cat == null || !item.hasItemMeta()) return 0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String c = pdc.get(keyCat, PersistentDataType.STRING);
        Integer l = pdc.get(keyLevel, PersistentDataType.INTEGER);
        if (c == null || l == null || !c.equals(cat.id())) return 0;
        return Math.max(0, l);
    }

    /**
     * Slot przedmiotu kategorii w ekwipunku gracza (0-35 inventory, 36-39 zbroja, 40 offhand).
     * Priorytet: przedmiot w rece, potem najwyzszy poziom. Enderchest nie jest skanowany.
     * Tylko pojedyncze przedmioty (amount == 1).
     */
    public int findSlot(Player p, Category cat) {
        PlayerInventory inv = p.getInventory();
        int held = inv.getHeldItemSlot();
        ItemStack h = inv.getItem(held);
        if (eligible(h, cat)) return held;

        int best = -1;
        int bestLvl = -1;
        for (int i = 0; i <= 40; i++) {
            ItemStack it = inv.getItem(i);
            if (!eligible(it, cat)) continue;
            int lvl = getLevel(it, cat);
            if (lvl > bestLvl) {
                bestLvl = lvl;
                best = i;
            }
        }
        return best;
    }

    private boolean eligible(ItemStack it, Category cat) {
        return it != null && it.getAmount() == 1 && cat.matches(it.getType());
    }

    // ------------------------------------------------------------ wyglad

    private String[] style(String key) {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("enchanty." + key);
        String fallback = key.isEmpty() ? key : Character.toUpperCase(key.charAt(0)) + key.substring(1).replace('_', ' ');
        if (s == null) return new String[]{fallback, "•", "#ffffff", "#bbbbbb"};
        return new String[]{
                s.getString("nazwa", fallback),
                s.getString("ikona", "•"),
                s.getString("od", "#ffffff"),
                s.getString("do", "#bbbbbb")
        };
    }

    /** Linie enchantow w gradiencie. fromLevel > 0 => "stare ➜ nowe". */
    public List<String> enchantLines(Category cat, int level, int fromLevel) {
        Map<String, Integer> now = cat.enchantsFor(level, cap());
        Map<String, Integer> old = fromLevel > 0 ? cat.enchantsFor(fromLevel, cap()) : null;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> e : now.entrySet()) {
            String[] st = style(e.getKey());
            String text = st[0] + " " + (old != null ? old.getOrDefault(e.getKey(), 0) : e.getValue());
            StringBuilder sb = new StringBuilder();
            sb.append(ChatColor.RESET).append(ChatColor.DARK_GRAY).append("[")
              .append(Gradient.color(Gradient.parse(st[2], Color.WHITE))).append(st[1])
              .append(ChatColor.DARK_GRAY).append("] ")
              .append(Gradient.apply(text, st[2], st[3], false));
            if (old != null) {
                sb.append(ChatColor.DARK_GRAY).append(" ➜ ").append(ChatColor.GREEN).append(e.getValue());
            }
            lines.add(sb.toString());
        }
        return lines;
    }

    /** Pelna nazwa poziomu z gradientem (bez gwiazdki). */
    public String gradientName(Category cat, int level) {
        Category.Level l = cat.level(level);
        String raw = l == null ? null : l.name();
        if (raw != null && !raw.isBlank()) {
            if (raw.contains("&") || raw.contains("§")) {
                return ChatColor.translateAlternateColorCodes('&', raw);
            }
            return Gradient.apply(raw, cat.gradFrom(), cat.gradTo(), true);
        }
        return Gradient.apply(cat.display(), cat.gradFrom(), cat.gradTo(), true);
    }

    public String displayName(Category cat, int level) {
        return ChatColor.RESET + gradientName(cat, level) + " " + ChatColor.GOLD + "★" + level;
    }

    public List<String> lore(Category cat, int level) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.RESET.toString());
        lore.addAll(enchantLines(cat, level, 0));
        lore.add(ChatColor.RESET.toString());
        lore.add(ChatColor.RESET + Gradient.apply("Poziom ulepszenia ★" + level, "#ffd700", "#ff8c00", false));
        return lore;
    }

    // ------------------------------------------------------------ nakladanie

    /** Nadaje enchanty, nazwe i opis oraz zapisuje kategorie/poziom w PDC. Zwraca false przy bledzie. */
    public boolean apply(ItemStack item, Category cat, int level) {
        if (item == null || cat == null) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        String old = pdc.get(keyEnch, PersistentDataType.STRING);
        if (old != null && !old.isEmpty()) {
            for (String k : old.split(",")) {
                Enchantment en = enchantment(k);
                if (en != null) meta.removeEnchant(en);
            }
        }

        StringJoiner applied = new StringJoiner(",");
        for (Map.Entry<String, Integer> e : cat.enchantsFor(level, cap()).entrySet()) {
            Enchantment en = enchantment(e.getKey());
            if (en == null) {
                plugin.getLogger().warning("Nieznany enchant w kategorii " + cat.id() + ": " + e.getKey());
                continue;
            }
            meta.addEnchant(en, e.getValue(), true);
            applied.add(e.getKey());
        }

        meta.setDisplayName(displayName(cat, level));
        meta.setLore(lore(cat, level));
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        pdc.set(keyCat, PersistentDataType.STRING, cat.id());
        pdc.set(keyLevel, PersistentDataType.INTEGER, level);
        pdc.set(keyEnch, PersistentDataType.STRING, applied.toString());
        item.setItemMeta(meta);
        return true;
    }
}
