package vn.gumballz.pay.commands;

import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import vn.gumballz.pay.GumballZPayPlugin;
import vn.gumballz.pay.managers.PaymentManager;
import vn.gumballz.pay.utils.HttpUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * /gzpay reload — Reload config
 * /gzpay status — Kiem tra API
 * /gzpay giftcode <xu> [note] — Tao gift code tang xu (admin)
 */
public class GzPayCommand implements CommandExecutor, TabCompleter {

    private final GumballZPayPlugin plugin;
    private final PaymentManager paymentManager;

    public GzPayCommand(GumballZPayPlugin plugin, PaymentManager paymentManager) {
        this.plugin = plugin;
        this.paymentManager = paymentManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String prefix = plugin.getConfig().getString("messages.prefix", "§8[§bGumballZ§8] §r");

        if (!sender.hasPermission("gumballzpay.admin")) {
            sender.sendMessage(plugin.getConfig().getString("messages.no_permission", "§cBan khong co quyen admin!"));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender, prefix);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.reloadConfig();
                paymentManager.reloadPackages();
                sender.sendMessage(prefix + "§aDa reload config va packages!");
            }
            case "status" -> checkStatus(sender, prefix);
            case "giftcode" -> handleGiftCode(sender, args, prefix);
            default -> sendHelp(sender, prefix);
        }
        return true;
    }

    private void sendHelp(CommandSender sender, String prefix) {
        sender.sendMessage("");
        sender.sendMessage(prefix + "§b§lGzPay Admin Commands:");
        sender.sendMessage("  §e/gzpay reload §7- Reload config");
        sender.sendMessage("  §e/gzpay status §7- Kiem tra API");
        sender.sendMessage("  §e/gzpay giftcode <xu> [ghi chu] §7- Tao gift code");
        sender.sendMessage("");
    }

    private void checkStatus(CommandSender sender, String prefix) {
        sender.sendMessage(prefix + "§7Dang kiem tra API...");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                HttpUtils http = new HttpUtils(plugin);
                JsonObject result = http.get("/api/minecraft/check-order?id=ping&apiKey=ping");
                Bukkit.getScheduler().runTask(plugin,
                        () -> sender.sendMessage(prefix + "§aAPI hoat dong binh thuong!"));
            } catch (Exception e) {
                Bukkit.getScheduler().runTask(plugin,
                        () -> sender.sendMessage(prefix + "§cLoi ket noi API: " + e.getMessage()));
            }
        });
    }

    private void handleGiftCode(CommandSender sender, String[] args, String prefix) {
        if (args.length < 2) {
            sender.sendMessage(prefix + "§cDung: /gzpay giftcode <so xu> [ghi chu]");
            return;
        }
        long xuAmount;
        try {
            xuAmount = Long.parseLong(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(prefix + "§cSo xu khong hop le!");
            return;
        }
        if (xuAmount < 1) {
            sender.sendMessage(prefix + "§cSo xu phai lon hon 0!");
            return;
        }
        String note = args.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length)) : "";
        String createdBy = sender instanceof Player p ? p.getName() : "console";

        sender.sendMessage(prefix + "§7Dang tao gift code §e" + xuAmount + " xu§7...");

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                HttpUtils http = new HttpUtils(plugin);
                String apiKey = plugin.getConfig().getString("api.secret", "");
                String body = String.format(
                        "{\"rewardXu\":%d,\"apiKey\":\"%s\",\"createdBy\":\"%s\",\"note\":\"%s\"}",
                        xuAmount, apiKey, createdBy, note);
                JsonObject result = http.post("/api/minecraft/gift-code", body);

                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (result.has("success") && result.get("success").getAsBoolean()) {
                        String giftCode = result.get("giftCode").getAsString();
                        sender.sendMessage("");
                        sender.sendMessage(prefix + "§a§lGIFT CODE DA DUOC TAO!");
                        sender.sendMessage("  §7Ma: §e§l" + giftCode);
                        sender.sendMessage("  §7Xu: §a" + xuAmount);
                        if (!note.isEmpty())
                            sender.sendMessage("  §7Ghi chu: §f" + note);
                        sender.sendMessage("  §7Nguoi nhan dung: §b/napthe redeem " + giftCode);
                        sender.sendMessage("");
                    } else {
                        String err = result.has("error") ? result.get("error").getAsString() : "Unknown error";
                        sender.sendMessage(prefix + "§cLoi tao gift code: " + err);
                    }
                });
            } catch (Exception e) {
                Bukkit.getScheduler().runTask(plugin,
                        () -> sender.sendMessage(prefix + "§cLoi ket noi: " + e.getMessage()));
            }
        });
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            List.of("reload", "status", "giftcode").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .forEach(completions::add);
        }
        return completions;
    }
}
