package com.example.qrattendanceapp;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;

import com.example.qrattendanceapp.adapter.StudentAdapter;
import com.example.qrattendanceapp.management.ManagementActivity;
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.management.ManagementText;
import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Student;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class StudentListActivity extends ManagementActivity implements StudentAdapter.Listener {
    public static final String EXTRA_CLASS_CODE = "com.example.qrattendanceapp.extra.CLASS_CODE";
    private final List<Student> allStudents = new ArrayList<>();
    private String classCode;
    private ClassModel classroom;
    private StudentAdapter adapter;
    private EditText search;
    private boolean loading, writing, loadFailed;
    private int loadVersion, renderVersion;
    private View editorForm;
    private Student editingItem;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setupScreen(R.layout.activity_student_list);
        classCode = getIntent().getStringExtra(EXTRA_CLASS_CODE);
        search = findViewById(R.id.et_search_student);
        adapter = new StudentAdapter(this);
        ((RecyclerView) findViewById(R.id.rv_students)).setAdapter(adapter);
        findViewById(R.id.btn_add_student).setEnabled(false);
        if (state != null) search.setText(state.getString("student_query", ""));
        watch(search, this::render);
        findViewById(R.id.btn_add_student).setOnClickListener(v -> {
            if (!writing && classroom != null) openEditor(null, null);
        });
        if (ManagementText.clean(classCode).isEmpty()) {
            missingClass();
            return;
        }
        ((TextView) findViewById(R.id.tv_class_code)).setText(classCode);
        ((TextView) findViewById(R.id.tv_class_name)).setText(R.string.management_loading);
        if (state != null && state.getBoolean("student_editor") && !state.getBoolean("student_writing")) {
            String originalCode = state.getString("student_original_code");
            Student original = originalCode == null ? null : new Student(originalCode,
                    state.getString("student_form_name", ""), classCode);
            openEditor(original, state);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (!isFinishing()) reload();
    }

    private void missingClass() {
        Toast.makeText(this, R.string.management_class_missing, Toast.LENGTH_LONG).show();
        finish();
    }

    @Override protected void reload() {
        if (classCode == null || isFinishing()) return;
        int version = ++loadVersion;
        loading = true;
        loadFailed = false;
        status();
        database(db -> ManagementData.loadStudents(db, classCode),
                new ManagementData.Result<ManagementData.StudentSnapshot>() {
                    @Override public void onSuccess(ManagementData.StudentSnapshot value) {
                        if (version != loadVersion) return;
                        loading = false;
                        if (value.classroom == null) { missingClass(); return; }
                        classroom = value.classroom;
                        allStudents.clear();
                        allStudents.addAll(value.students);
                        ((TextView) findViewById(R.id.tv_class_code)).setText(classroom.getClassCode());
                        ((TextView) findViewById(R.id.tv_class_name)).setText(classroom.getClassName());
                        findViewById(R.id.btn_add_student).setEnabled(!writing);
                        render();
                    }
                    @Override public void onError(Exception error) {
                        if (version != loadVersion) return;
                        loading = false;
                        loadFailed = true;
                        status();
                        message(errorMessage(error));
                    }
                });
    }

    private void render() {
        int version = ++renderVersion;
        String query = search.getText().toString();
        List<Student> visible = new ArrayList<>();
        for (Student item : allStudents) {
            if (ManagementText.matches(item, query)) visible.add(item);
        }
        adapter.submitList(visible, () -> {
            if (isDestroyed() || version != renderVersion) return;
            ((TextView) findViewById(R.id.tv_student_count)).setText(getString(
                    ManagementText.clean(query).isEmpty() ? R.string.management_students_count
                            : R.string.management_students_filtered, visible.size(), allStudents.size()));
            status();
        });
    }

    private void status() {
        boolean empty = adapter.getItemCount() == 0;
        findViewById(R.id.rv_students).setVisibility(empty ? View.GONE : View.VISIBLE);
        listStatus(loading, empty, !ManagementText.clean(search.getText().toString()).isEmpty(), loadFailed,
                R.string.ui_lop_chua_co_sinh_vien, R.string.ui_them_sinh_vien_bang_ma_so_va_ho_ten);
    }

    @Override public void onStudentClicked(Student student) {
        if (!writing) openEditor(student, null);
    }

    @Override public void onStudentMenu(View anchor, Student student) {
        if (writing) return;
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.inflate(R.menu.menu_student_actions);
        // QR creation belongs to the QR module and is not exposed until it is wired.
        menu.getMenu().findItem(R.id.action_student_qr).setVisible(false);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_edit_student) {
                openEditor(student, null);
                return true;
            }
            if (item.getItemId() == R.id.action_delete_student) {
                confirmDelete(student);
                return true;
            }
            return false;
        });
        menu.show();
    }

    private void openEditor(@Nullable Student original, @Nullable Bundle restored) {
        editingItem = original;
        View form = getLayoutInflater().inflate(R.layout.dialog_student, null);
        editorForm = form;
        TextInputLayout codeBox = form.findViewById(R.id.til_student_code);
        TextInputLayout nameBox = form.findViewById(R.id.til_student_name);
        EditText code = form.findViewById(R.id.et_student_code);
        EditText name = form.findViewById(R.id.et_student_name);
        if (original != null) {
            code.setText(original.getStudentCode());
            name.setText(original.getFullName());
            codeBox.setEnabled(false);
            codeBox.setHelperText(getString(R.string.management_code_locked));
        }
        if (restored != null) {
            code.setText(restored.getString("student_form_code", ""));
            name.setText(restored.getString("student_form_name", ""));
        }
        AlertDialog dialog = editor(form);
        form.findViewById(R.id.btn_cancel).setOnClickListener(v -> dialog.dismiss());
        form.findViewById(R.id.btn_save_student).setOnClickListener(v -> {
            if (writing) return;
            codeBox.setError(null);
            nameBox.setError(null);
            String studentCode = original == null ? ManagementText.code(input(form, R.id.et_student_code))
                    : original.getStudentCode();
            String fullName = ManagementText.clean(input(form, R.id.et_student_name));
            if (studentCode.isEmpty()) {
                codeBox.setError(getString(R.string.management_required_student_code));
                code.requestFocus();
                return;
            }
            if (fullName.isEmpty()) {
                nameBox.setError(getString(R.string.management_required_student_name));
                name.requestFocus();
                return;
            }
            Student value = new Student(studentCode, fullName, classCode);
            writing = true;
            editorBusy(form, dialog, true, original != null);
            database(db -> { ManagementData.saveStudent(db, value, original != null); return null; },
                    new ManagementData.Result<Void>() {
                        @Override public void onSuccess(Void unused) {
                            writing = false;
                            findViewById(R.id.btn_add_student).setEnabled(classroom != null);
                            dialog.dismiss();
                            reload();
                            message(R.string.management_student_saved);
                        }
                        @Override public void onError(Exception error) {
                            writing = false;
                            editorBusy(form, dialog, false, original != null);
                            int resource = errorMessage(error);
                            if (resource == R.string.management_duplicate_student) codeBox.setError(getString(resource));
                            else nameBox.setError(getString(resource));
                        }
                    });
        });
    }

    private void editorBusy(View form, AlertDialog dialog, boolean busy, boolean editing) {
        form.findViewById(R.id.til_student_code).setEnabled(!busy && !editing);
        form.findViewById(R.id.til_student_name).setEnabled(!busy);
        form.findViewById(R.id.btn_save_student).setEnabled(!busy);
        form.findViewById(R.id.btn_cancel).setEnabled(!busy);
        findViewById(R.id.btn_add_student).setEnabled(!busy && classroom != null);
        dialog.setCancelable(!busy);
    }

    private void confirmDelete(Student student) {
        editorForm = null;
        activeDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.management_delete_student_title)
                .setMessage(getString(R.string.management_delete_student_message,
                        student.getFullName(), student.getStudentCode()))
                .setNegativeButton(R.string.ui_huy, null)
                .setPositiveButton(R.string.management_delete, (dialog, which) -> {
                    if (writing) return;
                    writing = true;
                    findViewById(R.id.btn_add_student).setEnabled(false);
                    database(db -> db.deleteStudent(student.getStudentCode()), new ManagementData.Result<Boolean>() {
                        @Override public void onSuccess(Boolean removed) {
                            writing = false;
                            findViewById(R.id.btn_add_student).setEnabled(classroom != null);
                            reload();
                            message(removed ? R.string.management_student_deleted : R.string.management_student_missing);
                        }
                        @Override public void onError(Exception error) {
                            writing = false;
                            findViewById(R.id.btn_add_student).setEnabled(classroom != null);
                            message(errorMessage(error));
                        }
                    });
                }).show();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("student_query", search.getText().toString());
        state.putBoolean("student_writing", writing);
        if (editorForm != null && activeDialog != null && activeDialog.isShowing()) {
            state.putBoolean("student_editor", true);
            state.putString("student_original_code", editingItem == null ? null : editingItem.getStudentCode());
            state.putString("student_form_code", input(editorForm, R.id.et_student_code));
            state.putString("student_form_name", input(editorForm, R.id.et_student_name));
        }
        super.onSaveInstanceState(state);
    }
}
