package vn.gumballz.pay.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import vn.gumballz.pay.GumballZPayPlugin;
import vn.gumballz.pay.managers.RankManager;
import vn.gumballz.pay.models.PaymentPackage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StoreGUI {

    public static final String TITLE = "§8§l✦ §b§lGumballZ §8§l- §e§lNap Tien §8§l✦";

    private static final Material[] MONEY_MATS = {
            Material.IRON_NUGGET,
            Material.GOLD_NUGGET,
            Material.EMERALD,
            Material.DIAMOND,
            Material.NETHER_STAR
    };

    private static final Material[] RANK_ICONS = {
            Material.GOLD_INGOT,
            Material.DIAMOND,
            Material.NETHERITE_INGOT,
            Material.BEACON
    };

    public static Inventory build(GumballZPayPlugin plugin, Map<String, PaymentPackage> packages) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE);

        // Borders
        ItemStack border = makeGlass(Material.CYAN_STAINED_GLASS_PANE);
        ItemStack dark = makeGlass(Material.GRAY_STAINED_GLASS_PANE);
        for (int i = 0; i < 9; i++)
            inv.setItem(i, border);
        for (int i = 45; i < 54; i++)
            inv.setItem(i, border);
        for (int row = 1; row <= 4; row++) {
            inv.setItem(row * 9, dark);
            inv.setItem(row * 9 + 8, dark);
        }

        // Header info
        inv.setItem(4, makeItem(Material.BOOK,
                "§b§l GumballZ Hub",
                List.of(
                        "§7Website: §f" + plugin.getConfig().getString("api.url"),
                        "",
                        "§a► Click goi de nap tien",
                        "§8Nap du so tien -> tu dong len rank!")));

        // Money packages (sorted by price)
        List<PaymentPackage> moneyPkgs = packages.values().stream()
                .filter(PaymentPackage::isMoney)
                .sorted((a, b) -> (int) (a.getPriceVnd() - b.getPriceVnd()))
                .toList();

        int[] pkgSlots = { 10, 12, 14, 16, 20, 22, 24 };
        for (int i = 0; i < moneyPkgs.size() && i < pkgSlots.length; i++) {
            PaymentPackage pkg = moneyPkgs.get(i);
            Material mat = i < MONEY_MATS.length ? MONEY_MATS[i] : Material.EMERALD;
            inv.setItem(pkgSlots[i], buildPackageItem(mat, pkg));
        }

        // Auto-rank progress panel (row 5)
        inv.setItem(49, buildAutoRankInfo(plugin));
        addRankIcons(plugin, inv);

        return inv;
    }

    public static ItemStack buildPackageItem(Material mat, PaymentPackage pkg) {
        List<String> lore = new ArrayList<>();
        lore.add("§7" + pkg.getDescription());
        lore.add("");
        lore.add("§7Gia: §e§l" + pkg.getFormattedPrice());
        double reward = Double.parseDouble(pkg.getRewardValue());
        String rewardFmt = String.format("%,.0f", reward).replace(',', '.');
        lore.add("§7Nhan: §a§l" + rewardFmt + " xu");
        if (reward > pkg.getPriceVnd()) {
            double bonus = reward - pkg.getPriceVnd();
            lore.add("§6  +bonus §e" + String.format("%,.0f", bonus).replace(',', '.') + " xu!");
        }
        lore.add("");
        lore.add("§a§l► CLICK DE MUA ◄");
        return makeItem(mat, pkg.getName(), lore);
    }

    @SuppressWarnings("unchecked")
    private static ItemStack buildAutoRankInfo(GumballZPayPlugin plugin) {
        List<String> lore = new ArrayList<>();
        lore.add("§7Nap tien tich luy de nhan rank §avinh vien§7!");
        lore.add("");
        try {
            List<?> ranks = plugin.getConfig().getList("auto-rank.ranks");
            if (ranks != null) {
                for (Object r : ranks) {
                    if (!(r instanceof Map))
                        continue;
                    Map<String, Object> map = (Map<String, Object>) r;
                    long req = ((Number) map.getOrDefault("required_total_vnd", 0)).longValue();
                    String name = map.getOrDefault("display_name", "Rank").toString();
                    lore.add("  §8▶ " + name + " §7- §e" + RankManager.formatVnd(req) + "d");
                }
            }
        } catch (Exception ignored) {
        }
        lore.add("");
        lore.add("§8Rank cap tu dong khi du dieu kien!");
        return makeItem(Material.BEACON, "§6§l Auto-Rank System", lore);
    }

    @SuppressWarnings("unchecked")
    private static void addRankIcons(GumballZPayPlugin plugin, Inventory inv) {
        try {
            List<?> ranks = plugin.getConfig().getList("auto-rank.ranks");
            if (ranks == null)
                return;
            int[] slots = { 46, 47, 51, 52 };
            for (int i = 0; i < ranks.size() && i < slots.length; i++) {
                if (!(ranks.get(i) instanceof Map))
                    continue;
                Map<String, Object> map = (Map<String, Object>) ranks.get(i);
                long req = ((Number) map.getOrDefault("required_total_vnd", 0)).longValue();
                String name = map.getOrDefault("display_name", "Rank").toString();
                Material mat = i < RANK_ICONS.length ? RANK_ICONS[i] : Material.GOLD_INGOT;
                inv.setItem(slots[i], makeItem(mat, name,
                        List.of("§7Can nap tong: §e" + RankManager.formatVnd(req) + "d")));
            }
        } catch (Exception ignored) {
        }
    }

    public static ItemStack makeItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack makeGlass(Material mat) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            item.setItemMeta(meta);
        }
        return item;
    }
}
