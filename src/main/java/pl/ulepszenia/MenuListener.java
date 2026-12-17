package pl.ulepszenia;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Wspolny listener wszystkich menu pluginu - blokuje wyciaganie itemow i deleguje klikniecia. */
public class MenuListener implements Listener {

    private final UlepszeniaPlugin plugin;
    private final Map<UUID, Long> lastClick = new ConcurrentHashMap<>();

    public MenuListener(UlepszeniaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof Menu menu)) return;

        e.setCancelled(true);

        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!menu.isOwner(p)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != top) return;

        long now = System.currentTimeMillis();
        long cd = Math.max(0, plugin.getConfig().getLong("cooldown-klikniecia-ms", 200));
        Long last = lastClick.get(p.getUniqueId());
        if (last != null && now - last < cd) return;
        lastClick.put(p.getUniqueId(), now);

        try {
            menu.click(e);
        } catch (Exception ex) {
            plugin.getLogger().warning("Blad w menu " + menu.getClass().getSimpleName() + ": " + ex);
            ex.printStackTrace();
            p.sendMessage(plugin.msg("blad"));
            plugin.later(p::closeInventory);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        lastClick.remove(e.getPlayer().getUniqueId());
        plugin.artForced().remove(e.getPlayer().getUniqueId());
    }
}
