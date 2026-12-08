package ru.sut.messenger.client;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Сетевой клиент для обмена текстовыми сообщениями с сервером по протоколу TCP/IP.
 */
public class NetworkClient {

    private static final Logger LOGGER = LogManager.getLogger(NetworkClient.class);

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private volatile boolean connected;

    /**
     * Устанавливает TCP-соединение с сервером и запускает фоновый поток приема сообщений.
     *
     * @param host         IP-адрес или доменное имя сервера
     * @param port         номер TCP-порта сервера
     * @param onMessage    обработчик входящих текстовых сообщений от сервера
     * @param onDisconnect обработчик события разрыва соединения
     * @throws IOException если не удалось установить соединение с сервером
     */
    public void connect(String host, int port, Consumer<String> onMessage, Runnable onDisconnect) throws IOException {
        this.socket = new Socket(host, port);
        this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.connected = true;

        Thread listenerThread = new Thread(() -> listenServer(onMessage, onDisconnect), "ServerListener");
        listenerThread.setDaemon(true);
        listenerThread.start();
        LOGGER.info("Connected to server {}:{}", host, port);
    }

    /**
     * Отправляет текстовую команду на сервер при наличии активного соединения.
     *
     * @param command строка команды протокола
     */
    public void send(String command) {
        if (connected && out != null) {
            out.println(command);
        }
    }

    /**
     * Возвращает текущее состояние сетевого подключения.
     *
     * @return {@code true}, если соединение с сервером активно
     */
    public boolean isConnected() {
        return connected;
    }

    /**
     * Закрывает клиентский сокет и сбрасывает флаг активного соединения.
     */
    public void disconnect() {
        connected = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            LOGGER.error("Error closing client socket: {}", e.getMessage());
        }
    }

    /**
     * Фоновый цикл чтения строк из входящего потока сервера.
     *
     * @param onMessage    обработчик каждой полученной строки
     * @param onDisconnect обработчик завершения соединения
     */
    private void listenServer(Consumer<String> onMessage, Runnable onDisconnect) {
        try {
            String line;
            while (connected && (line = in.readLine()) != null) {
                onMessage.accept(line);
            }
        } catch (IOException e) {
            if (connected) {
                LOGGER.warn("Connection to server lost: {}", e.getMessage());
            }
        } finally {
            disconnect();
            onDisconnect.run();
        }
    }
}
