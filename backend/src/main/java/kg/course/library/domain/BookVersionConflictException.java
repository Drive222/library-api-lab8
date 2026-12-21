package kg.course.library.domain;

public class BookVersionConflictException extends RuntimeException {
    public BookVersionConflictException(String message) { super(message); }
}
