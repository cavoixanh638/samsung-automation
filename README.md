# Samsung Automation

Ứng dụng Android offline chuyên quản lý Call settings của Samsung Phone, bắt đầu với Record calls → Auto record calls. Không ghi âm riêng, không đọc nội dung cuộc gọi, không tải dữ liệu lên mạng. Chỉ sử dụng trên thiết bị được phép quản lý; tuân thủ nghĩa vụ thông báo/đồng ý khi ghi âm. Không vượt qua màn hình xác nhận hay khóa màn hình.

## v0.1
- Một quy tắc bật/tắt tự động ghi âm; lịch hằng ngày hoặc kiểm tra ngay.
- Repeat theo phút/giờ, chỉ sửa khi đọc được giá trị khác, xác minh sau khi sửa.
- Lịch sử lưu cục bộ, không lưu số điện thoại.
- Accessibility chỉ thao tác trên màn hình Record calls đã mở sẵn; khi màn hình khác hoặc khóa máy, báo cần mở đúng màn hình. Đây là bản thử nghiệm an toàn; chưa tự điều hướng Samsung Phone và chưa xác minh tên/ID trên thiết bị thật.
- Hẹn giờ không chính xác tuyệt đối do Android Doze; tự lên lịch lại khi khởi động máy.
- CI: unit tests, lint, assembleDebug, APK artifact. Chưa xác nhận chạy thành công.

Xem docs/PLAN.md và docs/DEVICE_TEST.md.
