package vn.gumballz.pay.managers;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.entity.Player;
import vn.gumballz.pay.GumballZPayPlugin;

import java.util.logging.Logger;

/**
 * Cộng tiền cho người chơi thông qua Vault Economy
 */
public class MoneyManager {

    private final GumballZPayPlugin plugin;
    private final Logger log;
    private final Economy economy;

    public MoneyManager(GumballZPayPlugin plugin, Economy economy) {
        this.plugin = plugin;
        this.log = plugin.getLogger();
        this.economy = economy;
    }

    /**
     * Cộng tiền vào tài khoản của player
     * 
     * @param player Người chơi
     * @param amount Số tiền cần cộng
     * @return true nếu thành công
     */
    public boolean addMoney(Player player, double amount) {
        if (economy == null) {
            log.severe("Vault Economy chưa được load! Không thể cộng tiền.");
            return false;
        }

        try {
            EconomyResponse response = economy.depositPlayer(player, amount);
            if (response.transactionSuccess()) {
                log.info("Đã cộng " + amount + " xu cho " + player.getName()
                        + " (tổng: " + economy.getBalance(player) + ")");
                return true;
            } else {
                log.severe("Vault deposit thất bại cho " + player.getName() + ": " + response.errorMessage);
                return false;
            }
        } catch (Exception e) {
            log.severe("Lỗi cộng tiền cho " + player.getName() + ": " + e.getMessage());
            return false;
        }
    }

    public boolean isAvailable() {
        return economy != null;
    }

    public double getBalance(Player player) {
        if (economy == null)
            return 0;
        return economy.getBalance(player);
    }

    public String format(double amount) {
        if (economy == null)
            return String.format("%,.0f xu", amount);
        return economy.format(amount);
    }
}
