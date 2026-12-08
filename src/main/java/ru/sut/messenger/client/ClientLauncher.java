package ru.sut.messenger.client;

/**
 * Класс-обертка для корректного запуска JavaFX-приложения из исполняемого JAR-файла.
 */
public class ClientLauncher {

    /**
     * Точка входа для запуска клиентского приложения без явного указания параметров {@code --module-path}.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        MessengerApp.main(args);
    }
}
