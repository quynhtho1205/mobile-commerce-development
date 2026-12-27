# Kịch bản demo FridgeMate (khoảng 7 phút)

## Trước khi lên

1. Chạy app sẵn trên OPPO, bật mạng, tắt tiết kiệm pin, chiếu màn hình bằng Vysor.
2. Vào Của tôi, bấm Nạp dữ liệu mẫu vào tủ. Bấm Gửi thử thông báo dùng sớm một lần để cho phép thông báo. Chọn sẵn Ngôn ngữ và Giao diện muốn chiếu, giao diện sáng thường dễ nhìn hơn trên máy chiếu.
3. Chuẩn bị sẵn một ảnh tủ lạnh trong máy, phòng khi mạng hoặc máy ảnh trục trặc.
4. Thử lại nhận diện ảnh ngay trước giờ. Nếu không chạy, dùng nút Dùng kết quả mẫu và nói rõ đó là kết quả mẫu.

## Các bước

1. **Vấn đề (40 giây).** Quên đồ trong tủ, không biết nấu gì, mua trùng. Vào Của tôi, bấm Xem lại phần giới thiệu và lướt ba trang để nói app nối ba việc này thế nào.
2. **Hôm nay (30 giây).** Mở app: ba món nên dùng sớm nằm ngay đầu, kèm gợi ý cho bữa tới.
3. **Thêm món (75 giây).** Bấm Thêm món, Chụp tủ lạnh, chọn ảnh, Nhận diện. Chỉ ra rằng AI chỉ đề xuất tên, không đoán số lượng. Chọn Khoảng 3 ngày trước, sửa một món, Lưu. Hình món rơi vào đúng ngăn ở Tủ bếp.
4. **Tủ bếp (45 giây).** Mở Trứng để cho thấy hai lần mua lưu riêng, phần cũ dùng trước. Bấm Còn ít để hình mờ đi.
5. **Nấu gì (60 giây).** Chọn bữa tối, 30 phút, 2 người. Đọc lý do của món đầu tiên. Mở Sửa khẩu vị, chọn dị ứng Trứng, quay lại để thấy món có trứng biến mất. Bỏ dị ứng trước khi sang bước sau.
6. **Nấu xong (60 giây).** Mở Canh kimchi đậu hũ, bấm Nấu món này. Nhấn mạnh kho chưa bị trừ. Vào Của tôi, bấm Gửi thử câu hỏi sau bữa ăn, kéo thông báo xuống, chọn Đã nấu. Kho được trừ, rồi đánh giá món.
7. **Đi chợ (60 giây).** Mở một món còn thiếu đồ, bấm Thêm món thiếu. Sang Đi chợ, tìm nơi bán, đổi giữa Rẻ nhất và Gần nhất. Mở một nơi có giao hàng, đặt đơn thử, bấm Đã nhận, cất vào tủ. Vòng lặp khép lại.
8. **Hai ngôn ngữ (15 giây).** Vào Của tôi, chọn English, mở Kitchen để thấy tên món cũng đổi theo, rồi đổi lại Tiếng Việt.
9. **Kết (20 giây).** Nói thẳng giới hạn: giá mẫu, đặt mua mô phỏng, hạn chỉ là ước tính.

## Câu hỏi có thể gặp

1. **Khóa API ở đâu?** Không có khóa Gemini trong app. App gọi qua Firebase AI Logic, có App Check chặn app lạ.
2. **Sao không để AI gợi ý món?** Quy tắc cho kết quả giống nhau mỗi lần, kiểm thử được, và dị ứng là điều kiện loại cứng.
3. **Mất mạng thì sao?** Kho vẫn xem và sửa được. Hóa đơn đọc ngay trên máy. Chỉ nhận diện tủ lạnh và đăng nhập cần mạng.
4. **Hạn dùng có chính xác không?** Không. Đó là mốc để nhắc, lấy từ các bảng công khai ghi trong tài liệu, nên app luôn ghi ước tính và không bao giờ nói món còn an toàn.
