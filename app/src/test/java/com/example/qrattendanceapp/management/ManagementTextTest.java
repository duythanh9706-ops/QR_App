package com.example.qrattendanceapp.management;

import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Student;

import org.junit.Test;
import static org.junit.Assert.*;

public class ManagementTextTest {
    @Test public void vietnameseNamesMatchWithoutAccentsOrCase() {
        Student student = new Student("2024606001", "Nguyễn Minh An", "CNTT01");
        assertTrue(ManagementText.matches(student, "NGUYEN MINH"));
        assertTrue(ManagementText.matches(student, "  minh   an "));
        assertFalse(ManagementText.matches(student, "Lê Anh"));
    }

    @Test public void crossedDAndCombiningAccentsMatch() {
        Student student = new Student("SV01", "Đỗ Thu Hà", "CNTT01");
        assertTrue(ManagementText.matches(student, "do thu ha"));
        assertTrue(ManagementText.matches(student, "Đo\u0302\u0303 Thu Ha\u0300"));
    }

    @Test public void studentCodeSupportsPartialCaseInsensitiveSearch() {
        Student student = new Student("SV2024606001", "Nguyễn Minh An", "CNTT01");
        assertTrue(ManagementText.matches(student, "sv2024"));
        assertTrue(ManagementText.matches(student, "6001"));
        assertFalse(ManagementText.matches(student, "6002"));
    }

    @Test public void classCodeNameAndSemesterAreSearchable() {
        ClassModel classroom = new ClassModel("CNTT01", "Công nghệ thông tin", "Học kỳ I 2026");
        assertTrue(ManagementText.matches(classroom, "cntt01"));
        assertTrue(ManagementText.matches(classroom, "cong nghe"));
        assertTrue(ManagementText.matches(classroom, "hoc ky i"));
        assertFalse(ManagementText.matches(classroom, "HTTT"));
    }

    @Test public void nullOptionalSemesterAndEmptyQueryAreSafe() {
        ClassModel classroom = new ClassModel("A", "Lớp A", null);
        assertTrue(ManagementText.matches(classroom, ""));
        assertFalse(ManagementText.matches(classroom, "khong co"));
        assertEquals("", ManagementText.clean(null));
    }

    @Test public void inputCleansUnicodeWhitespaceWithoutRemovingNameAccents() {
        assertEquals("Nguyễn Minh An", ManagementText.clean("  Nguyễn\u00a0 Minh\nAn  "));
        assertEquals("CNTT01", ManagementText.code(" cntt01 "));
    }

    @Test public void initialsSupportSingleAndMultipleNames() {
        assertEquals("NA", ManagementText.initials(" Nguyễn Minh An "));
        assertEquals("ĐH", ManagementText.initials("Đỗ Thu Hà"));
        assertEquals("A", ManagementText.initials("An"));
        assertEquals("SV", ManagementText.initials(" "));
    }
}
