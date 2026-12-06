# Kế hoạch v0.3 — Background Mode
Ngày 06/12/2026. Trạng thái: v0.3-alpha1 đã triển khai khung chạy nền, bỏ Accessibility và thêm chẩn đoán chỉ đọc. Chưa xác minh đường đọc/ghi Auto record calls trên Samsung thật; chưa tích hợp backend ghi. Xem [BACKGROUND_TEST.md](BACKGROUND_TEST.md).

## 1. Mục tiêu và phạm vi
- Samsung Automation chỉ quản lý Call settings của Samsung Phone; ưu tiên Record calls → Auto record calls (bật/tắt), sau khi được người dùng cho phép và đáp ứng điều kiện ghi âm.
- Tất cả lịch, Repeat, kiểm tra ngay, áp dụng ngay, xác minh và lịch sử sử dụng backend chạy nền; không mở Phone, Call settings, màn hình trợ năng, màn hình ảo, không bật màn hình hoặc tự mở khóa.
- Không tự chuyển sang Accessibility khi backend không có quyền/hỏng/không hỗ trợ. Chỉ báo lỗi, ghi lịch sử và thử lại có giới hạn. Nếu giữ cơ chế v0.2 để chẩn đoán, chỉ do người dùng chủ động mở, không thuộc luồng tự động; bản background phát hành bỏ quyền Accessibility nếu không cần.
- Không tự ghi âm; không đọc nội dung, danh bạ, lịch sử cuộc gọi hoặc tệp ghi âm. Không vượt xác nhận Samsung, giới hạn quốc gia, quyền hệ thống, khóa máy, hoặc tắt thông báo ghi âm. Chỉ thao tác trên thiết bị được phép quản lý. Không triển khai root, khai thác lỗ hổng, sửa APK Samsung, dữ liệu riêng ứng dụng hay giả lập chấp thuận.
- Giữ 3 tab, nhiều lịch theo ngày, Repeat phút/giờ, chỉ giám sát/tự khôi phục, ưu tiên lịch gần nhất, lịch sử offline và nút tạm dừng.

## 2. Hiện trạng đã kiểm tra trên main
- Schedule.kt dùng AlarmManager và gọi RecordSettingsService.instance.check() cho lịch tự động/manual.
- RecordSettingsService.kt dùng Accessibility, đọc node của Samsung Phone, điều hướng UI; yêu cầu màn hình hoạt động, mở khóa và không đang gọi.
- README.md xác nhận giới hạn này. Planner/Rule/Store và UI có thể tái sử dụng; điểm cần thay thế là lớp truy cập cài đặt, không phải chỉ cơ chế hẹn giờ.

## 3. Giai đoạn 0 — khả thi trên thiết bị (điểm chặn bắt buộc)
- [ ] Ghi nhận model Samsung, Android, One UI, phiên bản Samsung Phone, khu vực hỗ trợ tính năng. Không thu thông tin nhận dạng thiết bị/số điện thoại.
- [ ] Kiểm tra các API Android công khai và giao diện/setting/provider Samsung được phép truy cập, trước hết chỉ đọc. Không giả định tên khóa hoặc giá trị. Không đọc dữ liệu riêng của Phone.
- [ ] Thực nghiệm có sự đồng ý của người dùng: bật/tắt công tắc bằng tay trên Samsung Phone; đối chiếu giá trị được phép đọc với trạng thái hiển thị, lặp lại cả hai chiều để loại trừ trùng hợp.
- [ ] Nếu API ứng dụng thường không đủ quyền, đánh giá Shizuku chạy bằng ADB không root, kiểm tra binder, quyền thực tế và endpoint được phép, trước khi chọn tích hợp. Không thực hiện lệnh shell tùy ý; chỉ dùng thao tác cụ thể, allowlist, đã xác minh. Không yêu cầu mở rộng quyền ngoài nhu cầu.
- [ ] Chỉ khi xác nhận được đường đọc/ghi hợp lệ và đã đáp ứng xác nhận ghi âm, thử thay đổi có kiểm soát, đọc lại, đối chiếu giao diện thật và xác minh tác dụng bằng cuộc gọi thử có sự đồng ý. Khôi phục trạng thái ban đầu sau kiểm thử.
- [ ] Thử lại khi màn hình tắt/khóa sau lần mở khóa đầu tiên, khi app khác đang ở tiền cảnh. Không đụng tới cuộc gọi đang diễn ra nếu chưa xác minh hành vi an toàn.
- [ ] Kết luận riêng cho khả năng READ/WRITE/VERIFY, tương thích phiên bản, phụ thuộc quyền và reboot. Nếu chỉ đọc được, chỉ cung cấp chế độ giám sát; nếu không đọc được, báo không hỗ trợ. Nếu cần quyền hệ thống không được cấp hợp lệ, dừng tính năng đó, không tạo backend giả và không công bố đã chạy ngầm.

## 4. Giai đoạn 1 — kiến trúc
- [ ] Tạo CallSettingBackend với capability/read/write/verify/health; tách kết quả Unsupported, PermissionDenied, Disconnected, Unknown, Retryable, Verified.
- [ ] NativeBackend ưu tiên, SamsungBackend dùng giao diện được phép nếu đã chứng minh; ShizukuBackend chỉ dùng cho mục đã xác nhận trên thiết bị. FakeBackend chỉ dùng test, không nằm trong đường ghi production.
- [ ] Giữ Rule/Planner, đổi Schedule thành BackgroundEngine chạy tác vụ I/O có giới hạn thời gian, một lượt tại một thời điểm, không phụ thuộc AccessibilityService. Xử lý vòng đời bằng goAsync hoặc worker phù hợp; không làm việc dài trên main thread.
- [ ] Đọc → đối chiếu → nếu sai và được phép thì ghi → đọc lại → xác minh. Kiểm tra quy tắc vẫn còn hiệu lực ngay trước khi ghi; không ghi khi chưa đọc được. Không ghi thêm nếu đã đúng; không tự ghi liên tục khi thất bại.
- [ ] Mất quyền/backend: tạm ngừng ghi, báo trạng thái, giữ lịch; thử lại có backoff; khi kết nối phục hồi thì đánh giá lịch hiện hành thay vì thực hiện hàng loạt lịch cũ.
- [ ] Migration giữ các lịch và lịch sử v0.2, vô hiệu hóa cơ chế auto-open; không bật ghi tự động bằng backend mới trước khi hoàn tất xác minh và người dùng xác nhận. Có nút tạm dừng, hủy tác vụ và kiểm tra quyền.
- [ ] Không dựa vào root hoặc giữ máy thức 24/7.

## 5. Giai đoạn 2 — lịch nền, Repeat và tiết kiệm pin
- [ ] Ưu tiên ContentObserver/callback hợp lệ nếu endpoint cung cấp; sự kiện chỉ kích hoạt kiểm tra hoặc ghi nhận theo cấu hình, tự sửa ở kỳ Repeat kế tiếp theo yêu cầu mặc định. Không dùng vòng lặp liên tục.
- [ ] AlarmManager cho lịch theo giờ và Repeat theo yêu cầu; exact alarm chỉ khi có quyền và cần thiết. WorkManager cho công việc trì hoãn/kiểm tra định kỳ >=15 phút. Repeat 1–5 phút là mục tiêu best-effort, không cam kết đúng từng phút khi Doze. Không dùng alarm clock giả hoặc né giới hạn hệ điều hành.
- [ ] Lưu lastCheck/nextDue, độ trễ thực tế; chống chạy trùng; xử lý timezone, thay đổi giờ, reboot và app update. Dùng thời gian đơn điệu cho khoảng lặp nếu phù hợp, lịch ngày theo giờ địa phương.
- [ ] Chỉ dùng foreground service khi phù hợp quy định Android, người dùng chủ động chọn và có thông báo bắt buộc. Không mặc định giữ một service hoạt động suốt ngày.
- [ ] Shizuku không root cần khởi động lại sau reboot; phát hiện binder death, quyền bị thu hồi, hiển thị 'Cần kết nối Shizuku'. Không cam kết tự phục hồi toàn bộ khi backend không sẵn sàng. Không đảm bảo tiếp tục chạy khi người dùng Force stop.

## 6. Giai đoạn 3 — giao diện và lịch sử
- [ ] Tab Call settings: từng mục có trạng thái Đọc/Chỉnh ngầm được, Chỉ đọc, Chưa xác minh, Không hỗ trợ, Thiếu quyền.
- [ ] Hiển thị backend đang dùng, lần kiểm tra gần nhất, lịch kế tiếp, kết quả xác minh và độ trễ.
- [ ] Lịch tự động: giữ nguyên chọn ngày/giờ/Repeat/tự khôi phục hoặc chỉ giám sát; bỏ tùy chọn tự mở Phone. Có kiểm tra ngay và áp dụng ngay theo backend, không hiện UI Samsung.
- [ ] Lịch sử: thời điểm phát hiện, giá trị đọc trước khi chỉnh, mục tiêu, giá trị đọc lại, kết quả, backend, lý do lỗi. Lưu cục bộ; gộp lỗi lặp, không lưu mỗi lần đúng. Không suy đoán người thay đổi hoặc thời điểm thay đổi chính xác. Thông báo tùy chọn về sai khác/lỗi; không can thiệp thông báo hệ thống/ghi âm của Samsung.

## 7. Giai đoạn 4 — kiểm thử và phát hành
- [ ] Unit test fake backend: đúng giá trị không ghi; sai giá trị ghi một lần; verify thất bại không ghi thành công; lỗi đọc không ghi; chỉ giám sát không ghi; mất quyền; xung đột lịch; đổi/tắt lịch trong khi chạy; retry/backoff; reboot/timezone; migrate; khóa máy.
- [ ] Kiểm thử app Android chuẩn: UI, lưu dữ liệu, luồng quyền, không startActivity từ engine, không có Accessibility fallback, các tình huống backend giả lập. Emulator không thay được Samsung Phone thật.
- [ ] Kiểm thử Samsung: app khác tiền cảnh, màn hình tắt/khóa, Repeat 1/5/15/60 phút, chỉnh thủ công, thay đổi được phát hiện, đúng thì không ghi, lịch khác đến hạn, tắt toàn bộ, Shizuku mất kết nối/thu hồi quyền, reboot, Doze, cập nhật firmware và hoàn nguyên. Đo độ trễ và pin trong 24 giờ, so với đường cơ sở. Không làm gián đoạn cuộc gọi đang diễn ra; xác minh đúng tùy chỉnh Samsung, không chỉnh mục khác.
- [ ] Chỉ đánh dấu đạt chạy ngầm khi đã kiểm thử read/write/readback trên thiết bị thật, không mở giao diện/không bật màn hình trong các lượt chạy, không bypass xác nhận và không làm sai lịch sử. Đánh dấu rõ trường hợp không hỗ trợ và giới hạn timing.
- [ ] GitHub main: giữ workflow hiện có, test + lint + assembleDebug, hạn chế nhiều lượt build thừa, chỉ phát hành APK khi build thành công; không đưa dữ liệu cuộc gọi/khóa ký vào repo public. Ghi kết quả CI và kết quả thiết bị riêng biệt.
- [ ] Chỉ sau khi Auto record calls đạt nghiệm thu hoặc xác định không hỗ trợ, mở rộng lần lượt các mục còn lại theo danh mục Call settings. Mỗi tùy chỉnh có capability riêng, không hứa toàn bộ đều điều khiển được ngầm.

## 8. Thứ tự ưu tiên
P0 chứng minh khả thi read/write/verify trên Auto record calls; P1 tách backend và xóa phụ thuộc UI; P2 lịch nền, lịch sử, quyền và trạng thái; P3 kiểm thử, phát hành 0.3; P4 mở rộng từng mục Call settings. Bản v0.2 giữ nguyên cho đến khi có bản thay thế phù hợp.

## Nguồn kỹ thuật
- Samsung hướng dẫn Auto record calls và xác nhận điều khoản: https://www.samsung.com/sa_en/support/mobile-devices/how-to-use-the-call-recording-feature-on-your-samsung-galaxy-smartphone/
- Shizuku, quyền ADB có giới hạn: https://github.com/RikkaApps/Shizuku
- Shizuku, khởi động lại sau reboot: https://shizuku.rikka.app/guide/setup/
- Android sandbox: https://source.android.com/docs/security/app-sandbox
- Quyền WRITE_SETTINGS/WRITE_SECURE_SETTINGS: https://developer.android.com/reference/android/Manifest.permission
- AlarmManager, Doze, WorkManager: https://developer.android.com/develop/background-work/services/alarms ; https://developer.android.com/reference/android/app/AlarmManager
- Foreground service: https://developer.android.com/develop/background-work/services/fgs

## Cập nhật 0.3-alpha2
Đã nhận kết quả đọc 0→1→0 của khóa system:record_calls_automatically_on_off trên SM-G780G. Bổ sung bước kiểm tra quyền ghi theo API Android công khai; chưa có kết quả ghi hay nghiệm thu thiết bị. Không kích hoạt tự động. Xem BACKGROUND_TEST.md.

## Alpha3
Tách giám sát chỉ đọc khỏi quyền ghi; các thay đổi alpha3 và tiêu chí nghiệm thu trong [ALPHA3_TEST.md](ALPHA3_TEST.md). Không làm phát sinh quyền ghi hoặc Shizuku khi chưa có kết quả ADB.
