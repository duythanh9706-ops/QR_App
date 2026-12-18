package com.example.qrattendanceapp.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.qrattendanceapp.MainActivity;
import com.example.qrattendanceapp.R;
import com.example.qrattendanceapp.auth.LoginSession;
import com.example.qrattendanceapp.auth.PasswordHasher;
import com.example.qrattendanceapp.management.ManagementData;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        findViewById(R.id.btn_login).setOnClickListener(v -> login());
        findViewById(R.id.btn_register).setOnClickListener(v -> showRegisterDialog());
        restoreRememberedLogin();
    }

    private boolean validateLoginForm() {
        EditText username = findViewById(R.id.et_username);
        EditText password = findViewById(R.id.et_password);
        TextInputLayout usernameField = findViewById(R.id.til_username);
        TextInputLayout passwordField = findViewById(R.id.til_password);

        findViewById(R.id.tv_login_error).setVisibility(View.GONE);

        boolean usernameEmpty = username.getText().toString().trim().isEmpty();
        boolean passwordEmpty = password.getText().toString().trim().isEmpty();

        usernameField.setError(usernameEmpty ? "Nhập tài khoản" : null);
        passwordField.setError(passwordEmpty ? "Nhập mật khẩu" : null);

        return !usernameEmpty && !passwordEmpty;
    }

    private void showRegisterDialog() {
        if (!validateLoginForm()) {
            return;
        }

        EditText usernameInput = findViewById(R.id.et_username);
        EditText passwordInput = findViewById(R.id.et_password);
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        EditText confirmation = new EditText(this);
        confirmation.setHint("Nhập lại mật khẩu");
        confirmation.setSingleLine(true);
        confirmation.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.ui_dang_ky)
                .setView(confirmation)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.ui_dang_ky, null)
                .show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (!password.equals(confirmation.getText().toString())) {
                confirmation.setError("Mật khẩu nhập lại chưa khớp");
                return;
            }

            dialog.dismiss();
            saveAccount(username, password);
        });
    }

    private void saveAccount(String username, String password) {
        View registerButton = findViewById(R.id.btn_register);
        registerButton.setEnabled(false);

        ManagementData.run(this, db -> {
            byte[] salt = PasswordHasher.createSalt();
            byte[] hash = PasswordHasher.hash(password, salt);
            return db.registerUser(username, hash, salt);
        }, new ManagementData.Result<Long>() {
            @Override
            public void onSuccess(Long userId) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                registerButton.setEnabled(true);
                String message = userId == -1
                        ? "Tài khoản này đã tồn tại"
                        : "Đăng ký thành công";
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                registerButton.setEnabled(true);
                Toast.makeText(LoginActivity.this, "Không lưu được tài khoản",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void login() {
        if (!validateLoginForm()) {
            return;
        }

        EditText usernameInput = findViewById(R.id.et_username);
        EditText passwordInput = findViewById(R.id.et_password);
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        View loginButton = findViewById(R.id.btn_login);
        loginButton.setEnabled(false);

        ManagementData.run(this, db -> db.authenticateUser(username, password),
                new ManagementData.Result<Long>() {
                    @Override
                    public void onSuccess(Long userId) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        loginButton.setEnabled(true);
                        if (userId == -1) {
                            findViewById(R.id.tv_login_error).setVisibility(View.VISIBLE);
                            return;
                        }

                        CheckBox rememberMe = findViewById(R.id.cb_remember_me);
                        if (rememberMe.isChecked()) {
                            LoginSession.remember(LoginActivity.this, userId);
                        } else {
                            LoginSession.clear(LoginActivity.this);
                        }
                        openDashboard();
                    }

                    @Override
                    public void onError(Exception error) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        loginButton.setEnabled(true);
                        Toast.makeText(LoginActivity.this, "Không thể đăng nhập lúc này",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void restoreRememberedLogin() {
        long userId = LoginSession.getRememberedUserId(this);
        if (userId == -1) {
            return;
        }

        ManagementData.run(this, db -> db.userExists(userId),
                new ManagementData.Result<Boolean>() {
                    @Override
                    public void onSuccess(Boolean exists) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (exists) {
                            openDashboard();
                        } else {
                            LoginSession.clear(LoginActivity.this);
                        }
                    }

                    @Override
                    public void onError(Exception error) {
                        // Giữ form để người dùng có thể đăng nhập thủ công.
                    }
                });
    }

    private void openDashboard() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}