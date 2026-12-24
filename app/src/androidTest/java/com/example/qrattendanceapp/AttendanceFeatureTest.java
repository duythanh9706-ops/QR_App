package com.example.qrattendanceapp;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.IdlingRegistry;
import androidx.test.espresso.IdlingResource;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.qrattendanceapp.attendance.AttendanceData;
import com.example.qrattendanceapp.attendance.AttendanceReport;
import com.example.qrattendanceapp.attendance.AttendanceScreen;
import com.example.qrattendanceapp.database.DatabaseHelper;
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.model.Attendance;
import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Session;
import com.example.qrattendanceapp.model.Student;
import com.google.android.material.textfield.TextInputLayout;

import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.function.Function;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

/** Real SQLite and UI tests; -Ptask8Qa=true isolates storage from the normal app. */
@RunWith(AndroidJUnit4.class)
public class AttendanceFeatureTest {
    private Context context;
    private DataIdler idler;

    @Before public void prepare() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Assume.assumeTrue("Use -Ptask8Qa=true",context.getPackageName().endsWith(".task8qa"));
        long deadline = SystemClock.uptimeMillis()+10000;
        while (!ManagementData.isIdle() && SystemClock.uptimeMillis()<deadline) SystemClock.sleep(20);
        assertTrue(ManagementData.isIdle());
        context.deleteDatabase("qr_attendance.db");
        idler = new DataIdler();
        IdlingRegistry.getInstance().register(idler);
        db(d -> {
            assertTrue(d.addClass(new ClassModel("C01","Công nghệ thông tin","HK1")));
            assertTrue(d.addClass(new ClassModel("C02","Lớp khác","HK1")));
            assertTrue(d.addStudent(new Student("SV01","Nguyễn Ánh","C01")));
            assertTrue(d.addStudent(new Student("SV02","Đỗ Bình","C01")));
            assertTrue(d.addStudent(new Student("OTHER","Sinh viên khác","C02")));
            assertTrue(d.addSession(new Session("B01","C01","2026-12-17","")));
            assertTrue(d.addSession(new Session("B02","C01","2026-12-18","")));
            assertTrue(d.addSession(new Session("X01","C02","2026-12-17","")));
            return null;
        });
    }

    @After public void finish() {
        if (idler != null) { IdlingRegistry.getInstance().unregister(idler); idler.close(); }
    }

    @Test public void snapshotIncludesUnrecordedAbsencesAndDoesNotWriteThem() {
        db(d -> {
            assertTrue(d.markAttendance(new Attendance("B01","SV01","Nguyễn Ánh","08:00",AttendanceReport.PRESENT)));
            assertTrue(d.markAttendance(new Attendance("X01","OTHER","Sinh viên khác","08:00",AttendanceReport.PRESENT)));
            AttendanceData.Snapshot result = AttendanceData.load(d,"C01");
            assertEquals(2,result.reports.size());
            assertEquals(1,result.find("B01").present);
            assertEquals(1,result.find("B01").absent);
            assertEquals(2,result.find("B02").absent);
            assertEquals(1,d.getAttendanceBySession("B01").size());
            assertEquals(0,d.getAttendanceBySession("B02").size());
            assertNull(result.find("X01"));
            return null;
        });
    }

    @Test public void manualInsertAndCorrectionPersistWithoutDuplicatesOrTimeChanges() {
        db(d -> {
            try {
                AttendanceReport first = AttendanceData.load(d,"C01").find("B01");
                AttendanceData.saveStatus(d,"C01","B01",first.findStudent("SV02"),AttendanceReport.PRESENT);
                Attendance recorded = d.getAttendanceBySession("B01").get(0);
                assertFalse(recorded.getCheckInTime().isEmpty());
                AttendanceReport second = AttendanceData.load(d,"C01").find("B01");
                AttendanceData.saveStatus(d,"C01","B01",second.findStudent("SV02"),AttendanceReport.ABSENT);
                assertEquals(1,d.getAttendanceBySession("B01").size());
                Attendance corrected = d.getAttendanceBySession("B01").get(0);
                assertEquals(recorded.getId(),corrected.getId());
                assertEquals(recorded.getCheckInTime(),corrected.getCheckInTime());
                assertEquals(AttendanceReport.ABSENT,corrected.getStatus());
                assertEquals(0,AttendanceData.load(d,"C01").find("B01").present);
            } catch (Exception error) { throw new AssertionError(error); }
            return null;
        });
    }

    @Test public void concurrentScannerRecordCannotBeOverwrittenByAStaleForm() {
        db(d -> {
            AttendanceReport.Row stale = AttendanceData.load(d,"C01").find("B01").findStudent("SV01");
            assertTrue(d.markAttendance(new Attendance("B01","SV01","Nguyễn Ánh","08:00",AttendanceReport.PRESENT)));
            try {
                AttendanceData.saveStatus(d,"C01","B01",stale,AttendanceReport.ABSENT);
                fail("Expected stale record conflict");
            } catch (ManagementData.Failure error) { assertEquals(R.string.attendance_changed,error.message); }
            assertEquals(1,d.getAttendanceBySession("B01").size());
            assertEquals(AttendanceReport.PRESENT,d.getAttendanceBySession("B01").get(0).getStatus());
            return null;
        });
    }

    @Test public void cannotMarkAnotherClassesSessionAndMissingStudents() {
        db(d -> {
            AttendanceReport.Row row = AttendanceData.load(d,"C01").find("B01").findStudent("SV01");
            try {
                AttendanceData.saveStatus(d,"C01","X01",row,AttendanceReport.PRESENT);
                fail("Expected class mismatch");
            } catch (ManagementData.Failure error) { assertEquals(R.string.attendance_selection_missing,error.message); }
            assertTrue(d.deleteStudent("SV01"));
            try {
                AttendanceData.saveStatus(d,"C01","B01",row,AttendanceReport.PRESENT);
                fail("Expected missing student");
            } catch (ManagementData.Failure error) { assertEquals(R.string.attendance_selection_missing,error.message); }
            assertTrue(d.getAttendanceBySession("B01").isEmpty());
            assertTrue(d.getAttendanceBySession("X01").isEmpty());
            return null;
        });
    }

    @Test public void refreshingAfterManualEditChangesAggregatedStatistics() {
        db(d -> {
            try {
                AttendanceData.Snapshot before = AttendanceData.load(d,"C01");
                assertEquals(4L,new AttendanceReport.Totals(before.reports).absent);
                AttendanceData.saveStatus(d,"C01","B01",before.find("B01").findStudent("SV01"),AttendanceReport.PRESENT);
                AttendanceReport.Totals after = new AttendanceReport.Totals(AttendanceData.load(d,"C01").reports);
                assertEquals(1L,after.present);
                assertEquals(3L,after.absent);
                assertEquals(25,after.percent());
            } catch (Exception error) { throw new AssertionError(error); }
            return null;
        });
    }

    @Test public void historyEditsUnrecordedStudentAndRestoresSessionAndSearch() {
        Intent intent = new Intent(context,AttendanceHistoryActivity.class)
                .putExtra(AttendanceScreen.EXTRA_CLASS_CODE,"C01")
                .putExtra(AttendanceScreen.EXTRA_SESSION_CODE,"B01");
        try (ActivityScenario<AttendanceHistoryActivity> screen = ActivityScenario.launch(intent)) {
            onView(withId(R.id.tv_present_count)).check(matches(withText("0")));
            onView(withId(R.id.tv_absent_count)).check(matches(withText("2")));
            onView(withId(R.id.et_search_attendance)).perform(scrollTo(),replaceText("do binh"),closeSoftKeyboard());
            onView(withId(R.id.tv_student_name)).check(matches(withText("Đỗ Bình")));
            onView(withId(R.id.tv_student_name)).perform(scrollTo(),click());
            onView(withId(R.id.radio_present)).perform(scrollTo(),click());
            onView(withId(R.id.btn_save_attendance)).perform(scrollTo(),click());
            onView(withId(R.id.tv_present_count)).check(matches(withText("1")));
            screen.recreate();
            onView(withId(R.id.et_search_attendance)).check(matches(withText("do binh")));
            onView(withId(R.id.et_session)).check(matches(withText("B01 · 2026-12-17")));
            onView(withId(R.id.tv_present_count)).check(matches(withText("1")));
        }
    }

    @Test public void statisticsRefreshOnReturnAndFiltersOneSession() {
        db(d -> d.markAttendance(new Attendance("B01","SV01","Nguyễn Ánh","08:00",AttendanceReport.PRESENT)));
        Intent intent = new Intent(context,StatsActivity.class).putExtra(AttendanceScreen.EXTRA_CLASS_CODE,"C01")
                .putExtra(AttendanceScreen.EXTRA_SESSION_CODE,"B01");
        try (ActivityScenario<StatsActivity> screen = ActivityScenario.launch(intent)) {
            onView(withId(R.id.tv_total_sessions)).check(matches(withText("1")));
            onView(withId(R.id.tv_attendance_rate)).check(matches(withText("50%")));
            screen.recreate();
            onView(withId(R.id.et_session)).check(matches(withText("B01 · 2026-12-17")));
            onView(withId(R.id.tv_session_name)).perform(scrollTo(),click());
            onView(withId(R.id.tv_present_count)).check(matches(withText("1")));
            onView(withId(R.id.et_search_attendance)).perform(scrollTo(),replaceText("SV02"),closeSoftKeyboard());
            onView(withId(R.id.tv_student_name)).perform(scrollTo(),click());
            onView(withId(R.id.radio_present)).perform(scrollTo(),click());
            onView(withId(R.id.btn_save_attendance)).perform(scrollTo(),click());
            pressBack();
            onView(withId(R.id.tv_attendance_rate)).check(matches(withText("100%")));
        }
    }

    @Test public void manualPickerRequiresAStudentAndDoesNotAddDuplicates() {
        Intent intent = new Intent(context,AttendanceHistoryActivity.class)
                .putExtra(AttendanceScreen.EXTRA_CLASS_CODE,"C01")
                .putExtra(AttendanceScreen.EXTRA_SESSION_CODE,"B01");
        try (ActivityScenario<AttendanceHistoryActivity> screen = ActivityScenario.launch(intent)) {
            onView(withId(R.id.btn_add_attendance)).perform(scrollTo(),click());
            onView(withId(R.id.btn_save_attendance)).perform(scrollTo(),click());
            onView(withId(R.id.til_student)).check((view,error) -> {
                if (error != null) throw error;
                assertEquals(context.getString(R.string.attendance_choose_student),
                        String.valueOf(((TextInputLayout)view).getError()));
            });
            onView(withId(R.id.et_student)).perform(scrollTo(),click());
            onView(withText("SV01 · Nguyễn Ánh")).perform(click());
            onView(withId(R.id.btn_save_attendance)).perform(scrollTo(),click());
            onView(withId(R.id.tv_present_count)).check(matches(withText("1")));
            assertEquals(1,(int)db(d -> d.getAttendanceBySession("B01").size()));
        }
    }

    @Test public void dashboardOpensHistoryAndStatistics() {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.card_history)).perform(scrollTo(),click());
            onView(withId(R.id.et_session)).check(matches(isDisplayed()));
            pressBack();
            onView(withId(R.id.card_stats)).perform(scrollTo(),click());
            onView(withId(R.id.tv_attendance_rate)).check(matches(withText("0%")));
            pressBack();
        }
    }

    private <T> T db(Function<DatabaseHelper,T> operation) {
        DatabaseHelper helper = new DatabaseHelper(context);
        try { return operation.apply(helper); } finally { helper.close(); }
    }

    private static final class DataIdler implements IdlingResource {
        private final Handler main = new Handler(Looper.getMainLooper());
        private ResourceCallback callback;
        private boolean closed;
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                if (closed) return;
                if (ManagementData.isIdle() && callback != null) callback.onTransitionToIdle();
                main.postDelayed(this,30);
            }
        };
        DataIdler() { main.post(tick); }
        @Override public String getName() { return "Attendance database and list work"; }
        @Override public boolean isIdleNow() { return ManagementData.isIdle(); }
        @Override public void registerIdleTransitionCallback(ResourceCallback value) { callback = value; }
        void close() { closed = true; main.removeCallbacks(tick); }
    }
}
