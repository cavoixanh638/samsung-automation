# Kiểm tra thực hiện ngày 06/12/2026

- GitHub Actions run 47592845514 (bản 0.1): thành công; có APK debug và báo cáo.
- Kiểm tra JVM độc lập bằng kotlinc và Java: 15/15 tình huống của logic Rule/Planner/decide bản 0.2 đạt (ngày tạo, lịch tiếp theo, lịch đầu, Repeat, chỉ giám sát, ưu tiên giờ gần nhất, ngày trong tuần, lịch tắt, xung đột, hoãn và thử lại, trạng thái đúng/sai/không xác định).
- Bổ sung 7 unit test về bộ lọc nhãn của selector để không nhầm công tắc thông báo với Auto record calls.
- Android build, lint, unit tests bản cập nhật: xem Actions theo commit mới nhất; không ghi nhận thành công nếu chưa có kết quả.
- Chưa có thiết bị Samsung để xác minh UI thật. Android emulator chuẩn không có Samsung Phone/One UI.
- Mỗi bản APK debug có thể dùng khóa ký tạm khác nhau trên CI. Nếu cập nhật APK báo xung đột chữ ký, chưa nên gỡ bản cũ nếu cần giữ lịch sử. Cần khóa ký phát hành do chủ dự án quản lý để nâng cấp ổn định; không lưu khóa bí mật trong repo public.

## 0.3-alpha1
Đã viết unit test BackgroundEngineTest và ProbeLogicTest; trạng thái build/test xem Actions. Chưa kiểm thử thiết bị Samsung. Không dùng kết quả fake backend để kết luận chỉnh được Auto record calls thật.

## 0.3-alpha2
Alpha1 workflow 47606564868 đã thành công. Kết quả thiết bị: một khóa tương quan 0→1→0. Alpha2 bổ sung RecordWriteGateTest và màn hình kiểm tra ghi thủ công; chưa có kết quả CI/thiết bị của alpha2.

## Alpha3
Đã viết ObservationLogicTest, BackupCodecTest và giữ các test engine/Planner. Kết quả CI và thiết bị cần xác nhận. Workflow có chế độ ký ổn định tùy secrets, chưa cấu hình khóa thật.

Run 47646001706: BUILD SUCCESSFUL (49 tasks), hậu xử lý artifact thất bại, chỉ test reports được tải lên. Đã tách package và viết test hồi quy cho package/backoff. Không công bố APK cho đến khi xác minh artifact của commit mới.

Run 47646740126: Gradle BUILD SUCCESSFUL, 4 Python tests pass; packaging fail do định dạng apksigner 37.0.0 `V2 Signer:`. Sửa parser và thêm test hồi quy định dạng log thật. Chưa công bố APK trước khi CI mới xác minh.
