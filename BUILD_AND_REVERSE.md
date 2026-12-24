# Hướng dẫn Build, Giữ Source Sạch & Dịch ngược Dự phòng

## 1. Không bao giờ phải dịch ngược mod của chính mình
- `build.gradle` đã bật sẵn `java { withSourcesJar() }`.
- Mỗi lần chạy build trên GitHub Actions sẽ tạo **2 gói riêng biệt**:
  1. `easyredstone-mod-jar`: chứa **file `.jar` chính** để bỏ vào `.minecraft/mods/` (đã lọc bỏ `-dev.jar` và `-sources.jar`).
  2. `easyredstone-sources-jar`: chứa **file `*-sources.jar`** (giữ mã nguồn Java sạch tương ứng đúng bản build đó).

## 2. Cách build `.jar` trên GitHub Actions (khuyên dùng cho máy chính yếu)
1. Điền hết các placeholder trong `gradle.properties` và `.github/workflows/build_fabric_mod.yml` (xem danh sách tại `HANDOFF.md`).
2. Chạy kiểm tra an toàn (chưa push):
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\tools\setup_github_actions.ps1
   ```
3. Khi đã báo `[OK] Khong con placeholder nao`, chạy với `-DoPush` hoặc push lên repo GitHub của bạn:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\tools\setup_github_actions.ps1 -DoPush
   ```
4. Vào tab **Actions** trên GitHub → chọn workflow **Build Fabric Mod** → bấm **Run workflow**.
5. Khi chạy xong (dấu tích xanh), tải artifact **`easyredstone-mod-jar`**, giải nén lấy file `.jar` duy nhất bên trong rồi chép vào `.minecraft/mods/`.

> Lưu ý: Repo mới chưa có file `gradlew` nên workflow đã tự xử lý nhánh dự phòng: nếu không thấy `./gradlew`, nó tự chạy `gradle build --no-daemon` bằng Gradle `9.4.1` do `setup-gradle` chuẩn bị.

## 3. Dự phòng build offline (chỉ dùng nếu sau này có máy mạnh)
- Nếu muốn biên dịch ở máy khác có RAM trống >= 8 GB và JDK 21: chạy `gradle build` hoặc tạo wrapper bằng `gradle wrapper --gradle-version 9.4.1`.
- Không khuyên chạy Gradle cục bộ trên máy chính N5000 / 8 GB RAM.

## 4. Cách dùng `tools/decompile_jar.ps1` cho file `.jar` khác bị mất source
Script này **không tự tải file thực thi từ Internet**, có chặn **Zip Slip** và giới hạn dung lượng/số lượng file giải nén.

- Chỉ giải nén + kiểm tra `MANIFEST.MF`:
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\tools\decompile_jar.ps1 -JarPath C:\duong_dan\mod_khac.jar
  ```
- Giải nén và gọi decompiler Vineflower/CFR **bạn đã tự tải sẵn trên máy**:
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\tools\decompile_jar.ps1 -JarPath C:\duong_dan\mod_khac.jar -DecompilerJar C:\tools\vineflower.jar
  ```
- Nếu script hiện `[CANH BAO] JAR nay dung mapping intermediary`, nghĩa là các tên class/hàm sẽ bị đổi thành `class_xxxx`/`method_xxxx` — chỉ nên đọc để hiểu hành vi rồi viết lại sạch.
