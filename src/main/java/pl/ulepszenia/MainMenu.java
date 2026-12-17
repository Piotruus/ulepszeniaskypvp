package pl.ulepszenia;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Glowne menu /ulepsz (54 sloty) w stylu sklepu z ulepszeniami. LPM = ulepsz, PPM = podglad poziomow. */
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
        String bal = "";
        try {
            bal = Format.money(plugin.economy().getBalance(player));
        } catch (RuntimeException ignored) {
            bal = "?";
        }
        return item(Material.OAK_SIGN, "&6&lUlepszanie",
                "&7Ulepszaj swój sprzęt za pieniądze.",
                "",
                "&aLPM &7- ulepsz przedmiot",
                "&ePPM &7- sprawdź poziomy",
                "",
                "&7Twoje pieniądze: &a" + bal);
    }

    private double minPrice(double base) {
        double min = Double.MAX_VALUE;
        for (CategoryManager.Chance ch : plugin.categories().chances()) {
            min = Math.min(min, plugin.categories().price(base, ch));
        }
        return min == Double.MAX_VALUE ? base : min;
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
        if (!maxed) {
            double min = minPrice(data.price());
            lore.add("&7Cena: &a" + Format.money(data.price())
                    + (min < data.price() ? " &8(już od " + Format.money(min) + ")" : ""));
        } else {
            lore.add("&e✔ Posiadasz maksymalny poziom");
        }
        lore.add("&7Nazwa itemka: " + plugin.upgrades().displayName(c, show));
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

        int idx = plugin.upgrades().findSlot(player, c);
        if (idx < 0) {
            player.sendMessage(plugin.msg("brak-przedmiotu"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        int lvl = plugin.upgrades().getLevel(player.getInventory().getItem(idx), c);
        if (c.nextLevel(lvl) == null) {
            player.sendMessage(plugin.msg(c.maxLevel() == 0 ? "brak-ulepszenia" : "maks-poziom"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
        later(() -> new ConfirmMenu(plugin, player, c.id(), lvl).open());
    }
}
