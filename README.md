# Samsung Automation

Ứng dụng Android offline dành riêng cho Samsung Phone → Call settings. Phiên bản 0.2 tập trung vào **Record calls → Auto record calls**, điều chỉnh công tắc ghi âm có sẵn, không tự ghi âm. Không có quyền Internet, microphone, danh bạ, lịch sử cuộc gọi hoặc lưu trữ tệp ghi âm.

## Sử dụng
1. Cài APK debug được xuất từ [GitHub Actions](https://github.com/cavoixanh638/samsung-automation/actions).
2. Mở ứng dụng, cấp Accessibility. Android có thể yêu cầu cho phép Restricted settings khi cài ngoài cửa hàng.
3. Cấp quyền hẹn giờ chính xác nếu muốn, cho phép thông báo kết quả.
4. Tạo một hoặc nhiều lịch bật/tắt Auto record calls; chọn ngày, giờ, Repeat và chế độ tự khôi phục/chỉ giám sát.
5. Có thể bật tùy chọn cho phép tự mở Call settings. Nếu intent mở trực tiếp không hoạt động, ứng dụng thử mở Samsung Phone (không gọi điện) rồi tìm menu More options → Settings. Nếu không nhận diện được thì mở Record calls hoặc Auto record calls thủ công.
6. Kiểm tra/Áp dụng ngay từng lịch, xem lịch sử và trạng thái.

## Phạm vi
- Lịch mới chỉ bắt đầu từ giờ hẹn tiếp theo, không chạy hồi tố trước ngày tạo. Lịch có giờ gần nhất đã đến thắng; Repeat duy trì đến khi lịch tiếp theo đến hoặc bị tắt.
- Lần hẹn đầu tiên đặt giá trị, Repeat đọc và so sánh, chỉ chỉnh nếu sai và được phép. Nhật ký ghi giá trị trước/sau, thời điểm phát hiện, trạng thái lỗi. Không xác định danh tính người chỉnh.
- Có thể tự điều hướng màn hình Samsung bằng nhãn chính xác, không dùng tọa độ. Đường dẫn/selector là giả thuyết dựa trên tài liệu Samsung, phải kiểm thử trên thiết bị.
- Nếu khóa máy/tắt màn hình/đang gọi, hoãn; không tự vượt khóa. Khi có xác nhận Samsung, dừng và yêu cầu người dùng thao tác. Không làm im thông báo ghi âm. Chỉ sử dụng trên thiết bị có quyền quản lý, tuân thủ yêu cầu thông báo/đồng ý.
- Android có thể trì hoãn lịch, kể cả khi có exact alarm; không cam kết Repeat chính xác từng phút. Không bảo đảm tự chạy khi bị Force stop.
- Các mục Call settings ngoài Auto record calls được liệt kê theo ảnh người dùng, chưa triển khai. Không truy cập danh sách bản ghi.
- Bản 0.2 chưa xác minh thiết bị Samsung thật; xem [kế hoạch](docs/PLAN.md) và [kịch bản nghiệm thu](docs/DEVICE_TEST.md).

## Build
JDK 17, Gradle 8.9, Android SDK 35. Chạy gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug. Workflow tự chạy khi đẩy mã nguồn lên main và lưu APK nếu thành công.
