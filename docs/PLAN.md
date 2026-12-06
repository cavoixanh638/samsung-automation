# Kế hoạch
1. Record calls: Auto record calls bật/tắt, lịch, repeat, lịch sử. Prototype: chỉ màn hình đang mở, kiểm chứng selector trên thiết bị.
2. Xác minh đường dẫn vào Call settings và các mục con trên Samsung S20; chỉ thêm điều hướng có xác minh từng màn hình, không tự động vượt khóa hay xác nhận.
3. Xem xét các chế độ auto record của Samsung sau khi có ảnh màn hình con và kiểm thử.
4. Bổ sung từng mục theo ảnh gốc: Block numbers; Bixby text call; Record calls; Call background; Caller information; Call alerts and ringtone; Answering and ending calls; Quick decline messages; Call display while using apps; Wi-Fi Calling; Voicemail. Không mở rộng ngoài Call settings.

## Trạng thái
- Mã nguồn prototype và CI: đã viết, chờ kết quả build.
- Unit test logic: đã viết, chưa xác nhận chạy.
- Thiết bị Samsung: chưa kiểm thử.
- Repeat 1–1440 phút là khoảng yêu cầu, Android có thể trì hoãn. Một lịch hằng ngày trong bản đầu; nhiều lịch là việc tiếp theo.
