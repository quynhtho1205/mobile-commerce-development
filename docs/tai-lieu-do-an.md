# Tài liệu đồ án FridgeMate

## 1. Bài toán

Người thường xuyên nấu ăn tại nhà hay quên trong tủ còn gì, không biết món nào cần dùng trước, mất công nghĩ món và mua trùng. FridgeMate gom việc ghi kho, chọn món và lên danh sách mua vào một chỗ. Các vấn đề này là lập luận của nhóm, chưa có khảo sát người dùng để chứng minh.

Vòng lặp chính: thêm món, theo dõi kho, chọn món, nấu và trừ kho, mua món thiếu, rồi cất vào kho.

## 2. Chức năng

| Tab | Chức năng |
|---|---|
| Hôm nay | Món cần dùng sớm, câu hỏi sau khi nấu hoặc một món gợi ý cho bữa tới, món cần kiểm tra và cần mua, chuông mở trang Thông báo |
| Tủ bếp | Hình ba ngăn tủ, lọc theo nơi cất và nhóm, tìm không dấu, chi tiết từng lần mua |
| Nấu gì | Lọc theo bữa, thời gian, số người, món phải dùng, kiểu món, ẩm thực, độ khó, số món được thiếu |
| Đi chợ | Danh sách mua có đối chiếu kho, so giá, đặt mua thử, đơn đã đặt |
| Của tôi | Chính sách và quyền riêng tư, Tài khoản, đổi mật khẩu, khẩu vị, đánh giá món, ngôn ngữ, giao diện sáng tối, thông báo, trang Trình diễn |

Lần đầu mở app có ba trang giới thiệu ngắn, xem lại được trong tab Của tôi. App dùng được bằng tiếng Việt và tiếng Anh, mặc định tiếng Việt.

## 3. Kiến trúc

App có một lớp trạng thái chung là `Kitchen`. Mọi màn hình đọc và sửa qua lớp này, lớp này báo lại khi dữ liệu đổi. Bên dưới là `KitchenStore` với hai bản: `LocalStore` dùng SQLite khi dùng thử và `CloudStore` dùng Firestore khi đăng nhập. Nhờ vậy giao diện không cần biết dữ liệu nằm ở đâu.

Khi người dùng thử đăng nhập vào một tài khoản còn trống, dữ liệu trên máy được chuyển lên. Tài khoản đã có dữ liệu thì không trộn, dữ liệu dùng thử vẫn nằm trên máy.

| Kiến thức trong môn | Dùng ở đâu |
|---|---|
| Layout, view, sự kiện | Toàn bộ màn hình trong `res/layout` và gói `ui` |
| Dialog, notification | Hỏi khi món còn trong tủ, thông báo dùng sớm, câu hỏi sau bữa ăn |
| RecyclerView, menu | `RowAdapter`, danh sách mua, danh sách đơn, menu năm tab |
| Activity, Intent | Chuyển màn hình, mở máy ảnh, mở bản đồ |
| Fragment | Năm tab trong `MainActivity` |
| Assets, SharedPreferences | Công thức và giá mẫu, thiết lập nhắc, địa chỉ nhận gần nhất, ngôn ngữ, sáng tối |
| SQLite | `LocalStore` |
| ContentProvider | `FileProvider` để máy ảnh ghi ảnh |
| BroadcastReceiver | Nút Chưa nấu trên thông báo |
| Đa luồng | `ExecutorService` cho SQLite và đọc ảnh, `Handler` đưa kết quả về giao diện |

## 4. Dữ liệu

Firestore lưu tại `users/{uid}/{bảng}/{id}`, SQLite dùng cùng tên bảng và trường.

| Bảng | Nội dung |
|---|---|
| lots | Mỗi dòng là một lần mua: tên, nhóm, lượng, đơn vị, mức còn, nơi cất, ngày mua, hạn, nguồn của hạn, ngày mở |
| buys | Món cần mua: tên, lượng, đơn vị, đã mua chưa |
| orders | Đơn đặt thử: nơi bán, địa chỉ, giờ nhận, phí, trạng thái, các món |
| settings | Khẩu vị, đánh giá món, món đang nấu |

`firestore.rules` chỉ cho mỗi người đọc và ghi dữ liệu của chính mình. Đã chạy thử trên bộ giả lập Firebase, 4 trên 4 test qua, nằm ở thư mục `firestore-tests`.

## 5. Quy tắc chính

**Hạn dùng.** Hạn bằng ngày mua cộng số ngày bảo quản của loại món ở nơi cất. Hạn trên nhãn hoặc do người dùng nhập không bị ghi đè. Quá hạn hoặc món tươi không rõ ngày mua thì xếp Cần kiểm tra.

**Gợi ý món.** Loại món không hợp dị ứng, chế độ ăn, dụng cụ, sai bữa hoặc quá thời gian. Phần còn lại xếp theo số món cần dùng sớm được tận dụng, rồi số món thiếu, rồi hạn gần nhất, rồi sở thích. Món bị đánh giá không hợp luôn xuống cuối.

**Trừ kho.** Chỉ trừ khi người dùng xác nhận, phần có hạn gần nhất trước. Đơn vị không khớp thì hỏi Còn nhiều, Còn ít, Hết chứ không quy đổi.

**So giá.** Tính theo số phần bán nguyên phải mua. Rẻ nhất nghĩa là nơi có đủ món nhất, rồi mới tới tổng tiền thấp nhất, để nơi chỉ bán một món không đứng đầu.

## 6. Các quyết định và lý do

1. **Gemini qua Firebase AI Logic.** Đọc được ảnh tủ lạnh mà không phải đặt khóa Gemini trong app hay dựng máy chủ riêng.
2. **Chỉ hỏi AI tên món.** Ảnh không cho biết chắc số lượng và hạn dùng.
3. **Hóa đơn đọc trên máy bằng ML Kit.** Chạy được khi mất mạng và không gửi hóa đơn đi đâu.
4. **Có chế độ dùng thử bằng SQLite.** App vẫn chạy và demo được khi chưa có Firebase hoặc mất mạng.
5. **Quét hai lần thì ghi hai lần mua, có báo món đang còn.** App không tự gộp vì không biết đó là đồ cũ hay đồ mới.
6. **Từ chối vị trí vẫn so được giá.** App tạm tính khoảng cách từ trường và nói rõ điều đó.
7. **Nhắc lúc 17 giờ.** Kịp cho bữa tối. Giờ này đang cố định.
8. **Khóa màn hình dọc.** Mục tiêu là điện thoại.
9. **Dữ liệu lưu bằng tên tiếng Việt, chỉ dịch lúc hiển thị.** Đổi ngôn ngữ không phải sửa dữ liệu, và món mua khi dùng tiếng Anh vẫn gộp đúng với món cũ. Tên người dùng tự đặt thì giữ nguyên.
10. **Đổi ngôn ngữ trong app thay vì theo máy.** Mặc định tiếng Việt kể cả khi điện thoại để tiếng Anh, và đổi được ngay lúc thuyết trình.
11. **Nút trình diễn nằm ở trang riêng, mở từ tab Của tôi.** Không phải chờ tới giờ nhắc khi thuyết trình.
12. **Mật khẩu mới phải mạnh.** Ít nhất 8 ký tự, có chữ hoa, chữ thường và ký tự đặc biệt. App chỉ kiểm tra lúc tạo tài khoản, nên tài khoản cũ vẫn đăng nhập được.

## 7. Nguồn dữ liệu

1. Số ngày bảo quản lấy từ FoodSafety.gov, đại học Nebraska Lincoln, đại học Clemson và USDA FoodKeeper. Vài món không có nguồn được ghi rõ là ước chừng. Bảng đầy đủ ở [nguồn số ngày bảo quản](nguon-du-lieu.md).
2. 66 công thức, chia năm loại Việt, Hàn, Nhật, Thái, Âu, được soạn cho đồ án, lượng tính theo một người, chưa nấu thử.
3. Tên siêu thị là tên thật. Vị trí, phí giao và giá là số mẫu trong `stores.json`, không phải giá của siêu thị.
4. Hình món lấy từ prototype của nhóm. Phông chữ Be Vietnam Pro theo giấy phép SIL OFL 1.1.

## 8. Kiểm thử

108 test tự động chạy bằng JUnit và Robolectric, gồm quy tắc tính toán, lưu trữ, chuyển tài khoản, thông báo và từng màn hình. Có một nhóm test mở mọi màn hình ở hai ngôn ngữ, sáng và tối, cỡ chữ tới 200%, màn hình dọc và ngang, để bắt chữ chưa dịch, chữ bị cắt, nút quá nhỏ và nút thiếu nhãn đọc. Phần chưa thử được ghi trong [danh sách chưa làm và chưa test](chua-lam-va-chua-test.md).
