package vn.gumballz.pay;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import vn.gumballz.pay.commands.GzPayCommand;
import vn.gumballz.pay.commands.NapTheCommand;
import vn.gumballz.pay.commands.StoreCommand;
import vn.gumballz.pay.gui.StoreGUIListener;
import vn.gumballz.pay.managers.MoneyManager;
import vn.gumballz.pay.managers.PaymentManager;
import vn.gumballz.pay.managers.PlayerDataManager;
import vn.gumballz.pay.managers.RankManager;

import java.util.logging.Logger;

public class GumballZPayPlugin extends JavaPlugin {

    private static GumballZPayPlugin instance;
    private PaymentManager paymentManager;
    private RankManager rankManager;
    private MoneyManager moneyManager;
    private PlayerDataManager playerDataManager;
    private Economy economy;
    private final Logger log = getLogger();

    @Override
    public void onEnable() {
        instance = this;

        try {
            saveDefaultConfig();

            // Vault Economy (optional)
            if (!setupEconomy()) {
                log.warning("Vault/Economy khong tim thay! Cac goi money se khong hoat dong.");
            } else {
                log.info("Vault Economy: " + economy.getName());
            }

            // Khởi tạo managers
            rankManager = new RankManager(this);
            moneyManager = new MoneyManager(this, economy);
            playerDataManager = new PlayerDataManager(this);
            paymentManager = new PaymentManager(this, rankManager, moneyManager, playerDataManager);

            // Đăng ký commands
            registerCommand("napthe", new NapTheCommand(this, paymentManager));
            registerCommand("store", new StoreCommand(this));
            registerCommand("gzpay", new GzPayCommand(this, paymentManager));

            // Đăng ký GUI listener
            getServer().getPluginManager().registerEvents(new StoreGUIListener(this), this);

            int pkgCount = 0;
            try {
                pkgCount = getConfig().getConfigurationSection("packages").getKeys(false).size();
            } catch (Exception ignored) {
            }

            log.info("================================");
            log.info("  GumballZPay da khoi dong! v" + getDescription().getVersion());
            log.info("  Website: " + getConfig().getString("api.url", "N/A"));
            log.info("  So goi nap: " + pkgCount);
            log.info("  Auto-rank: " + (getConfig().getBoolean("auto-rank.enabled") ? "BAT" : "TAT"));
            log.info("================================");

        } catch (Exception e) {
            log.severe("Loi khoi dong GumballZPay: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (paymentManager != null)
            paymentManager.cancelAll();
        log.info("GumballZPay da tat.");
    }

    private void registerCommand(String name, org.bukkit.command.CommandExecutor executor) {
        PluginCommand cmd = getCommand(name);
        if (cmd != null) {
            cmd.setExecutor(executor);
            if (executor instanceof org.bukkit.command.TabCompleter tc) {
                cmd.setTabCompleter(tc);
            }
        } else {
            log.warning("Khong tim thay command '" + name + "' trong plugin.yml!");
        }
    }

    private boolean setupEconomy() {
        try {
            if (getServer().getPluginManager().getPlugin("Vault") == null)
                return false;
            RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp == null)
                return false;
            economy = rsp.getProvider();
            return economy != null;
        } catch (Exception e) {
            log.warning("Loi setup Vault: " + e.getMessage());
            return false;
        }
    }

    public static GumballZPayPlugin getInstance() {
        return instance;
    }

    public PaymentManager getPaymentManager() {
        return paymentManager;
    }

    public RankManager getRankManager() {
        return rankManager;
    }

    public MoneyManager getMoneyManager() {
        return moneyManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public Economy getEconomy() {
        return economy;
    }
}
