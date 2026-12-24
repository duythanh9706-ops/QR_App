package com.example.qrattendanceapp.attendance;

import com.example.qrattendanceapp.model.Attendance;
import com.example.qrattendanceapp.model.Session;
import com.example.qrattendanceapp.model.Student;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class CsvExporterTest {
    private AttendanceReport report(String code, boolean present) {
        return AttendanceReport.build(new Session(code, "C01", "2026-12-24", ""),
                Arrays.asList(new Student("SV01", "Nguyễn, \"An\"", "C01"), new Student("SV02", "Đỗ Bình", "C01"),
                        new Student("OTHER", "Lớp khác", "C02")),
                present ? Collections.singletonList(new Attendance(1, code, "SV01", "Tên cũ", "08:00", "Có mặt"))
                        : Collections.emptyList());
    }

    @Test public void historyUsesUtf8BomAndEscapesVietnameseName() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CsvExporter.writeHistory(out, report("B01", true));
        byte[] bytes = out.toByteArray();
        assertEquals((byte) 0xef, bytes[0]);
        assertEquals((byte) 0xbb, bytes[1]);
        assertEquals((byte) 0xbf, bytes[2]);
        String csv = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"SV01\",\"Nguyễn, \"\"An\"\"\",\"08:00\",\"Có mặt\",\"Đã ghi nhận\"\r\n"));
        assertFalse(csv.contains("OTHER"));
        assertEquals(3, csv.split("\r\n").length);
    }

    @Test public void unrecordedAbsenceHasBlankTimeAndDistinctStatus() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CsvExporter.writeHistory(out, report("B01", true));
        assertTrue(out.toString("UTF-8").contains("\"SV02\",\"Đỗ Bình\",\"\",\"Vắng\",\"Chưa ghi nhận\""));
    }

    @Test public void statisticsTotalsMatchSelectedReports() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CsvExporter.writeStatistics(out, Arrays.asList(report("B01", true), report("B02", false)));
        String csv = out.toString("UTF-8");
        assertTrue(csv.contains("\"B01\",\"2026-12-24\",\"2\",\"1\",\"1\",\"50\""));
        assertTrue(csv.contains("\"TỔNG\",\"\",\"4\",\"1\",\"3\",\"25\""));
    }

    @Test public void zeroStudentsHasBlankRate() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AttendanceReport empty = AttendanceReport.build(new Session("B00", "C01", "", ""), Collections.emptyList(), Collections.emptyList());
        CsvExporter.writeStatistics(out, Collections.singletonList(empty));
        assertTrue(out.toString("UTF-8").contains("\"TỔNG\",\"\",\"0\",\"0\",\"0\",\"\""));
    }

    @Test public void escapesNewlinesAndNeutralizesSpreadsheetFormulas() {
        assertEquals("\"A\r\nB\"", CsvExporter.escape("A\r\nB"));
        assertEquals("\"'=1+1\"", CsvExporter.escape("=1+1"));
        assertEquals("\"' @SUM(1)\"", CsvExporter.escape(" @SUM(1)"));
        assertEquals("\"\"", CsvExporter.escape(null));
    }

    @Test public void generatesSafeFilename() {
        assertEquals("__B01_", CsvExporter.safeName("./B01/"));
        assertEquals("bao_cao", CsvExporter.safeName(""));
        assertEquals(60, CsvExporter.safeName(String.join("", Collections.nCopies(80, "a"))).length());
    }
}
