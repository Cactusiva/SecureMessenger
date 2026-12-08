package ru.sut.messenger.server;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.messenger.common.PasswordHasher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class UserRepository {

    private static final Logger LOGGER = LogManager.getLogger(UserRepository.class);
    private static final Set<String> DEFAULT_USER_LOBBIES = Set.of("General", "CyberSec");
    private static final Set<String> ADMIN_LOBBIES = Set.of("General", "CyberSec", "Admin");

    private final Path storagePath;
    private final Map<String, User> users = new ConcurrentHashMap<>();

    public UserRepository(Path storagePath) {
        this.storagePath = storagePath;
        loadFromFile();
        ensureDefaultAdminExists();
    }


    public synchronized boolean register(String username, String password) {
        if (!isValidCredentials(username, password) || users.containsKey(username)) {
            return false;
        }
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hashPassword(password, salt);
        users.put(username, new User(username, salt, hash, DEFAULT_USER_LOBBIES));
        saveToFile();
        LOGGER.info("Registered new user: {}", username);
        return true;
    }


    public Optional<User> authenticate(String username, String password) {
        User user = users.get(username);
        if (user == null) {
            return Optional.empty();
        }
        boolean valid = PasswordHasher.verifyPassword(password, user.getSalt(), user.getPasswordHash());
        return valid ? Optional.of(user) : Optional.empty();
    }


    public List<String> getSortedAllowedLobbies(String username) {
        return Optional.ofNullable(users.get(username))
                .map(user -> user.getAllowedLobbies().stream()
                        .sorted()
                        .collect(Collectors.toList()))
                .orElse(List.of());
    }


    private boolean isValidCredentials(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        boolean validUser = !username.isBlank() && !username.contains("|") && !username.contains(";");
        boolean validPass = password.length() >= 4 && !password.contains("|");
        return validUser && validPass;
    }


    private void ensureDefaultAdminExists() {
        if (!users.containsKey("admin")) {
            String salt = PasswordHasher.generateSalt();
            String hash = PasswordHasher.hashPassword("admin123", salt);
            users.put("admin", new User("admin", salt, hash, ADMIN_LOBBIES));
            saveToFile();
        }
    }


    private void loadFromFile() {
        if (!Files.exists(storagePath)) {
            return;
        }
        try {
            Files.lines(storagePath, StandardCharsets.UTF_8)
                    .filter(line -> !line.isBlank())
                    .forEach(this::parseAndPutUser);
            LOGGER.info("Loaded users from file: {}", users.size());
        } catch (IOException e) {
            LOGGER.error("Error reading users file: {}", e.getMessage());
        }
    }

    private void parseAndPutUser(String line) {
        String[] parts = line.split(";");
        if (parts.length == 4) {
            Set<String> lobbies = Arrays.stream(parts[3].split(","))
                    .filter(s -> !s.isBlank())
                    .collect(Collectors.toSet());
            users.put(parts[0], new User(parts[0], parts[1], parts[2], lobbies));
        }
    }

    private void saveToFile() {
        List<String> lines = users.values().stream()
                .map(u -> String.join(";",
                        u.getUsername(),
                        u.getSalt(),
                        u.getPasswordHash(),
                        String.join(",", u.getAllowedLobbies())))
                .collect(Collectors.toList());
        try {
            Files.write(storagePath, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.error("Error saving users file: {}", e.getMessage());
        }
    }
}