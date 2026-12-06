# v0.3-alpha — kiểm tra khả năng chạy nền

## Trạng thái
Không có API Samsung được xác minh cho Auto record calls. Tài liệu Samsung chỉ mô tả thao tác giao diện, Shizuku chạy ADB không thể đọc dữ liệu riêng của ứng dụng khác. Không tích hợp Shizuku chỉ để thử quyền. Không giả định khóa. Nguồn: https://www.samsung.com/sa_en/support/mobile-devices/how-to-use-the-call-recording-feature-on-your-samsung-galaxy-smartphone/ ; https://github.com/RikkaApps/Shizuku-API ; https://shizuku.rikka.app/guide/setup/

## Alpha
- [x] Backend interface, engine read/compare/write/verify; backend production báo chưa xác minh.
- [x] Tách lịch khỏi Accessibility, xóa service và manifest permission, không tự mở Phone. Migration giữ lịch/lịch sử và tạm dừng.
- [x] App chẩn đoán chỉ đọc 3 lần Tắt/Bật/Tắt, không gửi mạng, báo phạm vi đọc và khóa ứng viên. Không có màn hình để nhập khóa tùy ý hoặc ghi thử.
- [x] Unit test engine và bộ lọc ứng viên được viết.
- [ ] CI pass và artifact; xem kết quả Actions đúng commit.
- [ ] Chụp chẩn đoán trên Samsung thật (có sự đồng ý, hoàn nguyên).
- [ ] Xác minh đường đọc/ghi hợp lệ nếu có; kiểm tra UI/call thử được đồng ý; nếu không có, kết luận không hỗ trợ hoặc nghiên cứu phương án API chính thức khác.
- [ ] Tích hợp backend thật, thử khóa/tắt màn hình, đo Repeat, reboot, pin, quyền, timeout/backoff đầy đủ. Không đánh dấu các mục này đạt khi mới có fake test.
- [ ] Bản ký ổn định để nâng cấp không mất dữ liệu.

Cài bản alpha chỉ để chẩn đoán. Nếu có APK 0.2 với chữ ký debug khác, Android có thể từ chối nâng cấp. Không gỡ app nếu cần giữ lịch sử; kiểm tra chữ ký và sao lưu trước.

## Tiêu chí alpha
Mở app → tab Call settings hiển thị Chưa xác minh; không đòi Accessibility. Tạo lịch, bấm kiểm tra: báo chưa xác minh, không mở Phone. Bấm áp dụng: không ghi; lịch sử ghi lỗi. Khi có dữ liệu chẩn đoán, chỉ khóa và giá trị 0/1/2/3/true/false/on/off được giữ; không có thông tin cuộc gọi. App không tự suy diễn ứng viên là giá trị thực.

## Đường lui
Bản 0.2 còn trong lịch sử Git; không tự fallback. Nếu bản 0.3 không tìm được backend hợp lệ, người dùng quyết định có tiếp tục dùng 0.2 hoặc bỏ hỗ trợ mục này. Không thay đổi firmware/CSC, không root, không sửa app Phone.

## 0.3-alpha2 — dữ liệu thiết bị và thử ghi
- [x] Báo cáo chỉ đọc trên SM-G780G / Android 13 / Phone 14.7.60 / Telephony UI 14.5.01.56: một ứng viên system:record_calls_automatically_on_off, 0→1→0; secure/global không có ứng viên.
- [x] Viết luồng thử ghi thủ công dùng WRITE_SETTINGS, allowlist chính xác khóa + phiên bản thiết bị, không tạo khóa mới, không thao tác khi audio khác MODE_NORMAL, đọc lại và xác nhận UI. Không ghi tự động.
- [ ] Xác nhận CI alpha2, cài APK.
- [ ] Xác nhận quyền ghi thực tế, cả hai chiều, UI Samsung và tác dụng; hoàn nguyên. Khi lỗi thì dừng. Không giả định quyền ghi chỉ vì đọc được.
- [ ] Sau khi quyền ghi và tác dụng được kiểm chứng, nối backend vào engine và nghiệm thu lịch/Repeat khi khóa màn hình.
