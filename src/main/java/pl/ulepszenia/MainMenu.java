package pl.ulepszenia;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Glowne menu /ulepsz (54 sloty). LPM = ulepszanie, PPM = podglad poziomow. */
public class MainMenu extends Menu {

    public MainMenu(UlepszeniaPlugin plugin, Player player) {
        super(plugin, player);
    }

    @Override
    public void open() {
        create(54, Gradient.apply("✦ ULEPSZENIA ✦", "#ffd700", "#ff4b4b", true));
        render();
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.6f, 1.4f);
    }

    private void render() {
        fillFrame(6);
        for (Category c : plugin.categories().all()) {
            if (c.slot() < 0 || c.slot() > 53 || c.slot() == CLOSE_SLOT) continue;
            inv.setItem(c.slot(), icon(c));
        }
        inv.setItem(CLOSE_SLOT, item(Material.BARRIER, "&c&lZamknij"));
    }

    private ItemStack icon(Category c) {
        String typeName = Gradient.apply(c.display(), c.gradFrom(), c.gradTo(), true);
        int idx = plugin.upgrades().findSlot(player, c);
        ItemStack real = idx < 0 ? null : player.getInventory().getItem(idx);

        if (real == null) {
            return item(Material.BARRIER, typeName,
                    "&cNie masz tego przedmiotu w ekwipunku.",
                    "&8(enderchest nie jest liczony)",
                    "",
                    "&ePPM &7- podgląd poziomów");
        }

        int lvl = plugin.upgrades().getLevel(real, c);
        int next = lvl + 1;
        Category.Level nextData = c.level(next);

        List<String> lore = new ArrayList<>();
        lore.add("");
        if (lvl > 0) {
            lore.add("&7Aktualne ulepszenia:");
            lore.addAll(plugin.upgrades().enchantLines(c, lvl, 0));
        } else {
            lore.add("&8Przedmiot nie jest jeszcze ulepszony.");
        }
        lore.add("");
        if (nextData == null) {
            lore.add(c.maxLevel() == 0 ? "&cBrak ulepszeń w tej kategorii." : "&e✔ Maksymalny poziom!");
        } else {
            lore.add("&7Następny poziom &6★" + next + "&7:");
            lore.addAll(plugin.upgrades().enchantLines(c, next, lvl > 0 ? lvl : 0));
            lore.add("");
            lore.add("&7Cena od: &a" + Format.money(minPrice(nextData.price())));
            lore.add("");
            lore.add("&aLPM &7- ulepsz");
        }
        lore.add("&ePPM &7- podgląd poziomów");

        ItemStack it = real.clone();
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return it;
        meta.setDisplayName(Format.c(typeName + " &7— poziom &6★" + lvl));
        List<String> out = new ArrayList<>();
        for (String s : lore) out.add(Format.c(s));
        meta.setLore(out);
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    private double minPrice(double base) {
        double min = Double.MAX_VALUE;
        for (CategoryManager.Chance ch : plugin.categories().chances()) {
            min = Math.min(min, plugin.categories().price(base, ch));
        }
        return min == Double.MAX_VALUE ? base : min;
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
        if (c.level(lvl + 1) == null) {
            player.sendMessage(plugin.msg(c.maxLevel() == 0 ? "brak-ulepszenia" : "maks-poziom"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
        later(() -> new ConfirmMenu(plugin, player, c.id(), lvl).open());
    }
}
