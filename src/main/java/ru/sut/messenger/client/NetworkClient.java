package ru.sut.messenger.client;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;


public class NetworkClient {

    private static final Logger LOGGER = LogManager.getLogger(NetworkClient.class);

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private volatile boolean connected;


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


    public void send(String command) {
        if (connected && out != null) {
            out.println(command);
        }
    }


    public boolean isConnected() {
        return connected;
    }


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