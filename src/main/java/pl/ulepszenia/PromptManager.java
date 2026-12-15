package pl.ulepszenia;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Pozwala menu edytora zapytac gracza o wartosc przez czat. */
public class PromptManager implements Listener {

    private static final long TIMEOUT_MS = 90_000;

    private record Prompt(Consumer<String> handler, long expires) {}

    private final UlepszeniaPlugin plugin;
    private final Map<UUID, Prompt> prompts = new ConcurrentHashMap<>();

    public PromptManager(UlepszeniaPlugin plugin) {
        this.plugin = plugin;
    }

    public void ask(Player p, String question, Consumer<String> handler) {
        prompts.put(p.getUniqueId(), new Prompt(handler, System.currentTimeMillis() + TIMEOUT_MS));
        p.sendMessage(plugin.prefix() + Format.c(question));
        p.sendMessage(plugin.prefix() + Format.c("&8(napisz &canuluj &8aby przerwać, masz 90 sekund)"));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent e) {
        Prompt pr = prompts.remove(e.getPlayer().getUniqueId());
        if (pr == null) return;
        if (System.currentTimeMillis() > pr.expires()) return;

        e.setCancelled(true);
        final Player p = e.getPlayer();
        final String text = e.getMessage().trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline()) return;
            if (text.equalsIgnoreCase("anuluj")) {
                p.sendMessage(plugin.prefix() + Format.c("&7Anulowano."));
                return;
            }
            try {
                pr.handler().accept(text);
            } catch (Exception ex) {
                plugin.getLogger().warning("Blad w prompcie: " + ex);
                p.sendMessage(plugin.msg("blad"));
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        prompts.remove(e.getPlayer().getUniqueId());
    }
}
