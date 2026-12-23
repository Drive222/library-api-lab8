package kg.course.library.service;

import kg.course.library.domain.Isbn;
import kg.course.library.domain.BookUnavailableException;
import kg.course.library.domain.LimitExceededException;
import kg.course.library.domain.NotFoundException;
import kg.course.library.domain.OverdueException;
import kg.course.library.domain.BookVersionConflictException;
import kg.course.library.repository.BookSpecifications;
import kg.course.library.repository.LoanSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import kg.course.library.entity.Author;
import kg.course.library.entity.Book;
import kg.course.library.entity.Reader;
import kg.course.library.entity.Loan;

import kg.course.library.repository.AuthorRepository;
import kg.course.library.repository.BookRepository;
import kg.course.library.repository.ReaderRepository;
import kg.course.library.repository.LoanRepository;
import kg.course.library.events.LoanChangedEvent;
import org.springframework.context.ApplicationEventPublisher;

import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class LibraryService {

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final ReaderRepository readerRepository;
    private final LoanRepository loanRepository;
    private final ApplicationEventPublisher eventPublisher;

    public LibraryService(
            BookRepository bookRepository,
            AuthorRepository authorRepository,
            ReaderRepository readerRepository,
            LoanRepository loanRepository,
            ApplicationEventPublisher eventPublisher) {

        this.bookRepository = bookRepository;
        this.authorRepository = authorRepository;
        this.readerRepository = readerRepository;
        this.loanRepository = loanRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Book addBook(
            Isbn isbn,
            String title,
            List<String> authorNames,
            int year,
            int copies) {

        if (isbn == null) {
            throw new IllegalArgumentException(
                    "ISBN должен быть задан");
        }

        if (copies < 1) {
            throw new IllegalArgumentException(
                    "Количество экземпляров должно быть не меньше 1");
        }

        Optional<Book> existing =
                bookRepository.findLockedById(isbn.value());

        if (existing.isPresent() && existing.get().isCatalogActive()) {
            Book book = existing.get();
            book.addCopies(copies);
            return bookRepository.save(book);
        }

        if (authorNames == null || authorNames.isEmpty()) {
            throw new IllegalArgumentException(
                    "Список авторов не должен быть пустым");
        }

        List<Author> authors = new ArrayList<>();

        for (String name : authorNames) {

            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException(
                        "Имя автора не должно быть пустым");
            }

            String normalizedName = name.trim();

            Author author = authorRepository
                    .findByName(normalizedName)
                    .orElseGet(() ->
                            authorRepository.save(
                                    new Author(normalizedName)));

            if (!authors.contains(author)) {
                authors.add(author);
            }
        }

        Book book = new Book(
                isbn,
                title,
                authors,
                year,
                copies
        );

        if (existing.isPresent()) {
            Book archived = existing.get();
            archived.restoreToCatalog(book);
            return bookRepository.save(archived);
        }
        return bookRepository.save(book);
    }

    public Optional<Book> findBook(Isbn isbn) {

        return bookRepository.findByIsbnAndCatalogActiveTrue(isbn.value());
    }

    public Book getBook(Isbn isbn) {

        return findBook(isbn)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Книга не найдена: " + isbn.value()));
    }

    public List<Book> findAllBooks() {

        return bookRepository.findAllByCatalogActiveTrue();
    }

    public List<Book> searchByTitle(String query) {

        return bookRepository
                .findByTitleContainingIgnoreCaseAndCatalogActiveTrueOrderByTitleAsc(
                        query);
    }

    public Page<Book> pageBooks(String title, Pageable pageable) {
        return bookRepository.findAll(
                BookSpecifications.active().and(BookSpecifications.titleContains(title)), pageable);
    }

    public Page<Book> searchBooks(String title, String author, Integer yearFrom,
                                  Integer yearTo, Boolean available, Pageable pageable) {
        if (yearFrom != null && yearTo != null && yearFrom > yearTo) {
            throw new IllegalArgumentException("yearFrom не может быть больше yearTo");
        }
        return bookRepository.findAll(BookSpecifications.active()
                .and(BookSpecifications.titleContains(title))
                .and(BookSpecifications.byAuthor(author))
                .and(BookSpecifications.yearBetween(yearFrom, yearTo))
                .and(BookSpecifications.available(available)), pageable);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Book updateBook(Isbn isbn, String title, int year, int copies, long expectedVersion) {
        Book book = getBook(isbn);
        if (book.getVersion() != expectedVersion) {
            throw new BookVersionConflictException(
                    "Книгу уже изменили. Обновите страницу, чтобы загрузить актуальные данные, и повторите редактирование.");
        }
        long active = loanRepository.countByBook_IsbnAndReturnedOnIsNull(isbn.value());
        if (copies < active) {
            throw new IllegalStateException("Количество экземпляров меньше числа активных выдач: " + active);
        }
        book.updateDetails(title, year, copies);
        // Сохраняем сразу, чтобы поймать конфликт версии до ответа.
        return bookRepository.saveAndFlush(book);
    }

    public int totalCopies(Isbn isbn) {

        return getBook(isbn).getCopies();
    }

    public int availableCopies(Isbn isbn) {

        int total = totalCopies(isbn);

        long active =
                loanRepository
                        .countByBook_IsbnAndReturnedOnIsNull(
                                isbn.value());

        return total - Math.toIntExact(active);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public void removeBook(Isbn isbn) {

        Book book = bookRepository.findLockedById(isbn.value())
                .filter(Book::isCatalogActive)
                .orElseThrow(() -> new NotFoundException("Книга не найдена: " + isbn.value()));

        long active =
                loanRepository
                        .countByBook_IsbnAndReturnedOnIsNull(
                                isbn.value());

        if (active > 0) {
            throw new IllegalStateException(
                    "Нельзя удалить книгу "
                            + isbn.value()
                            + ": есть активные выдачи");
        }

        // Если книга уже выдавалась, скрываем её из каталога, но оставляем историю.
        if (loanRepository.existsByBook_Isbn(isbn.value())) {
            book.archiveFromCatalog();
        } else {
            bookRepository.delete(book);
        }
    }

    @Transactional
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Reader registerReader(Reader reader) {

        if (reader == null) {
            throw new IllegalArgumentException(
                    "Читатель должен быть задан");
        }

        if (readerRepository.existsById(
                reader.getCardNumber())) {

            throw new IllegalArgumentException(
                    "Читатель с билетом уже зарегистрирован: "
                            + reader.getCardNumber());
        }

        return readerRepository.save(reader);
    }

    public Optional<Reader> findReader(String cardNumber) {

        return readerRepository.findById(cardNumber);
    }

    public Reader getReader(String cardNumber) {

        return findReader(cardNumber)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Читатель не найден: "
                                        + cardNumber));
    }

    public List<Reader> findAllReaders() {

        return readerRepository.findAll();
    }

    public List<Loan> findAllLoans() {

        return loanRepository.findAll();
    }

    public Page<Loan> pageLoans(String cardNumber, String status, LocalDate from,
                                LocalDate to, LocalDate today, Pageable pageable) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("from не может быть позже to");
        }
        if (status != null && !status.isBlank() &&
                !java.util.Set.of("ACTIVE", "RETURNED", "OVERDUE").contains(status.toUpperCase(java.util.Locale.ROOT))) {
            throw new IllegalArgumentException("Статус должен быть ACTIVE, RETURNED или OVERDUE");
        }
        return loanRepository.findAll(LoanSpecifications.filter(cardNumber, status, from, to, today), pageable);
    }

    public Loan getLoan(long loanId) {

        return loanRepository.findById(loanId)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Выдача не найдена: " + loanId));
    }

    public List<Loan> activeLoans(String cardNumber) {

        return loanRepository
                .findByReader_CardNumberAndReturnedOnIsNull(
                        cardNumber);
    }

    public List<Loan> overdueLoans(LocalDate today) {

        return loanRepository
                .findByReturnedOnIsNullAndDueOnBeforeOrderByDueOnAsc(
                        today);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Loan issueBook(
            String cardNumber,
            Isbn isbn,
            LocalDate date) {

        if (date == null) {
            throw new IllegalArgumentException(
                    "Дата выдачи должна быть задана");
        }

        Reader reader = readerRepository.findLockedById(cardNumber)
                .orElseThrow(() -> new NotFoundException("Читатель не найден: " + cardNumber));

        Book book = bookRepository.findLockedById(isbn.value())
                .filter(Book::isCatalogActive)
                .orElseThrow(() -> new NotFoundException("Книга не найдена: " + isbn.value()));

        List<Loan> active = activeLoans(cardNumber);

        for (Loan loan : active) {

            if (loan.isOverdue(date)) {

                throw new OverdueException(
                        "У читателя "
                                + cardNumber
                                + " есть просроченная выдача №"
                                + loan.getId()
                                + " (срок был до "
                                + loan.getDueOn()
                                + ")");
            }
        }

        if (active.size()
                >= reader.getCategory().maxBooks()) {

            throw new LimitExceededException(
                    "Читатель "
                            + cardNumber
                            + " достиг лимита: "
                            + reader.getCategory().maxBooks());
        }

        if (availableCopies(isbn) < 1) {

            throw new BookUnavailableException(
                    "Нет свободных экземпляров книги: "
                            + isbn.value());
        }

        LocalDate dueDate =
                reader.getCategory().dueDate(date);

        Loan loan = new Loan(
                book,
                reader,
                date,
                dueDate
        );

        Loan saved = loanRepository.save(loan);
        eventPublisher.publishEvent(new LoanChangedEvent("ISSUED", saved.getId(), saved.getBook().getTitle(), saved.getReader().getCardNumber()));
        return saved;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Loan returnBook(
            long loanId,
            LocalDate date) {

        Loan loan = loanRepository.findLockedById(loanId)
                .orElseThrow(() -> new NotFoundException("Выдача не найдена: " + loanId));

        loan.returned(date);
        Loan saved = loanRepository.save(loan);
        eventPublisher.publishEvent(new LoanChangedEvent("RETURNED", saved.getId(),
                saved.getBook().getTitle(), saved.getReader().getCardNumber()));
        return saved;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public List<Loan> issueBatch(
            String cardNumber,
            List<Isbn> isbnList,
            LocalDate date) {

        if (isbnList == null || isbnList.isEmpty()) {
            throw new IllegalArgumentException(
                    "Список книг не должен быть пустым");
        }

        List<Loan> result = new ArrayList<>();

        for (Isbn isbn : isbnList) {

            Loan loan = issueBook(
                    cardNumber,
                    isbn,
                    date
            );

            result.add(loan);
        }

        return List.copyOf(result);
    }
}
