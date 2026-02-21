package vn.gumballz.pay.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import vn.gumballz.pay.GumballZPayPlugin;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Lưu tổng tiền nạp (VND) của từng player vào playerdata.yml
 * Dùng cho hệ thống Auto-Rank
 */
public class PlayerDataManager {

    private final GumballZPayPlugin plugin;
    private final Logger log;
    private final File dataFile;
    private YamlConfiguration data;

    public PlayerDataManager(GumballZPayPlugin plugin) {
        this.plugin = plugin;
        this.log = plugin.getLogger();
        this.dataFile = new File(plugin.getDataFolder(), "playerdata.yml");
        reload();
    }

    public void reload() {
        if (!dataFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                log.severe("Không thể tạo playerdata.yml: " + e.getMessage());
            }
        }
        data = YamlConfiguration.loadConfiguration(dataFile);
    }

    /**
     * Lấy tổng tiền VND đã nạp của player
     */
    public long getTotalDeposited(UUID playerId) {
        return data.getLong("players." + playerId + ".total_vnd", 0L);
    }

    /**
     * Cộng thêm số tiền VND vừa nạp và lưu
     */
    public long addDeposit(UUID playerId, long amountVnd) {
        long current = getTotalDeposited(playerId);
        long newTotal = current + amountVnd;
        data.set("players." + playerId + ".total_vnd", newTotal);
        save();
        return newTotal;
    }

    /**
     * Lấy rank hiện tại đã được cấp (tên group LuckPerms)
     */
    public String getCurrentRank(UUID playerId) {
        return data.getString("players." + playerId + ".current_rank", "");
    }

    /**
     * Lưu rank hiện tại đã cấp
     */
    public void setCurrentRank(UUID playerId, String rankGroup) {
        data.set("players." + playerId + ".current_rank", rankGroup);
        save();
    }

    private void save() {
        try {
            data.save(dataFile);
        } catch (IOException e) {
            log.severe("Không thể lưu playerdata.yml: " + e.getMessage());
        }
    }
}
