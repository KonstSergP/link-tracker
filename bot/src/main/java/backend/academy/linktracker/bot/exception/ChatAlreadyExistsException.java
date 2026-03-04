package backend.academy.linktracker.bot.exception;

public class ChatAlreadyExistsException extends RuntimeException {
    public ChatAlreadyExistsException() {
        super("Чат уже существует");
    }
}
