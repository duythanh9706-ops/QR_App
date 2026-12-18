package com.example.qrattendanceapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;

import com.example.qrattendanceapp.adapter.ClassAdapter;
import com.example.qrattendanceapp.management.ManagementActivity;
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.management.ManagementText;
import com.example.qrattendanceapp.model.ClassModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class ClassListActivity extends ManagementActivity implements ClassAdapter.Listener {
    private final List<ManagementData.ClassRow> allClasses = new ArrayList<>();
    private ClassAdapter adapter;
    private EditText search;
    private boolean loading, writing, loadFailed;
    private int loadVersion, renderVersion;
    private View editorForm;
    private ClassModel editingItem;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setupScreen(R.layout.activity_class_list);
        search = findViewById(R.id.et_search_class);
        adapter = new ClassAdapter(this);
        ((RecyclerView) findViewById(R.id.rv_classes)).setAdapter(adapter);
        if (state != null) search.setText(state.getString("class_query", ""));
        watch(search, this::render);
        findViewById(R.id.btn_add_class).setOnClickListener(v -> {
            if (!writing) openEditor(null, null);
        });
        if (state != null && state.getBoolean("class_editor") && !state.getBoolean("class_writing")) {
            String originalCode = state.getString("class_original_code");
            ClassModel original = originalCode == null ? null : new ClassModel(originalCode,
                    state.getString("class_form_name", ""), state.getString("class_form_semester", ""));
            openEditor(original, state);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        reload();
    }

    @Override protected void reload() {
        int version = ++loadVersion;
        loading = true;
        loadFailed = false;
        status();
        database(ManagementData::loadClasses, new ManagementData.Result<ManagementData.ClassSnapshot>() {
            @Override public void onSuccess(ManagementData.ClassSnapshot value) {
                if (version != loadVersion) return;
                allClasses.clear();
                allClasses.addAll(value.rows);
                loading = false;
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
        List<ManagementData.ClassRow> visible = new ArrayList<>();
        for (ManagementData.ClassRow row : allClasses) {
            if (ManagementText.matches(row.value, query)) visible.add(row);
        }
        adapter.submitList(visible, () -> {
            if (isDestroyed() || version != renderVersion) return;
            ((TextView) findViewById(R.id.tv_class_count)).setText(getString(
                    ManagementText.clean(query).isEmpty() ? R.string.management_classes_count
                            : R.string.management_classes_filtered, visible.size(), allClasses.size()));
            status();
        });
    }

    private void status() {
        boolean empty = adapter.getItemCount() == 0;
        findViewById(R.id.rv_classes).setVisibility(empty ? View.GONE : View.VISIBLE);
        listStatus(loading, empty, !ManagementText.clean(search.getText().toString()).isEmpty(), loadFailed,
                R.string.ui_chua_co_lop_hoc, R.string.ui_them_lop_dau_tien_de_bat_dau_quan_ly_sinh_vien);
    }

    @Override public void onClassClicked(ClassModel classroom) {
        if (writing) return;
        startActivity(new Intent(this, StudentListActivity.class)
                .putExtra(StudentListActivity.EXTRA_CLASS_CODE, classroom.getClassCode()));
    }

    @Override public void onClassMenu(View anchor, ClassModel classroom) {
        if (writing) return;
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.inflate(R.menu.menu_class_actions);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_edit_class) {
                openEditor(classroom, null);
                return true;
            }
            if (item.getItemId() == R.id.action_delete_class) {
                confirmDelete(classroom);
                return true;
            }
            return false;
        });
        menu.show();
    }

    private void openEditor(@Nullable ClassModel original, @Nullable Bundle restored) {
        editingItem = original;
        View form = getLayoutInflater().inflate(R.layout.dialog_class, null);
        editorForm = form;
        TextInputLayout codeBox = form.findViewById(R.id.til_class_code);
        TextInputLayout nameBox = form.findViewById(R.id.til_class_name);
        TextInputLayout semesterBox = form.findViewById(R.id.til_semester);
        EditText code = form.findViewById(R.id.et_class_code);
        EditText name = form.findViewById(R.id.et_class_name);
        EditText semester = form.findViewById(R.id.et_semester);
        if (original != null) {
            code.setText(original.getClassCode());
            name.setText(original.getClassName());
            semester.setText(original.getSemester());
            codeBox.setEnabled(false);
            codeBox.setHelperText(getString(R.string.management_code_locked));
        }
        if (restored != null) {
            code.setText(restored.getString("class_form_code", ""));
            name.setText(restored.getString("class_form_name", ""));
            semester.setText(restored.getString("class_form_semester", ""));
        }
        AlertDialog dialog = editor(form);
        form.findViewById(R.id.btn_cancel).setOnClickListener(v -> dialog.dismiss());
        form.findViewById(R.id.btn_save_class).setOnClickListener(v -> {
            if (writing) return;
            codeBox.setError(null);
            nameBox.setError(null);
            String classCode = original == null ? ManagementText.code(input(form, R.id.et_class_code))
                    : original.getClassCode();
            String className = ManagementText.clean(input(form, R.id.et_class_name));
            if (classCode.isEmpty()) {
                codeBox.setError(getString(R.string.management_required_class_code));
                code.requestFocus();
                return;
            }
            if (className.isEmpty()) {
                nameBox.setError(getString(R.string.management_required_class_name));
                name.requestFocus();
                return;
            }
            ClassModel value = new ClassModel(classCode, className,
                    ManagementText.clean(input(form, R.id.et_semester)));
            writing = true;
            editorBusy(form, dialog, true, original != null);
            database(db -> { ManagementData.saveClass(db, value, original != null); return null; },
                    new ManagementData.Result<Void>() {
                        @Override public void onSuccess(Void unused) {
                            writing = false;
                            findViewById(R.id.btn_add_class).setEnabled(true);
                            dialog.dismiss();
                            reload();
                            message(R.string.management_class_saved);
                        }
                        @Override public void onError(Exception error) {
                            writing = false;
                            editorBusy(form, dialog, false, original != null);
                            int resource = errorMessage(error);
                            if (resource == R.string.management_duplicate_class) codeBox.setError(getString(resource));
                            else nameBox.setError(getString(resource));
                        }
                    });
        });
    }

    private void editorBusy(View form, AlertDialog dialog, boolean busy, boolean editing) {
        form.findViewById(R.id.til_class_code).setEnabled(!busy && !editing);
        form.findViewById(R.id.til_class_name).setEnabled(!busy);
        form.findViewById(R.id.til_semester).setEnabled(!busy);
        form.findViewById(R.id.btn_save_class).setEnabled(!busy);
        form.findViewById(R.id.btn_cancel).setEnabled(!busy);
        findViewById(R.id.btn_add_class).setEnabled(!busy);
        dialog.setCancelable(!busy);
    }

    private void confirmDelete(ClassModel classroom) {
        editorForm = null;
        activeDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.management_delete_class_title)
                .setMessage(getString(R.string.management_delete_class_message,
                        classroom.getClassName(), classroom.getClassCode()))
                .setNegativeButton(R.string.ui_huy, null)
                .setPositiveButton(R.string.management_delete, (dialog, which) -> {
                    if (writing) return;
                    writing = true;
                    findViewById(R.id.btn_add_class).setEnabled(false);
                    database(db -> db.deleteClass(classroom.getClassCode()), new ManagementData.Result<Boolean>() {
                        @Override public void onSuccess(Boolean removed) {
                            writing = false;
                            findViewById(R.id.btn_add_class).setEnabled(true);
                            reload();
                            message(removed ? R.string.management_class_deleted : R.string.management_class_missing);
                        }
                        @Override public void onError(Exception error) {
                            writing = false;
                            findViewById(R.id.btn_add_class).setEnabled(true);
                            message(errorMessage(error));
                        }
                    });
                }).show();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("class_query", search.getText().toString());
        state.putBoolean("class_writing", writing);
        if (editorForm != null && activeDialog != null && activeDialog.isShowing()) {
            state.putBoolean("class_editor", true);
            state.putString("class_original_code", editingItem == null ? null : editingItem.getClassCode());
            state.putString("class_form_code", input(editorForm, R.id.et_class_code));
            state.putString("class_form_name", input(editorForm, R.id.et_class_name));
            state.putString("class_form_semester", input(editorForm, R.id.et_semester));
        }
        super.onSaveInstanceState(state);
    }
}
