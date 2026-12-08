package ru.sut.messenger.client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import ru.sut.messenger.common.Protocol;

import java.io.IOException;
import java.util.Arrays;

/**
 * Графическое клиентское приложение мессенджера на базе JavaFX.
 */
public class MessengerApp extends Application {

    private final NetworkClient networkClient = new NetworkClient();

    private Stage primaryStage;
    private TextField hostField;
    private TextField portField;
    private TextField loginField;
    private PasswordField passwordField;
    private Label authStatusLabel;

    private ListView<String> lobbyListView;
    private TextArea chatArea;
    private TextField messageField;
    private Label chatStatusLabel;
    private String currentUsername;

    /**
     * Инициализирует главное окно JavaFX-приложения и отображает экран авторизации.
     *
     * @param stage главное окно (сцена) JavaFX
     */
    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle("SecureMessenger — Клиент");
        stage.setOnCloseRequest(event -> networkClient.disconnect());
        showAuthScene();
        stage.show();
    }

    /**
     * Формирует и отображает сцену подключения к серверу, входа и регистрации пользователя.
     */
    private void showAuthScene() {
        hostField = new TextField("127.0.0.1");
        portField = new TextField(String.valueOf(Protocol.DEFAULT_PORT));
        loginField = new TextField();
        loginField.setPromptText("Введите логин");
        passwordField = new PasswordField();
        passwordField.setPromptText("Минимум 4 символа");
        authStatusLabel = new Label("Введите данные для входа или регистрации");

        Button loginButton = new Button("Войти");
        loginButton.setOnAction(e -> sendAuthRequest(Protocol.CMD_LOGIN));

        Button registerButton = new Button("Регистрация");
        registerButton.setOnAction(e -> sendAuthRequest(Protocol.CMD_REGISTER));

        HBox buttons = new HBox(10, loginButton, registerButton);
        buttons.setAlignment(Pos.CENTER);

        VBox root = new VBox(10,
                new Label("Адрес сервера:"), hostField,
                new Label("Порт:"), portField,
                new Label("Логин:"), loginField,
                new Label("Пароль:"), passwordField,
                buttons,
                authStatusLabel
        );
        root.setPadding(new Insets(20));
        primaryStage.setScene(new Scene(root, 360, 380));
    }

    /**
     * Формирует и отображает главное окно чата со списком доступных лобби и областью переписки.
     */
    private void showChatScene() {
        lobbyListView = new ListView<>();
        lobbyListView.setPrefWidth(160);
        lobbyListView.setOnMouseClicked(e -> {
            String selected = lobbyListView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                joinLobby(selected);
            }
        });

        TextField customLobbyField = new TextField();
        customLobbyField.setPromptText("Имя лобби...");
        Button customJoinBtn = new Button("Войти в лобби");
        customJoinBtn.setMaxWidth(Double.MAX_VALUE);
        customJoinBtn.setOnAction(e -> {
            String name = customLobbyField.getText().trim();
            if (!name.isEmpty()) {
                joinLobby(name);
                customLobbyField.clear();
            }
        });

        VBox leftPanel = new VBox(8, new Label("Доступные лобби:"), lobbyListView, customLobbyField, customJoinBtn);
        leftPanel.setPadding(new Insets(10));

        chatArea = new TextArea();
        chatArea.setEditable(false);
        chatArea.setWrapText(true);

        messageField = new TextField();
        messageField.setPromptText("Введите сообщение...");
        messageField.setOnAction(e -> sendChatMessage());
        HBox.setHgrow(messageField, Priority.ALWAYS);

        Button sendButton = new Button("Отправить");
        sendButton.setOnAction(e -> sendChatMessage());

        HBox bottomPanel = new HBox(8, messageField, sendButton);
        bottomPanel.setPadding(new Insets(10));

        chatStatusLabel = new Label("Пользователь: " + currentUsername + " | Выберите лобби");
        Button logoutButton = new Button("Выход");
        logoutButton.setOnAction(e -> logout());

        HBox topPanel = new HBox(15, chatStatusLabel, logoutButton);
        topPanel.setAlignment(Pos.CENTER_LEFT);
        topPanel.setPadding(new Insets(10));

        BorderPane root = new BorderPane();
        root.setTop(topPanel);
        root.setLeft(leftPanel);
        root.setCenter(chatArea);
        root.setBottom(bottomPanel);

        primaryStage.setScene(new Scene(root, 720, 480));
    }

    /**
     * Отправляет на сервер запрос авторизации или регистрации с введенными логином и паролем.
     *
     * @param command команда протокола ({@link Protocol#CMD_LOGIN} или {@link Protocol#CMD_REGISTER})
     */
    private void sendAuthRequest(String command) {
        String login = loginField.getText().trim();
        String password = passwordField.getText();
        if (login.isEmpty() || password.isEmpty()) {
            authStatusLabel.setText("Заполните логин и пароль");
            return;
        }
        if (!ensureConnected()) {
            return;
        }
        this.currentUsername = login;
        networkClient.send(String.join(Protocol.DELIMITER, command, login, password));
    }

    /**
     * Проверяет наличие активного подключения к серверу и при необходимости устанавливает его.
     *
     * @return {@code true}, если соединение установлено успешно
     */
    private boolean ensureConnected() {
        if (networkClient.isConnected()) {
            return true;
        }
        try {
            String host = hostField.getText().trim();
            int port = Integer.parseInt(portField.getText().trim());
            networkClient.connect(host, port, this::handleServerMessage, this::handleDisconnect);
            return true;
        } catch (NumberFormatException e) {
            authStatusLabel.setText("Ошибка: порт должен быть числом");
        } catch (IOException e) {
            authStatusLabel.setText("Не удалось подключиться к серверу");
        }
        return false;
    }

    /**
     * Отправляет серверу запрос на подключение к указанному лобби.
     *
     * @param lobbyName название лобби
     */
    private void joinLobby(String lobbyName) {
        networkClient.send(Protocol.CMD_JOIN + Protocol.DELIMITER + lobbyName);
    }

    /**
     * Отправляет введенное пользователем текстовое сообщение в текущее лобби и очищает поле ввода.
     */
    private void sendChatMessage() {
        String text = messageField.getText().trim();
        if (!text.isEmpty()) {
            networkClient.send(Protocol.CMD_MSG + Protocol.DELIMITER + text);
            messageField.clear();
        }
    }

    /**
     * Корректно завершает сеанс пользователя и возвращает интерфейс на экран авторизации.
     */
    private void logout() {
        networkClient.send(Protocol.CMD_LOGOUT);
        networkClient.disconnect();
        showAuthScene();
    }

    /**
     * Обрабатывает входящий пакет от сервера в потоке графического интерфейса JavaFX.
     *
     * @param rawMessage сырая строка ответа, полученная от сервера
     */
    private void handleServerMessage(String rawMessage) {
        Platform.runLater(() -> {
            String[] parts = rawMessage.split("\\" + Protocol.DELIMITER, 3);
            String type = parts[0];

            switch (type) {
                case Protocol.RESP_LOBBIES -> openChatWithLobbies(parts.length > 1 ? parts[1] : "");
                case Protocol.RESP_CHAT -> appendChatMessage(parts);
                case Protocol.RESP_OK -> showStatusMessage(parts.length > 1 ? parts[1] : "OK");
                case Protocol.RESP_ERROR -> showStatusMessage("Ошибка: " + (parts.length > 1 ? parts[1] : ""));
                default -> showStatusMessage(rawMessage);
            }
        });
    }

    /**
     * Переключает окно на сцену чата и заполняет список доступных пользователю лобби.
     *
     * @param lobbiesCsv строка с названиями лобби, разделенными запятой
     */
    private void openChatWithLobbies(String lobbiesCsv) {
        showChatScene();
        lobbyListView.getItems().clear();
        Arrays.stream(lobbiesCsv.split(","))
                .filter(s -> !s.isBlank())
                .forEach(lobbyListView.getItems()::add);
    }

    /**
     * Добавляет входящее сообщение чата в текстовую область переписки.
     *
     * @param parts части пакета {@code CHAT|лобби|автор: текст}
     */
    private void appendChatMessage(String[] parts) {
        if (chatArea != null && parts.length >= 3) {
            chatArea.appendText("[" + parts[1] + "] " + parts[2] + "\n");
        }
    }

    /**
     * Отображает системное уведомление или сообщение об ошибке на текущей активной сцене.
     *
     * @param text текст статусного сообщения
     */
    private void showStatusMessage(String text) {
        if (chatArea != null && primaryStage.getScene().getRoot() instanceof BorderPane) {
            chatStatusLabel.setText("Пользователь: " + currentUsername + " | " + text);
            chatArea.appendText("[Система] " + text + "\n");
        } else if (authStatusLabel != null) {
            authStatusLabel.setText(text);
        }
    }

    /**
     * Обрабатывает разрыв соединения с сервером и возвращает пользователя на экран входа.
     */
    private void handleDisconnect() {
        Platform.runLater(() -> {
            showAuthScene();
            authStatusLabel.setText("Соединение с сервером закрыто");
        });
    }

    /**
     * Запускает графическое приложение JavaFX.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        launch(args);
    }
}
