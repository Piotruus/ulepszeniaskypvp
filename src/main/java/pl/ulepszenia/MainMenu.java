package pl.ulepszenia;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Glowne menu /ulepsz (54 sloty). LPM = ulepszenie od razu (za pelna cene), PPM = podglad poziomow.
 */
public class MainMenu extends Menu {

    private static final int INFO_SLOT = 4;

    public MainMenu(UlepszeniaPlugin plugin, Player player) {
        super(plugin, player);
    }

    @Override
    public void open() {
        if (art()) createArt(54, "glowne", "\uF820\uE000");
        else create(54, title("gui.tytul-glowne", "&8Ulepszanie"));
        render();
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.6f, 1.4f);
    }

    private void render() {
        if (!art()) {
            fillStyle(6);
            inv.setItem(INFO_SLOT, info());
        }
        for (Category c : plugin.categories().all()) {
            if (c.slot() < 0 || c.slot() > 53 || c.slot() == CLOSE_SLOT) continue;
            inv.setItem(c.slot(), icon(c));
        }
        if (!art()) inv.setItem(CLOSE_SLOT, item(Material.BARRIER, "&c&lZamknij"));
    }

    private ItemStack info() {
        String bal;
        try {
            bal = Format.money(plugin.economy().getBalance(player));
        } catch (RuntimeException ignored) {
            bal = "?";
        }
        return item(Material.OAK_SIGN, "&6&lUlepszanie",
                "&7Ulepszaj swój sprzęt za pieniądze.",
                "",
                "&aLPM &7- ulepsz od razu",
                "&ePPM &7- sprawdź poziomy",
                "",
                "&7Twoje pieniądze: &a" + bal);
    }

    private ItemStack icon(Category c) {
        String typeName = Gradient.apply(c.display(), c.gradFrom(), c.gradTo(), true);
        if (c.levels().isEmpty()) {
            return item(c.icon(), typeName, "&cBrak ulepszeń w tej kategorii.");
        }

        int idx = plugin.upgrades().findSlot(player, c);
        ItemStack real = idx < 0 ? null : player.getInventory().getItem(idx);
        int lvl = real == null ? 0 : plugin.upgrades().getLevel(real, c);
        Integer nl = c.nextLevel(lvl);
        boolean maxed = nl == null;
        int show = maxed ? Math.min(Math.max(lvl, c.firstLevel()), c.maxLevel()) : nl;
        Category.Level data = c.level(show);
        if (data == null) {
            show = c.maxLevel();
            data = c.level(show);
        }

        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.addAll(plugin.upgrades().enchantLines(c, show, 0));
        lore.add("");
        lore.add("&7Poziom: &f" + show);
        if (!maxed) {
            lore.add("&7Cena: &a" + Format.money(data.price()));
        } else {
            lore.add("&e✔ Posiadasz maksymalny poziom");
        }
        if (lvl > 0) lore.add("&7Twój poziom: &6★" + lvl);
        lore.add("");
        if (real == null) {
            lore.add("&c✘ Nie masz tego przedmiotu w ekwipunku");
            lore.add("");
        }
        if (!maxed) lore.add("&a» Kliknij LPM, aby ulepszyć");
        lore.add("&a» Kliknij PPM, aby sprawdzić poziomy");

        ItemStack it = plugin.upgrades().shopItem(c, show);
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return it;
        meta.setDisplayName(plugin.upgrades().displayName(c, show));
        List<String> out = new ArrayList<>();
        for (String s : lore) out.add(Format.c(s));
        meta.setLore(out);
        meta.addItemFlags(ItemFlag.values());
        PreviewMenu.addGlint(meta);
        it.setItemMeta(meta);
        return it;
    }

    @Override
    public void click(InventoryClickEvent e) {
        int slot = e.getRawSlot();
        if (slot == CLOSE_SLOT) {
            later(player::closeInventory);
            return;
        }
        Category c = plugin.categories().bySlot(slot);
        if (c == null) return;

        if (e.getClick().isRightClick()) {
            later(() -> new PreviewMenu(plugin, player, c.id(), 0).open());
            return;
        }
        if (!e.getClick().isLeftClick()) return;
        upgrade(c);
    }

    private void no() {
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
    }

    /** Ulepsza od razu: sprawdza przedmiot i pieniadze, nakłada poziom, pokazuje komunikaty. */
    private void upgrade(Category c) {
        int idx = plugin.upgrades().findSlot(player, c);
        if (idx < 0) {
            player.sendMessage(plugin.msg("brak-przedmiotu"));
            no();
            return;
        }
        ItemStack current = player.getInventory().getItem(idx);
        int lvl = plugin.upgrades().getLevel(current, c);
        Integer nl = c.nextLevel(lvl);
        Category.Level data = nl == null ? null : c.level(nl);
        if (nl == null || data == null) {
            player.sendMessage(plugin.msg(c.maxLevel() == 0 ? "brak-ulepszenia" : "maks-poziom"));
            no();
            return;
        }

        double price = data.price();
        Economy eco = plugin.economy();
        if (price > 0) {
            if (!eco.has(player, price) || !eco.withdrawPlayer(player, price).transactionSuccess()) {
                player.sendMessage(plugin.msg("brak-kasy", "cena", Format.money(price)));
                no();
                return;
            }
        }

        boolean ok = false;
        try {
            ItemStack upgraded = current.clone();
            ok = plugin.upgrades().apply(upgraded, c, nl);
            if (ok) player.getInventory().setItem(idx, upgraded);
        } catch (RuntimeException ex) {
            plugin.getLogger().warning("Blad nakladania ulepszenia: " + ex);
        }
        if (!ok) {
            if (price > 0) eco.depositPlayer(player, price);
            player.sendMessage(plugin.msg("blad"));
            return;
        }
        player.updateInventory();

        String name = plugin.upgrades().gradientName(c, nl);
        String[] kv = {"przedmiot", name, "poziom", String.valueOf(nl), "cena", Format.money(price), "gracz", player.getName()};
        player.sendTitle(plugin.raw("sukces-tytul", kv), plugin.raw("sukces-podtytul", kv), 10, 70, 20);
        player.sendMessage(plugin.msg("sukces-czat", kv));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        announce(kv, nl);
        render();
    }

    /** Tytul + wiadomosc dla WSZYSTKICH graczy przy wysokich poziomach (config: ogloszenia). */
    private void announce(String[] kv, int level) {
        if (!plugin.getConfig().getBoolean("ogloszenia.wlaczone", true)) return;
        if (level < plugin.getConfig().getInt("ogloszenia.od-poziomu", 16)) return;
        String title = plugin.raw("ogloszenie-tytul", kv);
        String sub = plugin.raw("ogloszenie-podtytul", kv);
        String chat = plugin.raw("ogloszenie-czat", kv);
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.sendTitle(title, sub, 10, 80, 20);
            online.sendMessage(chat);
            online.playSound(online.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1f);
        }
    }
}
