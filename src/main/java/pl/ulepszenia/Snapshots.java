package pl.ulepszenia;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache poziomow graczy dla placeholderow. Odswiezany co kilka tickow na glownym watku,
 * dzieki czemu placeholdery mozna bezpiecznie czytac takze z watkow asynchronicznych (tab, scoreboard).
 */
public class Snapshots implements Listener {

    public record Snapshot(Map<String, Integer> levels, Map<String, String> names, Map<String, String> plain,
                           int set, int parts) {
        static Snapshot empty() {
            return new Snapshot(Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap(), 0, 0);
        }
    }

    private static final Snapshot EMPTY = Snapshot.empty();

    private final UlepszeniaPlugin plugin;
    private final Map<UUID, Snapshot> cache = new ConcurrentHashMap<>();

    public Snapshots(UlepszeniaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        long interval = Math.max(5, plugin.getConfig().getLong("placeholdery.odswiezanie-ticki", 20));
        Bukkit.getScheduler().runTaskTimer(plugin, this::refreshAll, 20L, interval);
    }

    private void refreshAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            try {
                cache.put(p.getUniqueId(), compute(p));
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("Blad odswiezania poziomow gracza " + p.getName() + ": " + ex);
            }
        }
    }

    /** Snapshot gracza; poza glownym watkiem zwraca ostatnio zapisany (albo pusty). */
    public Snapshot get(Player p) {
        Snapshot s = cache.get(p.getUniqueId());
        if (s != null) return s;
        if (Bukkit.isPrimaryThread()) {
            s = compute(p);
            cache.put(p.getUniqueId(), s);
            return s;
        }
        return EMPTY;
    }

    private Snapshot compute(Player p) {
        UpgradeManager um = plugin.upgrades();
        PlayerInventory inv = p.getInventory();

        Map<String, Integer> best = new LinkedHashMap<>();
        for (int i = 0; i <= 40; i++) {
            UpgradeManager.Tag t = um.readTag(inv.getItem(i));
            if (t != null) best.merge(t.category(), t.level(), Math::max);
        }

        Map<String, Integer> levels = new LinkedHashMap<>();
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, String> plain = new LinkedHashMap<>();
        for (Category c : plugin.categories().all()) {
            int lvl = best.getOrDefault(c.id(), 0);
            levels.put(c.id(), lvl);
            if (lvl > 0 && c.level(lvl) != null) {
                String n = um.gradientName(c, lvl);
                names.put(c.id(), n);
                plain.put(c.id(), ChatColor.stripColor(n));
            } else {
                names.put(c.id(), "");
                plain.put(c.id(), "");
            }
        }

        // poziom seta = najnizszy poziom z noszonych czesci (0 gdy brakuje ktorejs)
        List<String> setIds = plugin.getConfig().getStringList("set.kategorie");
        if (setIds.isEmpty()) setIds = List.of("helm", "napiersnik", "spodnie", "buty");
        Map<String, Integer> worn = new LinkedHashMap<>();
        for (ItemStack it : inv.getArmorContents()) {
            UpgradeManager.Tag t = um.readTag(it);
            if (t != null) worn.merge(t.category(), t.level(), Math::max);
        }
        int min = Integer.MAX_VALUE;
        int parts = 0;
        int counted = 0;
        for (String id : setIds) {
            if (plugin.categories().get(id) == null) continue;
            counted++;
            int l = worn.getOrDefault(id.toLowerCase(java.util.Locale.ROOT), 0);
            if (l > 0) parts++;
            min = Math.min(min, l);
        }
        int set = (counted == 0 || min == Integer.MAX_VALUE) ? 0 : min;
        return new Snapshot(levels, names, plain, set, parts);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (p.isOnline()) cache.put(p.getUniqueId(), compute(p));
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        cache.remove(e.getPlayer().getUniqueId());
    }
}
