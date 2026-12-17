package com.example.qrattendanceapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.qrattendanceapp.activity.GenerateQRActivity;
import com.example.qrattendanceapp.activity.ScanQRActivity;
import com.example.qrattendanceapp.database.DatabaseHelper;
import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Session;
import com.example.qrattendanceapp.model.Student;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        DatabaseHelper dbHelper = new DatabaseHelper(this);
        seedSampleDataIfEmpty(dbHelper);

        Button btnOpenGenerate = findViewById(R.id.btn_open_generate);
        Button btnOpenScan = findViewById(R.id.btn_open_scan);
        Button btnOpenClasses = findViewById(R.id.btn_open_classes);
        Button btnOpenHistory = findViewById(R.id.btn_open_history);
        TextView tvSampleInfo = findViewById(R.id.tv_sample_info);

        tvSampleInfo.setText("Dữ liệu mẫu sẵn có để test QR:\n" +
                "• Lớp: IT6029 — Lập trình Android\n" +
                "• Buổi học: BUOI01\n" +
                "• Sinh viên: SV001 (Nguyen Van A), SV002 (Tran Thi B)");

        btnOpenGenerate.setOnClickListener(v ->
                startActivity(new Intent(this, GenerateQRActivity.class)));

        btnOpenScan.setOnClickListener(v ->
                startActivity(new Intent(this, ScanQRActivity.class)));

        // Chờ ghép màn hình Quản lý của Trường
        btnOpenClasses.setOnClickListener(v ->
                Toast.makeText(this, "Chức năng Quản lý Lớp & SV đang chờ ghép từ nhánh Trường", Toast.LENGTH_SHORT).show());

        // Chờ ghép màn hình Lịch sử & Xuất CSV của Trường / Bình
        btnOpenHistory.setOnClickListener(v ->
                Toast.makeText(this, "Chức năng Lịch sử & Báo cáo đang chờ ghép từ nhánh Trường & Bình", Toast.LENGTH_SHORT).show());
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