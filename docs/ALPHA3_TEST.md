# Alpha3 — chỉ đọc
- [x] Tích hợp backend Settings.System chỉ đọc trên đúng cấu hình đã thử; không cho ghi. Bỏ quyền WRITE_SETTINGS và màn hình thử ghi khỏi manifest.
- [x] Giám sát riêng: baseline, ContentObserver khi process còn sống, Repeat 1–1440 phút qua elapsed-realtime alarm; không mở UI Samsung; ghi thay đổi/lỗi mới, không ghi mỗi lần đúng.
- [x] Lịch chỉ so sánh mục tiêu, không ghi. Giữ lịch cũ, tạm dừng mặc định khi migration.
- [x] Sao lưu/khôi phục lịch JSON có giới hạn kích thước/kiểm tra xung đột; xuất CSV lịch sử bằng Storage Access Framework.
- [x] Workflow APK đặt tên version, kiểm chứng chữ ký, SHA-256; hỗ trợ keystore qua Secrets, không có khóa thật thì chỉ ký debug.
- [ ] CI build/test alpha3.
- [ ] Nghiệm thu thật: mở app → bật giám sát, Repeat 5 phút, đọc baseline; đổi công tắc trong Phone rồi quay về, đối chiếu lịch sử; đổi trong khi app khác đang mở; khóa/tắt màn hình, kiểm tra thời gian lần đọc sau; thử hai chiều và hoàn nguyên. Chỉ thao tác hợp lệ và đã có sự đồng ý khi cần.
- [ ] Thử khi process bị hệ thống thu hồi, sau reboot/Doze, quyền exact alarm bị thu hồi; xác định độ trễ, các lần bỏ sót và pin. Không khẳng định ContentObserver tồn tại khi process chết.
- [ ] Thử lịch đúng/sai mục tiêu, không đổi công tắc; tắt giám sát và lịch, kiểm tra không còn alarm của chức năng tương ứng.
- [ ] Xuất CSV mở trên Excel; xuất JSON và khôi phục có xác nhận, kiểm tra lịch tạm dừng, history không mất; JSON lỗi/ quá lớn bị từ chối.
- [ ] Chủ repo cấu hình khóa ký ổn định và xác minh cập nhật đè giữa hai APK cùng chữ ký/versionCode tăng. Không lưu secret vào repo.
- [ ] Kết quả ADB và Shizuku vẫn là điểm chặn độc lập; không tích hợp ghi ở alpha3.

## Rà soát CI lần 7
Run 47646001706: Gradle test/lint/assembleDebug báo BUILD SUCCESSFUL, nhưng bước hậu xử lý thoát mã 1 không đủ thông tin xác định chính xác lệnh lỗi; không có APK artifact. Tách test/build khỏi package; metadata Gradle xác định version/APK, apksigner kiểm chứng và báo lỗi rõ, có unit test Python. Sửa backoff Repeat khi đọc lỗi, giữ lịch kế tiếp không trễ, không đọc tự động khi giám sát tắt lúc boot. Chờ CI lần mới; chưa nghiệm thu Samsung.

Run 47646740126: Gradle test/lint/build thành công, 4 Python tests đạt, apksigner 37.0.0 xác minh APK nhưng in `V2 Signer: certificate SHA-256 digest: ...` (định dạng mới), parser cũ từ chối. Sửa parser nhận định dạng cũ/mới, vẫn từ chối nhiều signer/conflict; thêm test hồi quy với log thật. CI mới chưa xác minh. ADB Windows chạy được nhưng adb devices chưa phát hiện thiết bị; chưa thử quyền ghi.
