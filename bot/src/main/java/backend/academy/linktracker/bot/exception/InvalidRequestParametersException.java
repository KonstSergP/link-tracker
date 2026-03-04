package backend.academy.linktracker.bot.exception;

public class InvalidRequestParametersException extends RuntimeException {
    public InvalidRequestParametersException() {
        super("Некорректные параметры запроса");
    }
}
