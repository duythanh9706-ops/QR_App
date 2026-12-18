# Nhiệm vụ số 8 — Quản lý lớp học và sinh viên

## Luồng thao tác

1. Mở ứng dụng → Dashboard → **Quản lý lớp**.
2. Bấm **Thêm lớp học**, nhập mã lớp, tên lớp và học kỳ (học kỳ có thể để trống).
3. Chạm một lớp để mở sinh viên thuộc lớp đó; bấm **Thêm sinh viên** và nhập MSSV/họ tên.
4. Menu ba chấm trên từng thẻ dùng để sửa hoặc xóa; chạm sinh viên cũng mở form sửa.
5. Ô tìm kiếm lọc ngay trên danh sách: lớp theo mã/tên/học kỳ; sinh viên theo MSSV/họ tên. Hỗ trợ chữ hoa/thường và tiếng Việt không dấu.
6. Nút ba chấm trên đầu màn hình có **Làm mới danh sách**. Quay về Dashboard sẽ cập nhật tổng số lớp và sinh viên.

## Dữ liệu và quy tắc

- Dùng nguyên `DatabaseHelper` và các Model có sẵn, không đổi schema, phiên bản database hoặc định dạng dữ liệu của nhóm.
- Mã lớp/MSSV được chuẩn hóa chữ hoa khi tạo. Không cho nhập mã hoặc tên chỉ có khoảng trắng; không tạo mã trùng, kể cả MSSV thuộc lớp khác.
- Khi sửa, giữ nguyên mã lớp/MSSV vì `updateClass`/`updateStudent` hiện có chỉ cập nhật các thông tin còn lại. Đổi tên lớp, học kỳ hoặc họ tên sinh viên được lưu vào SQLite.
- Xóa luôn có xác nhận. Theo khóa ngoại đang có: xóa lớp xóa cả sinh viên, buổi học và kết quả điểm danh của lớp; xóa sinh viên xóa kết quả điểm danh tương ứng. Nội dung xác nhận nói rõ điều này.
- Không tự chèn dữ liệu mẫu vào database thật. Các JSON `sampledata` vẫn chỉ dùng trong Layout Editor.
- Các thao tác database và tính thay đổi danh sách chạy trên hàng đợi nền; UI chỉ cập nhật trên main thread. Form và từ khóa tìm kiếm được khôi phục khi xoay/tạo lại màn hình.
- Chức năng QR của sinh viên chưa được nối trong nhiệm vụ số 8; menu quản lý đang hiển thị sửa/xóa.

## File xử lý

| File | Vai trò |
|---|---|
| ClassListActivity | CRUD lớp, lọc danh sách, mở sinh viên theo lớp |
| StudentListActivity | CRUD sinh viên, tìm MSSV/họ tên, kiểm tra lớp tồn tại |
| adapter/ClassAdapter | Hiển thị lớp, sĩ số và học kỳ |
| adapter/StudentAdapter | Hiển thị sinh viên và menu thao tác |
| management/ManagementData | Gọi DatabaseHelper trên luồng nền, snapshot dữ liệu, quy tắc trùng mã |
| management/ManagementText | Chuẩn hóa đầu vào và tìm kiếm tiếng Việt |
| management/ManagementActivity | Insets, bàn phím, form cuộn, trạng thái tải/rỗng/lỗi |
| MainActivity | Nối thẻ Quản lý lớp, cập nhật số liệu tổng quan |

StudentListActivity nhận mã lớp qua `StudentListActivity.EXTRA_CLASS_CODE` (`com.example.qrattendanceapp.extra.CLASS_CODE`). Dùng chính mã lớp trả về từ Model khi tạo Intent.

## Kiểm tra

Build/lint/unit test thông thường:

```powershell
.\gradlew.bat :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
```

Kiểm thử thao tác trên Android, dùng gói và kho dữ liệu riêng `.task8qa`:

```powershell
.\gradlew.bat -Ptask8Qa=true -Pandroid.testInstrumentationRunnerArguments.class=com.example.qrattendanceapp.ManagementFlowTest :app:connectedDebugAndroidTest
```

`ManagementFlowTest` chỉ reset database khi target package có đuôi `.task8qa`; trên biến thể thông thường, các test này được bỏ qua để giữ dữ liệu ứng dụng. Các trường hợp kiểm tra gồm thêm/sửa/xóa, trường bắt buộc, mã trùng, tìm kiếm không dấu, phân lớp, xác nhận xóa và cascade, tạo lại Activity, cập nhật Dashboard.

Phạm vi này không triển khai đăng nhập, tạo/quét QR, lịch sử/thống kê hoặc xuất CSV.

## Kết quả kiểm tra trong phiên triển khai

- Build APK, Android Test APK và Lint: thành công.
- 7 unit test về tìm kiếm tiếng Việt, MSSV/mã lớp, khoảng trắng và ký tự đại diện avatar: thành công; test mẫu có sẵn của project cũng thành công.
- 5 bài kiểm thử thao tác Android đã được viết và biên dịch. Chưa thực thi được vì máy ảo SDK 37 dừng khi không cấp phát đủ 4096 MB RAM. Không tính các bài này là đã chạy qua.
- Cần chạy lệnh kiểm thử thiết bị ở trên khi có điện thoại/máy ảo đủ bộ nhớ, trước khi xác nhận kiểm thử nghiệp vụ hoàn chỉnh.
