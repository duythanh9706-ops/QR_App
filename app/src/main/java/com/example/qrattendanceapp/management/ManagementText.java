package com.example.qrattendanceapp.management;

import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Student;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Shared input/search rules. Stored names retain Vietnamese accents. */
public final class ManagementText {
    private static final Pattern SPACE = Pattern.compile("[\\s\\p{Z}]+");
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    private ManagementText() { }

    public static String clean(String value) {
        return value == null ? "" : SPACE.matcher(value).replaceAll(" ").trim();
    }

    public static String code(String value) {
        return clean(value).toUpperCase(Locale.ROOT);
    }

    public static String searchKey(String value) {
        String text = Normalizer.normalize(clean(value), Normalizer.Form.NFD);
        return MARKS.matcher(text).replaceAll("")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }

    public static boolean matches(ClassModel item, String query) {
        String key = searchKey(query);
        return searchKey(item.getClassCode()).contains(key)
                || searchKey(item.getClassName()).contains(key)
                || searchKey(item.getSemester()).contains(key);
    }

    public static boolean matches(Student item, String query) {
        String key = searchKey(query);
        return searchKey(item.getStudentCode()).contains(key)
                || searchKey(item.getFullName()).contains(key);
    }

    public static String initials(String name) {
        String cleaned = clean(name);
        if (cleaned.isEmpty()) return "SV";
        String[] words = cleaned.split(" ");
        String first = new String(Character.toChars(words[0].codePointAt(0)));
        String last = words.length > 1
                ? new String(Character.toChars(words[words.length - 1].codePointAt(0))) : "";
        return (first + last).toUpperCase(Locale.ROOT);
    }
}
