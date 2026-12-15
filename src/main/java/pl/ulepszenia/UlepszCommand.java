package pl.ulepszenia;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class UlepszCommand implements CommandExecutor {

    private final UlepszeniaPlugin plugin;

    public UlepszCommand(UlepszeniaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Tylko dla graczy.");
            return true;
        }
        if (!p.hasPermission("ulepszenia.use")) {
            p.sendMessage(plugin.msg("brak-uprawnien"));
            return true;
        }
        new MainMenu(plugin, p).open();
        return true;
    }
}
