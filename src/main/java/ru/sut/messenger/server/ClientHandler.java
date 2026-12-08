package ru.sut.messenger.server;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.messenger.common.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Обработчик сетевого соединения для одного клиента, выполняемый в отдельном потоке.
 */
public class ClientHandler implements Runnable {

    private static final Logger LOGGER = LogManager.getLogger(ClientHandler.class);

    private final Socket socket;
    private final ChatServer server;
    private PrintWriter out;
    private User currentUser;
    private String currentLobby;

    /**
     * Создает обработчик для принятого клиентского TCP-сокета.
     *
     * @param socket сокет подключившегося клиента
     * @param server ссылка на главный экземпляр сервера {@link ChatServer}
     */
    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    /**
     * Основной цикл потока обработки клиента: открывает потоки ввода-вывода,
     * построчно считывает команды протокола и закрывает соединение при выходе или обрыве связи.
     */
    @Override
    public void run() {
        String remoteAddress = socket.getRemoteSocketAddress().toString();
        LOGGER.info("New connection: {}", remoteAddress);

        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter writer = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            this.out = writer;
            String line;
            while ((line = in.readLine()) != null) {
                handleCommand(line);
            }
        } catch (IOException e) {
            LOGGER.warn("Connection with {} lost: {}", remoteAddress, e.getMessage());
        } finally {
            disconnect();
        }
    }

    /**
     * Отправляет текстовый пакет протокола данному клиенту.
     *
     * @param message сформированная строка ответа сервера
     */
    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    /**
     * Возвращает имя лобби, в котором в данный момент находится клиент.
     *
     * @return название текущего лобби или {@code null}, если лобби еще не выбрано
     */
    public String getCurrentLobby() {
        return currentLobby;
    }

    /**
     * Разбирает входящую строку команды и передает управление соответствующему обработчику.
     *
     * @param rawLine исходная строка, полученная от клиента
     */
    private void handleCommand(String rawLine) {
        String[] parts = rawLine.split("\\" + Protocol.DELIMITER, 3);
        String command = parts[0];

        switch (command) {
            case Protocol.CMD_REGISTER -> processRegister(parts);
            case Protocol.CMD_LOGIN -> processLogin(parts);
            case Protocol.CMD_JOIN -> processJoin(parts);
            case Protocol.CMD_MSG -> processChatMessage(parts);
            case Protocol.CMD_LOGOUT -> disconnect();
            default -> sendError("Неизвестная команда");
        }
    }

    /**
     * Обрабатывает команду регистрации нового пользователя {@code REGISTER}.
     *
     * @param parts части команды, разделенные {@link Protocol#DELIMITER}
     */
    private void processRegister(String[] parts) {
        if (parts.length < 3) {
            sendError("Неверный формат команды регистрации");
            return;
        }
        boolean success = server.getUserRepository().register(parts[1], parts[2]);
        if (success) {
            sendMessage(Protocol.RESP_OK + Protocol.DELIMITER + "Регистрация успешна. Выполните вход.");
        } else {
            sendError("Логин занят или пароль короче 4 символов");
        }
    }

    /**
     * Обрабатывает команду аутентификации {@code LOGIN} и отправляет клиенту список разрешенных лобби.
     *
     * @param parts части команды, разделенные {@link Protocol#DELIMITER}
     */
    private void processLogin(String[] parts) {
        if (parts.length < 3) {
            sendError("Неверный формат команды входа");
            return;
        }
        Optional<User> authenticated = server.getUserRepository().authenticate(parts[1], parts[2]);
        if (authenticated.isEmpty()) {
            LOGGER.warn("Failed login attempt for username: {}", parts[1]);
            sendError("Неверный логин или пароль");
            return;
        }
        this.currentUser = authenticated.get();
        String lobbiesCsv = String.join(",",
                server.getUserRepository().getSortedAllowedLobbies(currentUser.getUsername()));
        sendMessage(Protocol.RESP_OK + Protocol.DELIMITER + "Вход выполнен");
        sendMessage(Protocol.RESP_LOBBIES + Protocol.DELIMITER + lobbiesCsv);
        LOGGER.info("User {} authenticated successfully", currentUser.getUsername());
    }

    /**
     * Обрабатывает команду входа в лобби {@code JOIN} с проверкой прав доступа пользователя.
     *
     * @param parts части команды, разделенные {@link Protocol#DELIMITER}
     */
    private void processJoin(String[] parts) {
        if (currentUser == null) {
            sendError("Сначала выполните вход");
            return;
        }
        if (parts.length < 2 || parts[1].isBlank()) {
            sendError("Не указано имя лобби");
            return;
        }
        String targetLobby = parts[1];
        if (!currentUser.hasAccessToLobby(targetLobby)) {
            LOGGER.warn("Access denied: {} tried to join lobby {}", currentUser.getUsername(), targetLobby);
            sendError("Доступ к лобби " + targetLobby + " запрещен");
            return;
        }
        this.currentLobby = targetLobby;
        sendMessage(Protocol.RESP_OK + Protocol.DELIMITER + "Вы вошли в лобби: " + targetLobby);
        server.broadcastToLobby(targetLobby, "Система",
                "Пользователь " + currentUser.getUsername() + " присоединился к лобби");
    }

    /**
     * Обрабатывает команду отправки сообщения {@code MSG} и рассылает его участникам текущего лобби.
     *
     * @param parts части команды, разделенные {@link Protocol#DELIMITER}
     */
    private void processChatMessage(String[] parts) {
        if (currentUser == null || currentLobby == null) {
            sendError("Сначала войдите в систему и выберите лобби");
            return;
        }
        if (parts.length < 2 || parts[1].isBlank()) {
            return;
        }
        String text = parts.length == 3 ? parts[1] + Protocol.DELIMITER + parts[2] : parts[1];
        server.broadcastToLobby(currentLobby, currentUser.getUsername(), text);
    }

    /**
     * Отправляет клиенту сообщение об ошибке с префиксом {@link Protocol#RESP_ERROR}.
     *
     * @param reason текстовое описание причины ошибки
     */
    private void sendError(String reason) {
        sendMessage(Protocol.RESP_ERROR + Protocol.DELIMITER + reason);
    }

    /**
     * Завершает сеанс клиента, удаляет его из списка активных подключений сервера и закрывает сокет.
     */
    private void disconnect() {
        server.removeClient(this);
        if (currentUser != null) {
            LOGGER.info("User {} disconnected", currentUser.getUsername());
            currentUser = null;
        }
        try {
            if (!socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            LOGGER.error("Error closing socket: {}", e.getMessage());
        }
    }
}
