package vn.gumballz.pay.managers;

import com.google.gson.JsonObject;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import vn.gumballz.pay.GumballZPayPlugin;
import vn.gumballz.pay.models.PaymentPackage;
import vn.gumballz.pay.models.PendingOrder;
import vn.gumballz.pay.utils.HttpUtils;
import vn.gumballz.pay.utils.PackageLoader;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PaymentManager {

    private final GumballZPayPlugin plugin;
    private final RankManager rankManager;
    private final MoneyManager moneyManager;
    private final PlayerDataManager playerDataManager;
    private final HttpUtils http;

    private final Map<UUID, PendingOrder> pendingOrders = new ConcurrentHashMap<>();
    private Map<String, PaymentPackage> packages;

    public PaymentManager(GumballZPayPlugin plugin, RankManager rankManager,
            MoneyManager moneyManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.rankManager = rankManager;
        this.moneyManager = moneyManager;
        this.playerDataManager = playerDataManager;
        this.http = new HttpUtils(plugin);
        reloadPackages();
    }

    public void reloadPackages() {
        packages = PackageLoader.loadPackages(plugin);
        plugin.getLogger().info("Da load " + packages.size() + " goi nap tu config.");
    }

    public Map<String, PaymentPackage> getPackages() {
        return packages;
    }

    public boolean hasPendingOrder(Player player) {
        return pendingOrders.containsKey(player.getUniqueId());
    }

    public PendingOrder getPendingOrder(Player player) {
        return pendingOrders.get(player.getUniqueId());
    }

    public void createOrder(Player player, PaymentPackage pkg) {
        if (hasPendingOrder(player)) {
            String prefix = plugin.getConfig().getString("messages.prefix", "§8[§bGumballZ§8] §r");
            player.sendMessage(prefix + "§cBan dang co don hang chua thanh toan! Dung §e/napthe huy §cde huy.");
            return;
        }

        String prefix = plugin.getConfig().getString("messages.prefix", "§8[§bGumballZ§8] §r");
        player.sendMessage(prefix + "§7Dang tao don hang, vui long cho...");

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String apiKey = plugin.getConfig().getString("api.secret", "");
                String jsonBody = String.format(
                        "{\"playerName\":\"%s\",\"packageId\":\"%s\",\"amount\":%d,\"rewardType\":\"%s\",\"rewardValue\":\"%s\",\"apiKey\":\"%s\"}",
                        player.getName(), pkg.getId(), pkg.getPriceVnd(),
                        pkg.getRewardType(), pkg.getRewardValue(), apiKey);

                JsonObject response = http.post("/api/minecraft/create-order", jsonBody);

                if (!response.has("success") || !response.get("success").getAsBoolean()) {
                    String err = response.has("error") ? response.get("error").getAsString() : "Loi khong xac dinh";
                    Bukkit.getScheduler().runTask(plugin,
                            () -> player.sendMessage(prefix + "§cKhong the tao don hang: §e" + err));
                    return;
                }

                String orderId = response.get("orderId").getAsString();
                String orderCode = response.get("orderCode").getAsString();
                int amount = response.get("amount").getAsInt();
                String payPageUrl = response.get("payPageUrl").getAsString();

                int pollInterval = plugin.getConfig().getInt("payment.poll_interval_seconds", 5);
                int timeout = plugin.getConfig().getInt("payment.poll_timeout_minutes", 10);

                PendingOrder order = new PendingOrder(orderId, orderCode, player, pkg, pollInterval, timeout);
                pendingOrders.put(player.getUniqueId(), order);

                Bukkit.getScheduler().runTask(plugin, () -> sendPaymentInfo(player, order, payPageUrl, amount));
                startPolling(order);

            } catch (Exception e) {
                plugin.getLogger().severe("Loi tao don hang cho " + player.getName() + ": " + e.getMessage());
                Bukkit.getScheduler().runTask(plugin,
                        () -> player.sendMessage(prefix + "§cLoi ket noi GumballZ Hub. Vui long thu lai!"));
            }
        });
    }

    private void sendPaymentInfo(Player player, PendingOrder order, String payPageUrl, int amount) {
        String prefix = plugin.getConfig().getString("messages.prefix", "§8[§bGumballZ§8] §r");
        String amountFormatted = String.format("%,.0f", (double) amount).replace(',', '.');

        player.sendMessage("");
        player.sendMessage(prefix + "§a§lDon hang da tao thanh cong!");
        player.sendMessage("§7┌─────────────────────────────────┐");
        player.sendMessage("§7│  §fGoi: §b" + order.getPackage().getName());
        player.sendMessage("§7│  §fSo tien: §e" + amountFormatted + "d");
        player.sendMessage("§7│  §fMa GD: §a" + order.getOrderCode());
        player.sendMessage("§7│  §fThoi gian: §c" + order.getTimeoutMinutes() + " phut");
        player.sendMessage("§7└─────────────────────────────────┘");
        player.sendMessage("");

        Component linkComponent = Component.text("  ► CLICK VAO DAY DE THANH TOAN QR ◄  ", NamedTextColor.GREEN)
                .decorate(TextDecoration.BOLD)
                .clickEvent(ClickEvent.openUrl(payPageUrl))
                .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(
                        Component.text("Click de mo trang thanh toan QR\n" + payPageUrl, NamedTextColor.YELLOW)));
        player.sendMessage(linkComponent);
        player.sendMessage("");
        player.sendMessage(prefix + "§7Hoac chuyen khoan thu cong voi noi dung: §f§l" + order.getOrderCode());
        player.sendMessage(prefix + "§7Plugin tu dong kiem tra moi §e" + order.getPollIntervalSeconds() + "§7 giay.");
        player.sendMessage("");
    }

    private void startPolling(PendingOrder order) {
        long intervalTicks = (long) order.getPollIntervalSeconds() * 20L;

        new BukkitRunnable() {
            @Override
            public void run() {
                Player player = order.getPlayer();
                String prefix = plugin.getConfig().getString("messages.prefix", "§8[§bGumballZ§8] §r");

                if (order.isExpired()) {
                    pendingOrders.remove(player.getUniqueId());
                    cancel();
                    if (player.isOnline()) {
                        player.sendMessage(prefix + "§cDon hang §e" + order.getOrderCode()
                                + " §cda het han. Vui long tao don moi!");
                    }
                    return;
                }

                order.incrementPoll();

                Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                    try {
                        String apiKey = plugin.getConfig().getString("api.secret", "");
                        JsonObject result = http.get(
                                "/api/minecraft/check-order?id=" + order.getOrderId() + "&apiKey="
                                        + URLEncoder.encode(apiKey, StandardCharsets.UTF_8));

                        boolean success = result.has("success") && result.get("success").getAsBoolean();

                        if (success) {
                            Bukkit.getScheduler().runTask(plugin, () -> {
                                pendingOrders.remove(player.getUniqueId());
                                cancel();
                                processReward(player, order, result);
                            });
                        } else {
                            String status = result.has("status") ? result.get("status").getAsString() : "pending";
                            if ("expired".equals(status)) {
                                Bukkit.getScheduler().runTask(plugin, () -> {
                                    pendingOrders.remove(player.getUniqueId());
                                    cancel();
                                    if (player.isOnline()) {
                                        player.sendMessage(prefix + "§cGiao dich qua han. Vui long tao don moi!");
                                    }
                                });
                            }
                        }
                    } catch (Exception e) {
                        plugin.getLogger().warning("Polling error cho " + player.getName() + ": " + e.getMessage());
                    }
                });
            }
        }.runTaskTimer(plugin, intervalTicks, intervalTicks);
    }

    private void processReward(Player player, PendingOrder order, JsonObject apiResponse) {
        String prefix = plugin.getConfig().getString("messages.prefix", "§8[§bGumballZ§8] §r");
        PaymentPackage pkg = order.getPackage();

        player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        player.sendMessage("");
        player.sendMessage(prefix + "§a§l✅ THANH TOAN THANH CONG!");

        if (pkg.isMoney()) {
            double rewardAmount = Double.parseDouble(pkg.getRewardValue());
            boolean done = moneyManager.addMoney(player, rewardAmount);
            if (done) {
                String formatted = String.format("%,.0f", rewardAmount).replace(',', '.');
                player.sendMessage(prefix + "§a§l" + formatted + " xu §ada duoc cong vao tai khoan!");
                Bukkit.broadcastMessage("§8[§bGumballZ§8] §b" + player.getName()
                        + " §evua nap " + pkg.getFormattedPrice() + " nhan §a" + formatted + " xu§e! §6🎉");

                // Cộng vào tổng tiền nạp & kiểm tra auto-rank (async vì đọc/ghi file)
                Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                    long newTotal = playerDataManager.addDeposit(player.getUniqueId(), pkg.getPriceVnd());
                    // checkAndUpgradeRank chạy trên main thread (LuckPerms cần main thread)
                    Bukkit.getScheduler().runTask(plugin,
                            () -> rankManager.checkAndUpgradeRank(player, newTotal, playerDataManager));
                });
            } else {
                player.sendMessage(prefix + "§cLoi cong tien! Lien he Admin, ma don: §e" + order.getOrderCode());
            }
        }

        player.sendMessage("§7Cam on ban da nap tai §bGumballZ Hub§7!");
        player.sendMessage("");
    }

    public void cancelOrder(Player player) {
        PendingOrder order = pendingOrders.remove(player.getUniqueId());
        String prefix = plugin.getConfig().getString("messages.prefix", "§8[§bGumballZ§8] §r");
        if (order != null) {
            player.sendMessage(prefix + "§eDa huy don hang §a" + order.getOrderCode() + "§e.");
        } else {
            player.sendMessage(prefix + "§cBan khong co don hang nao dang cho!");
        }
    }

    public void cancelAll() {
        pendingOrders.clear();
    }
}
