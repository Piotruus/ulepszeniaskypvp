package pl.ulepszenia;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class UlepszeniaPlugin extends JavaPlugin {

    private Economy economy;
    private CategoryManager categories;
    private UpgradeManager upgrades;
    private PromptManager prompts;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!setupEconomy()) {
            getLogger().severe("Nie znaleziono ekonomii Vault - wylaczam plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        categories = new CategoryManager(this);
        categories.load();
        upgrades = new UpgradeManager(this);
        prompts = new PromptManager(this);

        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(prompts, this);

        PluginCommand ulepsz = getCommand("ulepsz");
        if (ulepsz != null) ulepsz.setExecutor(new UlepszCommand(this));
        PluginCommand admin = getCommand("adminulepszenia");
        if (admin != null) {
            AdminCommand ac = new AdminCommand(this);
            admin.setExecutor(ac);
            admin.setTabCompleter(ac);
        }
        getLogger().info("Zaladowano " + categories.all().size() + " kategorii.");
    }

    @Override
    public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu) p.closeInventory();
        }
    }

    private boolean setupEconomy() {
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        economy = rsp.getProvider();
        return economy != null;
    }

    public void reload() {
        reloadConfig();
        categories.load();
    }

    public void later(Runnable r) {
        Bukkit.getScheduler().runTask(this, r);
    }

    public Economy economy() { return economy; }
    public CategoryManager categories() { return categories; }
    public UpgradeManager upgrades() { return upgrades; }
    public PromptManager prompts() { return prompts; }

    public String prefix() {
        return ChatColor.translateAlternateColorCodes('&', getConfig().getString("wiadomosci.prefix", ""));
    }

    /** Tekst z configu (bez prefixu) z podmiana {klucz}. Kolory & tlumaczone PRZED podmiana. */
    public String raw(String key, String... kv) {
        String s = getConfig().getString("wiadomosci." + key, key);
        s = ChatColor.translateAlternateColorCodes('&', s);
        for (int i = 0; i + 1 < kv.length; i += 2) s = s.replace("{" + kv[i] + "}", kv[i + 1]);
        return s;
    }

    public String msg(String key, String... kv) {
        return prefix() + raw(key, kv);
    }
}
