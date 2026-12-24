# Bàn giao giao diện XML — Trường

Phạm vi: STT 5 và 6, giai đoạn thiết kế UI/UX trong bảng phân công. Bộ giao diện dùng Java Views/XML, Material Components và RecyclerView hiện có của project. Không thêm thư viện hoặc đổi phiên bản build.

## Màn hình

| Layout | Thành phần chính | Người nối xử lý |
|---|---|---|
| activity_main | btn_scan_qr, card_classes, card_generate_qr, card_history, card_stats, btn_account, tv_total_classes, tv_total_students | Thành |
| activity_class_list | rv_classes, et_search_class, tv_class_count, btn_add_class | Trường, giai đoạn lập trình |
| activity_student_list | rv_students, et_search_student, tv_class_code, tv_class_name, tv_student_count, btn_add_student | Trường |
| activity_login | et_username, et_password, cb_remember_me, tv_login_error, btn_login | Bình |
| activity_generate_qr | et_class, et_session, iv_qr, tv_qr_hint, tv_session_code, btn_generate_qr, btn_save_qr | Thành |
| activity_scan_qr | barcode_scanner (DecoratedBarcodeView), scanner_container, tv_session_name, tv_scan_status, btn_toggle_flash, btn_manual_attendance | Thành |
| activity_attendance_result | iv_result_icon, tv_result_title, tv_result_message, tv_result_student_name, tv_result_student_code, tv_result_class, tv_result_time, btn_scan_again, btn_view_attendance | Thành |
| activity_attendance_history | et_class, et_session, et_search_attendance, tv_present_count, tv_absent_count, tv_total_count, rv_attendance, btn_export_csv, btn_add_attendance | Trường; Bình nối xuất CSV |
| activity_stats | et_class, et_session, progress_attendance_rate, tv_attendance_rate, tv_total_students, tv_total_sessions, tv_total_present, tv_total_absent, rv_statistics, tv_stats_empty, btn_export_stats | Trường; Bình nối xuất CSV |

## Item và hộp thoại

- item_class: tv_class_code, tv_class_name, tv_student_count, tv_semester, btn_class_menu.
- item_student: tv_student_initial, tv_student_name, tv_student_code, btn_student_menu.
- item_attendance: tv_student_initial, tv_student_name, tv_student_code, tv_attendance_status, tv_attendance_time.
- item_statistic: tv_session_name, tv_session_summary, tv_session_rate, progress_session_rate.
- view_qr_scanner: thành phần scanner dùng bởi DecoratedBarcodeView, có hướng dẫn tiếng Việt. Giữ các ID zxing_barcode_surface, zxing_viewfinder_view, zxing_status_view để thư viện ZXing nhận diện.
- dialog_class: et_class_code, et_class_name, et_semester, btn_save_class, btn_cancel.
- dialog_student: et_student_code, et_student_name, btn_save_student, btn_cancel.
- dialog_session: et_session_code, et_session_date, et_session_note, btn_save_session, btn_cancel.
- dialog_manual_attendance: et_student, rg_attendance_status, radio_present, radio_absent, btn_save_attendance, btn_cancel.
- dialog_attendance_result: dùng lại các ID kết quả; btn_scan_again để đóng và quét tiếp.
- menu_main, menu_class_actions, menu_student_actions, menu_history: inflate từ Java ở vị trí nút/menu tương ứng.

## Dữ liệu và trạng thái

Các số liệu, danh sách sinh viên và lớp minh họa dùng `tools:text`, `tools:listitem`, `tools:itemCount` và `app/sampledata`. Chúng chỉ xuất hiện trong Layout Editor, không ghi dữ liệu mẫu vào SQLite hoặc đưa thống kê giả vào ứng dụng.

- Với danh sách lớp/sinh viên/lịch sử: Java ẩn `empty_state` khi có dữ liệu, hiện lại khi rỗng; cập nhật `tv_*_count`.
- Với thống kê: cập nhật progress và các TextView; ẩn/hiện `tv_stats_empty` phù hợp.
- `ClassModel` có mã lớp/tên lớp/học kỳ; sĩ số cần lấy từ danh sách sinh viên hoặc truy vấn đếm. Không mặc định chưa tải sĩ số là 0.
- `Student` có MSSV/họ tên/mã lớp. Form dùng đúng các trường này.
- `Session` có mã buổi/mã lớp/ngày/ghi chú. Form buổi học dùng đúng các trường này.
- Giữ Activity gốc, Manifest, DatabaseHelper, Model và các file Gradle của nhóm. Bộ bàn giao chỉ thay/thêm tài nguyên UI và tài liệu này.

## Xem và ghép giao diện

Mở file trong `res/layout`, chọn Design hoặc Split. Chuyển Light/Dark trong Layout Editor để kiểm tra hai bộ màu; thử kích thước điện thoại nhỏ và cỡ chữ lớn. Dữ liệu JSON là nguồn xem trước cho các item trong RecyclerView.

Mọi màn hình chính giữ ID gốc `main`; Activity xử lý system-bar/display-cutout insets theo mẫu của project, giữ padding của phần nội dung con. Những layout mới chưa có Activity Java cần được gắn bằng `setContentView(...)` và khai báo Manifest khi người phụ trách viết chức năng. Các nút XML chưa có listener được gắn sẵn.

Không thêm `android:onClick` trỏ tới hàm chưa tồn tại. Form dùng TextInputLayout; người viết Java gọi `setError()` trên `til_*` để báo lỗi, không sửa chuỗi hiển thị trực tiếp trong XML.

## Phạm vi còn lại

Nhiệm vụ số 8 đã nối quản lý lớp/sinh viên với SQLite, gồm CRUD, tìm kiếm và Adapter. Xem TASK8_MANAGEMENT.md để chạy và kiểm tra. Nhiệm vụ số 11 đã nối AttendanceHistoryActivity và StatsActivity; xem TASK11_ATTENDANCE.md. Đăng nhập, QR, xuất CSV, slide và video vẫn được theo dõi riêng.

## Cấu hình đi kèm và kiểm tra

Project dùng RecyclerView 1.4.0. ClassListActivity và StudentListActivity đã nối chức năng quản lý qua DatabaseHelper. Dashboard mở được danh sách lớp, lịch sử và thống kê; cập nhật tổng số lớp/sinh viên. Các màn hình khác cần người phụ trách nối controller theo bảng ID ở trên.

Đã chạy thành công `:app:assembleDebug :app:lintDebug` với AGP 9.4.1 và Gradle 9.6.0 trên bản sao có cùng mã nguồn. Lint còn cảnh báo tài nguyên chưa được các Activity/Java tham chiếu trong giai đoạn thiết kế UI. Trạng thái kiểm tra module quản lý được ghi trong TASK8_MANAGEMENT.md; đăng nhập, QR và CSV chưa kiểm thử.
