package ru.sut.messenger.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Утилитный класс для безопасного хэширования и проверки паролей с использованием SHA-256 и соли.
 */
public final class PasswordHasher {

    private static final String HASH_ALGORITHM = "SHA-256";
    private static final int SALT_LENGTH_BYTES = 16;

    /**
     * Закрытый конструктор для предотвращения создания экземпляров утилитного класса.
     */
    private PasswordHasher() {
    }

    /**
     * Генерирует криптографически стойкую случайную соль длиной 16 байт.
     *
     * @return случайная соль в кодировке Base64
     */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Вычисляет криптографический хэш пароля с использованием указанной соли по алгоритму SHA-256.
     *
     * @param password исходный пароль пользователя
     * @param salt     случайная соль в кодировке Base64
     * @return хэш пароля в кодировке Base64
     * @throws IllegalStateException если алгоритм SHA-256 недоступен в текущей JVM
     */
    public static String hashPassword(String password, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            digest.update(salt.getBytes(StandardCharsets.UTF_8));
            byte[] hashedBytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashedBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Алгоритм хэширования недоступен: " + HASH_ALGORITHM, e);
        }
    }

    /**
     * Проверяет соответствие введенного пароля сохраненному эталонному хэшу с защитой от атак по времени.
     *
     * @param rawPassword  введенный пользователем пароль
     * @param salt         сохраненная соль пользователя
     * @param expectedHash эталонный хэш пароля из хранилища
     * @return {@code true}, если пароль верный; {@code false} в противном случае или при {@code null}-аргументах
     */
    public static boolean verifyPassword(String rawPassword, String salt, String expectedHash) {
        if (rawPassword == null || salt == null || expectedHash == null) {
            return false;
        }
        String actualHash = hashPassword(rawPassword, salt);
        return MessageDigest.isEqual(
                actualHash.getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8)
        );
    }
}
