# Ký APK ổn định (bản thử nghiệm)
Repo public; KHÔNG commit keystore, khóa riêng, mật khẩu, local.properties hoặc secret vào Git.
Workflow build trên main chỉ dùng keystore do chủ repo sở hữu, lưu trong GitHub Actions Secrets. Không dùng cache/artifact để lưu khóa ký. Không chia sẻ khóa hoặc mật khẩu trong chat. Tự giữ bản sao ngoại tuyến an toàn.
## Cấu hình một lần
1. Trên máy Windows có JDK 17, tạo keystore ký riêng cho Samsung Automation bằng keytool hoặc Android Studio. Nếu còn keystore ký đúng bản trước và muốn nâng cấp đè, dùng đúng khóa đó; nếu không, khóa mới có thể yêu cầu gỡ bản cũ một lần. Xuất bản sao lịch JSON/CSV trước khi gỡ nếu app hỗ trợ.
2. Lấy SHA-256 của chứng thư ký bằng keytool -list -v -keystore <file>. Không nhầm với checksum tệp APK.
3. Vào https://github.com/cavoixanh638/samsung-automation/settings/secrets/actions và tạo năm Repository secrets: SA_KEYSTORE_B64 (base64 nội dung tệp keystore), SA_STORE_PASSWORD, SA_KEY_ALIAS, SA_KEY_PASSWORD, SA_CERT_SHA256 (64 ký tự hex, có thể có dấu hai chấm). Dùng công cụ local đáng tin cậy; không dán khóa/mật khẩu vào chat.
4. Build tiếp theo trên main sẽ kiểm tra đủ 5 secret, dùng khóa cố định, xác minh chữ ký bằng apksigner và so SHA-256 chứng thư. Keystore chỉ tạo ở thư mục tạm runner, xóa cuối bước. Chỉ chạy workflow trên mã nguồn main đáng tin cậy.
5. Nếu không có secret nào, CI vẫn tạo APK debug mặc định, KHÔNG cam kết cập nhật đè. Nếu khai báo thiếu một phần hoặc chứng thư không khớp, CI báo lỗi.
6. Artifact mang tên version + debug hoặc stable-signed-test; kèm SHA256SUMS.txt và certificate.txt. Cùng package, cùng khóa và versionCode tăng mới có thể cập nhật đè. Stable-signed-test vẫn là bản debug để kiểm thử, chưa phải production.
## Trạng thái
Đã chuẩn bị workflow. Chưa có khóa ký thực tế và chưa xác minh cập nhật đè trên điện thoại. Không tự tạo hay thay khóa của người dùng.
