package kg.course.library.web;
import kg.course.library.entity.Book;
import kg.course.library.entity.Author;
import kg.course.library.service.LibraryService;

import java.util.List;

public record BookResponse(String isbn, String title, List<String> authors, int year,
                           int totalCopies, int availableCopies, long version) {

    public static BookResponse from(Book book, LibraryService library) {
        return new BookResponse(
                book.getIsbn().value(),
                book.getTitle(),
                book.getAuthors().stream().map(Author::getName).toList(),
                book.getYear(),
                book.getCopies(),
                library.availableCopies(book.getIsbn()),
                book.getVersion());
    }
}