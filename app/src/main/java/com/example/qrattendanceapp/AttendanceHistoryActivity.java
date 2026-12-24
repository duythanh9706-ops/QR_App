package com.example.qrattendanceapp;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.example.qrattendanceapp.adapter.AttendanceAdapter;
import com.example.qrattendanceapp.attendance.AttendanceData;
import com.example.qrattendanceapp.attendance.AttendanceReport;
import com.example.qrattendanceapp.attendance.AttendanceScreen;
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.management.ManagementText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

public class AttendanceHistoryActivity extends AttendanceScreen {
    private AttendanceAdapter adapter;
    private EditText search;
    private Bundle draft;
    private View form;
    private String formStudent;
    private boolean formLocked;

    @Override protected boolean allowAllSessions() { return false; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        initialize(R.layout.activity_attendance_history, state);
        adapter = new AttendanceAdapter(row -> {
            AttendanceReport current = currentReport();
            AttendanceReport.Row latest = current == null ? null : current.findStudent(row.studentCode);
            if (!loading && !writing && latest != null) openEditor(latest, true, null);
        });
        ((RecyclerView) findViewById(R.id.rv_attendance)).setAdapter(adapter);
        search = findViewById(R.id.et_search_attendance);
        if (state != null) search.setText(state.getString("history_query", ""));
        watch(search, this::render);
        findViewById(R.id.btn_add_attendance).setOnClickListener(v -> openEditor(null, false, null));
        findViewById(R.id.empty_state).setOnClickListener(v -> { if (failed) reload(); });
        if (state != null && state.getBoolean("history_editor") && !state.getBoolean("history_writing")) draft = state;
    }

    @Override protected void dataLoaded() {
        if (draft == null) return;
        Bundle restored = draft;
        draft = null;
        AttendanceReport report = currentReport();
        if (report != null && report.sessionCode.equals(restored.getString("history_editor_session"))) {
            String code = restored.getString("history_form_student");
            AttendanceReport.Row row = report.findStudent(code);
            if (row != null || !restored.getBoolean("history_form_locked")) {
                openEditor(row, restored.getBoolean("history_form_locked"), restored);
            }
        }
    }

    @Override protected void render() {
        if (adapter == null) return;
        progress();
        AttendanceReport report = currentReport();
        NumberFormat numbers = NumberFormat.getIntegerInstance();
        ((TextView) findViewById(R.id.tv_present_count)).setText(report == null ? getString(R.string.ui_) : numbers.format(report.present));
        ((TextView) findViewById(R.id.tv_absent_count)).setText(report == null ? getString(R.string.ui_) : numbers.format(report.absent));
        ((TextView) findViewById(R.id.tv_total_count)).setText(report == null ? getString(R.string.ui_)
                : getString(R.string.management_students_count, report.rows.size()));
        List<AttendanceReport.Row> visible = new ArrayList<>();
        if (report != null) for (AttendanceReport.Row row : report.rows) {
            if (row.matches(search.getText().toString())) visible.add(row);
        }
        adapter.submitList(visible);
        findViewById(R.id.rv_attendance).setVisibility(visible.isEmpty() ? View.GONE : View.VISIBLE);
        findViewById(R.id.empty_state).setVisibility(!loading && visible.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.tv_empty)).setText(report != null && !report.rows.isEmpty()
                ? R.string.management_no_matches : emptyMessage());
        ((TextView) findViewById(R.id.tv_empty_description)).setText(failed ? R.string.management_tap_retry
                : report != null && !report.rows.isEmpty() ? R.string.management_try_search : R.string.attendance_empty_help);
        findViewById(R.id.btn_add_attendance).setEnabled(!loading && !writing && report != null && !report.rows.isEmpty());
    }

    private void openEditor(AttendanceReport.Row initial, boolean locked, Bundle restored) {
        final AttendanceReport report = currentReport();
        if (loading || writing || report == null || report.rows.isEmpty()) return;
        final String classCode = selectedClass;
        form = getLayoutInflater().inflate(R.layout.dialog_manual_attendance, null);
        final View editorForm = form;
        formStudent = initial == null ? null : initial.studentCode;
        formLocked = locked;
        TextInputLayout studentBox = form.findViewById(R.id.til_student);
        AutoCompleteTextView studentInput = form.findViewById(R.id.et_student);
        RadioGroup status = form.findViewById(R.id.rg_attendance_status);
        ((TextView) form.findViewById(R.id.tv_manual_context)).setText(getString(R.string.attendance_manual_context,
                sessionLabel(report)));
        studentInput.setKeyListener(null);
        List<String> labels = new ArrayList<>();
        for (AttendanceReport.Row row : report.rows) labels.add(studentLabel(row));
        studentInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, labels));
        if (initial != null) {
            studentInput.setText(studentLabel(initial), false);
            status.check(initial.present ? R.id.radio_present : R.id.radio_absent);
        }
        if (locked) studentBox.setEnabled(false);
        studentInput.setOnItemClickListener((parent, view, position, id) -> {
            AttendanceReport.Row selected = report.rows.get(position);
            formStudent = selected.studentCode;
            studentBox.setError(null);
            status.check(selected.recordId == 0 || selected.present ? R.id.radio_present : R.id.radio_absent);
        });
        if (restored != null) status.check(restored.getBoolean("history_form_present") ? R.id.radio_present : R.id.radio_absent);
        AlertDialog dialog = editor(form);
        editorForm.findViewById(R.id.btn_cancel).setOnClickListener(v -> dialog.dismiss());
        editorForm.findViewById(R.id.btn_save_attendance).setOnClickListener(v -> {
            if (writing) return;
            AttendanceReport.Row expected = report.findStudent(formStudent);
            if (expected == null) {
                studentBox.setError(getString(R.string.attendance_choose_student));
                return;
            }
            final String value = status.getCheckedRadioButtonId() == R.id.radio_present
                    ? AttendanceReport.PRESENT : AttendanceReport.ABSENT;
            writing = true;
            editorBusy(editorForm, dialog, true, locked);
            database(db -> { AttendanceData.saveStatus(db, classCode, report.sessionCode, expected, value); return null; },
                    new ManagementData.Result<Void>() {
                        @Override public void onSuccess(Void unused) {
                            writing = false;
                            dialog.dismiss();
                            reload();
                            message(R.string.attendance_saved);
                        }
                        @Override public void onError(Exception error) {
                            writing = false;
                            int resource = errorMessage(error);
                            editorBusy(editorForm, dialog, false, locked);
                            if (resource == R.string.attendance_changed || resource == R.string.attendance_selection_missing) {
                                dialog.dismiss();
                                reload();
                                message(resource);
                            } else ((TextView) editorForm.findViewById(R.id.tv_manual_error)).setText(resource);
                        }
                    });
        });
    }

    private String studentLabel(AttendanceReport.Row row) {
        return getString(R.string.attendance_class_label, row.studentCode, row.studentName);
    }

    private void editorBusy(View editorForm, AlertDialog dialog, boolean busy, boolean locked) {
        editorForm.findViewById(R.id.til_student).setEnabled(!busy && !locked);
        editorForm.findViewById(R.id.radio_present).setEnabled(!busy);
        editorForm.findViewById(R.id.radio_absent).setEnabled(!busy);
        editorForm.findViewById(R.id.btn_save_attendance).setEnabled(!busy);
        editorForm.findViewById(R.id.btn_cancel).setEnabled(!busy);
        ((TextView) editorForm.findViewById(R.id.tv_manual_error)).setText("");
        dialog.setCancelable(!busy);
        choicesEnabled();
        render();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("history_query", search.getText().toString());
        out.putBoolean("history_writing", writing);
        if (form != null && activeDialog != null && activeDialog.isShowing()) {
            out.putBoolean("history_editor", true);
            out.putString("history_editor_session", selectedSession);
            out.putString("history_form_student", formStudent);
            out.putBoolean("history_form_locked", formLocked);
            out.putBoolean("history_form_present", ((RadioGroup) form.findViewById(R.id.rg_attendance_status))
                    .getCheckedRadioButtonId() == R.id.radio_present);
        }
        super.onSaveInstanceState(out);
    }
}
