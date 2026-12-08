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
     * Создает объект пользователя с указанными учетными данными и списком разрешенных лобби.
     *
     * @param username       уникальный логин пользователя
     * @param salt           индивидуальная криптографическая соль
     * @param passwordHash   хэш пароля SHA-256
     * @param allowedLobbies множество имен лобби, доступных пользователю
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
     * @return имя пользователя
     */
    public String getUsername() {
        return username;
    }

    /**
     * Возвращает криптографическую соль пользователя.
     *
     * @return соль в формате Base64
     */
    public String getSalt() {
        return salt;
    }

    /**
     * Возвращает сохраненный хэш пароля пользователя.
     *
     * @return хэш пароля SHA-256 в формате Base64
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Возвращает неизменяемое множество разрешенных пользователю лобби.
     *
     * @return неизменяемое множество имен лобби
     */
    public Set<String> getAllowedLobbies() {
        return Collections.unmodifiableSet(allowedLobbies);
    }

    /**
     * Проверяет, имеет ли пользователь право доступа к указанному лобби.
     *
     * @param lobbyName название проверяемого лобби
     * @return {@code true}, если доступ к лобби разрешен; {@code false} в противном случае
     */
    public boolean hasAccessToLobby(String lobbyName) {
        return allowedLobbies.contains(lobbyName);
    }
}
