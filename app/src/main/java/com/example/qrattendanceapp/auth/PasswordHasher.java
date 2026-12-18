package com.example.qrattendanceapp.auth;

import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.crypto.generators.PKCS5S2ParametersGenerator;
import org.bouncycastle.crypto.params.KeyParameter;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;

public final class PasswordHasher {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int SALT_BYTES = 16;
    private static final int ITERATIONS = 600_000;
    private static final int HASH_BITS = 256;

    private PasswordHasher() {
    }

    public static byte[] createSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return salt;
    }

    public static byte[] hash(String password, byte[] salt) {
        byte[] passwordBytes = password.getBytes(StandardCharsets.UTF_8);
        try {
            PKCS5S2ParametersGenerator generator =
                    new PKCS5S2ParametersGenerator(new SHA256Digest());
            generator.init(passwordBytes, salt, ITERATIONS);
            return ((KeyParameter) generator.generateDerivedParameters(HASH_BITS)).getKey();
        } finally {
            Arrays.fill(passwordBytes, (byte) 0);
        }
    }
}