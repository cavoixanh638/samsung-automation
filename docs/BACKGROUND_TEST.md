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

## Kết quả thiết bị alpha2 (06/12/2026)
- SM-G780G / Android 13 / Samsung Phone 14.7.60 / Telephony UI 14.5.01.56. Gate model/version: true, WRITE_SETTINGS: true.
- Bốn lần thử 0→1 đều ném IllegalArgumentException; readback 0; UI không thay đổi theo người dùng. Nhãn lỗi là diễn giải của app, không phải nguyên văn thông báo exception từ SettingsProvider.
- Kết luận: backend WRITE_SETTINGS thông thường không ghi được khóa này trên thiết bị đã thử. Không lặp lại, không hạ target SDK để né hạn chế. Lịch ghi vẫn khóa.
- Bước nghiên cứu tiếp: kiểm tra tính khả thi với ADB được chủ thiết bị chủ động cấp quyền, chỉ đúng khóa đã quan sát, thử có kiểm soát khi không có cuộc gọi, tuân thủ điều khoản và thông báo/đồng ý ghi âm, hoàn nguyên trạng thái ban đầu; nếu bị từ chối thì dừng. Shizuku chỉ xem xét nếu thử nghiệm ADB và tác dụng thực tế thành công; không root, không vượt xác nhận. Tách trạng thái chỉ đọc với chỉnh nền. Không có kết quả ADB/Shizuku hay khóa màn hình tại thời điểm ghi.

## Kiểm thử ADB tiếp theo (chưa chạy trên máy thật)
- Công cụ Windows: [test-record-setting.cmd](../tools/test-record-setting.cmd). Tải Android SDK Platform-Tools chính thức từ https://developer.android.com/tools/releases/platform-tools ; giải nén và đặt script cạnh adb.exe. Kết nối duy nhất điện thoại qua USB, bật USB debugging và chấp nhận máy tính tin cậy.
- Script kiểm tra model SM-G780G, SDK 33; người dùng tự xác nhận phiên bản Phone/Telephony UI, không có cuộc gọi và điều kiện ghi âm. Bắt đầu từ ON đã bật thủ công trong Samsung Phone; thử chuyển OFF đúng một lần, đọc lại, yêu cầu đối chiếu UI. Thử chiều ON chỉ khi được xác nhận riêng. Dừng khi lỗi hoặc sai UI; người dùng hoàn nguyên trạng thái trước thử nghiệm trong Samsung Phone. Không root, không thay đổi khóa khác, không truy cập nội dung cuộc gọi. Không có tự động hóa trong script.
- Kết quả ADB shell là điều kiện cần, không đủ để kết luận Shizuku hoạt động. Nếu ADB thất bại, dừng thử ghi. Nếu cả hai chiều đạt, xác minh tác dụng bằng cuộc gọi có đồng ý rồi tích hợp Shizuku API UserService với quyền do chủ máy cấp, chỉ đúng thao tác allowlist, không API shell tùy ý, fail closed khi quyền mất hoặc firmware đổi. Không hứa khởi động Shizuku tự động sau reboot; Android 11+ hỗ trợ khởi động qua wireless debugging nhưng phải khởi động lại dịch vụ sau reboot.
- Nguồn: https://developer.android.com/tools/adb ; https://shizuku.rikka.app/guide/setup/ ; https://github.com/RikkaApps/Shizuku-API .
- Đây là script hỗ trợ thử nghiệm, chưa chạy trên Windows/điện thoại trong phiên làm việc này. Không thay đổi app hoặc kích hoạt workflow APK.

## Alpha3 song song ADB
Máy Windows đã có Platform Tools 37.0.1; dùng đường dẫn tuyệt đối hoặc PATH tạm theo phiên PowerShell, không cần tải thêm. Kết quả ADB trên điện thoại chưa có. Alpha3 triển khai đọc trên cấu hình đã quan sát, giám sát độc lập, ContentObserver + Repeat, lịch chỉ kiểm tra và lịch sử. Bỏ quyền WRITE_SETTINGS và màn hình thử ghi đã thất bại. Không tích hợp Shizuku khi chưa có kiểm chứng. Chưa nghiệm thu thiết bị, Doze, reboot, pin.

Alpha3 bổ sung sao lưu/khôi phục lịch JSON, xuất CSV, cấu hình ký APK qua secrets và đối chiếu chứng thư. Chi tiết: [ALPHA3_TEST.md](ALPHA3_TEST.md), [SIGNING.md](SIGNING.md). Chưa có khóa ký ổn định thực tế hoặc kết quả nghiệm thu điện thoại alpha3.
