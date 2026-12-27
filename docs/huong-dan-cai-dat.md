# Chạy FridgeMate trên OPPO Reno8 T 5G

Tên mục trong cài đặt có thể hơi khác tùy bản ColorOS. Không thấy thì gõ tên mục vào ô tìm kiếm của Cài đặt. Các bước dưới đây chưa được thử trên máy OPPO thật.

## Chuẩn bị điện thoại (làm một lần)

1. Mở Cài đặt, vào Giới thiệu thiết bị, rồi Phiên bản. Chạm Số hiệu bản dựng (hoặc Số phiên bản) 7 lần và nhập mật khẩu màn hình.
2. Quay lại Cài đặt, tìm Tùy chọn nhà phát triển, bật Gỡ lỗi USB.
3. Cắm điện thoại vào Mac bằng cáp truyền được dữ liệu. Khi điện thoại hỏi có cho phép gỡ lỗi USB không, chọn cho phép và tích luôn cho phép từ máy tính này.

## Chạy app

1. Trong Android Studio mở project, bấm Git rồi Pull để lấy code mới trên main.
2. Đợi Gradle sync xong. Nếu Android Studio báo thiếu SDK Platform 37 thì bấm cài theo gợi ý.
3. Chọn OPPO ở ô thiết bị trên thanh công cụ, bấm Run.
4. Nếu điện thoại hỏi có cài app qua USB không thì đồng ý.

Máy không hiện trong danh sách thì thử lần lượt: đổi cáp, chọn chế độ Truyền tệp khi cắm USB, tắt rồi bật lại Gỡ lỗi USB.

## Để thông báo tới đúng giờ

ColorOS có thể tắt app chạy nền để tiết kiệm pin, khi đó lời nhắc tới trễ hoặc không tới. Vào Cài đặt, Ứng dụng, FridgeMate, phần pin, cho phép chạy nền. Lúc thuyết trình thì không cần chờ: dùng các nút gửi thử trong Của tôi, mục Trình diễn.

## Bật đăng nhập và AI

Không có Firebase app vẫn chạy, chỉ thiếu đăng nhập và nhận diện tủ lạnh thật.

1. Vào console.firebase.google.com, tạo project, thêm app Android với package name `vn.edu.uel.fridgemate`.
2. Tải `google-services.json`, chép vào thư mục `app` của project. File này đã được git bỏ qua, đừng ép commit vì repo đang công khai.
3. Vào Authentication, bật Email/Password.
4. Vào Firestore Database, tạo database ở chế độ production, mở tab Rules, dán nội dung file `firestore.rules` rồi Publish.
5. Vào AI Services, AI Logic, bấm Get started, chọn Gemini Developer API. Theo tài liệu của Firebase thì lựa chọn này bắt đầu dùng không mất phí.
6. Chạy lại app bằng nút Run và bấm Nhận diện với một ảnh. Lần này báo lỗi là đúng. Để máy đang cắm hoặc máy ảo đang mở, chỉ một máy thôi, rồi dán dòng dưới vào Terminal trên Mac. Mã của máy được chép thẳng vào bộ nhớ tạm, Terminal không hiện gì.

   ```bash
   ~/Library/Android/sdk/platform-tools/adb exec-out "run-as vn.edu.uel.fridgemate sh -c 'cat shared_prefs/*appcheck.debug*'" | grep -oE '[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}' | head -1 | tr -d '\n' | pbcopy
   ```

   Vào App Check, tab Apps, bấm dấu ba chấm của app, chọn Manage debug tokens, Add debug token rồi dán mã. Không làm bước này thì Firebase từ chối nhận diện. Mã là bí mật, đừng gửi vào chat hay commit.

Mã ở bước 6 gắn với bản cài trên máy. Gỡ app rồi cài lại thì phải đăng ký mã mới, nên trước hôm thuyết trình đừng gỡ app.
