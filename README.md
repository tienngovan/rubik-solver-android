# Rubik Solver (Android)

Ứng dụng Android giải Rubik 3x3:

1. **Quét bằng camera**: quét lần lượt 6 mặt (F → R → B → L → U → D) theo hướng dẫn trên màn hình. Màu từng ô được nhận diện trực tiếp, sau đó gom nhóm theo màu ô tâm (mỗi màu đúng 9 ô).
2. **Kiểm tra màu**: xem sơ đồ trải phẳng của khối, chạm để sửa ô nhận sai.
3. **Lời giải** (thuật toán hai pha Kociemba, thường ~20 bước):
   - Tab **Mô phỏng** (mở mặc định): khối 3D xoay từng mặt có hoạt ảnh, các nút lùi/tới/tự chạy, chỉnh tốc độ, kéo để xoay góc nhìn.
   - Tab **Các bước**: danh sách từng bước kèm ký hiệu và mô tả tiếng Việt; chạm vào một bước để mở mô phỏng tại bước đó.
   - Tab **Hướng dẫn**: cách nhận diện khối (tâm, cạnh, góc), ký hiệu xoay, cách quét, và 7 bước giải tự tay theo từng tầng, mỗi công thức có mô phỏng 3D. Cũng mở được từ trang chủ.

## Build

Cần JDK 17 và Android SDK (compileSdk 36).

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
./gradlew assembleDebug          # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # kiểm thử bộ giải
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Cấu trúc

- `solver/` – CubieCube, FaceCube (chuyển đổi và kiểm tra hợp lệ), bảng toạ độ và cắt tỉa, tìm kiếm hai pha.
- `cube/` – mô hình sticker 3D và trình vẽ Compose Canvas (painter's algorithm).
- `scan/` – CameraX + bộ phân tích màu, phân cụm màu, màn hình quét và kiểm tra.
- `ui/` – ViewModel, trang chủ, màn hình kết quả (2 tab).
