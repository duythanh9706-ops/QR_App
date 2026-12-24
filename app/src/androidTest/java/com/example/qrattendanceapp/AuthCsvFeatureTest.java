package com.example.qrattendanceapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.qrattendanceapp.attendance.AttendanceReport;
import com.example.qrattendanceapp.attendance.CsvExporter;
import com.example.qrattendanceapp.auth.LoginSession;
import com.example.qrattendanceapp.auth.PasswordHasher;
import com.example.qrattendanceapp.database.DatabaseHelper;
import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Session;
import com.example.qrattendanceapp.model.Student;

import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Collections;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AuthCsvFeatureTest {
    private Context context;

    @Before public void setup() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Assume.assumeTrue("Only run against isolated .task8qa app", context.getPackageName().endsWith(".task8qa"));
        context.deleteDatabase("qr_attendance.db");
        LoginSession.clear(context);
    }

    @After public void cleanup() {
        if (context != null && context.getPackageName().endsWith(".task8qa")) {
            LoginSession.clear(context);
            context.deleteDatabase("qr_attendance.db");
        }
    }

    @Test public void registersAuthenticatesRejectsDuplicateAndPersistsSession() {
        try (DatabaseHelper db = new DatabaseHelper(context)) {
            byte[] salt = PasswordHasher.createSalt();
            byte[] hash = PasswordHasher.hash("test password", salt);
            long user = db.registerUser("lecturer", hash, salt);
            assertTrue(user > 0);
            assertEquals(-1, db.registerUser("lecturer", hash, salt));
            assertEquals(-1, db.authenticateUser("lecturer", "wrong"));
            assertEquals(user, db.authenticateUser("lecturer", "test password"));
            LoginSession.remember(context, user);
            assertEquals(user, LoginSession.getRememberedUserId(context));
            assertTrue(db.userExists(user));
            LoginSession.clear(context);
            assertEquals(-1, LoginSession.getRememberedUserId(context));
        }
    }

    @Test public void upgradesVersionOneWithoutLosingClasses() {
        // Create the current schema and remove only the v2 table, giving the same four v1 tables.
        try (DatabaseHelper db = new DatabaseHelper(context)) {
            assertTrue(db.addClass(new ClassModel("C01", "Lớp thử", "HK1")));
            SQLiteDatabase sql = db.getWritableDatabase();
            sql.execSQL("DROP TABLE users");
            sql.setVersion(1);
        }
        try (DatabaseHelper db = new DatabaseHelper(context)) {
            assertEquals(2, db.getWritableDatabase().getVersion());
            assertEquals("C01", db.getAllClasses().get(0).getClassCode());
            byte[] salt = PasswordHasher.createSalt();
            assertTrue(db.registerUser("upgraded", PasswordHasher.hash("test", salt), salt) > 0);
        }
    }

    @Test public void fileProviderCanReadUtf8Csv() throws Exception {
        File folder = new File(context.getCacheDir(), "csv_exports/qa_test");
        assertTrue(folder.mkdirs() || folder.isDirectory());
        File file = new File(folder, "test.csv");
        try {
            AttendanceReport report = AttendanceReport.build(new Session("B01", "C01", "2026-12-24", ""),
                    Collections.singletonList(new Student("SV01", "Nguyễn Văn A", "C01")), Collections.emptyList());
            try (FileOutputStream output = new FileOutputStream(file)) { CsvExporter.writeHistory(output, report); }
            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".csvprovider", file);
            assertEquals("content", uri.getScheme());
            assertEquals("text/csv", context.getContentResolver().getType(uri));
            try (InputStream input = context.getContentResolver().openInputStream(uri)) {
                assertNotNull(input);
                assertEquals(0xef, input.read());
                assertEquals(0xbb, input.read());
                assertEquals(0xbf, input.read());
            }
        } finally { file.delete(); folder.delete(); }
    }
}
