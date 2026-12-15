package pl.ulepszenia;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Edycja poziomow kategorii: LPM = cena, PPM = nazwa, SHIFT+PPM = usun (tylko ostatni). */
public class LevelEditorMenu extends Menu {

    private static final int PREV = 45;
    private static final int NEXT = 53;
    private static final int ADD = 47;
    private static final int BACK = CLOSE_SLOT;

    private final String catId;
    private int page;

    public LevelEditorMenu(UlepszeniaPlugin plugin, Player player, String catId, int page) {
        super(plugin, player);
        this.catId = catId;
        this.page = page;
    }

    @Override
    public void open() {
        if (!player.hasPermission("ulepszenia.admin")) {
            player.sendMessage(plugin.msg("brak-uprawnien"));
            return;
        }
        Category c = plugin.categories().get(catId);
        if (c == null) return;
        create(54, Format.c("&8Poziomy: &f" + c.id()));
        render(c);
        player.openInventory(inv);
    }

    private int pages(Category c) {
        return Math.max(1, (c.levels().size() + GRID.length - 1) / GRID.length);
    }

    private void render(Category c) {
        fillFrame(6);
        int pages = pages(c);
        page = Math.max(0, Math.min(page, pages - 1));
        List<Integer> lv = new ArrayList<>(c.levels().keySet());

        for (int i = 0; i < GRID.length; i++) {
            int li = page * GRID.length + i;
            if (li >= lv.size()) break;
            int lvl = lv.get(li);
            Category.Level data = c.level(lvl);
            if (data == null) continue;

            ItemStack it = new ItemStack(c.icon());
            ItemMeta meta = it.getItemMeta();
            if (meta == null) continue;
            meta.setDisplayName(plugin.upgrades().displayName(c, lvl));
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(Format.c("&7Cena (100%): &a" + Format.money(data.price()) + " &8(" + (long) data.price() + ")"));
            lore.add(Format.c("&7Własna nazwa: &f" + (data.name() == null ? "&8brak" : data.name())));
            lore.add("");
            for (String s : plugin.upgrades().enchantLines(c, lvl, 0)) lore.add(Format.c(s));
            lore.add("");
            lore.add(Format.c("&eLPM &7- zmień cenę"));
            lore.add(Format.c("&ePPM &7- zmień nazwę (&f-&7 = reset)"));
            if (lvl == c.maxLevel()) lore.add(Format.c("&cSHIFT+PPM &7- usuń poziom"));
            meta.setLore(lore);
            meta.addItemFlags(ItemFlag.values());
            it.setItemMeta(meta);
            inv.setItem(GRID[i], it);
        }

        inv.setItem(4, item(Material.PAPER, "&6" + c.display() + " &7- poziomy: &f" + c.maxLevel(),
                "&7Strona &f" + (page + 1) + "&7/&f" + pages));
        inv.setItem(ADD, item(Material.EMERALD, "&aDodaj poziom &f" + (c.maxLevel() + 1), "&7Kliknij i wpisz cenę."));
        inv.setItem(BACK, item(Material.ARROW, "&7Powrót"));
        if (page > 0) inv.setItem(PREV, item(Material.SPECTRAL_ARROW, "&e« Poprzednia strona"));
        if (page < pages - 1) inv.setItem(NEXT, item(Material.SPECTRAL_ARROW, "&eNastępna strona »"));
    }

    private void reopen() {
        new LevelEditorMenu(plugin, player, catId, page).open();
    }

    @Override
    public void click(InventoryClickEvent e) {
        if (!requireAdmin()) return;
        Category c = plugin.categories().get(catId);
        if (c == null) {
            later(() -> new EditorMenu(plugin, player, 0).open());
            return;
        }
        int slot = e.getRawSlot();

        if (slot == BACK) {
            later(() -> new CategoryEditorMenu(plugin, player, catId).open());
            return;
        }
        if (slot == PREV && page > 0) {
            page--;
            render(c);
            return;
        }
        if (slot == NEXT && page < pages(c) - 1) {
            page++;
            render(c);
            return;
        }
        if (slot == ADD) {
            prompt("&eWpisz cenę poziomu &f" + (c.maxLevel() + 1) + "&e:", text -> {
                Double price = Format.parseMoney(text);
                String err = price == null ? "Podaj poprawną cenę." : plugin.categories().setLevel(c, c.maxLevel() + 1, price);
                say(err == null ? "&aDodano poziom." : "&c" + err);
                reopen();
            });
            return;
        }

        int gi = -1;
        for (int i = 0; i < GRID.length; i++) if (GRID[i] == slot) gi = i;
        if (gi < 0) return;
        List<Integer> lv = new ArrayList<>(c.levels().keySet());
        int li = page * GRID.length + gi;
        if (li >= lv.size()) return;
        final int lvl = lv.get(li);

        if (e.getClick().isLeftClick()) {
            prompt("&eWpisz nową cenę poziomu &f" + lvl + "&e:", text -> {
                Double price = Format.parseMoney(text);
                String err = price == null ? "Podaj poprawną cenę." : plugin.categories().setLevel(c, lvl, price);
                say(err == null ? "&aZmieniono cenę." : "&c" + err);
                reopen();
            });
        } else if (e.getClick().isShiftClick() && e.getClick().isRightClick()) {
            String err = plugin.categories().removeLevel(c, lvl);
            say(err == null ? "&aUsunięto poziom " + lvl + "." : "&c" + err);
            render(c);
        } else if (e.getClick().isRightClick()) {
            prompt("&eWpisz nazwę poziomu &f" + lvl + " &e(możesz użyć kodów &, &f-&e = reset do gradientu):", text -> {
                String name = text.equals("-") ? null : text;
                String err = plugin.categories().setLevelName(c, lvl, name);
                say(err == null ? "&aZmieniono nazwę." : "&c" + err);
                reopen();
            });
        }
    }
}
