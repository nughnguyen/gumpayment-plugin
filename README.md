<div align="center">

# 💎 GumballZPay Plugin

**PaperMC plugin tích hợp thanh toán VietQR/SePay cho server Minecraft**

[![Version](https://img.shields.io/badge/version-1.0.0-cyan?style=for-the-badge)](https://github.com/nughnguyen/gumpayment-plugin/releases)
[![PaperMC](https://img.shields.io/badge/PaperMC-1.21.1-green?style=for-the-badge)](https://papermc.io/)
[![Java](https://img.shields.io/badge/Java-21+-orange?style=for-the-badge)](https://adoptium.net/)
[![License](https://img.shields.io/badge/license-MIT-blue?style=for-the-badge)](LICENSE)

[📖 Documentation](https://gumballzhub.vercel.app/docs) • [🛒 Store](https://gumballzhub.vercel.app/minecraft/store) • [📦 Releases](https://github.com/nughnguyen/gumpayment-plugin/releases)

</div>

---

## ✨ Tính năng

- 💰 **Nạp xu in-game** qua thanh toán ngân hàng VietQR (SePay webhook)
- ⭐ **Auto-Rank** — Tự động lên rank khi tổng tiền nạp đạt ngưỡng (vĩnh viễn)
- 🖥️ **GUI Shop** — Inventory 54 slot đẹp mắt, click để mua
- 🎁 **Gift Code** — Admin tạo mã tặng xu cho người chơi
- 🌐 **Web Store** — Người chơi nạp trực tiếp từ website, không cần vào server
- 📱 **Claim Code** — Code đổi xu dùng được kể cả khi chưa từng vào server
- 🔄 **Auto-poll** — Plugin tự kiểm tra thanh toán mỗi 5 giây

## 📋 Yêu cầu

| Phần mềm         | Phiên bản                     |
| ---------------- | ----------------------------- |
| PaperMC / Purpur | 1.21.1+                       |
| Java             | 21+                           |
| Vault            | Any                           |
| LuckPerms        | 5.x (optional, cho auto-rank) |
| EssentialsX      | Any (economy provider)        |

## 📦 Cài đặt

1. Tải `GumballZPay-1.0.0.jar` từ [Releases](https://github.com/nughnguyen/gumpayment-plugin/releases)
2. Bỏ vào thư mục `/plugins/` của server
3. Khởi động lại server → file `config.yml` tự tạo trong `plugins/GumballZPay/`
4. Chỉnh `config.yml`:

```yaml
api:
  url: "https://gumballzhub.vercel.app"
  secret: "YOUR_MINECRAFT_API_KEY" # Phải khớp với MINECRAFT_API_KEY trên Vercel
```

5. `/gzpay reload` để áp dụng config

## ⚙️ Cấu hình (`config.yml`)

```yaml
api:
  url: "https://gumballzhub.vercel.app"
  secret: "your-secret-key-here"
  timeout_seconds: 10

payment:
  poll_interval_seconds: 5 # Kiểm tra mỗi N giây
  poll_timeout_minutes: 10 # Hủy đơn sau N phút

packages:
  money_20k:
    name: "§a§l💰 20,000 Xu"
    description: "Nhận 20,000 xu vào tài khoản"
    price_vnd: 20000
    reward_type: money
    reward_value: 20000

auto-rank:
  enabled: true
  broadcast: true
  ranks:
    - required_total_vnd: 50000
      luckperms_group: "vip"
      display_name: "§e§lVIP"
    - required_total_vnd: 150000
      luckperms_group: "vip_plus"
      display_name: "§6§lVIP+"
    - required_total_vnd: 350000
      luckperms_group: "legend"
      display_name: "§c§lLEGEND"
    - required_total_vnd: 700000
      luckperms_group: "god"
      display_name: "§d§lGOD"
```

## 🎮 Lệnh trong game

| Lệnh                             | Quyền               | Mô tả                  |
| -------------------------------- | ------------------- | ---------------------- |
| `/store`                         | `gumballzpay.use`   | Mở GUI cửa hàng        |
| `/napthe`                        | `gumballzpay.use`   | Mở GUI cửa hàng        |
| `/napthe <gói>`                  | `gumballzpay.use`   | Tạo đơn mua gói cụ thể |
| `/napthe huy`                    | `gumballzpay.use`   | Hủy đơn đang chờ       |
| `/napthe redeem <mã>`            | `gumballzpay.use`   | Đổi mã claim/gift code |
| `/gzpay reload`                  | `gumballzpay.admin` | Reload config          |
| `/gzpay status`                  | `gumballzpay.admin` | Kiểm tra API           |
| `/gzpay giftcode <xu> [ghi chú]` | `gumballzpay.admin` | Tạo gift code          |

## 💳 Luồng thanh toán

```
Player /napthe money_20k
    → Plugin gọi POST /api/minecraft/create-order
    → Nhận QR link → Player click → Thanh toán ngân hàng
    → SePay webhook → Supabase → Plugin poll thành công
    → Vault +20,000 xu → Kiểm tra auto-rank
```

**Web Store (không cần vào server):**

```
Người dùng vào gumballzhub.vercel.app/minecraft/store
    → Nhập tên Minecraft + chọn gói → QR thanh toán
    → Sau khi TT thành công → Nhận mã claim (VD: MC3X9KZA)
    → Vào game: /napthe redeem MC3X9KZA → nhận xu!
```

## 🔧 Build từ source

```bash
git clone https://github.com/nughnguyen/gumpayment-plugin.git
cd gumpayment-plugin

# Windows
./build.bat

# PowerShell
./build.ps1
```

JAR xuất ra: `target/GumballZPay-1.0.0.jar`

## 📂 Cấu trúc project

```
GumballZPay/
├── src/main/java/vn/gumballz/pay/
│   ├── GumballZPayPlugin.java       # Main class
│   ├── commands/
│   │   ├── NapTheCommand.java       # /napthe
│   │   ├── StoreCommand.java        # /store
│   │   └── GzPayCommand.java        # /gzpay (admin)
│   ├── gui/
│   │   ├── StoreGUI.java            # Inventory GUI builder
│   │   └── StoreGUIListener.java    # Click handler
│   ├── managers/
│   │   ├── PaymentManager.java      # Core payment flow
│   │   ├── RankManager.java         # LuckPerms integration
│   │   ├── MoneyManager.java        # Vault integration
│   │   └── PlayerDataManager.java   # Persistent player data
│   ├── models/
│   │   ├── PaymentPackage.java      # Package data model
│   │   └── PendingOrder.java        # In-flight order model
│   └── utils/
│       ├── HttpUtils.java           # HTTP client wrapper
│       └── PackageLoader.java       # Config parser
└── src/main/resources/
    ├── plugin.yml
    └── config.yml
```

## 📝 License

MIT © 2025 [GumballZ Hub](https://gumballzhub.vercel.app)
