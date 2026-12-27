# Kịch bản demo FridgeMate (khoảng 7 phút)

## Trước khi lên

1. Chạy app sẵn trên OPPO, bật mạng, tắt tiết kiệm pin, chiếu màn hình bằng Vysor.
2. Vào Của tôi, mở Trình diễn, bấm Nạp dữ liệu mẫu vào tủ rồi bấm Thay. Việc này xóa đồ, danh sách mua và đơn đặt thử cũ, và bật lại chấm đỏ trên chuông. App chuyển sang Tủ bếp, bạn vào lại Trình diễn cho bước sau. Bấm Gửi thử thông báo dùng sớm một lần để cho phép thông báo. Chọn sẵn Ngôn ngữ và Giao diện muốn chiếu, giao diện sáng thường dễ nhìn hơn trên máy chiếu.
3. Chép vào thư viện ảnh của máy: `docs/anh-thu/tu-lanh-chung/tu-lanh-sot-va-sua.jpg` và `docs/anh-thu/hoa-don/hoa-don-bigc.jpg`. Hai ảnh này cho kết quả tốt nhất khi thử. Tránh ảnh tối.
4. Thử nhận diện một lần ngay trước giờ. Bình thường mất 6 tới 13 giây. Máy nào chưa đăng ký mã App Check thì AI sẽ bị từ chối, xem [hướng dẫn cài đặt](huong-dan-cai-dat.md).
5. Mở sẵn Wi-Fi phát từ một điện thoại khác, phòng khi mạng phòng học yếu.

## Các bước

1. **Vấn đề (40 giây).** Quên đồ trong tủ, không biết nấu gì, mua trùng. Vào Của tôi, bấm Xem lại phần giới thiệu và lướt ba trang để nói app nối ba việc này thế nào.
2. **Hôm nay (30 giây).** Mở app: ba món nên dùng sớm nằm ngay đầu, kèm một món gợi ý lớn cho bữa tới, đọc to lý do ghi trong thẻ. Chỉ vào chấm đỏ trên chuông, mở trang Thông báo rồi quay lại để thấy chấm đỏ đã tắt.
3. **Thêm món (75 giây).** Bấm Thêm món, Chụp tủ lạnh, chọn ảnh tủ lạnh đã chép sẵn, Nhận diện. Trong lúc chờ, nói rằng ảnh đi qua Firebase tới Gemini và app không chứa khóa API. Có kết quả thì chỉ ra rằng AI chỉ đề xuất tên, không đoán số lượng. Chọn Khoảng 3 ngày trước, sửa một món, Lưu. Hình món rơi vào đúng ngăn ở Tủ bếp.
4. **Tủ bếp (45 giây).** Bấm thẳng vào Ngăn đông để chỉ xem đồ đông lạnh, bấm lần nữa để bỏ lọc. Mở Trứng để cho thấy hai lần mua lưu riêng, phần cũ dùng trước. Bấm Còn ít để hình mờ đi.
5. **Nấu gì (60 giây).** Chọn bữa tối. Vuốt ngang hàng loại món rồi bấm lần lượt Việt, Hàn, Nhật, Thái, Âu, rồi về Mọi loại. App có 66 công thức, danh sách chỉ hiện món hợp bữa và thời gian đang chọn nên sẽ ít hơn. Bấm Bộ lọc để chọn 30 phút, 2 người. Chỉ vào món đầu tiên, dòng xám ghi món đó dùng kịp đồ nào. Trong Bộ lọc bấm Khẩu vị của nhà bạn, chọn dị ứng Trứng, quay lại để thấy món có trứng biến mất. Bỏ dị ứng trước khi sang bước sau.
6. **Nấu xong (60 giây).** Mở Canh kimchi đậu hũ, bấm Nấu món này. Nhấn mạnh kho chưa bị trừ. Vào Của tôi, mở Trình diễn, bấm Gửi thử câu hỏi sau bữa ăn, kéo thông báo xuống, chọn Đã nấu. Kho được trừ, rồi đánh giá món.
7. **Đi chợ (60 giây).** Mở một món còn thiếu đồ, bấm Thêm món thiếu vào Đi chợ. Sang Đi chợ, tìm nơi bán, so giá ở Bách Hóa Xanh, Co.opmart, MM Mega Market và cửa hàng tiện lợi. Chọn nơi hay mua để chỉ còn thấy nơi đó, rồi bỏ chọn. Nói luôn đây là giá mẫu. Mở một nơi có giao hàng, nhập một địa chỉ ví dụ, đặt đơn thử, bấm Đã nhận, cất vào tủ. Vòng lặp khép lại.
8. **Hai ngôn ngữ (15 giây).** Vào Của tôi, bấm Ngôn ngữ, chọn English, mở Kitchen để thấy tên món app biết cũng đổi theo, còn tên lạ do AI ghi thì giữ nguyên, rồi đổi lại Tiếng Việt.
9. **Kết (20 giây).** Nói thẳng giới hạn: giá mẫu, đặt mua mô phỏng, hạn chỉ là ước tính.

## Khi có trục trặc

1. **AI chậm.** Cứ nói tiếp phần giới hạn của AI. Quá 25 giây app tự đổi sang mô hình dự phòng, quá 60 giây thì báo và hiện nút Dùng kết quả mẫu. Không muốn chờ thì quay lại, chọn Quét hóa đơn với ảnh Big C, mất vài giây và không cần mạng.
2. **Mất mạng hoặc AI báo lỗi.** Bấm Dùng kết quả mẫu và nói rõ đó là kết quả mẫu. Các bước còn lại vẫn chạy vì tủ bếp, công thức và giá mẫu nằm trong máy. Đừng đăng xuất lúc mất mạng.
3. **AI ghi sai hoặc thừa món.** Bỏ món đó ngay ở trang xem lại. Đây là ý hay để nói: AI chỉ đề xuất, người dùng quyết định.
4. **Thông báo không hiện.** Kiểm tra máy có đang bật Không làm phiền không, rồi mở chuông ở tab Hôm nay, trong đó có cùng nội dung.
5. **Lỡ xoay máy.** App chạy được cả dọc lẫn ngang và giữ nguyên việc đang làm, xoay lại là được.

## Câu hỏi có thể gặp

1. **Khóa API ở đâu?** Không có khóa Gemini trong app. App gọi qua Firebase AI Logic, có App Check chặn app lạ.
2. **Sao không để AI gợi ý món?** Quy tắc cho kết quả giống nhau mỗi lần, kiểm thử được, và dị ứng là điều kiện loại cứng.
3. **Mất mạng thì sao?** Kho vẫn xem và sửa được. Hóa đơn đọc ngay trên máy. Chỉ nhận diện tủ lạnh và đăng nhập cần mạng.
4. **Hạn dùng có chính xác không?** Không. Đó là mốc để nhắc, lấy từ các bảng công khai ghi trong tài liệu, nên app luôn ghi ước tính và không bao giờ nói món còn an toàn.
