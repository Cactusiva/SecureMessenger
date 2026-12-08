package ru.sut.messenger;

import org.junit.jupiter.api.Test;
import ru.sut.messenger.common.PasswordHasher;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Модульные тесты для проверки хэширования и верификации паролей.
 */
class PasswordHasherTest {

    @Test
    void generateSaltShouldReturnUniqueValues() {
        String salt1 = PasswordHasher.generateSalt();
        String salt2 = PasswordHasher.generateSalt();
        assertNotEquals(salt1, salt2);
    }

    @Test
    void verifyPasswordShouldSucceedForValidPassword() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hashPassword("secret123", salt);
        assertTrue(PasswordHasher.verifyPassword("secret123", salt, hash));
    }

    @Test
    void verifyPasswordShouldFailForWrongPasswordOrNull() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hashPassword("secret123", salt);
        assertFalse(PasswordHasher.verifyPassword("wrongPass", salt, hash));
        assertFalse(PasswordHasher.verifyPassword(null, salt, hash));
    }
}