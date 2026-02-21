package vn.gumballz.pay.models;

/**
 * Đại diện cho một gói nạp (money hoặc rank)
 */
public class PaymentPackage {

    private final String id;
    private final String name; // Display name với màu sắc
    private final String description;
    private final int priceVnd; // Giá VND
    private final String rewardType; // "money" hoặc "rank"
    private final String rewardValue; // Tên group (rank) hoặc số xu (money)
    private final int durationDays; // Cho rank tạm thời (0 = vĩnh viễn)

    public PaymentPackage(String id, String name, String description,
            int priceVnd, String rewardType, String rewardValue, int durationDays) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.priceVnd = priceVnd;
        this.rewardType = rewardType;
        this.rewardValue = rewardValue;
        this.durationDays = durationDays;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getPriceVnd() {
        return priceVnd;
    }

    public String getRewardType() {
        return rewardType;
    }

    public String getRewardValue() {
        return rewardValue;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public boolean isRank() {
        return "rank".equalsIgnoreCase(rewardType);
    }

    public boolean isMoney() {
        return "money".equalsIgnoreCase(rewardType);
    }

    /** Giá hiển thị dạng "30,000đ" */
    public String getFormattedPrice() {
        return String.format("%,dđ", priceVnd).replace(',', '.');
    }
}
