package pl.ulepszenia;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Podglad wszystkich poziomow kategorii (PPM). Poziomy uklada sie automatycznie na srodku
 * (do 28 na strone), strzalki stron w rogach (45 i 53), przycisk powrotu pod slotem 49.
 */
public class PreviewMenu extends Menu {

    private static final int PREV = 45;
    private static final int NEXT = 53;
    private static final int BACK = CLOSE_SLOT;
    private static final int PER_PAGE = 28;

    private final String catId;
    private int page;

    public PreviewMenu(UlepszeniaPlugin plugin, Player player, String catId, int page) {
        super(plugin, player);
        this.catId = catId;
        this.page = page;
    }

    @Override
    public void open() {
        Category c = plugin.categories().get(catId);
        if (c == null) return;
        create(54, title("gui.tytul-podglad", "&8Ulepszanie"));
        render(c);
        player.openInventory(inv);
    }

    private int pages(Category c) {
        return Math.max(1, (c.levels().size() + PER_PAGE - 1) / PER_PAGE);
    }

    /** Pozycje elementow na stronie: wysrodkowane w poziomie i w pionie (7 kolumn x 4 rzedy). */
    static int[] layout(int count) {
        int[] pos = new int[count];
        if (count <= 0) return pos;
        int rows = (count + 6) / 7;
        int startRow = 1 + (4 - rows) / 2;
        int k = 0;
        for (int r = 0; r < rows; r++) {
            int n = Math.min(7, count - r * 7);
            int startCol = 1 + (7 - n) / 2;
            for (int j = 0; j < n; j++) pos[k++] = (startRow + r) * 9 + startCol + j;
        }
        return pos;
    }

    private void render(Category c) {
        fillStyle(6);
        int pages = pages(c);
        page = Math.max(0, Math.min(page, pages - 1));

        int idx = plugin.upgrades().findSlot(player, c);
        int cur = idx < 0 ? 0 : plugin.upgrades().getLevel(player.getInventory().getItem(idx), c);
        Integer nextLvl = c.nextLevel(cur);

        List<Integer> lv = new ArrayList<>(c.levels().keySet());
        int from = page * PER_PAGE;
        int count = Math.max(0, Math.min(PER_PAGE, lv.size() - from));
        int[] pos = layout(count);
        for (int i = 0; i < count; i++) {
            inv.setItem(pos[i], levelItem(c, lv.get(from + i), cur, nextLvl));
        }

        inv.setItem(4, item(Material.OAK_SIGN, "&6&l" + c.display(),
                "&7Strona &f" + (page + 1) + "&7/&f" + pages,
                "&7Twój poziom: " + (cur > 0 ? "&6★" + cur : "&8brak")));
        inv.setItem(BACK, item(Material.BARRIER, "&c&lPowrót"));
        if (page > 0) inv.setItem(PREV, item(Material.SPECTRAL_ARROW, "&e« Poprzednia strona"));
        if (page < pages - 1) inv.setItem(NEXT, item(Material.SPECTRAL_ARROW, "&eNastępna strona »"));
    }

    private ItemStack levelItem(Category c, int lvl, int cur, Integer nextLvl) {
        Category.Level data = c.level(lvl);
        ItemStack it = plugin.upgrades().shopItem(c, lvl);
        ItemMeta meta = it.getItemMeta();
        if (meta == null || data == null) return it;

        meta.setDisplayName(plugin.upgrades().displayName(c, lvl));
        List<String> lore = new ArrayList<>();
        lore.add("");
        for (String s : plugin.upgrades().enchantLines(c, lvl, 0)) lore.add(Format.c(s));
        lore.add("");
        lore.add(Format.c("&7Cena: &a" + Format.money(data.price())));
        List<CategoryManager.Chance> chances = plugin.categories().chances();
        if (chances.size() > 1) {
            StringBuilder sb = new StringBuilder("&7Inne szanse: ");
            for (CategoryManager.Chance ch : chances) {
                if (ch.percent() >= 100) continue;
                sb.append("&e").append(ch.percent()).append("% &8= &a")
                  .append(Format.money(plugin.categories().price(data.price(), ch))).append("  ");
            }
            lore.add(Format.c(sb.toString().trim()));
        }
        lore.add(Format.c("&7Nazwa itemka: " + plugin.upgrades().displayName(c, lvl)));
        lore.add("");
        if (lvl <= cur) {
            lore.add(Format.c("&a✔ Posiadasz ten poziom"));
            addGlint(meta);
        } else if (nextLvl != null && lvl == nextLvl) {
            lore.add(Format.c("&e➜ Następny poziom"));
        } else {
            lore.add(Format.c("&8✘ Zablokowany"));
        }
        meta.setLore(lore);
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    static void addGlint(ItemMeta meta) {
        Enchantment en = UpgradeManager.enchantment("unbreaking");
        if (en != null) meta.addEnchant(en, 1, true);
    }

    @Override
    public void click(InventoryClickEvent e) {
        Category c = plugin.categories().get(catId);
        if (c == null) {
            later(player::closeInventory);
            return;
        }
        int slot = e.getRawSlot();
        if (slot == BACK) {
            later(() -> new MainMenu(plugin, player).open());
        } else if (slot == PREV && page > 0) {
            page--;
            render(c);
        } else if (slot == NEXT && page < pages(c) - 1) {
            page++;
            render(c);
        }
    }
}
