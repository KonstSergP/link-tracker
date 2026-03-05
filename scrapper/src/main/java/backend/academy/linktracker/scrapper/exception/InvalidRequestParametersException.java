package backend.academy.linktracker.scrapper.exception;

public class InvalidRequestParametersException extends RuntimeException {
    public InvalidRequestParametersException() {
        super("Некорректные параметры запроса");
    }
}
