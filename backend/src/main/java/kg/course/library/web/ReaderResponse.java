package kg.course.library.web;
import kg.course.library.entity.Reader;

public record ReaderResponse(String cardNumber, String fullName, String category) {

    public static ReaderResponse from(Reader reader) {
        return new ReaderResponse(reader.getCardNumber(), reader.getFullName(), reader.getCategory().name());
    }
}