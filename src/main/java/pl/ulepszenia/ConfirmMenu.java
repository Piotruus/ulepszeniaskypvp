package pl.ulepszenia;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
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
import java.util.concurrent.ThreadLocalRandom;

/** Drugie menu: wybor szansy powodzenia (50% / 75% / 100%) z cenami dopasowanymi do szansy. */
public class ConfirmMenu extends Menu {

    private static final int[][] LAYOUT = {{}, {13}, {12, 14}, {11, 13, 15}, {10, 12, 14, 16}, {10, 12, 13, 14, 16}};
    private static final int BACK_SLOT = 22;
    private static final int PREVIEW_SLOT = 4;

    private final String catId;
    private final int expectedLevel;

    public ConfirmMenu(UlepszeniaPlugin plugin, Player player, String catId, int expectedLevel) {
        super(plugin, player);
        this.catId = catId;
        this.expectedLevel = expectedLevel;
    }

    @Override
    public void open() {
        Category cat = plugin.categories().get(catId);
        if (cat == null) {
            player.sendMessage(plugin.msg("blad"));
            return;
        }
        int idx = plugin.upgrades().findSlot(player, cat);
        Integer nl = cat.nextLevel(expectedLevel);
        Category.Level next = nl == null ? null : cat.level(nl);
        if (idx < 0 || next == null) {
            player.sendMessage(plugin.msg(idx < 0 ? "brak-przedmiotu" : "maks-poziom"));
            return;
        }
        if (art()) createArt(27, "szanse", "\uF820\uE002");
        else create(27, title("gui.tytul-szanse", "&8Ulepszanie - wybierz szansę"));
        render(cat, idx, next);
        player.openInventory(inv);
    }

    private List<CategoryManager.Chance> chances() {
        List<CategoryManager.Chance> all = plugin.categories().chances();
        return all.size() > 5 ? all.subList(0, 5) : all;
    }

    private void render(Category cat, int idx, Category.Level next) {
        if (!art()) fillStyle(3);
        Integer nlv = cat.nextLevel(expectedLevel);
        int nextLvl = nlv == null ? expectedLevel : nlv;

        ItemStack real = player.getInventory().getItem(idx);
        ItemStack preview = plugin.upgrades().shopItem(cat, nextLvl);
        ItemMeta pm = preview.getItemMeta();
        if (pm != null) {
            pm.setDisplayName(plugin.upgrades().displayName(cat, nextLvl));
            List<String> lore = new ArrayList<>();
            lore.add(Format.c("&7Ulepszenie " + (expectedLevel > 0 ? "&6★" + expectedLevel : "&8brak") + " &8➜ &6★" + nextLvl));
            lore.add("");
            for (String s : plugin.upgrades().enchantLines(cat, nextLvl, expectedLevel > 0 ? expectedLevel : 0)) {
                lore.add(Format.c(s));
            }
            pm.setLore(lore);
            pm.addItemFlags(ItemFlag.values());
            preview.setItemMeta(pm);
        }
        inv.setItem(PREVIEW_SLOT, preview);

        List<CategoryManager.Chance> list = chances();
        int[] slots = LAYOUT[Math.min(list.size(), 5)];
        double refund = refundPercent();
        for (int i = 0; i < list.size() && i < slots.length; i++) {
            CategoryManager.Chance ch = list.get(i);
            double price = plugin.categories().price(next.price(), ch);
            boolean can = price <= 0 || plugin.economy().has(player, price);
            String col = ch.percent() >= 100 ? "&a" : ch.percent() >= 75 ? "&e" : ch.percent() >= 50 ? "&6" : "&c";
            Material mat = ch.percent() >= 100 ? Material.LIME_CONCRETE
                    : ch.percent() >= 75 ? Material.YELLOW_CONCRETE
                    : ch.percent() >= 50 ? Material.ORANGE_CONCRETE : Material.RED_CONCRETE;

            List<String> lore = new ArrayList<>();
            lore.add("&7Szansa powodzenia: " + col + "&l" + ch.percent() + "%");
            lore.add("&7Cena: " + (can ? "&a" : "&c") + Format.money(price));
            lore.add("");
            if (ch.percent() >= 100) {
                lore.add("&aGwarantowany sukces!");
            } else {
                double lost = price - price * refund / 100.0;
                lore.add("&cPrzy porażce tracisz &e" + Format.money(lost));
            }
            lore.add("");
            lore.add(can ? "&aKliknij, aby ulepszyć" : "&cNie stać Cię na tę opcję");
            inv.setItem(slots[i], itemL(mat, col + "&l" + ch.percent() + "% szans", lore));
        }
        if (!art()) inv.setItem(BACK_SLOT, item(Material.ARROW, "&7Powrót"));
    }

    private double refundPercent() {
        return Math.max(0, Math.min(100, plugin.getConfig().getDouble("porazka.zwrot-procent", 0)));
    }

    @Override
    public void click(InventoryClickEvent e) {
        if (!e.getClick().isLeftClick()) return;
        int slot = e.getRawSlot();
        if (slot == BACK_SLOT) {
            later(() -> new MainMenu(plugin, player).open());
            return;
        }
        List<CategoryManager.Chance> list = chances();
        int[] slots = LAYOUT[Math.min(list.size(), 5)];
        for (int i = 0; i < list.size() && i < slots.length; i++) {
            if (slots[i] == slot) {
                perform(list.get(i));
                return;
            }
        }
    }

    private void backToMain() {
        later(() -> new MainMenu(plugin, player).open());
    }

    private void perform(CategoryManager.Chance ch) {
        Category cat = plugin.categories().get(catId);
        if (cat == null) {
            player.sendMessage(plugin.msg("blad"));
            later(player::closeInventory);
            return;
        }
        int idx = plugin.upgrades().findSlot(player, cat);
        if (idx < 0) {
            player.sendMessage(plugin.msg("brak-przedmiotu"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            backToMain();
            return;
        }
        ItemStack current = player.getInventory().getItem(idx);
        int lvl = plugin.upgrades().getLevel(current, cat);
        if (lvl != expectedLevel) {
            player.sendMessage(plugin.msg("przedmiot-zmieniony"));
            backToMain();
            return;
        }
        Integer nl = cat.nextLevel(lvl);
        Category.Level next = nl == null ? null : cat.level(nl);
        if (nl == null || next == null) {
            player.sendMessage(plugin.msg("maks-poziom"));
            backToMain();
            return;
        }

        double price = plugin.categories().price(next.price(), ch);
        Economy eco = plugin.economy();
        if (price > 0) {
            if (!eco.has(player, price)) {
                player.sendMessage(plugin.msg("brak-kasy", "cena", Format.money(price)));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                return;
            }
            EconomyResponse r = eco.withdrawPlayer(player, price);
            if (!r.transactionSuccess()) {
                player.sendMessage(plugin.msg("brak-kasy", "cena", Format.money(price)));
                return;
            }
        }

        boolean success = ch.percent() >= 100 || ThreadLocalRandom.current().nextDouble() * 100.0 < ch.percent();
        int newLevel = nl;
        String name = plugin.upgrades().gradientName(cat, newLevel);
        String percent = String.valueOf(ch.percent());

        if (success) {
            boolean ok = false;
            try {
                ItemStack upgraded = current.clone();
                ok = plugin.upgrades().apply(upgraded, cat, newLevel);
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

            player.sendTitle(plugin.raw("sukces-tytul"),
                    plugin.raw("sukces-podtytul", "przedmiot", name, "poziom", String.valueOf(newLevel), "szansa", percent),
                    10, 70, 20);
            player.sendMessage(plugin.msg("sukces-czat", "przedmiot", name, "poziom", String.valueOf(newLevel),
                    "szansa", percent, "cena", Format.money(price)));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);

            announce(name, newLevel, ch.percent());
        } else {
            double back = price * refundPercent() / 100.0;
            if (back > 0) eco.depositPlayer(player, back);
            double lost = price - back;

            player.sendTitle(plugin.raw("porazka-tytul"),
                    plugin.raw("porazka-podtytul", "przedmiot", name, "szansa", percent),
                    10, 60, 20);
            player.sendMessage(plugin.msg("porazka-czat", "przedmiot", name, "szansa", percent,
                    "cena", Format.money(lost), "poziom", String.valueOf(newLevel)));
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.8f, 0.7f);
        }
        backToMain();
    }

    /** Tytul + wiadomosc dla WSZYSTKICH graczy, gdy komus uda sie ulepszenie z niska szansa. */
    private void announce(String name, int level, int percent) {
        if (!plugin.getConfig().getBoolean("ogloszenia.wlaczone", true)) return;
        if (percent >= 100 || percent > plugin.getConfig().getInt("ogloszenia.maks-szansa", 50)) return;

        String[] kv = {"gracz", player.getName(), "przedmiot", name, "poziom", String.valueOf(level),
                "szansa", String.valueOf(percent)};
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
