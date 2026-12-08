package ru.sut.messenger.common;

/**
 * Константы текстового протокола обмена сообщениями между клиентом и сервером.
 */
public final class Protocol {

    /**
     * Разделитель полей в сетевом сообщении.
     */
    public static final String DELIMITER = "|";

    /**
     * Команда регистрации нового пользователя.
     */
    public static final String CMD_REGISTER = "REGISTER";

    /**
     * Команда авторизации пользователя.
     */
    public static final String CMD_LOGIN = "LOGIN";

    /**
     * Команда входа в выбранное лобби.
     */
    public static final String CMD_JOIN = "JOIN";

    /**
     * Команда отправки текстового сообщения в текущее лобби.
     */
    public static final String CMD_MSG = "MSG";

    /**
     * Команда отключения от сервера.
     */
    public static final String CMD_LOGOUT = "LOGOUT";

    /**
     * Ответ сервера об успешной операции.
     */
    public static final String RESP_OK = "OK";

    /**
     * Ответ сервера об ошибке.
     */
    public static final String RESP_ERROR = "ERROR";

    /**
     * Передача списка разрешенных пользователю лобби.
     */
    public static final String RESP_LOBBIES = "LOBBIES";

    /**
     * Входящее сообщение чата от сервера.
     */
    public static final String RESP_CHAT = "CHAT";

    /**
     * Порт сервера по умолчанию.
     */
    public static final int DEFAULT_PORT = 8888;

    /**
     * Приватный конструктор для предотвращения создания экземпляров утилитного класса.
     */
    private Protocol() {
    }
}