# Chưa làm và chưa test

Cập nhật ngày 26/12/2026.

## Chưa test được

Cả 63 test tự động đều qua, nhưng chúng chạy trên máy chủ, không phải trên điện thoại. Cần thử tay các phần sau trên OPPO:

1. App chạy trên máy OPPO thật hoặc máy ảo. Giao diện mới được soi qua ảnh dựng đúng khổ 1080 x 2412.
2. Đăng nhập, tạo tài khoản, đồng bộ Firestore với project Firebase thật. Phần chuyển dữ liệu mới thử với tài khoản giả lập. `firestore.rules` cũng chưa chạy thử.
3. Gemini nhận diện ảnh tủ lạnh thật và độ chính xác. Mới biết yêu cầu đi tới được máy chủ Google và lỗi khóa sai được xử lý.
4. Chụp bằng máy ảnh và chọn ảnh từ thư viện.
5. ML Kit đọc hóa đơn thật. Mới thử phần lọc món từ chữ có sẵn. Hóa đơn in mờ hoặc viết tắt lạ có thể sót món.
6. Thông báo tới đúng giờ khi ColorOS tiết kiệm pin.
7. Lấy vị trí thật và mở bản đồ.
8. Cỡ chữ hệ thống lớn và trình đọc màn hình TalkBack.

## Chưa làm

1. Quét mã vạch: nhóm đã chọn không làm.
2. Giá thật từ Bách Hóa Xanh: đang dùng giá mẫu. Khi có số thật thì thay file `app/src/main/assets/stores.json`, không phải sửa code.
3. Ảnh món ăn: gợi ý đang dùng hình nguyên liệu chính, file tổng quan có nhắc ảnh món.
4. App Check cho bản release: cần Play Integrity. Hiện AI chỉ dùng được với bản debug chạy từ Android Studio.
5. Chia sẻ trong gia đình, kế hoạch tuần, thống kê lãng phí: file tổng quan để sau MVP.
6. Xóa tài khoản ngay trong app: Google Play yêu cầu nếu sau này phát hành.
7. Giao diện tối, tiếng Anh và màn hình ngang.
