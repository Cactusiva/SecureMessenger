package ru.sut.messenger.server;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.messenger.common.Protocol;

import java.io.*;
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
     * Создает обработчик для принятого клиентского сокета.
     *
     * @param socket клиентский TCP-сокет
     * @param server ссылка на экземпляр сервера
     */
    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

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


    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }


    public String getCurrentLobby() {
        return currentLobby;
    }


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


    private void sendError(String reason) {
        sendMessage(Protocol.RESP_ERROR + Protocol.DELIMITER + reason);
    }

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