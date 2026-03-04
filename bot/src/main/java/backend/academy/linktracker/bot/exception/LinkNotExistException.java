package backend.academy.linktracker.bot.exception;

public class LinkNotExistException extends RuntimeException {
    public LinkNotExistException() {
        super("Ссылка не найдена");
    }
}
