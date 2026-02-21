package vn.gumballz.pay.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import vn.gumballz.pay.GumballZPayPlugin;
import vn.gumballz.pay.gui.StoreGUI;

/**
 * /store — Mở GUI cửa hàng nạp tiền
 */
public class StoreCommand implements CommandExecutor {

    private final GumballZPayPlugin plugin;

    public StoreCommand(GumballZPayPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getConfig().getString("messages.player_only",
                    "§cChỉ người chơi mới dùng được lệnh này!"));
            return true;
        }

        player.openInventory(StoreGUI.build(plugin, plugin.getPaymentManager().getPackages()));
        return true;
    }
}
