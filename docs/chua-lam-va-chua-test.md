# Chưa làm và chưa test

Cập nhật ngày 27/12/2026.

## Đã thử trên máy ảo

Ngày 27/12/2026, bản debug được cài và bấm thử trên máy ảo OPPO Reno8 T 5G (Android 15, API 35, 1080 x 2412), chưa phải máy thật. App không bị văng lần nào. Các phần đã chạy đúng:

1. Giới thiệu, dùng không cần tài khoản, khẩu vị, dữ liệu mẫu và cả năm tab.
2. Nhập tay, sửa món, đánh dấu còn ít, nấu món, thông báo thử sau bữa ăn và trừ kho.
3. Thêm nguyên liệu thiếu, nhắc món vẫn còn trong tủ, so giá, đặt đơn thử, nhận hàng, cất vào tủ và hủy đơn.
4. Vị trí khi từ chối, khi cho phép lại (kể cả qua trang cài đặt) và khi không lấy được. Khoảng cách thử bằng vị trí giả lập. Nút Xem đường đi mở đúng điểm trên Google Maps.
5. Chụp bằng máy ảnh giả lập, chọn ảnh từ thư viện và đọc một ảnh hóa đơn tự tạo, kể cả khi tắt mạng.
6. Thông báo thử cho món cần dùng sớm.
7. Tiếng Anh, giao diện sáng, tối, theo máy, cỡ chữ 130% và 200%.
8. Tắt mạng, tắt hẳn app rồi mở lại: dữ liệu và cài đặt vẫn còn.

Các phần trên được thử với giao diện ver1, khi máy ảo còn đặt sai mật độ màn hình (320). Máy ảo nay để 480, cho màn hình rộng 360dp đúng như thiết kế. Số 480 suy ra từ thông số máy, cần đọc lại trên OPPO thật. Giao diện ver2 đã được bấm thử từng màn hình trên máy ảo ở mật độ này: tiếng Việt, tiếng Anh, nền tối, cỡ chữ 1.3 và 2.0, tủ trống, không bị văng. Các lỗi tìm thấy ở lượt đó đã sửa và qua test tự động.

Với project Firebase thật, đã thử trên máy ảo: tạo tài khoản, chuyển dữ liệu dùng thử lên tài khoản, lưu lên Firestore, sửa khi mất mạng rồi tự gửi lên khi có mạng lại, tắt hẳn app rồi mở lại vẫn còn đăng nhập.

Ngày 27/12/2026 đã chạy các thao tác trong tám bước đầu của [kịch bản demo](kich-ban-demo.md) trên máy ảo, cả dọc và ngang, app không bị văng. Đã thử được cả nhận diện khi xoay máy, tên món tiếng Anh, lọc dị ứng, nơi hay mua, đường đi tới Co.opmart và lúc mất mạng. Chưa bấm giờ theo lời nói nên 7 phút chỉ là ước chừng.

## Kết quả nhận diện ảnh

Thử ngày 27/12/2026 trên máy ảo với ảnh trong `docs/anh-thu`, mỗi ảnh tủ lạnh và hóa đơn một lần. Đúng hay sai do người thử nhìn ảnh rồi so, nên đây là số tham khảo, chưa phải phép đo độ chính xác.

| Ảnh tủ lạnh | App ghi ra | Thấy đúng | Ghi chú |
|---|---|---|---|
| Hộp nhựa | 16 | 12 | Bắp cải thành cải thảo, 3 món chưa chắc |
| Sốt và sữa | 13 | 13 | Sót rau và đồ trong ngăn kéo |
| Hai cánh | 8 | 4 | Dứa nằm ngoài tủ, 3 món chưa chắc |
| Đầy đồ | 11 | 7 | Trứng không có trong ảnh, 3 món chưa chắc |
| Ảnh tối | 2 | 1 | Sót nhiều, 1 món chưa chắc |
| Cộng | 50 | 37 | |

Bốn ảnh mất 6 tới 7 giây, một ảnh mất 13 giây. Ba ảnh từng món (trứng, ớt chuông, táo) đều đúng.

Hai hóa đơn: Big C ra đủ 7 món tươi, Co.opmart ra đúng 1 món. Bộ đọc hóa đơn đã được sửa dựa trên chính hai tờ này, nên hóa đơn của siêu thị khác có thể kém hơn. Táo tính theo quả nên số ký trên hóa đơn không được dùng.

## Chưa test được

Cả 108 test tự động đều qua, nhưng chúng chạy trên máy tính, không phải trên điện thoại. Cần thử tay các phần sau trên OPPO:

1. App chạy trên máy OPPO thật. Mới thử trên máy ảo như phần trên.
2. Đăng xuất rồi đăng nhập lại, mở cùng tài khoản trên máy thứ hai và đổi mật khẩu với project Firebase thật.
3. Gemini với ảnh tự chụp tại nhà. Mới thử với 5 ảnh sưu tầm ở phần trên.
4. Máy ảnh thật của OPPO.
5. ML Kit đọc hóa đơn giấy chụp trực tiếp bằng OPPO. Mới thử với ảnh của hai hóa đơn thật. Hóa đơn in mờ hoặc viết tắt lạ có thể sót món.
6. Thông báo tới đúng giờ, nhất là khi ColorOS tiết kiệm pin. Mới thử bằng nút gửi thông báo thử.
7. Lấy vị trí thật từ điện thoại.
8. TalkBack bằng tay và cỡ chữ lớn trên máy thật. Cỡ chữ mới thử trên máy ảo, nhãn đọc mới có test tự động soát.
9. Bản tiếng Anh chưa được người bản ngữ đọc lại.

## Chưa làm

1. Quét mã vạch: nhóm đã chọn không làm.
2. Giá thật từ Bách Hóa Xanh: đang dùng giá mẫu. Khi có số thật thì thay file `app/src/main/assets/stores.json`, không phải sửa code.
3. Ảnh món ăn: đã quyết định bỏ, gợi ý dùng hình nguyên liệu chính.
4. App Check cho bản release: không làm vì nhóm không phát hành trên Google Play. AI chạy với bản debug, mỗi máy cần đăng ký mã App Check riêng.
5. Chia sẻ trong gia đình, kế hoạch tuần, thống kê lãng phí: file tổng quan để sau MVP.
6. Xóa tài khoản ngay trong app: đã quyết định bỏ.
