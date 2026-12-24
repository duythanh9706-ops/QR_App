package com.example.qrattendanceapp.attendance;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import com.example.qrattendanceapp.R;
import com.example.qrattendanceapp.management.ManagementActivity;
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.model.ClassModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** Shared class/session selection for history and statistics. */
public abstract class AttendanceScreen extends ManagementActivity {
    public static final String EXTRA_CLASS_CODE = "com.example.qrattendanceapp.extra.CLASS_CODE";
    public static final String EXTRA_SESSION_CODE = "com.example.qrattendanceapp.extra.SESSION_CODE";
    protected AttendanceData.Snapshot snapshot;
    protected String selectedClass, selectedSession;
    protected boolean loading, failed, writing;
    private int loadVersion;
    private AutoCompleteTextView classInput, sessionInput;
    private final CsvActions csv = new CsvActions(this);

    protected abstract boolean allowAllSessions();
    protected abstract void render();
    protected void dataLoaded() { }

    protected void initialize(int layout, Bundle state) {
        selectedClass = state == null ? getIntent().getStringExtra(EXTRA_CLASS_CODE)
                : state.getString("attendance_class");
        selectedSession = state == null ? getIntent().getStringExtra(EXTRA_SESSION_CODE)
                : state.getString("attendance_session");
        setupScreen(layout);
        csv.bind(state);
        classInput = findViewById(R.id.et_class);
        sessionInput = findViewById(R.id.et_session);
        classInput.setKeyListener(null);
        sessionInput.setKeyListener(null);
        classInput.setOnItemClickListener((parent, view, position, id) -> {
            if (snapshot == null || writing || position >= snapshot.classes.size()) return;
            selectedClass = snapshot.classes.get(position).getClassCode();
            selectedSession = null;
            reload();
        });
        sessionInput.setOnItemClickListener((parent, view, position, id) -> {
            if (snapshot == null || writing) return;
            int offset = allowAllSessions() ? 1 : 0;
            selectedSession = position < offset ? null : snapshot.reports.get(position - offset).sessionCode;
            render();
        });
    }

    @Override protected void onResume() {
        super.onResume();
        if (!isFinishing() && !writing) reload();
    }

    @Override protected void reload() {
        if (writing || isFinishing()) return;
        final int version = ++loadVersion;
        final String requestedClass = selectedClass;
        loading = true;
        failed = false;
        snapshot = null;
        choicesEnabled();
        render();
        database(db -> AttendanceData.load(db, requestedClass), new ManagementData.Result<AttendanceData.Snapshot>() {
            @Override public void onSuccess(AttendanceData.Snapshot value) {
                if (version != loadVersion) return;
                snapshot = value;
                loading = false;
                selectedClass = value.classroom == null ? null : value.classroom.getClassCode();
                if (value.find(selectedSession) == null) {
                    selectedSession = allowAllSessions() || value.reports.isEmpty()
                            ? null : value.reports.get(0).sessionCode;
                }
                bindChoices();
                choicesEnabled();
                render();
                dataLoaded();
            }
            @Override public void onError(Exception error) {
                if (version != loadVersion) return;
                loading = false;
                failed = true;
                choicesEnabled();
                render();
                message(errorMessage(error));
            }
        });
    }

    protected void choicesEnabled() {
        boolean enabled = !loading && !writing && snapshot != null;
        findViewById(R.id.til_class).setEnabled(enabled && !snapshot.classes.isEmpty());
        findViewById(R.id.til_session).setEnabled(enabled && !snapshot.reports.isEmpty());
    }

    private void bindChoices() {
        List<String> classes = new ArrayList<>();
        for (ClassModel item : snapshot.classes) {
            classes.add(getString(R.string.attendance_class_label, item.getClassCode(), item.getClassName()));
        }
        classInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, classes));
        classInput.setText(snapshot.classroom == null ? "" : getString(R.string.attendance_class_label,
                snapshot.classroom.getClassCode(), snapshot.classroom.getClassName()), false);
        List<String> sessions = new ArrayList<>();
        if (allowAllSessions()) sessions.add(getString(R.string.attendance_all_sessions));
        for (AttendanceReport report : snapshot.reports) sessions.add(sessionLabel(report));
        sessionInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, sessions));
        AttendanceReport report = currentReport();
        sessionInput.setText(report != null ? sessionLabel(report)
                : allowAllSessions() && !snapshot.reports.isEmpty() ? getString(R.string.attendance_all_sessions) : "", false);
    }

    protected String sessionLabel(AttendanceReport report) {
        return getString(R.string.attendance_session_label, report.sessionCode, report.date);
    }

    protected AttendanceReport currentReport() {
        return snapshot == null ? null : snapshot.find(selectedSession);
    }

    protected int emptyMessage() {
        if (failed) return R.string.management_load_failed;
        if (snapshot == null || snapshot.classes.isEmpty()) return R.string.attendance_no_classes;
        if (snapshot.reports.isEmpty()) return R.string.attendance_no_sessions;
        return R.string.attendance_no_students;
    }

    protected void progress() {
        findViewById(R.id.progress_loading).setVisibility(loading ? View.VISIBLE : View.GONE);
        csv.update();
    }

    @Override protected void message(int resource) {
        Snackbar notification = Snackbar.make(findViewById(R.id.main), resource, Snackbar.LENGTH_LONG);
        View manual = findViewById(R.id.btn_add_attendance);
        if (manual != null && manual.getVisibility() == View.VISIBLE) notification.setAnchorView(manual);
        notification.show();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        csv.saveState(out);
        out.putString("attendance_class", selectedClass);
        out.putString("attendance_session", selectedSession);
        super.onSaveInstanceState(out);
    }
}
