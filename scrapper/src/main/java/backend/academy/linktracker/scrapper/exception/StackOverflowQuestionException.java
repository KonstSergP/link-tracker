package backend.academy.linktracker.scrapper.exception;

public class StackOverflowQuestionException extends RuntimeException {
    public StackOverflowQuestionException() {
        super("Ошибка связи с StackOverflow");
    }
}
