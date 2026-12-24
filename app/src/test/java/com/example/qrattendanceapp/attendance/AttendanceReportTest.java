package com.example.qrattendanceapp.attendance;

import com.example.qrattendanceapp.model.Attendance;
import com.example.qrattendanceapp.model.Session;
import com.example.qrattendanceapp.model.Student;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class AttendanceReportTest {
    private final Session session = new Session("B01", "C01", "2026-12-17", "");
    private final List<Student> roster = Arrays.asList(new Student("SV01", "Nguyễn Ánh", "C01"),
            new Student("SV02", "Đỗ Bình", "C01"), new Student("SV03", "Trần Chi", "C01"));
    private Attendance record(int id, String student, String status) {
        return new Attendance(id,"B01", student, "Tên lúc ghi nhận", "08:00", status);
    }

    @Test public void includesEveryRosterStudentEvenWithoutAnyAttendanceRecord() {
        AttendanceReport report = AttendanceReport.build(session, roster,
                Collections.singletonList(record(1,"SV01",AttendanceReport.PRESENT)));
        assertEquals(3, report.rows.size());
        assertEquals(1, report.present);
        assertEquals(2, report.absent);
        assertEquals(0, report.findStudent("SV02").recordId);
    }

    @Test public void distinguishesExplicitAbsenceFromUnrecordedAbsence() {
        AttendanceReport report = AttendanceReport.build(session, roster,
                Collections.singletonList(record(22,"SV02",AttendanceReport.ABSENT)));
        assertEquals(3, report.absent);
        assertEquals(22, report.findStudent("SV02").recordId);
        assertEquals(0, report.findStudent("SV03").recordId);
    }

    @Test public void otherClassesAndOtherSessionsCannotInflatePresentCount() {
        List<Student> mixed = Arrays.asList(roster.get(0), new Student("OTHER", "Lớp khác", "C02"));
        AttendanceReport report = AttendanceReport.build(session, mixed, Arrays.asList(
                record(1,"OTHER",AttendanceReport.PRESENT),
                new Attendance(2,"B02","SV01","Nguyễn Ánh","08:00",AttendanceReport.PRESENT),
                record(3,"REMOVED",AttendanceReport.PRESENT)));
        assertEquals(1,report.rows.size());
        assertEquals(0,report.present);
        assertEquals(1,report.absent);
    }

    @Test public void displaysCurrentRosterNameAfterStudentIsRenamed() {
        AttendanceReport report = AttendanceReport.build(session, roster,
                Collections.singletonList(record(1,"SV01",AttendanceReport.PRESENT)));
        assertEquals("Nguyễn Ánh",report.findStudent("SV01").studentName);
        assertEquals("08:00",report.findStudent("SV01").time);
    }

    @Test public void treatsOnlyRecognizedPresentStatusAsPresent() {
        assertTrue(AttendanceReport.isPresent(" CÓ MẶT "));
        assertTrue(AttendanceReport.isPresent("co mat"));
        assertFalse(AttendanceReport.isPresent(null));
        assertFalse(AttendanceReport.isPresent("Vắng"));
        assertFalse(AttendanceReport.isPresent("chưa xác định"));
    }

    @Test public void neverInventsAttendanceForAnEmptyRoster() {
        AttendanceReport report = AttendanceReport.build(session, Collections.emptyList(),
                Collections.singletonList(record(1,"SV01",AttendanceReport.PRESENT)));
        assertEquals(0,report.present);
        assertEquals(0,report.absent);
    }

    @Test public void percentagesRoundAndHandleZeroDenominator() {
        assertEquals(0,AttendanceReport.percent(0,0));
        assertEquals(33,AttendanceReport.percent(1,3));
        assertEquals(67,AttendanceReport.percent(2,3));
        assertEquals(100,AttendanceReport.percent(3,3));
    }

    @Test public void aggregateCountsStudentSessionOccurrencesRatherThanUniqueStudents() {
        AttendanceReport first = AttendanceReport.build(session,roster,Collections.singletonList(record(1,"SV01",AttendanceReport.PRESENT)));
        Session second = new Session("B02","C01","2026-12-18","");
        AttendanceReport next = AttendanceReport.build(second,roster,Arrays.asList(
                new Attendance("B02","SV01","","",AttendanceReport.PRESENT),
                new Attendance("B02","SV02","","",AttendanceReport.PRESENT)));
        AttendanceReport.Totals totals = new AttendanceReport.Totals(Arrays.asList(first,next));
        assertEquals(2,totals.sessions);
        assertEquals(6L,totals.total());
        assertEquals(3L,totals.present);
        assertEquals(3L,totals.absent);
        assertEquals(50,totals.percent());
    }

    @Test public void emptySelectionHasNoSessionsOrPercentage() {
        AttendanceReport.Totals totals = new AttendanceReport.Totals(Collections.emptyList());
        assertEquals(0,totals.sessions);
        assertEquals(0L,totals.total());
        assertEquals(0,totals.percent());
    }

    @Test public void searchesVietnameseNamesWithoutAccentsAndPartialStudentCodes() {
        AttendanceReport report = AttendanceReport.build(session,roster,Collections.emptyList());
        assertTrue(report.findStudent("SV02").matches("do binh"));
        assertTrue(report.findStudent("SV01").matches("01"));
        assertFalse(report.findStudent("SV01").matches("do binh"));
    }

    @Test(expected=UnsupportedOperationException.class) public void reportRowsCannotBeChangedByAnAdapter() {
        AttendanceReport.build(session,roster,Collections.emptyList()).rows.clear();
    }
}
