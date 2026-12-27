# Hướng dẫn cài đặt FridgeMate từ đầu

Dành cho người mới vào nhóm. Làm lần lượt từ trên xuống: Android Studio, git, điện thoại OPPO, Claude, Firebase. Lệnh viết cho Mac. Windows có ghi chú riêng ở chỗ khác biệt.

## 1. Android Studio và máy ảo

1. Tải Android Studio tại [developer.android.com/studio](https://developer.android.com/studio), bản 2026.2 trở lên. Mở lên và để mặc định theo trình cài đặt.
2. Vào **Settings > Languages & Frameworks > Android SDK**, tích **Android 37** rồi bấm Apply. Không cần cài Java riêng, Android Studio đã kèm sẵn.
3. Tạo máy ảo giống OPPO Reno8 T 5G: mở **Device Manager**, bấm dấu cộng, tạo thiết bị mới với màn hình 1080 x 2412, chọn bản Android 15 (API 35). Mật độ màn hình để 480. Nếu trình tạo không cho nhập mật độ thì mở máy ảo rồi chạy:

   ```bash
   ~/Library/Android/sdk/platform-tools/adb shell wm density 480
   ```

## 2. Lấy code bằng git

1. Nhờ chủ repo mời vào: trên GitHub, mở repo, **Settings > Collaborators > Add people**. Bấm nhận lời mời trong email.
2. Trong Android Studio, chọn **Get from VCS** (hoặc **Clone Repository**), dán địa chỉ dưới đây và bấm Clone. Lần đầu máy sẽ hỏi đăng nhập GitHub qua trình duyệt.

   ```
   https://github.com/quynhtho1205/mobile-commerce-development.git
   ```

3. Đợi Gradle sync xong. Lần đầu tải khá lâu.
4. Đặt tên và email của chính mình để commit ghi đúng người. Repo công khai, nên dùng email ẩn của GitHub, xem ở **GitHub > Settings > Emails**.

   ```bash
   git config user.name "Tên của bạn"
   git config user.email "email ẩn của bạn"
   ```

Mỗi lần làm việc: **Git > Pull** trước khi sửa, sửa xong chạy thử, rồi **Git > Commit** và **Git > Push**. Hai người cùng sửa một file thì báo nhau trước.

Không bao giờ commit `google-services.json`, mã App Check hay mật khẩu. File đầu tiên đã được `.gitignore` chặn, đừng ép thêm vào.

## 3. Chạy trên OPPO Reno8 T 5G

Tên mục có thể hơi khác tùy bản ColorOS. Không thấy thì gõ tên mục vào ô tìm kiếm của Cài đặt. Phần này chưa được thử trên máy OPPO thật.

**Chuẩn bị điện thoại, làm một lần**

1. Mở Cài đặt, vào Giới thiệu thiết bị, rồi Phiên bản. Chạm Số hiệu bản dựng (hoặc Số phiên bản) 7 lần và nhập mật khẩu màn hình.
2. Quay lại Cài đặt, tìm Tùy chọn nhà phát triển, bật Gỡ lỗi USB.
3. Cắm vào máy tính bằng cáp truyền được dữ liệu. Khi điện thoại hỏi có cho phép gỡ lỗi USB không, tích luôn cho phép từ máy tính này rồi đồng ý. Windows có thể cần cài thêm [driver USB](https://developer.android.com/studio/run/oem-usb).

**Chạy app**

1. Chọn OPPO ở ô thiết bị trên thanh công cụ, bấm **Run**.
2. Điện thoại hỏi có cài app qua USB không thì đồng ý.

**Không có cáp** thì dùng Wi-Fi, cần Android 11 trở lên và hai máy chung mạng: trên điện thoại bật Gỡ lỗi không dây trong Tùy chọn nhà phát triển, trong Android Studio mở ô thiết bị, chọn **Pair Devices Using Wi-Fi** rồi quét mã QR.

**Máy không hiện trong danh sách:** đổi cáp, chọn chế độ Truyền tệp khi cắm USB, tắt rồi bật lại Gỡ lỗi USB. Vẫn không được thì mở **Tools > Troubleshoot Device Connections**.

**Để thông báo tới đúng giờ:** ColorOS có thể tắt app chạy nền để tiết kiệm pin, khi đó lời nhắc tới trễ hoặc không tới. Vào Cài đặt, Ứng dụng, FridgeMate, phần pin, cho phép chạy nền. Lúc thuyết trình thì không cần chờ: dùng các nút gửi thử trong Của tôi, mục Trình diễn.

## 4. Dùng Claude với Android Studio và git

Cần tài khoản Claude trả phí (Pro trở lên) hoặc tài khoản Claude Console.

1. Mở Terminal và cài Claude Code:

   ```bash
   curl -fsSL https://claude.ai/install.sh | bash
   ```

   Windows thì mở PowerShell và chạy `irm https://claude.ai/install.ps1 | iex`. Nên cài thêm [Git for Windows](https://git-scm.com/downloads/win).
2. Mở cửa sổ Terminal mới, gõ `claude --version`. Hiện số phiên bản là được.
3. Trong Android Studio, vào **Settings > Plugins > Marketplace**, tìm **Claude Code**, chọn bản của Anthropic, cài rồi tắt mở lại Android Studio.
4. Mở project FridgeMate, mở tab **Terminal** ở dưới, gõ `claude`. Lần đầu nó mở trình duyệt để đăng nhập. Phím tắt mở nhanh là `Cmd+Esc`, Windows là `Ctrl+Esc`.

Mở Claude từ Terminal trong Android Studio thì Claude thấy file và đoạn code bạn đang chọn, còn thay đổi hiện ra dạng so sánh trước và sau để bạn duyệt. Nếu mở từ Terminal ngoài thì gõ `/ide` để nối vào.

**Cách nhờ việc cho tốt**

1. Nói rõ màn hình, điều đang thấy và điều muốn có. Ví dụ: ở tab Đi chợ, tên cửa hàng dài bị xuống dòng, sửa cho gọn trên màn hình rộng 360dp.
2. Nhờ Claude lập kế hoạch trước, xem ổn rồi mới cho sửa.
3. Nhờ Claude chạy `./gradlew testDebugUnitTest` sau khi sửa, và chỉ commit khi test qua.
4. Đọc thay đổi trước khi đồng ý. Bấm `Shift+Tab` để đổi mức tự động, mới dùng thì nên để Claude hỏi trước khi sửa.

**Nhờ Claude làm git:** gõ bằng lời là được, ví dụ: kéo code mới về, xem tôi đã sửa file nào, commit phần này với lời nhắn ngắn, push lên main. Nhóm quy ước commit chỉ đứng tên thành viên, nên dặn Claude đừng thêm dòng đồng tác giả.

**Lỗi hay gặp:** báo không tìm thấy lệnh `claude` thì mở lại Terminal, hoặc vào **Settings > Tools > Claude Code** và điền đường dẫn đầy đủ. Trên Mac đường dẫn thường là `~/.local/bin/claude`.

## 5. Bật đăng nhập và AI (Firebase)

Không có Firebase app vẫn chạy, chỉ thiếu đăng nhập và nhận diện tủ lạnh thật. Project Firebase của nhóm đã có sẵn, nên thành viên khác bỏ qua bước 1, 3, 4, 5: xin file `google-services.json` qua tin nhắn riêng, làm bước 2 và bước 6.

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

## Nguồn

[Claude Code trong Android Studio](https://code.claude.com/docs/en/jetbrains), [cài Claude Code](https://code.claude.com/docs/en/quickstart), [chạy app trên điện thoại](https://developer.android.com/studio/run/device). Xem ngày 27/12/2026.
