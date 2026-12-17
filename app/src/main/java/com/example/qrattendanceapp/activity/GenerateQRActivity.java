package com.example.qrattendanceapp.activity;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.qrattendanceapp.R;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

public class GenerateQRActivity extends AppCompatActivity {

    private EditText edtStudentCode, edtStudentName;
    private ImageView imgQrCode;
    private TextView tvQrContent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generate_qr);

        edtStudentCode = findViewById(R.id.edt_student_code);
        edtStudentName = findViewById(R.id.edt_student_name);
        Button btnGenerateQr = findViewById(R.id.btn_generate_qr);
        imgQrCode = findViewById(R.id.img_qr_code);
        tvQrContent = findViewById(R.id.tv_qr_content);

        // Hỗ trợ nhận sẵn dữ liệu khi sau này Trường gọi từ màn hình Danh sách SV
        String passedCode = getIntent().getStringExtra("student_code");
        String passedName = getIntent().getStringExtra("student_name");
        if (passedCode != null && passedName != null) {
            edtStudentCode.setText(passedCode);
            edtStudentName.setText(passedName);
            generateQR(passedCode + "|" + passedName);
        }

        btnGenerateQr.setOnClickListener(v -> {
            String code = edtStudentCode.getText().toString().trim();
            String name = edtStudentName.getText().toString().trim();

            if (code.isEmpty() || name.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đủ Mã SV và Họ tên!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Chuẩn hóa chuỗi QR theo quy ước nhóm: MaSV|HoTen
            String qrData = code + "|" + name;
            generateQR(qrData);
        });
    }

    private void generateQR(String text) {
        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            Bitmap bitmap = encoder.encodeBitmap(text, BarcodeFormat.QR_CODE, 600, 600);
            imgQrCode.setImageBitmap(bitmap);
            tvQrContent.setText("Dữ liệu QR: " + text);
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi tạo mã QR: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}