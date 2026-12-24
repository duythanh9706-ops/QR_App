package com.example.qrattendanceapp.attendance;

import android.database.sqlite.SQLiteDatabase;

import com.example.qrattendanceapp.R;
import com.example.qrattendanceapp.database.DatabaseHelper;
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.model.Attendance;
import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Session;
import com.example.qrattendanceapp.model.Student;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** All schema and CRUD operations remain owned by the existing DatabaseHelper. */
public final class AttendanceData {
    private AttendanceData() { }

    public static final class Snapshot {
        public final List<ClassModel> classes;
        public final ClassModel classroom;
        public final int studentCount;
        public final List<AttendanceReport> reports;
        private Snapshot(List<ClassModel> classes, ClassModel classroom, int studentCount,
                         List<AttendanceReport> reports) {
            this.classes = Collections.unmodifiableList(classes);
            this.classroom = classroom;
            this.studentCount = studentCount;
            this.reports = Collections.unmodifiableList(reports);
        }
        public AttendanceReport find(String sessionCode) {
            for (AttendanceReport report : reports) if (report.sessionCode.equals(sessionCode)) return report;
            return null;
        }
    }

    public static Snapshot load(DatabaseHelper helper, String requestedClass) {
        SQLiteDatabase sql = helper.getWritableDatabase();
        sql.beginTransactionNonExclusive();
        try {
            List<ClassModel> classes = helper.getAllClasses();
            ClassModel classroom = null;
            for (ClassModel item : classes) if (item.getClassCode().equals(requestedClass)) classroom = item;
            if (classroom == null && !classes.isEmpty()) classroom = classes.get(0);
            List<AttendanceReport> reports = new ArrayList<>();
            List<Student> students = classroom == null ? Collections.emptyList()
                    : helper.getStudentsByClass(classroom.getClassCode());
            if (classroom != null) {
                for (Session session : helper.getSessionsByClass(classroom.getClassCode())) {
                    reports.add(AttendanceReport.build(session, students,
                            helper.getAttendanceBySession(session.getSessionCode())));
                }
            }
            Snapshot result = new Snapshot(classes, classroom, students.size(), reports);
            sql.setTransactionSuccessful();
            return result;
        } finally { sql.endTransaction(); }
    }

    public static void saveStatus(DatabaseHelper helper, String classCode, String sessionCode,
                                  AttendanceReport.Row expected, String status) throws ManagementData.Failure {
        if (!AttendanceReport.PRESENT.equals(status) && !AttendanceReport.ABSENT.equals(status)) {
            throw new IllegalArgumentException("Unsupported attendance status");
        }
        SQLiteDatabase sql = helper.getWritableDatabase();
        sql.beginTransactionNonExclusive();
        try {
            Session session = null;
            for (Session item : helper.getSessionsByClass(classCode)) {
                if (item.getSessionCode().equals(sessionCode)) session = item;
            }
            Student student = helper.getStudentByCode(expected.studentCode);
            if (session == null || student == null || !classCode.equals(student.getClassCode())) {
                throw new ManagementData.Failure(R.string.attendance_selection_missing);
            }
            Attendance current = null;
            for (Attendance item : helper.getAttendanceBySession(sessionCode)) {
                if (item.getStudentCode().equals(expected.studentCode)) current = item;
            }
            int currentId = current == null ? 0 : current.getId();
            String currentStatus = current == null ? null : current.getStatus();
            if (currentId != expected.recordId || !Objects.equals(currentStatus, expected.recordedStatus)) {
                throw new ManagementData.Failure(R.string.attendance_changed);
            }
            boolean saved;
            if (current != null) {
                // Keep the original name snapshot and check-in time when correcting status.
                saved = helper.updateAttendanceStatus(current.getId(), status);
            } else {
                String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new Date());
                saved = helper.markAttendance(new Attendance(sessionCode, student.getStudentCode(),
                        student.getFullName(), time, status));
            }
            if (!saved) throw new ManagementData.Failure(R.string.attendance_save_failed);
            sql.setTransactionSuccessful();
        } finally { sql.endTransaction(); }
    }
}
