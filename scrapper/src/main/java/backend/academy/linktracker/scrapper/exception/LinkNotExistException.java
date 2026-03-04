package backend.academy.linktracker.scrapper.exception;

public class LinkNotExistException extends RuntimeException {
    public LinkNotExistException() {
        super("Ссылка не найдена");
    }
}
