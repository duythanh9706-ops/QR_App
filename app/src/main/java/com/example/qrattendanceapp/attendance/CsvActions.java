package com.example.qrattendanceapp.attendance;

import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.FileProvider;

import com.example.qrattendanceapp.R;
import com.example.qrattendanceapp.management.ManagementData;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Handles export without storage permissions, using the document picker or a read-only URI. */
final class CsvActions {
    private final AttendanceScreen screen;
    private final ActivityResultLauncher<String> saveLauncher;
    private File pending;
    private boolean busy;

    CsvActions(AttendanceScreen screen) {
        this.screen = screen;
        saveLauncher = screen.registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), this::saveResult);
    }

    void bind(Bundle state) {
        if (state != null) {
            String path = state.getString("csv_pending_file");
            if (path != null) {
                File restored = new File(path);
                if (restored.isFile() && restored.getAbsolutePath().startsWith(root().getAbsolutePath() + File.separator)) pending = restored;
            }
        }
        button().setOnClickListener(v -> showMenu(v, false));
        screen.findViewById(R.id.btn_menu).setOnClickListener(v -> showMenu(v, true));
        update();
    }

    void saveState(Bundle state) {
        if (pending != null) state.putString("csv_pending_file", pending.getAbsolutePath());
    }

    void update() { button().setEnabled(ready()); }

    private View button() {
        return screen.findViewById(screen.allowAllSessions() ? R.id.btn_export_stats : R.id.btn_export_csv);
    }

    private List<AttendanceReport> selection() {
        AttendanceReport selected = screen.currentReport();
        if (selected != null) return Collections.singletonList(selected);
        if (screen.allowAllSessions() && screen.snapshot != null) return screen.snapshot.reports;
        return Collections.emptyList();
    }

    private boolean ready() {
        List<AttendanceReport> reports = selection();
        return !busy && pending == null && !screen.loading && !screen.failed && !screen.writing
                && !reports.isEmpty() && (screen.allowAllSessions() || !reports.get(0).rows.isEmpty());
    }

    private void showMenu(View anchor, boolean overflow) {
        PopupMenu menu = new PopupMenu(screen, anchor);
        if (overflow) menu.inflate(R.menu.menu_management);
        menu.getMenu().add(0, R.id.action_export_csv, 1, R.string.csv_save).setEnabled(ready());
        menu.getMenu().add(0, R.id.action_share, 2, R.string.csv_share).setEnabled(ready());
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_refresh) { screen.reload(); return true; }
            if (item.getItemId() == R.id.action_export_csv) { start(false); return true; }
            if (item.getItemId() == R.id.action_share) { start(true); return true; }
            return false;
        });
        menu.show();
    }

    private File root() { return new File(screen.getCacheDir(), "csv_exports"); }

    private void start(boolean share) {
        if (!ready()) { screen.message(R.string.csv_no_data); return; }
        List<AttendanceReport> reports = selection();
        boolean stats = screen.allowAllSessions();
        String scope = screen.currentReport() == null ? reports.get(0).classCode + "_tat_ca" : reports.get(0).sessionCode;
        String filename = (stats ? "thong_ke_" : "diem_danh_") + CsvExporter.safeName(scope) + ".csv";
        busy = true;
        update();
        ManagementData.backgroundExecutor().execute(() -> {
            File folder = new File(root(), UUID.randomUUID().toString());
            File file = new File(folder, filename);
            try {
                if (!folder.mkdirs()) throw new IOException("Cannot create export directory");
                try (OutputStream output = new FileOutputStream(file)) {
                    if (stats) CsvExporter.writeStatistics(output, reports);
                    else CsvExporter.writeHistory(output, reports.get(0));
                }
                screen.runOnUiThread(() -> present(file, share));
            } catch (Exception error) {
                remove(file);
                screen.runOnUiThread(this::failure);
            }
        });
    }

    private void present(File file, boolean share) {
        busy = false;
        if (screen.isFinishing() || screen.isDestroyed()) { remove(file); return; }
        try {
            if (share) {
                Uri uri = FileProvider.getUriForFile(screen, screen.getPackageName() + ".csvprovider", file);
                Intent send = new Intent(Intent.ACTION_SEND).setType("text/csv")
                        .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                send.setClipData(ClipData.newRawUri(file.getName(), uri));
                screen.startActivity(Intent.createChooser(send, screen.getString(R.string.csv_share_title)));
            } else {
                pending = file;
                saveLauncher.launch(file.getName());
            }
            update();
        } catch (RuntimeException error) {
            pending = null;
            remove(file);
            failure();
        }
    }

    private void saveResult(Uri uri) {
        File source = pending;
        pending = null;
        if (uri == null) { if (source != null) remove(source); update(); return; }
        if (source == null || !source.isFile()) { failure(); return; }
        busy = true;
        update();
        ManagementData.backgroundExecutor().execute(() -> {
            boolean saved = false;
            try (FileInputStream input = new FileInputStream(source);
                 OutputStream output = screen.getContentResolver().openOutputStream(uri, "w")) {
                if (output == null) throw new IOException("Cannot open destination");
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                output.flush();
                saved = true;
            } catch (Exception ignored) { saved = false; }
            finally { remove(source); }
            final boolean result = saved;
            screen.runOnUiThread(() -> {
                busy = false;
                if (!screen.isFinishing() && !screen.isDestroyed()) {
                    update();
                    screen.message(result ? R.string.csv_saved : R.string.csv_failed);
                }
            });
        });
    }

    private void failure() {
        busy = false;
        if (!screen.isFinishing() && !screen.isDestroyed()) { update(); screen.message(R.string.csv_failed); }
    }

    private static void remove(File file) { file.delete(); File folder = file.getParentFile(); if (folder != null) folder.delete(); }
}
