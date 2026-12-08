package ru.sut.messenger.server;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Модель зарегистрированного пользователя мессенджера.
 */
public class User {

    private final String username;
    private final String salt;
    private final String passwordHash;
    private final Set<String> allowedLobbies;

    /**
     * Создает нового пользователя с заданным набором разрешенных лобби.
     *
     * @param username       уникальный логин пользователя
     * @param salt           криптографическая соль
     * @param passwordHash   хэш пароля (SHA-256)
     * @param allowedLobbies множество названий доступных лобби
     */
    public User(String username, String salt, String passwordHash, Set<String> allowedLobbies) {
        this.username = username;
        this.salt = salt;
        this.passwordHash = passwordHash;
        this.allowedLobbies = new HashSet<>(allowedLobbies);
    }

    /**
     * Возвращает логин пользователя.
     *
     * @return логин
     */
    public String getUsername() {
        return username;
    }

    /**
     * Возвращает соль пользователя.
     *
     * @return соль в формате Base64
     */
    public String getSalt() {
        return salt;
    }

    /**
     * Возвращает хэш пароля.
     *
     * @return хэш пароля в формате Base64
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Возвращает неизменяемое множество разрешенных пользователю лобби.
     *
     * @return множество названий лобби
     */
    public Set<String> getAllowedLobbies() {
        return Collections.unmodifiableSet(allowedLobbies);
    }

    /**
     * Проверяет, имеет ли пользователь доступ к указанному лобби.
     *
     * @param lobbyName название лобби
     * @return {@code true}, если доступ разрешен
     */
    public boolean hasAccessToLobby(String lobbyName) {
        return allowedLobbies.contains(lobbyName);
    }
}