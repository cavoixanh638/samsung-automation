# Samsung Automation — 0.3.0-alpha2

Ứng dụng offline chuyên Call settings của Samsung. Ưu tiên Record calls → Auto record calls. Bản 0.3-alpha đã bỏ cơ chế Accessibility và không tự mở Phone hoặc bật màn hình trong lịch/Repeat/kiểm tra ngay. **Chưa xác minh quyền ghi Auto record calls, nên lịch tự động vẫn tạm khóa.**

## Bước xác minh trên điện thoại
Cài APK alpha từ [Actions](https://github.com/cavoixanh638/samsung-automation/actions) sau khi build đạt. Mở tab Call settings → Kiểm tra khả năng chạy ngầm. Tự đặt công tắc Auto record calls Tắt, quay về app và chụp trạng thái 1; tự đặt Bật, chụp 2; tự đặt Tắt, chụp 3. Hoàn nguyên trạng thái ban đầu. Chỉ bật ghi âm khi đã đáp ứng yêu cầu thông báo/đồng ý và xác nhận Samsung. Sao chép báo cáo gửi cho người phát triển nếu muốn. App chỉ đọc Settings provider mà Android cho phép, lọc khóa liên quan ghi âm và giá trị đơn giản; không đọc file riêng của Phone, số điện thoại, bản ghi, không gửi mạng. Không tìm thấy khóa không đồng nghĩa chắc chắn không có API khác.

## Kiến trúc
- BackgroundEngine + CallSettingBackend: read/compare/write/readback; từ chối ghi nếu chưa xác định được quyền/trạng thái. Backend production hiện là UnverifiedRecordBackend, fake chỉ trong unit test.
- Schedule: AlarmManager, executor một luồng, goAsync cho receiver, migration giữ lịch/lịch sử nhưng tạm dừng các lịch cũ. Không dùng Accessibility hoặc Shizuku chưa xác minh.
- Nếu backend được chứng minh hợp lệ, tích hợp riêng cho đúng model/firmware. Không bypass xác nhận, giới hạn vùng, khóa màn hình hay thông báo ghi âm.
- Repeat phút/giờ, nhiều lịch, lịch sử giữ nguyên; exact alarm/Doze vẫn có giới hạn. Các Call settings khác chưa triển khai.

## Build
JDK 17, Gradle 8.9, Android SDK 35. gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug.
[Roadmap](docs/BACKGROUND_PLAN.md) · [Kiểm thử chạy nền](docs/BACKGROUND_TEST.md) · [GitHub Actions](https://github.com/cavoixanh638/samsung-automation/actions)

## Alpha2 — bước thử ghi
Kết quả chẩn đoán trên SM-G780G / Android 13 / Samsung Phone 14.7.60 / Telephony UI 14.5.01.56 cho thấy `system:record_calls_automatically_on_off` đổi 0→1→0 theo UI. Mở Call settings → Thử quyền ghi Auto record calls, cấp WRITE_SETTINGS bằng màn hình Android, chủ động thử một lần Bật/Tắt và xác nhận công tắc trên Samsung Phone. Không dùng Shizuku, Accessibility, root hoặc ghi khóa tùy ý. Nếu provider từ chối, dừng. Gửi báo cáo; kết quả đọc lại trong provider chưa chứng minh Samsung Phone thực sự áp dụng. Sau thử nghiệm hoàn nguyên. Lịch vẫn tạm khóa đến khi xác minh.
