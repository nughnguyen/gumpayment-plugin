package vn.gumballz.pay.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import vn.gumballz.pay.GumballZPayPlugin;
import vn.gumballz.pay.models.PaymentPackage;

import java.util.List;
import java.util.Map;

/**
 * Xử lý click trong StoreGUI inventory
 */
public class StoreGUIListener implements Listener {

    private final GumballZPayPlugin plugin;

    public StoreGUIListener(GumballZPayPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player))
            return;

        // Kiểm tra đúng GUI của mình
        if (!StoreGUI.TITLE.equals(event.getView().getTitle()))
            return;

        event.setCancelled(true); // Không cho lấy item ra

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir())
            return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null || !meta.hasLore())
            return;

        // Tìm package tương ứng với item được click (so sánh tên)
        String displayName = meta.getDisplayName();
        Map<String, PaymentPackage> packages = plugin.getPaymentManager().getPackages();

        PaymentPackage found = null;
        for (PaymentPackage pkg : packages.values()) {
            if (pkg.isMoney() && pkg.getName().equals(displayName)) {
                found = pkg;
                break;
            }
        }

        if (found == null)
            return;

        // Đóng GUI và tạo đơn
        PaymentPackage pkg = found;
        player.closeInventory();

        // Delay nhỏ để inventory đóng trước
        plugin.getServer().getScheduler().runTaskLater(plugin,
                () -> plugin.getPaymentManager().createOrder(player, pkg), 2L);
    }
}
