# HANDOFF — `easyredstone` (Clean Rewrite v2.0.0)

> Dự án được dựng mới sạch hoàn toàn tại `C:\Projects\mc_mods\er_clean\` dựa chỉ trên đặc tả hành vi ở `MOD_ARCHITECTURE.md` (Mục 0, 2, 5.3) và `META-INF/MANIFEST.MF`. Không copy code `net/` cũ, không đụng `C:\Projects\mc_mods\easyredstone\` và không đụng `C:\SuiiKaoVPS\`.

## 1. Bảng phiên bản & tag đã xác minh (MC `1.21.11`, 2026-12-24)

| File | Khóa / dòng | Giá trị đã điền | Kiểm chứng HTTP |
|---|---|---|---|
| `gradle.properties` | `loader_version` | `0.19.5` (giữ `fabricloader >=0.18.0` trong `fabric.mod.json`) | Có trong Meta `1.21.11` (`stable=false`; bản stable mới nhất: `0.20.1`), POM `200` |
| `gradle.properties` | `yarn_mappings` | `1.21.11+build.6` | `maven.fabricmc.net` POM `200` (`stable=true`) |
| `gradle.properties` | `fabric_version` | `0.141.7+1.21.11` | `maven.fabricmc.net` POM `200` (`release`) |
| `gradle.properties` | `modmenu_version` | `17.0.1` | `maven.terraformersmc.com` POM `200` (`release`; có beta `17.1.0-beta.2`) |
| `gradle.properties` | `litematica_version` | `0.26.17` (đổi sang `maven.modrinth:litematica` trong `build.gradle`) | `masa.dy.fi` `404` → Modrinth Maven POM & JAR `200` (`litematica-fabric-1.21.11-0.26.17.jar`, `release`) |
| `gradle.properties` | `malilib_version` | `0.27.21` (đổi sang `maven.modrinth:malilib` trong `build.gradle`) | `masa.dy.fi` `404` → Modrinth Maven POM & JAR `200` (`malilib-fabric-1.21.11-0.27.21.jar`, `release`) |
| `gradle.properties` | `loom_version` | `1.16.3` (giữ nguyên) | Có trong `fabric-loom/maven-metadata.xml` (`release=1.20.2`) |
| `.github/workflows/build_fabric_mod.yml` | `gradle-version` | `9.4.1` (giữ nguyên) | `services.gradle.org/distributions/gradle-9.4.1-bin.zip` `200` |
| `.github/workflows/build_fabric_mod.yml` | `actions/checkout` | `@v7.0.1` | GitHub `releases/latest` |
| `.github/workflows/build_fabric_mod.yml` | `actions/setup-java` | `@v6.3.0` | GitHub `releases/latest` |
| `.github/workflows/build_fabric_mod.yml` | `gradle/actions/setup-gradle` | `@v6.5.0` | GitHub `releases/latest` + `setup-gradle/action.yml` `200` |
| `.github/workflows/build_fabric_mod.yml` | `actions/upload-artifact` | `@v7.0.2` (3 bước upload) | GitHub `releases/latest` |

> **Ghi chú:** Toàn bộ `11/11` placeholder đã được điền và xác minh. `litematica` và `malilib` đã chuyển `modCompileOnly` sang `maven.modrinth` vì kho `masa.dy.fi/maven` trả `404`.

## 2. Cách chỉnh phím 3 lớp (TRƯỚC Controls của Minecraft)

- **Mặc định an toàn:** Mở GUI = `K`, Bật/Tắt mod = `H`, Xoay hướng = `NONE`, Đổi hồ sơ = `NONE` (tránh `RIGHT_SHIFT` của Meteor và `I` của Item Render Toggle).
- **Lớp 1 — Trước khi mở game:** Sửa trực tiếp mục `keybinds` trong `.minecraft/config/easyredstone.json` (`guiKey`, `toggleKey`, `cycleRotationKey`, `cycleProfileKey`). Khi vào game, mod phát hiện giá trị khác `lastSyncedKeybinds` nên tự đồng bộ sang `options.txt`.
- **Lớp 2 — Trong ClickGUI:** Nhấn `K` (hoặc nút `Phím tắt` ở góc trên) → đầu tab **HUD & Hệ thống** → bấm nút phím → **Nhấn phím bất kỳ...** (hỗ trợ bàn phím + nút chuột phụ `MOUSE_4`/`MOUSE_5`; `ESC` hủy bắt phím; `Backspace`/`Delete` đặt về `NONE`). Cảnh báo màu vàng/đỏ sẽ hiện ngay cạnh nếu trùng phím Vanilla hoặc mod khác.
- **Lớp 3 — Đồng bộ 2 chiều an toàn:** Chỉ ghi đè `KeyBinding` + `options.write()` khi bạn bấm **Lưu & Áp dụng** hoặc khi sửa JSON bên ngoài; không ghi đè ngược nếu bạn tự chỉnh phím trong màn hình **Controls của MC**.

## 3. Lưu ý về lần build đầu tiên trên GitHub Actions

Do máy chính (N5000 / 8 GB RAM) không chạy `javac`/`gradle` cục bộ, **lượt chạy GitHub Actions đầu tiên sẽ là bước kiểm lỗi compile thật sự**. Nếu có dòng lỗi đỏ liên quan chữ ký API Minecraft `1.21.11` (ví dụ `Click`, `KeyInput`, `CharInput`, `KeyBinding.Category`, `PlayerInput`, hoặc import Litematica/ModMenu), chỉ cần dán artifact `easyredstone-build-log` về để sửa đúng chỗ đó.

## 4. 5 bước test nhanh sau khi tải `.jar`

1. **Singleplayer (không mod phụ):** Bật `H`, chuột phải đặt Hopper/Repeater trực tiếp lên rương không cần giữ Shift; kiểm tra không mở GUI rương và sprint được giữ khi đang chạy.
2. **Không có Litematica:** Xác nhận game khởi động bình thường không crash; góc trên ClickGUI hiển thị chấm đỏ `LIT: OFF`, HUD hiện `LIT: OFF`.
3. **Có Litematica:** Mở schematic đơn giản, kiểm tra chấm xanh `LIT: OK`, nhắm ô schematic trống chuột phải tự swap đúng đồ, đặt Repeater/Comparator tự chỉnh đúng delay/mode.
4. **Có ModMenu:** Vào danh sách Mods → chọn `Easy Redstone` → bấm nút cấu hình mở đúng ClickGUI 5 tab (và thử thu nhỏ cửa sổ `< 540px` xem sidebar phải ở tab `Blocks` tự ẩn).
5. **Chế độ `Safe Server`:** Tab **Hồ sơ & An toàn** → áp dụng `Server an toàn` → kiểm tra đã tắt `rotationSpooferEnabled`, `autoAdjustRedstone`, `smartPlacementEnabled`, `autoRefillBuckets`; thử nhấn `K` đổi 1 nút rồi bấm `ESC` kiểm tra thanh xác nhận `Lưu / Bỏ / Quay lại`.

## 5. Trạng thái kiểm định tĩnh gần nhất

- Toàn bộ file Java 4 tầng (`core/`, `compat/`, `gui/`, `runtime/`, `mixin/`), JSON tài nguyên (`fabric.mod.json`, `easyredstone.mixins.json`, `vi_vn.json`, `en_us.json`) và 2 script PowerShell 5.1 đã qua kiểm tra tĩnh (xem kết quả báo cáo).
- Chưa biên dịch Java thật và chưa test in-game.
