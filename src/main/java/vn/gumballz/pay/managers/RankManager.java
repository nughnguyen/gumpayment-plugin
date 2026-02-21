package vn.gumballz.pay.managers;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.types.InheritanceNode;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import vn.gumballz.pay.GumballZPayPlugin;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class RankManager {

    private final GumballZPayPlugin plugin;
    private final Logger log;
    private LuckPerms luckPerms = null;

    public RankManager(GumballZPayPlugin plugin) {
        this.plugin = plugin;
        this.log = plugin.getLogger();
        try {
            Class.forName("net.luckperms.api.LuckPermsProvider");
            this.luckPerms = net.luckperms.api.LuckPermsProvider.get();
            log.info("LuckPerms ket noi thanh cong!");
        } catch (ClassNotFoundException e) {
            log.warning("LuckPerms khong duoc cai dat - auto-rank se khong hoat dong.");
        } catch (Exception e) {
            log.warning("Khong the ket noi LuckPerms: " + e.getMessage());
        }
    }

    public boolean isAvailable() {
        return luckPerms != null;
    }

    /** Cấp rank vĩnh viễn */
    public boolean grantRank(Player player, String groupName) {
        if (!isAvailable())
            return false;
        try {
            User user = luckPerms.getUserManager().loadUser(player.getUniqueId()).join();
            if (user == null)
                return false;
            InheritanceNode node = InheritanceNode.builder(groupName).value(true).build();
            user.data().add(node);
            luckPerms.getUserManager().saveUser(user).join();
            return true;
        } catch (Exception e) {
            log.severe("Loi cap rank " + groupName + " cho " + player.getName() + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Kiểm tra ngưỡng auto-rank và cấp rank nếu đủ điều kiện.
     * Phải gọi trên main thread.
     */
    @SuppressWarnings("unchecked")
    public void checkAndUpgradeRank(Player player, long totalVnd, PlayerDataManager dataManager) {
        if (!isAvailable())
            return;
        if (!plugin.getConfig().getBoolean("auto-rank.enabled", true))
            return;

        List<?> rankList = plugin.getConfig().getList("auto-rank.ranks");
        if (rankList == null || rankList.isEmpty())
            return;

        String bestGroup = null;
        String bestDisplayName = null;
        long bestReq = -1;

        for (Object entry : rankList) {
            if (!(entry instanceof Map))
                continue;
            Map<String, Object> map = (Map<String, Object>) entry;

            Object reqObj = map.get("required_total_vnd");
            Object groupObj = map.get("luckperms_group");
            Object nameObj = map.get("display_name");
            if (reqObj == null || groupObj == null)
                continue;

            long req = ((Number) reqObj).longValue();
            String group = groupObj.toString();
            String displayName = nameObj != null ? nameObj.toString() : group;

            if (totalVnd >= req && req > bestReq) {
                bestGroup = group;
                bestDisplayName = displayName;
                bestReq = req;
            }
        }

        if (bestGroup == null)
            return;

        String currentRank = dataManager.getCurrentRank(player.getUniqueId());
        if (bestGroup.equals(currentRank))
            return;

        boolean success = grantRank(player, bestGroup);
        if (success) {
            dataManager.setCurrentRank(player.getUniqueId(), bestGroup);

            String prefix = plugin.getConfig().getString("messages.prefix", "§8[§bGumballZ§8] §r");
            player.sendMessage("");
            player.sendMessage(prefix + "§a§l🎉 CHUC MUNG! Ban da dat rank §r" + bestDisplayName + "§a!");
            player.sendMessage(prefix + "§7Tong tien nap: §e" + formatVnd(totalVnd) + "d");
            player.sendMessage("");

            if (plugin.getConfig().getBoolean("auto-rank.broadcast", true)) {
                Bukkit.broadcastMessage(
                        "§8[§bGumballZ§8] §6✨ §b" + player.getName() + " §evua dat nguong nap §e"
                                + formatVnd(bestReq) + "d §evà nhan rank " + bestDisplayName + "§e! §6🎉");
            }
            log.info("Auto-rank: " + player.getName() + " -> " + bestGroup + " (total: " + totalVnd + " VND)");
        }
    }

    public static String formatVnd(long vnd) {
        return String.format("%,d", vnd).replace(',', '.');
    }
}
