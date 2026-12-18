package com.example.qrattendanceapp.management;

import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ScrollView;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.qrattendanceapp.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

public abstract class ManagementActivity extends AppCompatActivity {
    protected AlertDialog activeDialog;

    protected void setupScreen(@LayoutRes int layout) {
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(layout);
        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        findViewById(R.id.btn_back).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        findViewById(R.id.btn_menu).setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(this, v);
            menu.inflate(R.menu.menu_management);
            menu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() != R.id.action_refresh) return false;
                reload();
                return true;
            });
            menu.show();
        });
    }

    protected abstract void reload();

    protected void watch(EditText input, Runnable changed) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { changed.run(); }
            @Override public void afterTextChanged(Editable text) { }
        });
    }

    protected void listStatus(boolean loading, boolean empty, boolean filtered, boolean failed,
                              int emptyTitle, int emptyDescription) {
        findViewById(R.id.progress_loading).setVisibility(loading && empty ? View.VISIBLE : View.GONE);
        View state = findViewById(R.id.empty_state);
        state.setVisibility(!loading && empty ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.tv_empty)).setText(failed ? R.string.management_load_failed
                : filtered ? R.string.management_no_matches : emptyTitle);
        ((TextView) findViewById(R.id.tv_empty_description)).setText(failed ? R.string.management_tap_retry
                : filtered ? R.string.management_try_search : emptyDescription);
        state.setOnClickListener(failed ? v -> reload() : null);
    }

    protected String input(View form, int id) {
        Editable value = ((EditText) form.findViewById(id)).getText();
        return value == null ? "" : value.toString();
    }

    protected <T> void database(ManagementData.Work<T> work, ManagementData.Result<T> result) {
        ManagementData.run(getApplicationContext(), work, new ManagementData.Result<T>() {
            @Override public void onSuccess(T value) {
                if (!isFinishing() && !isDestroyed()) result.onSuccess(value);
            }
            @Override public void onError(Exception error) {
                if (!isFinishing() && !isDestroyed()) result.onError(error);
            }
        });
    }

    protected int errorMessage(Exception error) {
        if (error instanceof ManagementData.Failure) return ((ManagementData.Failure) error).message;
        Log.e("Management", "Database operation failed", error);
        return R.string.management_database_error;
    }

    protected void message(int resource) {
        Snackbar notification = Snackbar.make(findViewById(R.id.main), resource, Snackbar.LENGTH_LONG);
        View anchor = findViewById(R.id.btn_add_class);
        if (anchor == null) anchor = findViewById(R.id.btn_add_student);
        if (anchor != null) notification.setAnchorView(anchor);
        notification.show();
    }

    protected AlertDialog editor(View form) {
        View focused = getCurrentFocus();
        if (focused != null) {
            InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (keyboard != null) keyboard.hideSoftInputFromWindow(focused.getWindowToken(), 0);
        }
        ScrollView scrolling = new ScrollView(this);
        scrolling.addView(form);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this).setView(scrolling).create();
        dialog.setCanceledOnTouchOutside(false);
        activeDialog = dialog;
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        return dialog;
    }

    @Override protected void onDestroy() {
        if (activeDialog != null) activeDialog.dismiss();
        super.onDestroy();
    }
}
