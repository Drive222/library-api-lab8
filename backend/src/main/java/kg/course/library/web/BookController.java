package kg.course.library.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kg.course.library.domain.Isbn;
import kg.course.library.entity.Book;
import kg.course.library.service.LibraryService;
import kg.course.library.service.ViewCounter;
import kg.course.library.service.OpenLibraryClient;
import kg.course.library.service.BookDetails;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping("/api/books")
@Tag(name = "Книги", description = "Каталог книг")
@Transactional(readOnly = true)
public class BookController {
    private final LibraryService library;

    private final ViewCounter viewCounter;
    private final OpenLibraryClient openLibraryClient;

    public BookController(LibraryService library, ViewCounter viewCounter, OpenLibraryClient openLibraryClient) {
        this.library = library;
        this.viewCounter = viewCounter;
        this.openLibraryClient = openLibraryClient;
    }

    private static void validatePage(Pageable pageable) {
        if (pageable.getPageNumber() < 0 || pageable.getPageSize() < 1 || pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("page должен быть >= 0, а size от 1 до 100");
        }
        for (Sort.Order order : pageable.getSort()) {
            if (!Set.of("title", "year").contains(order.getProperty())) {
                throw new IllegalArgumentException("Сортировка разрешена только по title и year");
            }
        }
    }

    @GetMapping
    @Operation(summary = "Книги по страницам: page, size, sort; q — поиск по названию")
    public PageResponse<BookResponse> list(
            @RequestParam(name = "q", required = false) String q,
            @PageableDefault(size = 10, sort = "title") Pageable pageable) {
        validatePage(pageable);
        return PageResponse.from(library.pageBooks(q, pageable), book -> BookResponse.from(book, library));
    }

    @GetMapping("/search")
    @Operation(summary = "Фильтрация книг: title, author, yearFrom, yearTo, available")
    public PageResponse<BookResponse> search(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) Integer yearFrom,
            @RequestParam(required = false) Integer yearTo,
            @RequestParam(required = false) Boolean available,
            @PageableDefault(size = 10, sort = "title") Pageable pageable) {
        validatePage(pageable);
        return PageResponse.from(library.searchBooks(title, author, yearFrom, yearTo, available, pageable),
                book -> BookResponse.from(book, library));
    }

    @GetMapping("/{isbn}")
    @Operation(summary = "Книга по ISBN")
    public BookResponse get(@PathVariable String isbn) {
        Isbn parsed = new Isbn(isbn);
        BookResponse response = BookResponse.from(library.getBook(parsed), library);
        viewCounter.increment(parsed.value());
        return response;
    }

    @GetMapping("/{isbn}/details")
    @Operation(summary = "Подробности книги из Open Library")
    public BookDetails details(@PathVariable String isbn) {
        Isbn parsed = new Isbn(isbn);
        library.getBook(parsed);
        return openLibraryClient.findByIsbn(parsed)
                .orElseThrow(() -> new kg.course.library.domain.NotFoundException("Open Library не знает книгу ISBN " + parsed.value()));
    }

    @GetMapping(value = "/{isbn}/open-library-cover", produces = MediaType.IMAGE_JPEG_VALUE)
    @Operation(summary = "Cover image streamed through the backend")
    public ResponseEntity<byte[]> openLibraryCover(@PathVariable String isbn) {
        Isbn parsed = new Isbn(isbn);
        library.getBook(parsed);
        return openLibraryClient.findCoverByIsbn(parsed)
                .map(bytes -> ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(bytes))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @Operation(summary = "Добавить книгу")
    public ResponseEntity<BookResponse> create(@Valid @RequestBody CreateBookRequest request) {
        Isbn isbn = new Isbn(request.isbn());
        if (library.findBook(isbn).isPresent()) {
            throw new IllegalStateException("Книга с ISBN " + isbn.value() + " уже есть в каталоге");
        }
        Book book = library.addBook(isbn, request.title(), request.authors(), request.year(), request.copies());
        return ResponseEntity.created(URI.create("/api/books/" + isbn.value()))
                .body(BookResponse.from(book, library));
    }

    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{isbn}")
    @Operation(summary = "Обновить книгу с проверкой version (@Version)")
    public BookResponse update(@PathVariable String isbn, @Valid @RequestBody UpdateBookRequest request) {
        Book book = library.updateBook(new Isbn(isbn), request.title(), request.year(),
                request.copies(), request.version());
        return BookResponse.from(book, library);
    }

    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{isbn}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить книгу")
    public void delete(@PathVariable String isbn) { library.removeBook(new Isbn(isbn)); }
}
