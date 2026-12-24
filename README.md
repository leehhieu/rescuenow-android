# RescueNow — ứng dụng Android

App Android của RescueNow, hệ thống hỗ trợ sự cố xe trên đường. Một app dùng chung cho 3 vai trò: người dùng gặp sự cố,
công ty cứu hộ và quản trị viên.

Server (bắt buộc phải chạy trước): <https://github.com/leehhieu/rescuenow-server>

## Tính năng chính

- **Người dùng**: trò chuyện với trợ lý AI để được hướng dẫn an toàn và gợi ý đội cứu hộ, gửi yêu cầu, theo dõi trạng
  thái, huỷ, đánh giá, xem đội cứu hộ gần vị trí đã chọn.
- **Công ty cứu hộ**: nhận yêu cầu (chọn xe, nhân viên, ETA), cập nhật tới khi hoàn tất, quản lý bảng giá, đội xe, hồ sơ,
  xem thống kê.
- **Quản trị viên**: duyệt / tạm khoá công ty, khoá tài khoản, kiểm duyệt đánh giá, thống kê và chỉ số AI.

Công nghệ: Kotlin, Jetpack Compose (Material 3), MVVM, Hilt, Retrofit, DataStore.

## Chạy

Cần Android Studio (AGP 8.11.2, JDK 21 đi kèm) và máy ảo hoặc điện thoại Android.

1. Chạy server theo hướng dẫn ở repo server.
2. Mở thư mục này bằng Android Studio rồi bấm Run, hoặc:
   ```bash
   export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
   ./gradlew installDebug
   ```
3. Máy ảo gọi server qua `10.0.2.2:8080`, không cần cấu hình. Điện thoại thật: thêm vào `local.properties` dòng
   `rescue.baseUrl=http://<IP LAN của máy chạy server>:8080/`.
4. Đăng nhập bằng tài khoản demo ghi trong README của repo server.

## Kiểm thử

```bash
./gradlew lintDebug testDebugUnitTest assembleDebug
```

Luồng UI bằng Maestro: [`.maestro/README.md`](.maestro/README.md).

## Ghi chú

- Vị trí chọn trong 10 điểm mẫu ở Hà Nội, không dùng GPS; trạng thái cập nhật bằng polling 5 giây.
- Phiên bản thư viện khoá theo AGP 8.11.2 (compileSdk 36), không nâng theo gợi ý của lint.
- Chú thích trong mã có nhắc `Plan/`, `docs/`: tài liệu của repo phát triển gốc, không nằm trong repo này.
