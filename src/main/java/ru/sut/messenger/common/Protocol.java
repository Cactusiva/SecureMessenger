package ru.sut.messenger.common;

/**
 * Константы текстового протокола обмена сообщениями между клиентом и сервером.
 */
public final class Protocol {

    /** Разделитель полей в текстовых командах и ответах протокола. */
    public static final String DELIMITER = "|";

    /** Команда регистрации нового пользователя. */
    public static final String CMD_REGISTER = "REGISTER";

    /** Команда аутентификации пользователя. */
    public static final String CMD_LOGIN = "LOGIN";

    /** Команда входа в указанное лобби. */
    public static final String CMD_JOIN = "JOIN";

    /** Команда отправки текстового сообщения в текущее лобби. */
    public static final String CMD_MSG = "MSG";

    /** Команда корректного завершения сеанса. */
    public static final String CMD_LOGOUT = "LOGOUT";

    /** Префикс ответа сервера об успешном выполнении операции. */
    public static final String RESP_OK = "OK";

    /** Префикс ответа сервера об ошибке или отказе в доступе. */
    public static final String RESP_ERROR = "ERROR";

    /** Префикс ответа сервера со списком разрешенных пользователю лобби. */
    public static final String RESP_LOBBIES = "LOBBIES";

    /** Префикс ответа сервера с входящим сообщением чата. */
    public static final String RESP_CHAT = "CHAT";

    /** Сетевой порт сервера по умолчанию. */
    public static final int DEFAULT_PORT = 8888;

    /**
     * Закрытый конструктор для предотвращения создания экземпляров утилитного класса.
     */
    private Protocol() {
    }
}
