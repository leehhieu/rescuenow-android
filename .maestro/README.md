# Luồng UI Maestro (P11 tuỳ chọn)

| File | Nội dung | Tag |
|---|---|---|
| `01_user_assistant_request.yaml` | Người dùng `0911111111`: trợ lý AI → gợi ý nhanh "Xe thủng lốp" → thẻ công ty → form điền sẵn → chọn Cứu hộ Thanh Xuân (C3) → gửi → "Chờ tiếp nhận" (UC-17 → UC-10) | `e2e` |
| `02_company_accept_complete.yaml` | Công ty C3 `0922222203`: nhận yêu cầu vừa tạo (xe 30C-333.31, tên nhân viên) → bắt đầu → hoàn tất 70.000 đ (quy trình 4.2) | `e2e` |
| `03_screenshots.yaml` | Chụp 17 màn chính vào `docs/screenshots/` (người dùng, công ty, admin) | `screenshots` |

Chạy (trong `RescueApp/`, máy ảo đã cài app, server chạy với seed demo và MySQL):

```bash
maestro test --include-tags e2e .maestro
maestro test -e OUT="$(cd .. && pwd)/docs/screenshots" .maestro/03_screenshots.yaml
```

- `01` rồi `02` phải chạy liền nhau: yêu cầu hết hạn sau `APP_REQUEST_PENDING_TIMEOUT` (cấu hình chạy thử trong app
  desktop dùng 1 phút). Người dùng `0911111111` không được có yêu cầu đang mở (BR-04) — `02` hoàn tất yêu cầu nên chạy
  lại cặp này được.
- Mỗi luồng bắt đầu bằng `clearState` (đăng xuất, quên điểm mẫu đã chọn), nên `01` và `03` tự chọn Hồ Hoàn Kiếm ở màn trợ lý.
- Có `AI_API_KEY`: lời đáp của trợ lý đến sau ~1–4 s; không có key: "chế độ cơ bản" trả ngay — cả hai đều có thẻ công ty.
- Bẫy đã gặp: `inputText` không gõ được tiếng Việt có dấu (bấm gợi ý nhanh thay vì gõ), bàn phím tự sửa "boc" thành
  "Box", `hideKeyboard` trong bottom sheet khi bàn phím đã ẩn thành Back và đóng sheet (luồng `02` không dùng nó).
- Đã chạy trơn trên AVD Pixel_9 ngày 2026-12-24 (server MySQL + Gemini thật).
