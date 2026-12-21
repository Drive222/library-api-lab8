package kg.course.library.domain;
public class LimitExceededException extends LibraryException {

    public LimitExceededException(String message) {
        super(message);
    }
}