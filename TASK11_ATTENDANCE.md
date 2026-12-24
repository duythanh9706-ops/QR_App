# Nhiệm vụ 11 — Lịch sử và thống kê điểm danh (Trường)

## Cách sử dụng

1. Chạy app, từ Dashboard mở **Lịch sử** hoặc **Thống kê**.
2. Chọn lớp. Lịch sử chọn một buổi học; thống kê chọn một buổi hoặc **Tất cả buổi học**.
3. Lịch sử hiển thị sinh viên đang thuộc lớp, Có mặt/Vắng và thời gian ghi nhận. Có thể tìm theo MSSV hoặc họ tên có/không dấu.
4. Chạm sinh viên để sửa Có mặt/Vắng. Hoặc bấm **Điểm danh bổ sung**, chọn sinh viên trong lớp và lưu, ví dụ sinh viên quên mang máy.
5. Số liệu lịch sử cập nhật sau khi lưu. Về màn Thống kê sẽ tải lại số liệu; chạm một thẻ buổi học để mở đúng lịch sử của buổi đó.
6. Menu ba chấm có **Làm mới danh sách**, dùng sau khi nhóm ghi thêm dữ liệu từ module QR.

Chưa có lớp/sinh viên thì tạo ở phần quản lý của nhiệm vụ 8. Buổi học được tạo bằng `DatabaseHelper.addSession` của module buổi học/QR (Thành). Không tự tạo buổi hoặc chèn dữ liệu mẫu vào database người dùng.

Bản công bố đã ghép hai nút Lịch sử/Thống kê vào Dashboard của Thành, giữ các màn hình tạo/quét QR. Dashboard hiện tự nạp lớp `IT6029`, hai sinh viên và buổi `BUOI01` khi database trống để thử QR; đây là dữ liệu mẫu có sẵn từ module QR, phần lịch sử/thống kê không tự chèn dữ liệu mẫu.

## Quy tắc tính số liệu

- Mỗi sinh viên trong danh sách hiện tại của lớp có một dòng cho mỗi buổi. Bản ghi trạng thái `Có mặt` được tính Có mặt; các trường hợp còn lại tính Vắng. Bản ghi thiếu có nhãn **Vắng · chưa ghi nhận**; chỉ xem báo cáo không tự ghi bản Vắng vào database.
- Trạng thái ghi mới luôn dùng hai chuỗi dùng chung với helper: `Có mặt` và `Vắng`. Khi đọc chấp nhận khác biệt hoa/thường, dấu và khoảng trắng của `Có mặt`; trạng thái khác không được coi là Có mặt.
- Sinh viên hoặc bản ghi của lớp/buổi khác không làm tăng số Có mặt.
- Tổng Có mặt/Vắng là số **lượt sinh viên × buổi học**, không phải số sinh viên duy nhất. Tỷ lệ = Có mặt / (Có mặt + Vắng), làm tròn đến phần trăm nguyên. Không có mẫu số thì hiển thị `—`.
- Tất cả buổi học do helper trả về đều được xét khi chọn **Tất cả buổi học**. Schema hiện tại không có trạng thái chốt/kết thúc buổi để tự loại buổi chưa diễn ra.
- Schema cũng chưa lưu lịch sử ghi danh theo buổi: thêm/xóa/chuyển sinh viên về sau sẽ ảnh hưởng báo cáo buổi cũ. Báo cáo ghi rõ dùng **danh sách sinh viên hiện tại**; không coi đây là danh sách lịch sử bất biến.

## Lưu điểm danh thủ công

- Dùng nguyên `DatabaseHelper`, Model, schema và database version hiện có.
- Dùng `getAllClasses`, `getStudentsByClass`, `getSessionsByClass`, `getAttendanceBySession` để đọc; `markAttendance` để tạo bản ghi thiếu; `updateAttendanceStatus` để sửa bản ghi tồn tại.
- Bản ghi mới lưu thời gian thiết bị hiện tại dạng `yyyy-MM-dd HH:mm:ss`. Sửa trạng thái giữ nguyên tên snapshot/thời gian ghi nhận gốc, không tạo thêm bản ghi trùng.
- Kiểm tra sinh viên và buổi vẫn thuộc lớp trước khi lưu. Đọc lại ID/trạng thái trong transaction; nếu đã thay đổi từ khi mở form, tải lại và yêu cầu người dùng kiểm tra, tránh ghi đè kết quả mới của module QR.
- Các lần đọc/ghi và tính diff Adapter chạy trên executor nền có sẵn của nhiệm vụ 8. Các Activity bỏ qua callback khi đã bị hủy. Chọn lớp/buổi, từ khóa và form chưa lưu được khôi phục khi tạo lại Activity.

## File và tích hợp

| File | Vai trò |
|---|---|
| `AttendanceHistoryActivity.java` | Chọn lớp/buổi, tìm sinh viên, bổ sung/sửa điểm danh |
| `StatsActivity.java` | Tổng Có mặt/Vắng, tỷ lệ, lọc buổi, mở lịch sử |
| `attendance/AttendanceReport.java` | Ghép danh sách lớp với bản ghi, tính tỷ lệ/tổng lượt |
| `attendance/AttendanceData.java` | Đọc helper, transaction lưu trạng thái và kiểm tra xung đột |
| `attendance/AttendanceScreen.java` | Chọn lớp/buổi, tải lại, xử lý vòng đời và trạng thái tải/lỗi |
| `adapter/AttendanceAdapter.java` | Hiển thị điểm danh từng sinh viên |
| `adapter/StatisticAdapter.java` | Thống kê theo từng buổi học |

Hai Activity đã khai báo `exported=false` trong Manifest và nối từ `MainActivity`. Có thể mở từ Activity khác:

```java
startActivity(new Intent(this, AttendanceHistoryActivity.class)
    .putExtra(AttendanceScreen.EXTRA_CLASS_CODE, classCode)
    .putExtra(AttendanceScreen.EXTRA_SESSION_CODE, sessionCode));
```

`AttendanceScreen.EXTRA_CLASS_CODE` = `com.example.qrattendanceapp.extra.CLASS_CODE`;
`EXTRA_SESSION_CODE` = `com.example.qrattendanceapp.extra.SESSION_CODE`.
`StatsActivity` dùng cùng hai extra; bỏ extra buổi để tổng hợp toàn bộ buổi trong lớp.

Xuất/chia sẻ CSV thuộc phần của Bình. Các ID `btn_export_csv`, `btn_export_stats` được giữ nhưng tạm ẩn vì chưa nối xuất file. Nhiệm vụ này không triển khai đăng nhập hoặc tạo/quét QR.

## Kiểm tra

```powershell
.\gradlew.bat :app:assembleDebug :app:lintDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

`AttendanceReportTest`: 11 unit test, gồm bản ghi thiếu, Vắng đã ghi, cách ly lớp/buổi, đổi tên sinh viên, trạng thái, lớp rỗng, làm tròn/chia cho 0, tổng lượt và tìm kiếm tiếng Việt.

`AttendanceFeatureTest`: 9 bài kiểm thử dùng SQLite thật và UI, gồm bổ sung/sửa, không trùng bản ghi, giữ thời gian gốc, xung đột QR, lớp/sinh viên không hợp lệ, tổng hợp sau sửa, tìm kiếm/khôi phục màn hình, chọn sinh viên thủ công và điều hướng Dashboard.

Đã có sẵn biến thể test của nhiệm vụ 8; dùng lại để tách dữ liệu kiểm thử khỏi ứng dụng thật:

```powershell
.\gradlew.bat -Ptask8Qa=true -Pandroid.testInstrumentationRunnerArguments.class=com.example.qrattendanceapp.AttendanceFeatureTest :app:connectedDebugAndroidTest
```

Các bài Android chỉ reset database khi target package có đuôi `.task8qa`. Không chạy thao tác reset trên gói ứng dụng thông thường. Kết quả thực thi được ghi sau khi kiểm tra; việc biên dịch test không đồng nghĩa đã chạy qua trên thiết bị.

## Kết quả kiểm tra khi triển khai

- `assembleDebug`, `lintDebug`, `testDebugUnitTest`, `assembleDebugAndroidTest`: thành công trên project QR_App sau khi ghép với phần QR mới của Thành.
- 19 unit test đạt: 11 test mới của nhiệm vụ 11, 7 test nhiệm vụ 8 và 1 test mẫu có sẵn. Lint không có lỗi, còn cảnh báo.
- 9 bài kiểm thử Android đã biên dịch thành công nhưng **chưa thực thi**. Máy không có thiết bị Android kết nối và không còn đủ bộ nhớ để chạy máy ảo SDK 37.
- Cần chạy `AttendanceFeatureTest` trên điện thoại/máy ảo đủ bộ nhớ trước khi xác nhận đã kiểm thử UI và SQLite trên thiết bị.
