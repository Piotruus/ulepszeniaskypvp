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

/** Podglad wszystkich poziomow kategorii (PPM). Uklad od slotu 10, 28 poziomow na strone. */
public class PreviewMenu extends Menu {

    private static final int PREV = 45;
    private static final int NEXT = 53;
    private static final int BACK = CLOSE_SLOT;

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
        create(54, Gradient.apply("Poziomy: " + c.display(), c.gradFrom(), c.gradTo(), true));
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

        int idx = plugin.upgrades().findSlot(player, c);
        int cur = idx < 0 ? 0 : plugin.upgrades().getLevel(player.getInventory().getItem(idx), c);

        List<Integer> lv = new ArrayList<>(c.levels().keySet());
        for (int i = 0; i < GRID.length; i++) {
            int li = page * GRID.length + i;
            if (li >= lv.size()) break;
            inv.setItem(GRID[i], levelItem(c, lv.get(li), cur));
        }

        inv.setItem(4, item(Material.PAPER, "&6Strona &f" + (page + 1) + "&7/&f" + pages,
                "&7Twój poziom: &6★" + cur));
        inv.setItem(BACK, item(Material.ARROW, "&7Powrót"));
        if (page > 0) inv.setItem(PREV, item(Material.SPECTRAL_ARROW, "&e« Poprzednia strona"));
        if (page < pages - 1) inv.setItem(NEXT, item(Material.SPECTRAL_ARROW, "&eNastępna strona »"));
    }

    private ItemStack levelItem(Category c, int lvl, int cur) {
        Category.Level data = c.level(lvl);
        ItemStack it = new ItemStack(c.icon());
        ItemMeta meta = it.getItemMeta();
        if (meta == null || data == null) return it;

        meta.setDisplayName(plugin.upgrades().displayName(c, lvl));
        List<String> lore = new ArrayList<>();
        lore.add("");
        for (String s : plugin.upgrades().enchantLines(c, lvl, 0)) lore.add(Format.c(s));
        lore.add("");
        lore.add(Format.c("&7Cena (100% szans): &a" + Format.money(data.price())));
        List<CategoryManager.Chance> chances = plugin.categories().chances();
        if (chances.size() > 1) {
            StringBuilder sb = new StringBuilder("&7Inne opcje: ");
            for (CategoryManager.Chance ch : chances) {
                if (ch.percent() >= 100) continue;
                sb.append("&e").append(ch.percent()).append("% &8= &a")
                  .append(Format.money(plugin.categories().price(data.price(), ch))).append("  ");
            }
            lore.add(Format.c(sb.toString().trim()));
        }
        lore.add("");
        if (lvl <= cur) {
            lore.add(Format.c("&a✔ Posiadasz ten poziom"));
            addGlint(meta);
        } else if (lvl == cur + 1) {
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
