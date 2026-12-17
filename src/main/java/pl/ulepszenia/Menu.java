package pl.ulepszenia;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Baza wszystkich menu. Kazde menu to InventoryHolder, wiec listener wie, ze to nasze GUI. */
public abstract class Menu implements InventoryHolder {

    public static final int CLOSE_SLOT = 49;

    /** Sloty wewnetrzne (od 10): 4 rzedy po 7 = 28 pozycji na strone. */
    protected static final int[] GRID = buildGrid();

    protected final UlepszeniaPlugin plugin;
    protected final Player player;
    protected Inventory inv;

    protected Menu(UlepszeniaPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    private static int[] buildGrid() {
        int[] g = new int[28];
        int k = 0;
        for (int r = 1; r <= 4; r++) for (int c = 1; c <= 7; c++) g[k++] = r * 9 + c;
        return g;
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    public boolean isOwner(Player p) {
        return p.getUniqueId().equals(player.getUniqueId());
    }

    public abstract void open();

    /** Wywolywane dla klikniec w gorny inventory (event juz anulowany). */
    public abstract void click(InventoryClickEvent e);

    // ------------------------------------------------------------ helpery

    protected void create(int size, String title) {
        inv = Bukkit.createInventory(this, size, title);
    }

    /** Tryb z grafika (tablica z paczki zasobow) - wlaczany w config.yml: gui.grafika. */
    protected boolean art() {
        return plugin.getConfig().getBoolean("gui.grafika", false) || plugin.artForced().contains(player.getUniqueId());
    }

    /** Menu z tlem z paczki zasobow: tytul = glif z fontu (z przesunieciem), kolor bialy. */
    protected void createArt(int size, String key, String defaultGlyph) {
        String glyph = plugin.getConfig().getString("gui.grafika-tytuly." + key, defaultGlyph);
        String font = plugin.getConfig().getString("gui.font", "ulepszenia:gui");
        try {
            Component title = Component.text(glyph).color(NamedTextColor.WHITE).font(Key.key(font));
            inv = Bukkit.createInventory(this, size, title);
        } catch (RuntimeException ex) {
            plugin.getLogger().warning("Zly font menu '" + font + "': " + ex.getMessage());
            inv = Bukkit.createInventory(this, size, Format.c("&8Ulepszanie"));
        }
    }

    protected void later(Runnable r) {
        plugin.later(r);
    }

    protected void say(String text) {
        player.sendMessage(plugin.prefix() + Format.c(text));
    }

    protected boolean requireAdmin() {
        if (player.hasPermission("ulepszenia.admin")) return true;
        player.sendMessage(plugin.msg("brak-uprawnien"));
        later(player::closeInventory);
        return false;
    }

    /** Zamyka menu i pyta gracza o wartosc na czacie. */
    protected void prompt(String question, Consumer<String> handler) {
        later(() -> {
            player.closeInventory();
            plugin.prompts().ask(player, question, handler);
        });
    }

    /** Dodawanie poziomu: dla pustej kategorii pyta o "<poziom startowy> <cena>", inaczej o cene kolejnego. */
    protected void promptAddLevel(Category c, Runnable after) {
        final boolean empty = c.levels().isEmpty();
        String q = empty
                ? "&eWpisz &f<poziom startowy> <cena> &e(np. &f11 1000&e):"
                : "&eWpisz cenę poziomu &f" + (c.maxLevel() + 1) + " &e(np. 5000 lub 4.1M):";
        prompt(q, text -> {
            String err;
            if (empty) {
                String[] a = text.trim().split("\\s+");
                Integer lvl = a.length == 2 ? Format.parseInt(a[0]) : null;
                Double price = a.length == 2 ? Format.parseMoney(a[1]) : null;
                err = (lvl == null || price == null) ? "Użycie: <poziom> <cena>" : plugin.categories().setLevel(c, lvl, price);
            } else {
                Double price = Format.parseMoney(text);
                err = price == null ? "Podaj poprawną cenę." : plugin.categories().setLevel(c, c.maxLevel() + 1, price);
            }
            say(err == null ? "&aDodano poziom." : "&c" + err);
            after.run();
        });
    }

    protected static ItemStack item(Material m, String name, String... lore) {
        List<String> l = new ArrayList<>();
        for (String s : lore) l.add(s);
        return itemL(m, name, l);
    }

    protected static ItemStack itemL(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Format.c(name));
            if (lore != null && !lore.isEmpty()) {
                List<String> out = new ArrayList<>();
                for (String s : lore) out.add(Format.c(s));
                meta.setLore(out);
            }
            meta.addItemFlags(ItemFlag.values());
            it.setItemMeta(meta);
        }
        return it;
    }

    protected String title(String path, String def) {
        return Format.c(plugin.getConfig().getString(path, def));
    }

    /** Ramka w stylu ze zdjec: jasnoniebieskie rogi, cyjanowe i szare szyby, banery, ciemne wnetrze. */
    protected void fillStyle(int rows) {
        Material[] corner = {Material.LIGHT_BLUE_STAINED_GLASS_PANE};
        int size = rows * 9;
        for (int i = 0; i < size; i++) {
            int row = i / 9;
            int col = i % 9;
            Material m;
            if (row == 0 || row == rows - 1) {
                if (col == 0 || col == 8) m = corner[0];
                else if (col == 1 || col == 7) m = Material.CYAN_STAINED_GLASS_PANE;
                else m = Material.LIGHT_GRAY_STAINED_GLASS_PANE;
                if (rows == 6 && (col == 3 || col == 5)) m = Material.LIGHT_GRAY_BANNER;
            } else if (col == 0 || col == 8) {
                m = (row == 1 || row == rows - 2) ? Material.CYAN_STAINED_GLASS_PANE : Material.LIGHT_GRAY_STAINED_GLASS_PANE;
            } else {
                m = Material.GRAY_STAINED_GLASS_PANE;
            }
            inv.setItem(i, item(m, " "));
        }
    }

    protected void fillFrame(int rows) {
        ItemStack black = item(Material.BLACK_STAINED_GLASS_PANE, " ");
        ItemStack gray = item(Material.GRAY_STAINED_GLASS_PANE, " ");
        int size = rows * 9;
        for (int i = 0; i < size; i++) {
            int row = i / 9;
            int col = i % 9;
            boolean border = row == 0 || row == rows - 1 || col == 0 || col == 8;
            inv.setItem(i, border ? black : gray);
        }
    }
}
