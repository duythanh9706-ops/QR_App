package com.example.qrattendanceapp.attendance;

import com.example.qrattendanceapp.management.ManagementText;
import com.example.qrattendanceapp.model.Attendance;
import com.example.qrattendanceapp.model.Session;
import com.example.qrattendanceapp.model.Student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A session is reconciled with the current class roster, including unrecorded absences. */
public final class AttendanceReport {
    public static final String PRESENT = "Có mặt";
    public static final String ABSENT = "Vắng";

    public static final class Row {
        public final String studentCode, studentName, time, recordedStatus;
        public final int recordId;
        public final boolean present;

        private Row(Student student, Attendance record) {
            studentCode = student.getStudentCode();
            studentName = student.getFullName();
            recordId = record == null ? 0 : record.getId();
            time = record == null ? "" : record.getCheckInTime();
            recordedStatus = record == null ? null : record.getStatus();
            present = isPresent(recordedStatus);
        }

        public boolean matches(String query) {
            String key = ManagementText.searchKey(query);
            return ManagementText.searchKey(studentCode).contains(key)
                    || ManagementText.searchKey(studentName).contains(key);
        }
    }

    public final String sessionCode, classCode, date, note;
    public final List<Row> rows;
    public final int present, absent;

    private AttendanceReport(Session session, List<Row> rows, int present) {
        sessionCode = session.getSessionCode();
        classCode = session.getClassCode();
        date = session.getSessionDate();
        note = session.getNote();
        this.rows = Collections.unmodifiableList(rows);
        this.present = present;
        absent = rows.size() - present;
    }

    public static AttendanceReport build(Session session, List<Student> roster, List<Attendance> records) {
        Map<String, Attendance> byStudent = new HashMap<>();
        for (Attendance record : records) {
            if (session.getSessionCode().equals(record.getSessionCode())) {
                byStudent.put(record.getStudentCode(), record);
            }
        }
        List<Row> rows = new ArrayList<>();
        int present = 0;
        for (Student student : roster) {
            if (!session.getClassCode().equals(student.getClassCode())) continue;
            Row row = new Row(student, byStudent.get(student.getStudentCode()));
            rows.add(row);
            if (row.present) present++;
        }
        return new AttendanceReport(session, rows, present);
    }

    public static boolean isPresent(String status) {
        return ManagementText.searchKey(PRESENT).equals(ManagementText.searchKey(status));
    }

    public static int percent(long present, long total) {
        return total == 0 ? 0 : (int) Math.round(100.0 * present / total);
    }

    public Row findStudent(String code) {
        for (Row row : rows) if (row.studentCode.equals(code)) return row;
        return null;
    }

    public static final class Totals {
        public final long present, absent;
        public final int sessions;
        public Totals(List<AttendanceReport> reports) {
            long p = 0, a = 0;
            for (AttendanceReport report : reports) {
                p += report.present;
                a += report.absent;
            }
            present = p;
            absent = a;
            sessions = reports.size();
        }
        public long total() { return present + absent; }
        public int percent() { return AttendanceReport.percent(present, total()); }
    }
}
