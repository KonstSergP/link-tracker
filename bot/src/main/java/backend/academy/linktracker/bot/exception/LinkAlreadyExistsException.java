package backend.academy.linktracker.bot.exception;

public class LinkAlreadyExistsException extends RuntimeException {
    public LinkAlreadyExistsException() {
        super("Ссылка уже существует");
    }
}
