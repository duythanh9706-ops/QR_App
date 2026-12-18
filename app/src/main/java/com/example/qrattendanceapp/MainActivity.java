package com.example.qrattendanceapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.qrattendanceapp.activity.GenerateQRActivity;
import com.example.qrattendanceapp.activity.ScanQRActivity;
import com.example.qrattendanceapp.database.DatabaseHelper;
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Session;
import com.example.qrattendanceapp.model.Student;
import com.google.android.material.snackbar.Snackbar;

import java.text.NumberFormat;

public class MainActivity extends AppCompatActivity {
    private int summaryVersion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        DatabaseHelper dbHelper = new DatabaseHelper(this);
        seedSampleDataIfEmpty(dbHelper);

        // Chức năng lõi (Thành)
        findViewById(R.id.btn_scan_qr).setOnClickListener(v ->
                startActivity(new Intent(this, ScanQRActivity.class)));

        findViewById(R.id.card_generate_qr).setOnClickListener(v ->
                startActivity(new Intent(this, GenerateQRActivity.class)));

        // Chức năng Quản lý Lớp & Sinh viên (Trường)
        findViewById(R.id.card_classes).setOnClickListener(v ->
                startActivity(new Intent(this, ClassListActivity.class)));

        // Chờ ghép màn hình Lịch sử (Trường) & Đăng nhập / Thống kê (Bình)
        findViewById(R.id.card_history).setOnClickListener(v ->
                Toast.makeText(this, "Chức năng Lịch sử điểm danh đang chờ ghép từ nhánh Trường", Toast.LENGTH_SHORT).show());

        findViewById(R.id.card_stats).setOnClickListener(v ->
                Toast.makeText(this, "Chức năng Thống kê & Xuất CSV đang chờ ghép từ nhánh Bình", Toast.LENGTH_SHORT).show());

        findViewById(R.id.btn_account).setOnClickListener(v ->
                Toast.makeText(this, "Chức năng Tài khoản / Đăng nhập đang chờ ghép từ nhánh Bình", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        final int version = ++summaryVersion;
        ManagementData.run(getApplicationContext(), ManagementData::loadClasses,
                new ManagementData.Result<ManagementData.ClassSnapshot>() {
                    @Override
                    public void onSuccess(ManagementData.ClassSnapshot value) {
                        if (isDestroyed() || isFinishing() || version != summaryVersion) return;
                        NumberFormat numbers = NumberFormat.getIntegerInstance();
                        ((TextView) findViewById(R.id.tv_total_classes)).setText(numbers.format(value.rows.size()));
                        ((TextView) findViewById(R.id.tv_total_students)).setText(numbers.format(value.totalStudents));
                    }

                    @Override
                    public void onError(Exception error) {
                        if (isDestroyed() || isFinishing() || version != summaryVersion) return;
                        Snackbar.make(findViewById(R.id.main), R.string.management_database_error,
                                Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    // Tự nạp 1 lớp, 1 buổi học và 2 sinh viên mẫu khi app chạy lần đầu để test QR ngay
    private void seedSampleDataIfEmpty(DatabaseHelper db) {
        if (db.getAllClasses().isEmpty()) {
            db.addClass(new ClassModel("IT6029", "Lập trình Android", "HK1-2026"));
            db.addStudent(new Student("SV001", "Nguyen Van A", "IT6029"));
            db.addStudent(new Student("SV002", "Tran Thi B", "IT6029"));
            db.addSession(new Session("BUOI01", "IT6029", "17/12/2026", "Buổi 1 - Thực hành"));
        }
    }
}