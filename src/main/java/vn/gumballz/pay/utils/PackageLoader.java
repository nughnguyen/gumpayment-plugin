package vn.gumballz.pay.utils;

import org.bukkit.configuration.ConfigurationSection;
import vn.gumballz.pay.GumballZPayPlugin;
import vn.gumballz.pay.models.PaymentPackage;

import java.util.*;

/**
 * Load và cache danh sách gói nạp từ config.yml
 */
public class PackageLoader {

    public static Map<String, PaymentPackage> loadPackages(GumballZPayPlugin plugin) {
        Map<String, PaymentPackage> packages = new LinkedHashMap<>();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("packages");

        if (section == null) {
            plugin.getLogger().warning("Không tìm thấy section 'packages' trong config.yml!");
            return packages;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection pkg = section.getConfigurationSection(key);
            if (pkg == null)
                continue;

            String name = pkg.getString("name", key);
            String description = pkg.getString("description", "");
            int priceVnd = pkg.getInt("price_vnd", 0);
            String rewardType = pkg.getString("reward_type", "money");
            String rewardValue = pkg.getString("reward_value", "0");
            int durationDays = pkg.getInt("duration_days", 0);

            packages.put(key,
                    new PaymentPackage(key, name, description, priceVnd, rewardType, rewardValue, durationDays));
        }

        return packages;
    }
}
