package com.example.qrattendanceapp.attendance;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** CSV serialization shared by the history and statistics screens. */
public final class CsvExporter {
    private CsvExporter() { }

    public static void writeHistory(OutputStream output, AttendanceReport report) throws IOException {
        Writer writer = new OutputStreamWriter(output, StandardCharsets.UTF_8);
        writer.write('\uFEFF'); // Excel recognizes UTF-8 Vietnamese text.
        line(writer, "Mã lớp", "Mã buổi", "Ngày", "Mã sinh viên", "Họ tên", "Thời gian ghi nhận", "Trạng thái", "Ghi nhận");
        for (AttendanceReport.Row row : report.rows) {
            line(writer, report.classCode, report.sessionCode, report.date, row.studentCode,
                    row.studentName, row.time, row.present ? AttendanceReport.PRESENT : AttendanceReport.ABSENT,
                    row.recordId == 0 ? "Chưa ghi nhận" : "Đã ghi nhận");
        }
        writer.flush();
    }

    public static void writeStatistics(OutputStream output, List<AttendanceReport> reports) throws IOException {
        Writer writer = new OutputStreamWriter(output, StandardCharsets.UTF_8);
        writer.write('\uFEFF');
        line(writer, "Mã lớp", "Mã buổi", "Ngày", "Tổng lượt", "Có mặt", "Vắng", "Tỷ lệ (%)");
        for (AttendanceReport report : reports) {
            line(writer, report.classCode, report.sessionCode, report.date, Integer.toString(report.rows.size()),
                    Integer.toString(report.present), Integer.toString(report.absent),
                    report.rows.isEmpty() ? "" : Integer.toString(AttendanceReport.percent(report.present, report.rows.size())));
        }
        AttendanceReport.Totals totals = new AttendanceReport.Totals(reports);
        if (!reports.isEmpty()) {
            line(writer, reports.get(0).classCode, "TỔNG", "", Long.toString(totals.total()),
                    Long.toString(totals.present), Long.toString(totals.absent),
                    totals.total() == 0 ? "" : Integer.toString(totals.percent()));
        }
        writer.flush();
    }

    private static void line(Writer writer, String... values) throws IOException {
        for (int i = 0; i < values.length; i++) {
            if (i != 0) writer.write(',');
            writer.write(escape(values[i]));
        }
        writer.write("\r\n");
    }

    static String escape(String value) {
        if (value == null) value = "";
        // Spreadsheet applications may evaluate untrusted cells as formulas even if quoted.
        String trimmed = value.trim();
        if ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
                || value.startsWith("\t") || value.startsWith("\r") || value.startsWith("\n")) {
            value = "'" + value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }

    static String safeName(String value) {
        String name = value == null ? "" : value.replaceAll("[^A-Za-z0-9_-]", "_");
        if (name.length() > 60) name = name.substring(0, 60);
        return name.isEmpty() ? "bao_cao" : name;
    }
}
