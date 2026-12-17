package com.example.qrattendanceapp;

import android.os.Bundle;
import android.content.Intent;
import android.widget.TextView;
import com.example.qrattendanceapp.management.ManagementData;
import com.google.android.material.snackbar.Snackbar;
import java.text.NumberFormat;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {
    private int summaryVersion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        findViewById(R.id.card_classes).setOnClickListener(v ->
                startActivity(new Intent(this, ClassListActivity.class)));
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
    @Override
    protected void onResume() {
        super.onResume();
        final int version = ++summaryVersion;
        ManagementData.run(getApplicationContext(), ManagementData::loadClasses,
                new ManagementData.Result<ManagementData.ClassSnapshot>() {
                    @Override public void onSuccess(ManagementData.ClassSnapshot value) {
                        if (isDestroyed() || isFinishing() || version != summaryVersion) return;
                        NumberFormat numbers = NumberFormat.getIntegerInstance();
                        ((TextView) findViewById(R.id.tv_total_classes)).setText(numbers.format(value.rows.size()));
                        ((TextView) findViewById(R.id.tv_total_students)).setText(numbers.format(value.totalStudents));
                    }
                    @Override public void onError(Exception error) {
                        if (isDestroyed() || isFinishing() || version != summaryVersion) return;
                        Snackbar.make(findViewById(R.id.main), R.string.management_database_error,
                                Snackbar.LENGTH_LONG).show();
                    }
                });
    }
}