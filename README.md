# Samsung Automation — 0.3.0-alpha3

Ứng dụng offline chuyên Call settings của Samsung. Bản này **chỉ đọc** trạng thái Auto record calls trên SM-G780G / Android 13 / Samsung Phone 14.7.60 / Telephony UI 14.5.01.56 (khóa đã quan sát). Không tự ghi âm, không truy cập số điện thoại, nội dung hoặc tệp ghi âm. Không cần Accessibility, WRITE_SETTINGS, Shizuku, root hay Internet. Đã bỏ luồng thử ghi alpha2 vì thiết bị từ chối.

## Giám sát
Mở Call settings → Giám sát định kỳ trong nền, chọn Repeat (1–1440 phút). Mặc định tắt. Lần đầu chỉ lấy mốc; những lần tiếp theo lưu thay đổi được quan sát hoặc lỗi đọc mới. ContentObserver hỗ trợ khi tiến trình còn sống; AlarmManager kiểm tra định kỳ và tái lập sau boot khi được phép. Không mở Phone hoặc đánh thức màn hình. Android có thể trì hoãn alarm, kill tiến trình hoặc ngừng chạy sau Force stop; không bảo đảm phát hiện mọi thay đổi giữa hai lần đọc. Không xác định ai thay đổi hay thời điểm thực tế.

## Lịch
Giữ nhiều lịch theo ngày/giờ, Repeat và mục tiêu. Các lịch chỉ kiểm tra, không ghi. Dùng nút tạm dừng cho lịch; công tắc giám sát độc lập. Sao lưu/khôi phục lịch JSON bằng trình chọn tệp; khôi phục thay lịch, giữ lịch sử và tạm dừng. Xuất CSV toàn bộ lịch sử. Dữ liệu cục bộ; không gửi lên mạng.

## Phát hành
[GitHub Actions](https://github.com/cavoixanh638/samsung-automation/actions) chạy test, lint, build và kiểm tra chữ ký APK. Tên artifact theo version. [Cấu hình ký ổn định](docs/SIGNING.md) cần chủ repo thiết lập secrets một lần. Không có secrets thì chỉ xuất APK debug; không cam kết cập nhật đè.

## Điểm chặn
Thử ghi bằng WRITE_SETTINGS thất bại trên điện thoại thật. Chưa tích hợp Shizuku hoặc tự ghi; cần kết quả thử ADB riêng trước. Bản alpha3 cần nghiệm thu đọc, lịch, Repeat và giám sát khóa màn hình trên thiết bị. [Hồ sơ](docs/BACKGROUND_TEST.md) · [Kịch bản alpha3](docs/ALPHA3_TEST.md)
