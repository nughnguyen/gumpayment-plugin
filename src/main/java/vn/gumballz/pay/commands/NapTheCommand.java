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
import vn.gumballz.pay.managers.PlayerDataManager;
import vn.gumballz.pay.managers.RankManager;
import vn.gumballz.pay.models.PaymentPackage;
import vn.gumballz.pay.utils.HttpUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * /napthe [gói] — Mở GUI store hoặc tạo đơn
 * /napthe huy — Hủy đơn đang chờ
 * /napthe redeem CODE — Đổi mã claim (từ web/gift code)
 */
public class NapTheCommand implements CommandExecutor, TabCompleter {

    private final GumballZPayPlugin plugin;
    private final PaymentManager paymentManager;

    public NapTheCommand(GumballZPayPlugin plugin, PaymentManager paymentManager) {
        this.plugin = plugin;
        this.paymentManager = paymentManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String prefix = plugin.getConfig().getString("messages.prefix", "§8[§bGumballZ§8] §r");

        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getConfig().getString("messages.player_only",
                    "§cChi nguoi choi moi dung duoc lenh nay!"));
            return true;
        }

        if (!player.hasPermission("gumballzpay.use")) {
            player.sendMessage(plugin.getConfig().getString("messages.no_permission", "§cBan khong co quyen!"));
            return true;
        }

        // No args → open store GUI
        if (args.length == 0) {
            player.openInventory(
                    vn.gumballz.pay.gui.StoreGUI.build(plugin, paymentManager.getPackages()));
            return true;
        }

        // /napthe huy
        if (args[0].equalsIgnoreCase("huy")) {
            paymentManager.cancelOrder(player);
            return true;
        }

        // /napthe redeem <code>
        if (args[0].equalsIgnoreCase("redeem")) {
            if (args.length < 2) {
                player.sendMessage(prefix + "§cDung: /napthe redeem §e<ma>");
                return true;
            }
            handleRedeem(player, args[1].toUpperCase(), prefix);
            return true;
        }

        // /napthe <packageId>
        String packageId = args[0].toLowerCase();
        Map<String, PaymentPackage> packages = paymentManager.getPackages();
        if (!packages.containsKey(packageId)) {
            player.sendMessage(prefix + "§cGoi §e" + packageId + " §ckhong ton tai!");
            player.sendMessage(prefix + "§7Dung §e/store §7de xem danh sach.");
            return true;
        }
        paymentManager.createOrder(player, packages.get(packageId));
        return true;
    }

    private void handleRedeem(Player player, String code, String prefix) {
        player.sendMessage(prefix + "§7Dang kiem tra ma §e" + code + "§7...");

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                HttpUtils http = new HttpUtils(plugin);
                String apiKey = plugin.getConfig().getString("api.secret", "");
                String body = String.format(
                        "{\"code\":\"%s\",\"playerName\":\"%s\",\"apiKey\":\"%s\"}",
                        code, player.getName(), apiKey);
                JsonObject result = http.post("/api/minecraft/redeem", body);

                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!result.has("success") || !result.get("success").getAsBoolean()) {
                        String err = result.has("error") ? result.get("error").getAsString() : "Ma khong hop le";
                        player.sendMessage(prefix + "§c" + err);
                        return;
                    }

                    // Process reward
                    String rewardValue = result.get("rewardValue").getAsString();
                    double xuAmount = Double.parseDouble(rewardValue);

                    boolean moneyDone = plugin.getMoneyManager().addMoney(player, xuAmount);
                    if (moneyDone) {
                        String fmtXu = String.format("%,.0f", xuAmount).replace(',', '.');
                        player.playSound(player.getLocation(),
                                org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                        player.sendMessage("");
                        player.sendMessage(prefix + "§a§l✅ DUNG MA THANH CONG!");
                        player.sendMessage(prefix + "§a§l" + fmtXu + " xu §ada duoc cong vao tai khoan!");

                        // Auto-rank check (need price in VND — use rewardValue as proxy, or 0 if
                        // unknown)
                        // We add rewardValue xu but need to track VND. For codes, track 0 VND (no
                        // actual payment by this player)
                        // But still check if they've already reached a threshold
                        PlayerDataManager pdm = plugin.getPlayerDataManager();
                        RankManager rm = plugin.getRankManager();
                        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                            long currentTotal = pdm.getTotalDeposited(player.getUniqueId());
                            Bukkit.getScheduler().runTask(plugin,
                                    () -> rm.checkAndUpgradeRank(player, currentTotal, pdm));
                        });

                        Bukkit.broadcastMessage(
                                "§8[§bGumballZ§8] §b" + player.getName()
                                        + " §evua doi ma nhan §a" + fmtXu + " xu§e! §6🎉");
                    } else {
                        player.sendMessage(prefix + "§cLoi cong tien! Lien he Admin, ma: §e" + code);
                    }
                });
            } catch (Exception e) {
                plugin.getLogger().warning("Redeem error: " + e.getMessage());
                Bukkit.getScheduler().runTask(plugin,
                        () -> player.sendMessage(prefix + "§cLoi ket noi. Vui long thu lai!"));
            }
        });
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            String input = args[0].toLowerCase();
            List.of("huy", "redeem").stream()
                    .filter(s -> s.startsWith(input)).forEach(completions::add);
            paymentManager.getPackages().keySet().stream()
                    .filter(k -> k.startsWith(input)).forEach(completions::add);
        }
        return completions;
    }
}
