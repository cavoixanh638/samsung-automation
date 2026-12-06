# Kịch bản nghiệm thu bản 0.2
Chỉ kiểm thử trên thiết bị có quyền quản lý, có thông báo/đồng ý ghi âm khi cần. Không gọi thử số lạ và không gửi ảnh chứa thông tin cá nhân.

| ID | Thử nghiệm | Kết quả mong đợi |
|---|---|---|
| T01 | Cài APK, mở app | Giao diện 3 tab, danh mục đúng ảnh |
| T02 | Chưa cấp Accessibility | Trạng thái rõ, không thao tác |
| T03 | Cấp Accessibility, mở Record calls | Kiểm tra ngay đọc được công tắc nếu selector tương thích |
| T04 | Áp dụng ngay khi đang mở khóa | Đổi đúng công tắc, xác minh sau; không bấm hộ xác nhận |
| T05 | Hai lịch khác giờ, cùng ngày | Lịch gần nhất ưu tiên; không chạy trước giờ hẹn mới |
| T06 | Trùng giờ và ngày | Báo xung đột, không lưu |
| T07 | Repeat 5 phút, chỉnh thủ công | Phát hiện sai khác và tự khôi phục; ghi trước/yêu cầu/sau |
| T08 | Repeat chỉ giám sát | Lịch đầu đặt giá trị; lần sau phát hiện nhưng không đổi |
| T09 | Repeat khi đúng | Không bấm lại, không thêm bản ghi |
| T10 | Khóa màn hình/đang gọi | Không điều khiển; ghi trạng thái hoãn; thử lại khi mở khóa |
| T11 | Khởi động lại | Tái lập lịch, sau khi quyền và màn hình sẵn sàng |
| T12 | Cần Samsung Confirm | Dừng, không bấm xác nhận |
| T13 | Tắt lịch/tạm dừng | Hủy lịch và ngừng thao tác |
| T14 | Auto open được bật | Thử mở qua intent chính thức hoặc Samsung Phone → More options → Settings, vào Record calls và Auto record calls; nếu không hỗ trợ, báo mở thủ công |
| T15 | Thu hồi exact alarm/Accessibility | Báo rõ; fallback alarm không chính xác |
| T16 | Lịch sử | Lọc lỗi/thay đổi, xóa khi xác nhận, không có số điện thoại/nội dung ghi âm |

Trạng thái: chưa chạy trên thiết bị thật. Máy giả lập Android chuẩn không có Samsung Phone/One UI, nên không thể xác minh T03/T04/T07/T14 bằng emulator chuẩn.
