package vn.gumballz.pay.models;

import org.bukkit.entity.Player;

import java.time.Instant;

/**
 * Đại diện cho một đơn thanh toán đang chờ xử lý
 */
public class PendingOrder {

    private final String orderId; // UUID từ Supabase
    private final String orderCode; // Code ngắn VD: MC7XA3B2
    private final Player player;
    private final PaymentPackage pkg;
    private final Instant createdAt;
    private final int pollIntervalSeconds;
    private final int timeoutMinutes;

    private int pollCount = 0;

    public PendingOrder(String orderId, String orderCode, Player player,
            PaymentPackage pkg, int pollIntervalSeconds, int timeoutMinutes) {
        this.orderId = orderId;
        this.orderCode = orderCode;
        this.player = player;
        this.pkg = pkg;
        this.createdAt = Instant.now();
        this.pollIntervalSeconds = pollIntervalSeconds;
        this.timeoutMinutes = timeoutMinutes;
    }

    public boolean isExpired() {
        long elapsedSeconds = Instant.now().getEpochSecond() - createdAt.getEpochSecond();
        return elapsedSeconds > (long) timeoutMinutes * 60;
    }

    public void incrementPoll() {
        pollCount++;
    }

    public int getPollCount() {
        return pollCount;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getOrderCode() {
        return orderCode;
    }

    public Player getPlayer() {
        return player;
    }

    public PaymentPackage getPackage() {
        return pkg;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public int getPollIntervalSeconds() {
        return pollIntervalSeconds;
    }

    public int getTimeoutMinutes() {
        return timeoutMinutes;
    }
}
