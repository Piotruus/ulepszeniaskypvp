package pl.ulepszenia;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * Placeholdery PlaceholderAPI:
 *   %ulepszenia_set%               poziom seta (najnizszy z noszonych czesci, 0 gdy brakuje czesci)
 *   %ulepszenia_set_czesci%        ile czesci seta jest ulepszonych (0-4)
 *   %ulepszenia_miecz%             poziom miecza (kazda kategoria: %ulepszenia_<id>%)
 *   %ulepszenia_poziom_<id>%       to samo co wyzej
 *   %ulepszenia_<id>_nazwa%        nazwa poziomu z gradientem
 *   %ulepszenia_<id>_nazwa_plain%  nazwa poziomu bez kolorow
 *   %ulepszenia_<id>_max%          maksymalny poziom kategorii
 */
public class UlepszeniaExpansion extends PlaceholderExpansion {

    private final UlepszeniaPlugin plugin;

    public UlepszeniaExpansion(UlepszeniaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "ulepszenia";
    }

    @Override
    public String getAuthor() {
        return "Ulepszenia";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer offline, String params) {
        if (params == null) return null;
        String key = params.toLowerCase(Locale.ROOT);

        Player p = offline == null ? null : offline.getPlayer();
        Snapshots.Snapshot s = p == null ? null : plugin.snapshots().get(p);

        switch (key) {
            case "set":
                return String.valueOf(s == null ? 0 : s.set());
            case "set_czesci":
                return String.valueOf(s == null ? 0 : s.parts());
            default:
                break;
        }

        if (key.startsWith("poziom_")) key = key.substring("poziom_".length());

        if (key.endsWith("_nazwa_plain")) {
            String id = key.substring(0, key.length() - "_nazwa_plain".length());
            if (plugin.categories().get(id) == null) return null;
            return s == null ? "" : s.plain().getOrDefault(id, "");
        }
        if (key.endsWith("_nazwa")) {
            String id = key.substring(0, key.length() - "_nazwa".length());
            if (plugin.categories().get(id) == null) return null;
            return s == null ? "" : s.names().getOrDefault(id, "");
        }
        if (key.endsWith("_max")) {
            Category c = plugin.categories().get(key.substring(0, key.length() - "_max".length()));
            return c == null ? null : String.valueOf(c.maxLevel());
        }
        Category c = plugin.categories().get(key);
        if (c == null) return null;
        return String.valueOf(s == null ? 0 : s.levels().getOrDefault(c.id(), 0));
    }
}
