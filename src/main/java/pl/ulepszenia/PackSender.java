package pl.ulepszenia;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Wysyla paczke zasobow graczom (opcjonalnie) - dziala rownolegle z inna paczka serwera. */
public class PackSender implements Listener {

    private static final UUID PACK_ID = UUID.nameUUIDFromBytes("ulepszenia-resourcepack".getBytes(StandardCharsets.UTF_8));

    private final UlepszeniaPlugin plugin;

    public PackSender(UlepszeniaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean configured() {
        String url = plugin.getConfig().getString("paczka.url", "");
        return url != null && url.startsWith("http");
    }

    /** Zwraca null gdy OK, w przeciwnym razie tekst bledu. */
    public String send(Player p) {
        String url = plugin.getConfig().getString("paczka.url", "");
        if (url == null || !url.startsWith("http")) return "Brak paczka.url w config.yml.";
        byte[] hash = parseSha1(plugin.getConfig().getString("paczka.sha1", ""));
        String prompt = ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString("paczka.komunikat", "&6Ulepszenia: paczka zasobów (menu i miecze)"));
        boolean force = plugin.getConfig().getBoolean("paczka.wymagana", false);
        try {
            p.addResourcePack(PACK_ID, url, hash, prompt, force);
            return null;
        } catch (RuntimeException ex) {
            return "Nie udało się wysłać paczki: " + ex.getMessage();
        }
    }

    static byte[] parseSha1(String hex) {
        if (hex == null) return null;
        String h = hex.trim();
        if (!h.matches("[0-9a-fA-F]{40}")) return null;
        byte[] out = new byte[20];
        for (int i = 0; i < 20; i++) out[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
        return out;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        if (!plugin.getConfig().getBoolean("paczka.wyslij-przy-wejsciu", false) || !configured()) return;
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) send(p);
        }, 40L);
    }
}
