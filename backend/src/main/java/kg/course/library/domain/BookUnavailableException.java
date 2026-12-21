package kg.course.library.domain;
public class BookUnavailableException extends LibraryException {

    public BookUnavailableException(String message) {
        super(message);
    }
}
