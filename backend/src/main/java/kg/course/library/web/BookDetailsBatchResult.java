package kg.course.library.web;
import kg.course.library.service.BookDetails;
public record BookDetailsBatchResult(String isbn, BookDetails details, String error) {}
