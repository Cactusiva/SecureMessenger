package ru.sut.messenger.server;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.messenger.common.PasswordHasher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Хранилище пользователей с поддержкой регистрации, аутентификации и сохранения в файл.
 */
public class UserRepository {

    private static final Logger LOGGER = LogManager.getLogger(UserRepository.class);
    private static final Set<String> DEFAULT_USER_LOBBIES = Set.of("General", "CyberSec");
    private static final Set<String> ADMIN_LOBBIES = Set.of("General", "CyberSec", "Admin");

    private final Path storagePath;
    private final Map<String, User> users = new ConcurrentHashMap<>();

    /**
     * Создает хранилище пользователей, загружает существующие записи из файла
     * и гарантирует наличие встроенной учетной записи администратора.
     *
     * @param storagePath путь к файлу хранения учетных записей (например, {@code users.txt})
     */
    public UserRepository(Path storagePath) {
        this.storagePath = storagePath;
        loadFromFile();
        ensureDefaultAdminExists();
    }

    /**
     * Регистрирует нового пользователя с базовым набором лобби и сохраняет изменения в файл.
     *
     * @param username логин нового пользователя
     * @param password пароль пользователя (не менее 4 символов)
     * @return {@code true}, если регистрация прошла успешно; {@code false}, если данные некорректны или логин занят
     */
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

    /**
     * Выполняет аутентификацию пользователя по логину и паролю.
     *
     * @param username логин пользователя
     * @param password введенный пароль
     * @return {@link Optional} с объектом {@link User} при успешной проверке, иначе пустой {@link Optional}
     */
    public Optional<User> authenticate(String username, String password) {
        User user = users.get(username);
        if (user == null) {
            return Optional.empty();
        }
        boolean valid = PasswordHasher.verifyPassword(password, user.getSalt(), user.getPasswordHash());
        return valid ? Optional.of(user) : Optional.empty();
    }

    /**
     * Возвращает отсортированный в алфавитном порядке список лобби, доступных указанному пользователю.
     *
     * @param username логин пользователя
     * @return отсортированный список названий разрешенных лобби
     */
    public List<String> getSortedAllowedLobbies(String username) {
        return Optional.ofNullable(users.get(username))
                .map(user -> user.getAllowedLobbies().stream()
                        .sorted()
                        .collect(Collectors.toList()))
                .orElse(List.of());
    }

    /**
     * Проверяет корректность логина и пароля (отсутствие служебных разделителей и минимальная длина пароля).
     *
     * @param username проверяемый логин
     * @param password проверяемый пароль
     * @return {@code true}, если учетные данные соответствуют требованиям валидации
     */
    private boolean isValidCredentials(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        boolean validUser = !username.isBlank() && !username.contains("|") && !username.contains(";");
        boolean validPass = password.length() >= 4 && !password.contains("|");
        return validUser && validPass;
    }

    /**
     * Создает встроенную учетную запись администратора {@code admin} с доступом к лобби {@code Admin},
     * если она отсутствует в хранилище.
     */
    private void ensureDefaultAdminExists() {
        if (!users.containsKey("admin")) {
            String salt = PasswordHasher.generateSalt();
            String hash = PasswordHasher.hashPassword("admin123", salt);
            users.put("admin", new User("admin", salt, hash, ADMIN_LOBBIES));
            saveToFile();
        }
    }

    /**
     * Загружает учетные записи пользователей из текстового файла хранилища.
     */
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

    /**
     * Разбирает строку файла хранилища формата {@code логин;соль;хэш;лобби1,лобби2}
     * и добавляет пользователя в карту {@code users}.
     *
     * @param line строка из файла учетных записей
     */
    private void parseAndPutUser(String line) {
        String[] parts = line.split(";");
        if (parts.length == 4) {
            Set<String> lobbies = Arrays.stream(parts[3].split(","))
                    .filter(s -> !s.isBlank())
                    .collect(Collectors.toSet());
            users.put(parts[0], new User(parts[0], parts[1], parts[2], lobbies));
        }
    }

    /**
     * Сохраняет текущую базу пользователей в текстовый файл в кодировке UTF-8.
     */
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
