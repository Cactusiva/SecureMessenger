package ru.sut.messenger.server;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.messenger.common.Protocol;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Многопоточный TCP-сервер мессенджера с поддержкой регистрации и лобби.
 */
public class ChatServer {

    private static final Logger LOGGER = LogManager.getLogger(ChatServer.class);

    private final int port;
    private final UserRepository userRepository;
    private final Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();
    private final ExecutorService clientPool = Executors.newCachedThreadPool();

    /**
     * Создает экземпляр сервера мессенджера.
     *
     * @param port        TCP-порт для приема входящих подключений
     * @param storagePath путь к файлу базы данных пользователей
     */
    public ChatServer(int port, Path storagePath) {
        this.port = port;
        this.userRepository = new UserRepository(storagePath);
    }

    /**
     * Запускает серверный сокет и в цикле принимает подключения клиентов,
     * передавая каждого клиента в пул потоков.
     */
    public void start() {
        LOGGER.info("Starting messenger server on port {}...", port);
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (!serverSocket.isClosed()) {
                Socket clientSocket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(clientSocket, this);
                clients.add(handler);
                clientPool.execute(handler);
            }
        } catch (IOException e) {
            LOGGER.error("Critical server error: {}", e.getMessage());
        } finally {
            clientPool.shutdown();
        }
    }

    /**
     * Рассылает сообщение всем подключенным клиентам, находящимся в указанном лобби.
     *
     * @param lobbyName название целевого лобби
     * @param sender    имя отправителя сообщения
     * @param text      текст сообщения
     */
    public void broadcastToLobby(String lobbyName, String sender, String text) {
        String packet = String.join(Protocol.DELIMITER, Protocol.RESP_CHAT, lobbyName, sender + ": " + text);
        clients.stream()
                .filter(client -> lobbyName.equals(client.getCurrentLobby()))
                .forEach(client -> client.sendMessage(packet));
    }

    /**
     * Удаляет отключившегося клиента из множества активных подключений.
     *
     * @param handler обработчик отключившегося клиента
     */
    public void removeClient(ClientHandler handler) {
        clients.remove(handler);
    }

    /**
     * Возвращает хранилище пользователей сервера.
     *
     * @return экземпляр {@link UserRepository}
     */
    public UserRepository getUserRepository() {
        return userRepository;
    }

    /**
     * Точка входа для запуска серверного приложения из консоли.
     *
     * @param args аргументы командной строки (первым аргументом можно указать номер порта)
     */
    public static void main(String[] args) {
        int port = Protocol.DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                LOGGER.warn("Invalid port '{}', using default port {}", args[0], port);
            }
        }
        new ChatServer(port, Path.of("users.txt")).start();
    }
}
