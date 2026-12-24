# Nhiệm vụ 12 — Xuất CSV và chia sẻ (Bình)

## Cách dùng

1. Đăng nhập, mở **Lịch sử**, chọn lớp và buổi học. Nút **Xuất danh sách CSV** hoặc menu ba chấm có hai lựa chọn: **Lưu tệp CSV** và **Chia sẻ CSV**.
2. Lưu: chọn nơi lưu bằng trình chọn tài liệu của Android. Không cần quyền truy cập bộ nhớ chung.
3. Chia sẻ: chọn ứng dụng nhận tệp từ bảng chia sẻ của Android (Email, Zalo, Drive ... nếu đã cài đặt).
4. Mở **Thống kê**, chọn buổi hoặc **Tất cả buổi học**, sau đó xuất hoặc chia sẻ CSV tổng hợp tương ứng.

CSV lịch sử xuất toàn bộ danh sách lớp hiện tại trong buổi đã chọn (không chỉ các kết quả lọc tìm kiếm), kèm mã lớp/buổi, ngày, mã SV, tên, thời gian, trạng thái và ghi nhận. Sinh viên chưa có bản ghi được tính Vắng như PR #4 nhưng có cột Ghi nhận phân biệt; không tạo bản ghi SQLite mới. CSV thống kê có một dòng mỗi buổi và dòng tổng; tỷ lệ tính theo lượt, để trống nếu mẫu số bằng 0. Dữ liệu ngoài lớp/buổi đã chọn không được xuất.

## Triển khai

- `CsvExporter`: UTF-8 BOM, CRLF, escape dấu ngoặc kép, dấu phẩy, xuống dòng; hạn chế công thức bảng tính từ dữ liệu nhập bằng tiền tố dấu nháy đơn nếu ô bắt đầu bằng ký tự công thức. Mã/tên dạng công thức có thể xuất hiện với dấu nháy đơn trong trình đọc CSV thô.
- `CsvActions`: dùng ảnh chụp dữ liệu bất biến của `AttendanceReport`, ghi tệp ở executor nền; lưu bằng `ACTION_CREATE_DOCUMENT`, chia sẻ qua `ACTION_SEND`, MIME `text/csv`, FileProvider và quyền đọc URI tạm thời. Tệp chia sẻ nằm trong thư mục cache riêng của app và có thể được hệ thống dọn; chỉ chia sẻ đến đối tượng được phép.
- `AttendanceScreen`: kết nối nút và menu vào cả hai màn hình; vô hiệu hóa thao tác khi chưa có dữ liệu, đang tải/ghi hoặc đang xử lý xuất. Giữ lựa chọn làm mới của PR #4.
- `csv_file_paths.xml`, `AndroidManifest.xml`: giới hạn provider vào thư mục `csv_exports/`, không export provider và không cấp quyền truy cập bộ nhớ diện rộng.

## Kiểm thử

Đã chạy trực tiếp JUnit 4.13.2 với lớp Java của project và BouncyCastle: **27/27 unit test đạt** (19 test sẵn có, 6 test CSV, 2 test PasswordHasher). Kiểm tra Java toàn bộ source chính và source Android test bằng javac với android.jar SDK 37 và các thư viện cache, sử dụng stub R từ các mã tài nguyên tham chiếu; AAPT2 compile thư mục res thành công. Đây không phải build APK hoàn chỉnh.

Full Gradle build bị chặn bởi quyền cache mặc định và Gradle daemon không nhận thư mục project có thể ghi trong môi trường thực thi; ADB không kết nối được daemon. Vì vậy chưa xác nhận build APK, lint hay kiểm thử thiết bị ở bản tích hợp này. PR #4 ghi nhận 19 unit test và build/lint trước thay đổi CSV đã đạt.

Chạy lại trên Android Studio/thiết bị:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest
.\gradlew.bat -Ptask8Qa=true -Pandroid.testInstrumentationRunnerArguments.class=com.example.qrattendanceapp.AuthCsvFeatureTest :app:connectedDebugAndroidTest
```

Ba Android test mới kiểm tra đăng ký/trùng/xác thực/ghi nhớ, migration v1→v2 và FileProvider đọc CSV; cần thực thi trên gói `.task8qa` riêng. Không reset database app chính. Kiểm thử thủ công nút Lưu và Chia sẻ, hủy bộ chọn, mở tệp Excel/Google Sheets, đổi lớp/buổi, quyền camera, xoay màn hình và đăng xuất trên AVD và thiết bị thật; chỉ đánh dấu đạt sau khi thực tế kiểm chứng.
