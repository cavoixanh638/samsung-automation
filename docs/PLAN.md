# Kế hoạch và phạm vi

**Ưu tiên mới (06/12/2026):** [v0.3 — Background Mode](BACKGROUND_PLAN.md). Thay thế cơ chế mở Samsung Phone khi chạy lịch/Repeat bằng backend trực tiếp được cấp quyền; xác minh khả thi trên thiết bị trước, không fallback UI. Danh sách v0.2 dưới đây là hiện trạng lịch sử. **0.3-alpha1:** đã tách engine nền, bỏ Accessibility, thêm chẩn đoán chỉ đọc; backend Auto record calls chưa xác minh nên tạm chặn thực thi. Xem [BACKGROUND_TEST.md](BACKGROUND_TEST.md).
## Giai đoạn 1 — Record calls
- [x] Danh mục Call settings theo ảnh người dùng.
- [x] Giao diện 3 tab, thêm/sửa/xóa/bật/tắt nhiều lịch, chọn ngày và giờ, Repeat phút/giờ, tạm dừng, kiểm tra và áp dụng ngay.
- [x] Bộ lập lịch, logic ưu tiên, khôi phục sau reboot, theo dõi mở khóa, kiểm tra quyền exact alarm.
- [x] Lịch sử offline trước/sau, thời gian phát hiện, bộ lọc và gộp lỗi lặp.
- [x] Điều hướng thử nghiệm Call settings → Record calls → Auto record calls, selector EN/VI, fallback Samsung Phone → More options → Settings, chỉ bấm công tắc được xác định, kiểm tra lại, dừng khi khóa/gọi/xác nhận.
- [x] Kiểm thử đơn vị logic lịch/Repeat/xung đột/hoãn và CI biên dịch.
- [ ] Xác minh kết quả CI của bản cập nhật và APK.
- [ ] Nghiệm thu Samsung One UI thật: intent, selector, quyền, hoạt động nền, giờ hẹn, unlock, reboot.
- [ ] Xác minh lựa chọn đối tượng auto record nếu cần, không tự động quản lý bản ghi âm.

## Giai đoạn sau
Block numbers; Bixby text call; Call background; Caller information; Call alerts and ringtone; Answering and ending calls; Quick decline messages; Call display while using apps; Wi-Fi Calling; Voicemail. Chỉ bổ sung khi xác định rõ API hoặc giao diện và kiểm thử. Không thêm tính năng ngoài Call settings.

Nguồn đối chiếu: https://www.samsung.com/sa_en/support/mobile-devices/how-to-use-the-call-recording-feature-on-your-samsung-galaxy-smartphone/ ; https://developer.android.com/reference/android/telecom/TelecomManager#ACTION_SHOW_CALL_SETTINGS ; https://developer.android.com/develop/background-work/services/alarms .
