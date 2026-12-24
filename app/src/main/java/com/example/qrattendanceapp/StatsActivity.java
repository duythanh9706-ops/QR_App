package com.example.qrattendanceapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.qrattendanceapp.adapter.StatisticAdapter;
import com.example.qrattendanceapp.attendance.AttendanceReport;
import com.example.qrattendanceapp.attendance.AttendanceScreen;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.text.NumberFormat;
import java.util.Collections;
import java.util.List;

public class StatsActivity extends AttendanceScreen {
    private StatisticAdapter adapter;
    @Override protected boolean allowAllSessions() { return true; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        initialize(R.layout.activity_stats, state);
        adapter = new StatisticAdapter(report -> {
            if (!loading && !writing && snapshot != null && snapshot.find(report.sessionCode) != null)
                startActivity(new Intent(this, AttendanceHistoryActivity.class)
                    .putExtra(EXTRA_CLASS_CODE, report.classCode).putExtra(EXTRA_SESSION_CODE, report.sessionCode));
        });
        ((RecyclerView) findViewById(R.id.rv_statistics)).setAdapter(adapter);
        findViewById(R.id.tv_stats_empty).setOnClickListener(v -> { if (failed) reload(); });
    }

    @Override protected void render() {
        if (adapter == null) return;
        progress();
        AttendanceReport selected = currentReport();
        List<AttendanceReport> reports = snapshot == null ? Collections.emptyList()
                : selected == null ? snapshot.reports : Collections.singletonList(selected);
        AttendanceReport.Totals totals = new AttendanceReport.Totals(reports);
        NumberFormat numbers = NumberFormat.getIntegerInstance();
        boolean ready = snapshot != null && snapshot.classroom != null;
        text(R.id.tv_total_students, ready ? numbers.format(snapshot.studentCount) : getString(R.string.ui_));
        text(R.id.tv_total_sessions, ready ? numbers.format(totals.sessions) : getString(R.string.ui_));
        text(R.id.tv_total_present, ready ? numbers.format(totals.present) : getString(R.string.ui_));
        text(R.id.tv_total_absent, ready ? numbers.format(totals.absent) : getString(R.string.ui_));
        text(R.id.tv_attendance_rate, totals.total() == 0 ? getString(R.string.ui_)
                : getString(R.string.attendance_percent, totals.percent()));
        ((CircularProgressIndicator) findViewById(R.id.progress_attendance_rate)).setProgressCompat(totals.percent(), false);
        adapter.submitList(reports);
        findViewById(R.id.tv_stats_empty).setVisibility(!loading && (reports.isEmpty() || snapshot.studentCount == 0)
                ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.tv_stats_empty)).setText(emptyMessage());
    }

    private void text(int id, String value) { ((TextView) findViewById(id)).setText(value); }
}
