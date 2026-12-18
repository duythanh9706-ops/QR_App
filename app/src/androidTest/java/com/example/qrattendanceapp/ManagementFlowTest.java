package com.example.qrattendanceapp;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.IdlingRegistry;
import androidx.test.espresso.IdlingResource;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.qrattendanceapp.database.DatabaseHelper;
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.model.Attendance;
import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Session;
import com.example.qrattendanceapp.model.Student;
import com.google.android.material.textfield.TextInputLayout;

import org.hamcrest.Description;
import org.hamcrest.TypeSafeMatcher;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.util.function.Function;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.*;

/** Run with -Ptask8Qa=true; the normal app's database is never reset by these tests. */
@RunWith(AndroidJUnit4.class)
public class ManagementFlowTest {
    private Context context;
    private DataIdler idler;

    @Before public void prepareIsolatedDatabase() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Assume.assumeTrue("Use -Ptask8Qa=true to isolate test data",
                context.getPackageName().endsWith(".task8qa"));
        long deadline = SystemClock.uptimeMillis() + 10000;
        while (!ManagementData.isIdle() && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(20);
        assertTrue("Previous management work finished", ManagementData.isIdle());
        context.deleteDatabase("qr_attendance.db");
        idler = new DataIdler();
        IdlingRegistry.getInstance().register(idler);
    }

    @After public void removeIdler() {
        if (idler != null) {
            IdlingRegistry.getInstance().unregister(idler);
            idler.close();
        }
    }

    @Test public void classCrudValidatesDuplicatesAndPersistsAcrossRecreation() {
        try (ActivityScenario<ClassListActivity> screen = ActivityScenario.launch(ClassListActivity.class)) {
            onView(withId(R.id.btn_add_class)).perform(click());
            onView(withId(R.id.btn_save_class)).perform(scrollTo(), click());
            onView(withId(R.id.til_class_code)).check(matches(error(R.string.management_required_class_code)));
            fill(R.id.et_class_code, "cntt01");
            onView(withId(R.id.btn_save_class)).perform(scrollTo(), click());
            onView(withId(R.id.til_class_name)).check(matches(error(R.string.management_required_class_name)));
            fill(R.id.et_class_name, "Công nghệ thông tin 01");
            fill(R.id.et_semester, "Học kỳ I 2026");
            onView(withId(R.id.btn_save_class)).perform(scrollTo(), click());
            onView(withText("CNTT01")).check(matches(isDisplayed()));
            screen.recreate();
            onView(withText("Công nghệ thông tin 01")).check(matches(isDisplayed()));

            onView(withId(R.id.btn_class_menu)).perform(click());
            onView(withText("Sửa lớp học")).perform(click());
            onView(withId(R.id.et_class_code)).check(matches(not(isEnabled())));
            fill(R.id.et_class_name, "Công nghệ thông tin nâng cao");
            fill(R.id.et_semester, "Học kỳ II 2026");
            onView(withId(R.id.btn_save_class)).perform(scrollTo(), click());
            onView(withText("Công nghệ thông tin nâng cao")).check(matches(isDisplayed()));
            assertEquals("Học kỳ II 2026", db(d -> d.getAllClasses().get(0).getSemester()));

            onView(withId(R.id.btn_add_class)).perform(click());
            fill(R.id.et_class_code, "CNTT01");
            fill(R.id.et_class_name, "Lớp trùng mã");
            onView(withId(R.id.btn_save_class)).perform(scrollTo(), click());
            onView(withId(R.id.til_class_code)).check(matches(error(R.string.management_duplicate_class)));
            onView(withId(R.id.btn_cancel)).perform(scrollTo(), click());
            assertEquals(1, (int) db(d -> d.getAllClasses().size()));
        }
    }

    @Test public void studentCrudSearchesVietnameseAndRejectsGlobalDuplicate() throws Exception {
        seedClasses();
        db(d -> d.addStudent(new Student("EXIST01", "Sinh viên lớp khác", "HTTT01")));
        try (ActivityScenario<ClassListActivity> screen = ActivityScenario.launch(ClassListActivity.class)) {
            onView(withText("Công nghệ thông tin 01")).perform(click());
            onView(withId(R.id.btn_add_student)).perform(click());
            onView(withId(R.id.btn_save_student)).perform(scrollTo(), click());
            onView(withId(R.id.til_student_code)).check(matches(error(R.string.management_required_student_code)));
            fill(R.id.et_student_code, "EXIST01");
            fill(R.id.et_student_name, "Mã số đã tồn tại");
            onView(withId(R.id.btn_save_student)).perform(scrollTo(), click());
            onView(withId(R.id.til_student_code)).check(matches(error(R.string.management_duplicate_student)));
            fill(R.id.et_student_code, "2024606001");
            fill(R.id.et_student_name, "Nguyễn Minh An");
            onView(withId(R.id.btn_save_student)).perform(scrollTo(), click());
            addStudent("2024606002", "Đỗ Thu Hà");
            onView(withId(R.id.rv_students)).check(matches(rows(2)));
            screenshot("02_students.png");

            onView(withId(R.id.et_search_student)).perform(replaceText("do thu ha"), closeSoftKeyboard());
            onView(withId(R.id.rv_students)).check(matches(rows(1)));
            onView(withText("Đỗ Thu Hà")).check(matches(isDisplayed()));
            onView(withText("Nguyễn Minh An")).check(doesNotExist());
            onView(withId(R.id.et_search_student)).perform(replaceText("6001"), closeSoftKeyboard());
            onView(withId(R.id.rv_students)).check(matches(rows(1)));
            onView(withText("Nguyễn Minh An")).perform(click());
            onView(withId(R.id.et_student_code)).check(matches(not(isEnabled())));
            fill(R.id.et_student_name, "Nguyễn Minh Anh");
            screenshot("03_edit_student.png");
            onView(withId(R.id.btn_save_student)).perform(scrollTo(), click());
            onView(withText("Nguyễn Minh Anh")).check(matches(isDisplayed()));
            assertEquals("Nguyễn Minh Anh", db(d -> d.getStudentByCode("2024606001").getFullName()));
            onView(withId(R.id.et_search_student)).perform(replaceText(""), closeSoftKeyboard());
            onView(withId(R.id.rv_students)).check(matches(rows(2)));
            onView(withId(R.id.btn_back)).perform(click());
            onView(withText("2 sinh viên")).check(matches(isDisplayed()));
            screenshot("01_classes.png");
        }
        try (ActivityScenario<StudentListActivity> reopened = ActivityScenario.launch(studentIntent())) {
            onView(withId(R.id.rv_students)).check(matches(rows(2)));
            reopened.recreate();
            onView(withText("Nguyễn Minh Anh")).check(matches(isDisplayed()));
            onView(withText("Sinh viên lớp khác")).check(doesNotExist());
        }
    }

    @Test public void deletingStudentAndClassRequiresConfirmationAndCascadesCorrectly() {
        seedClasses();
        db(d -> {
            d.addStudent(new Student("SV01", "Nguyễn Minh An", "CNTT01"));
            d.addSession(new Session("BUOI01", "CNTT01", "2026-12-17", "Kiểm thử"));
            d.markAttendance(new Attendance("BUOI01", "SV01", "Nguyễn Minh An", "08:02", "Có mặt"));
            return true;
        });
        try (ActivityScenario<StudentListActivity> screen = ActivityScenario.launch(studentIntent())) {
            onView(withId(R.id.btn_student_menu)).perform(click());
            onView(withText("Xóa sinh viên")).perform(click());
            onView(withId(android.R.id.button2)).perform(click());
            onView(withText("Nguyễn Minh An")).check(matches(isDisplayed()));
            assertNotNull(db(d -> d.getStudentByCode("SV01")));
            onView(withId(R.id.btn_student_menu)).perform(click());
            onView(withText("Xóa sinh viên")).perform(click());
            onView(withId(android.R.id.button1)).perform(click());
            onView(withId(R.id.tv_empty)).check(matches(isDisplayed()));
            assertNull(db(d -> d.getStudentByCode("SV01")));
            assertEquals(0, (int) db(d -> d.getAttendanceBySession("BUOI01").size()));
        }
        db(d -> d.addStudent(new Student("SV02", "Trần Thu Hà", "CNTT01")));
        try (ActivityScenario<ClassListActivity> screen = ActivityScenario.launch(ClassListActivity.class)) {
            // Scope the action to the row belonging to CNTT01.
            onView(withContentDescription("Tùy chọn lớp Công nghệ thông tin 01")).perform(click());
            onView(withText("Xóa lớp học")).perform(click());
            onView(withId(android.R.id.button2)).perform(click());
            onView(withText("CNTT01")).check(matches(isDisplayed()));
            onView(withContentDescription("Tùy chọn lớp Công nghệ thông tin 01")).perform(click());
            onView(withText("Xóa lớp học")).perform(click());
            onView(withId(android.R.id.button1)).perform(click());
            onView(withText("CNTT01")).check(doesNotExist());
            onView(withText("HTTT01")).check(matches(isDisplayed()));
            assertEquals(0, (int) db(d -> d.getStudentsByClass("CNTT01").size()));
            assertEquals(0, (int) db(d -> d.getSessionsByClass("CNTT01").size()));
        }
    }

    @Test public void classSearchAndDraftSurviveRecreation() {
        seedClasses();
        try (ActivityScenario<ClassListActivity> screen = ActivityScenario.launch(ClassListActivity.class)) {
            onView(withId(R.id.et_search_class)).perform(replaceText("he thong"), closeSoftKeyboard());
            onView(withId(R.id.rv_classes)).check(matches(rows(1)));
            screen.recreate();
            onView(withId(R.id.et_search_class)).check(matches(withText("he thong")));
            onView(withText("HTTT01")).check(matches(isDisplayed()));
            onView(withId(R.id.et_search_class)).perform(replaceText("khong ton tai"), closeSoftKeyboard());
            onView(withId(R.id.tv_empty)).check(matches(withText(R.string.management_no_matches)));
            onView(withId(R.id.et_search_class)).perform(replaceText(""), closeSoftKeyboard());
            onView(withId(R.id.btn_add_class)).perform(click());
            fill(R.id.et_class_code, "CNTT03");
            fill(R.id.et_class_name, "Lớp đang soạn");
            screen.recreate();
            onView(withId(R.id.et_class_code)).check(matches(withText("CNTT03")));
            onView(withId(R.id.et_class_name)).check(matches(withText("Lớp đang soạn")));
            onView(withId(R.id.btn_save_class)).perform(scrollTo(), click());
            onView(withText("CNTT03")).check(matches(isDisplayed()));
            assertEquals(3, (int) db(d -> d.getAllClasses().size()));
        }
    }

    @Test public void dashboardOpensClassesAndShowsSavedTotals() {
        seedClasses();
        db(d -> d.addStudent(new Student("SV01", "Nguyễn Minh An", "CNTT01")));
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.tv_total_classes)).check(matches(withText("2")));
            onView(withId(R.id.tv_total_students)).check(matches(withText("1")));
            onView(withId(R.id.card_classes)).perform(scrollTo(), click());
            onView(withText("CNTT01")).check(matches(isDisplayed()));
        }
    }

    private void seedClasses() {
        db(d -> {
            d.addClass(new ClassModel("CNTT01", "Công nghệ thông tin 01", "Học kỳ I"));
            d.addClass(new ClassModel("HTTT01", "Hệ thống thông tin 01", "Học kỳ II"));
            return true;
        });
    }

    private Intent studentIntent() {
        return new Intent(context, StudentListActivity.class)
                .putExtra(StudentListActivity.EXTRA_CLASS_CODE, "CNTT01");
    }

    private void fill(int id, String value) {
        onView(withId(id)).perform(scrollTo(), replaceText(value), closeSoftKeyboard());
    }

    private void addStudent(String code, String name) {
        onView(withId(R.id.btn_add_student)).perform(click());
        fill(R.id.et_student_code, code);
        fill(R.id.et_student_name, name);
        onView(withId(R.id.btn_save_student)).perform(scrollTo(), click());
    }

    private <T> T db(Function<DatabaseHelper,T> action) {
        DatabaseHelper helper = new DatabaseHelper(context);
        try { return action.apply(helper); }
        finally { helper.close(); }
    }

    private TypeSafeMatcher<View> rows(int count) {
        return new TypeSafeMatcher<View>() {
            @Override public void describeTo(Description description) { description.appendText(count + " rows"); }
            @Override protected boolean matchesSafely(View view) {
                return view instanceof RecyclerView && ((RecyclerView) view).getAdapter() != null
                        && ((RecyclerView) view).getAdapter().getItemCount() == count;
            }
        };
    }

    private TypeSafeMatcher<View> error(int message) {
        return new TypeSafeMatcher<View>() {
            @Override public void describeTo(Description description) { description.appendText("input error"); }
            @Override protected boolean matchesSafely(View view) {
                return view instanceof TextInputLayout && context.getString(message)
                        .contentEquals(((TextInputLayout) view).getError() == null ? "" : ((TextInputLayout) view).getError());
            }
        };
    }

    private void screenshot(String filename) throws Exception {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        Bitmap bitmap = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        assertNotNull(bitmap);
        File folder = new File(context.getFilesDir(), "task8_proof");
        assertTrue(folder.isDirectory() || folder.mkdirs());
        try (FileOutputStream output = new FileOutputStream(new File(folder, filename))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output));
        }
        bitmap.recycle();
    }

    private static final class DataIdler implements IdlingResource, AutoCloseable {
        private final Handler main = new Handler(Looper.getMainLooper());
        private volatile ResourceCallback callback;
        private volatile boolean lastIdle, closed;
        private final Runnable poll = new Runnable() {
            @Override public void run() {
                if (closed) return;
                boolean idle = isIdleNow();
                if (idle && !lastIdle) {
                    lastIdle = true;
                    if (callback != null) callback.onTransitionToIdle();
                }
                main.postDelayed(this, 25);
            }
        };
        DataIdler() { main.post(poll); }
        @Override public String getName() { return "Management database and list diff work"; }
        @Override public boolean isIdleNow() {
            boolean idle = ManagementData.isIdle();
            if (!idle) lastIdle = false;
            return idle;
        }
        @Override public void registerIdleTransitionCallback(ResourceCallback value) { callback = value; }
        @Override public void close() { closed = true; main.removeCallbacks(poll); }
    }
}
