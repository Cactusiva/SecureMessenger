package ru.sut.messenger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sut.messenger.server.User;
import ru.sut.messenger.server.UserRepository;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Модульные тесты для репозитория пользователей и разграничения доступа к лобби.
 */
class UserRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void registerAndAuthenticateUserShouldWork() {
        UserRepository repo = new UserRepository(tempDir.resolve("users.txt"));

        assertTrue(repo.register("masha", "pass1234"));
        assertFalse(repo.register("masha", "pass1234")); // повторная регистрация запрещена

        Optional<User> user = repo.authenticate("masha", "pass1234");
        assertTrue(user.isPresent());
        assertTrue(repo.authenticate("masha", "wrong").isEmpty());
    }

    @Test
    void regularUserShouldNotHaveAccessToAdminLobby() {
        UserRepository repo = new UserRepository(tempDir.resolve("users.txt"));
        repo.register("student", "12345");

        User student = repo.authenticate("student", "12345").orElseThrow();
        assertTrue(student.hasAccessToLobby("General"));
        assertFalse(student.hasAccessToLobby("Admin"));
        assertEquals(List.of("CyberSec", "General"), repo.getSortedAllowedLobbies("student"));
    }

    @Test
    void defaultAdminShouldHaveAccessToAdminLobby() {
        UserRepository repo = new UserRepository(tempDir.resolve("users.txt"));

        User admin = repo.authenticate("admin", "admin123").orElseThrow();
        assertTrue(admin.hasAccessToLobby("Admin"));
    }
}