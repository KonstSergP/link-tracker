package backend.academy.linktracker.bot.exception;

public class ChatNotExistException extends RuntimeException {
    public ChatNotExistException() {
        super("Чат не существует");
    }
}
