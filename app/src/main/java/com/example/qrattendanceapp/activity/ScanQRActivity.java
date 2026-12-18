package com.example.qrattendanceapp.activity;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.qrattendanceapp.R;
import com.example.qrattendanceapp.database.DatabaseHelper;
import com.example.qrattendanceapp.model.Attendance;
import com.example.qrattendanceapp.model.Student;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ScanQRActivity extends AppCompatActivity {

    private EditText edtSessionCode;
    private TextView tvScanResult, tvSessionCount;
    private DatabaseHelper dbHelper;

    // Nhận kết quả quét mã QR từ ZXing
    private final ActivityResultLauncher<ScanOptions> qrLauncher = registerForActivityResult(
            new ScanContract(),
            result -> {
                if (result.getContents() == null) {
                    Toast.makeText(this, "Đã hủy quét", Toast.LENGTH_SHORT).show();
                } else {
                    processScannedData(result.getContents());
                }
            }
    );

    // Xin quyền Camera khi chạy lần đầu
    private final ActivityResultLauncher<String> cameraPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    launchScanner();
                } else {
                    Toast.makeText(this, "Cần cấp quyền Camera để quét mã QR!", Toast.LENGTH_LONG).show();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan_qr);

        dbHelper = new DatabaseHelper(this);
        edtSessionCode = findViewById(R.id.edt_session_code);
        tvScanResult = findViewById(R.id.tv_scan_result);
        tvSessionCount = findViewById(R.id.tv_session_count);
        Button btnStartScan = findViewById(R.id.btn_start_scan);

        // Hỗ trợ nhận sẵn Mã buổi học nếu sau này Trường mở từ màn hình Danh sách buổi học
        String passedSession = getIntent().getStringExtra("session_code");
        if (passedSession != null && !passedSession.isEmpty()) {
            edtSessionCode.setText(passedSession);
        }

        updatePresentCount();

        btnStartScan.setOnClickListener(v -> {
            String sessionCode = edtSessionCode.getText().toString().trim();
            if (sessionCode.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập Mã buổi học trước khi quét!", Toast.LENGTH_SHORT).show();
                return;
            }
            updatePresentCount();
            checkCameraAndScan();
        });
    }

    private void checkCameraAndScan() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchScanner();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchScanner() {
        ScanOptions options = new ScanOptions();
        options.setPrompt("Đưa mã QR sinh viên vào khung quét");
        options.setBeepEnabled(true);
        options.setOrientationLocked(false);
        qrLauncher.launch(options);
    }

    private void processScannedData(String rawContent) {
        String sessionCode = edtSessionCode.getText().toString().trim();

        // 1. Kiểm tra định dạng QR chuẩn của nhóm: MaSV|HoTen
        String[] parts = rawContent.split("\\|");
        if (parts.length != 2) {
            showResult("Lỗi: Mã QR không đúng định dạng (MaSV|HoTen)!\n" +
                    "Nội dung quét được: " + rawContent, "#DC2626");
            return;
        }

        String studentCode = parts[0].trim();
        String qrStudentName = parts[1].trim();

        // 2. Kiểm tra sinh viên có trong CSDL không
        Student student = dbHelper.getStudentByCode(studentCode);
        if (student == null) {
            showResult("Từ chối: Không tìm thấy sinh viên mã " + studentCode + " trong hệ thống!", "#DC2626");
            return;
        }

        String officialName = student.getFullName();

        // 3. Chống điểm danh trùng trong cùng 1 buổi học
        if (dbHelper.hasAttended(sessionCode, studentCode)) {
            showResult("Cảnh báo: Sinh viên " + officialName + " (" + studentCode + ")\n" +
                    "ĐÃ ĐIỂM DANH buổi " + sessionCode + " trước đó rồi!", "#D97706");
            Toast.makeText(this, "Sinh viên đã điểm danh rồi!", Toast.LENGTH_SHORT).show();
            return;
        }

        // 4. Lưu điểm danh mới vào SQLite
        String currentTime = new SimpleDateFormat("HH:mm:ss dd/MM/yyyy", Locale.getDefault()).format(new Date());
        Attendance attendance = new Attendance(sessionCode, studentCode, officialName, currentTime, "Có mặt");

        boolean saved = dbHelper.markAttendance(attendance);
        if (saved) {
            updatePresentCount();
            showResult("ĐIỂM DANH THÀNH CÔNG!\n" +
                    "• Buổi học: " + sessionCode + "\n" +
                    "• Mã SV: " + studentCode + "\n" +
                    "• Họ tên: " + officialName + " (QR: " + qrStudentName + ")\n" +
                    "• Thời gian: " + currentTime, "#15803D");
            Toast.makeText(this, "Đã điểm danh: " + officialName, Toast.LENGTH_SHORT).show();
        } else {
            showResult("Lỗi lưu điểm danh!\nKiểm tra xem Mã buổi học '" + sessionCode + "' đã tồn tại trong CSDL chưa.", "#DC2626");
        }
    }

    private void updatePresentCount() {
        String sessionCode = edtSessionCode.getText().toString().trim();
        int count = sessionCode.isEmpty() ? 0 : dbHelper.countPresentBySession(sessionCode);
        tvSessionCount.setText("Buổi " + sessionCode + " — Đã có mặt: " + count + " sinh viên");
    }

    private void showResult(String message, String hexColor) {
        tvScanResult.setText(message);
        tvScanResult.setTextColor(Color.parseColor(hexColor));
    }
}