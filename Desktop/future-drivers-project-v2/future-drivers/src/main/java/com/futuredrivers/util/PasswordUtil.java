package com.futuredrivers.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 210000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    private PasswordUtil() {
    }

    // Genera el hash seguro de una contraseña
    public static String generarHash(String password) throws Exception {

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                "La contraseña no puede estar vacía."
            );
        }

        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);

        byte[] hash = calcularHash(password, salt, ITERATIONS);

        return "pbkdf2$" + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    // Verifica una contraseña contra el hash almacenado
    public static boolean verificar(String password, String hashGuardado)
            throws Exception {

        if (password == null || hashGuardado == null) {
            return false;
        }

        String[] partes = hashGuardado.split("\\$");

        if (partes.length != 4 || !"pbkdf2".equals(partes[0])) {
            return false;
        }

        int iteraciones = Integer.parseInt(partes[1]);

        if (iteraciones < 100000 || iteraciones > 1000000) {
            return false;
        }

        byte[] salt = Base64.getDecoder().decode(partes[2]);
        byte[] hashOriginal = Base64.getDecoder().decode(partes[3]);

        byte[] hashCalculado = calcularHash(
            password,
            salt,
            iteraciones
        );

        return MessageDigest.isEqual(hashOriginal, hashCalculado);
    }

    private static byte[] calcularHash(
            String password,
            byte[] salt,
            int iteraciones) throws Exception {

        PBEKeySpec spec = new PBEKeySpec(
            password.toCharArray(),
            salt,
            iteraciones,
            KEY_LENGTH
        );

        try {
            SecretKeyFactory factory =
                SecretKeyFactory.getInstance(ALGORITHM);

            return factory.generateSecret(spec).getEncoded();

        } finally {
            spec.clearPassword();
        }
    }
}
