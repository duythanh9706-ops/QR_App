package com.example.qrattendanceapp.auth;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class PasswordHasherTest {
    @Test public void saltIsRandomAndSixteenBytes() {
        byte[] first = PasswordHasher.createSalt();
        byte[] second = PasswordHasher.createSalt();
        assertEquals(16, first.length);
        assertFalse(Arrays.equals(first, second));
    }

    @Test public void hashIsDeterministicWithSameSaltAndChangesWithPassword() {
        byte[] salt = PasswordHasher.createSalt();
        byte[] expected = PasswordHasher.hash("Mật khẩu thử", salt);
        assertEquals(32, expected.length);
        assertArrayEquals(expected, PasswordHasher.hash("Mật khẩu thử", salt));
        assertFalse(Arrays.equals(expected, PasswordHasher.hash("Mật khẩu sai", salt)));
        assertFalse(Arrays.equals(expected, PasswordHasher.hash("Mật khẩu thử", PasswordHasher.createSalt())));
    }
}
