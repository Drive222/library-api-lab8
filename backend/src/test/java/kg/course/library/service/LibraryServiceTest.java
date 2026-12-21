package kg.course.library.service;

import kg.course.library.*;
import kg.course.library.entity.*;
import kg.course.library.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibraryServiceTest {
    @Mock BookRepository books;
    @Mock AuthorRepository authors;
    @Mock ReaderRepository readers;
    @Mock LoanRepository loans;
    @InjectMocks LibraryService service;

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC);
    private final LocalDate today = LocalDate.now(CLOCK);
    private final Isbn isbn = new Isbn("9785446109149");
    private final Book book = new Book(isbn, "Java", List.of(new Author("Блох")), 2019, 1);
    private final Reader student = new Reader("R-00001", "Студент", ReaderCategory.STUDENT);

    private void hasReader(Reader reader) {
        when(readers.findLockedById(reader.getCardNumber())).thenReturn(Optional.of(reader));
    }
    private void hasBook() {
        when(books.findLockedById(isbn.value())).thenReturn(Optional.of(book));
    }
    private void noActive() {
        when(loans.findByReader_CardNumberAndReturnedOnIsNull(anyString())).thenReturn(List.of());
    }
    private void hasAvailability(int issued) {
        when(books.findByIsbnAndCatalogActiveTrue(isbn.value())).thenReturn(Optional.of(book));
        when(loans.countByBook_IsbnAndReturnedOnIsNull(isbn.value())).thenReturn((long) issued);
    }

    @Test void successfulIssueSavesExactlyOnce() {
        hasReader(student); hasBook(); noActive(); hasAvailability(0);
        when(loans.save(any(Loan.class))).thenAnswer(call -> call.getArgument(0));
        Loan result = service.issueBook(student.getCardNumber(), isbn, today);
        assertEquals(today.plusDays(14), result.getDueOn());
        verify(loans, times(1)).save(any(Loan.class));
    }
    @Test void readerMissingDoesNotSave() {
        when(readers.findLockedById(student.getCardNumber())).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.issueBook(student.getCardNumber(), isbn, today));
        verify(loans, never()).save(any());
    }
    @Test void bookMissingDoesNotSave() {
        hasReader(student);
        when(books.findLockedById(isbn.value())).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.issueBook(student.getCardNumber(), isbn, today));
        verify(loans, never()).save(any());
    }
    @Test void overdueLoanDoesNotSave() {
        hasReader(student); hasBook();
        Loan overdue = new Loan(book, student, today.minusDays(25), today.minusDays(10));
        when(loans.findByReader_CardNumberAndReturnedOnIsNull(student.getCardNumber()))
                .thenReturn(List.of(overdue));
        assertThrows(OverdueException.class, () -> service.issueBook(student.getCardNumber(), isbn, today));
        verify(loans, never()).save(any());
    }
    @Test void limitExceededDoesNotSave() {
        Reader guest = new Reader("R-00003", "Гость", ReaderCategory.GUEST);
        hasReader(guest); hasBook();
        Loan active = new Loan(book, guest, today, today.plusDays(7));
        when(loans.findByReader_CardNumberAndReturnedOnIsNull(guest.getCardNumber())).thenReturn(List.of(active));
        assertThrows(LimitExceededException.class, () -> service.issueBook(guest.getCardNumber(), isbn, today));
        verify(loans, never()).save(any());
    }
    @Test void noAvailableCopiesDoesNotSave() {
        hasReader(student); hasBook(); noActive(); hasAvailability(1);
        assertThrows(BookUnavailableException.class, () -> service.issueBook(student.getCardNumber(), isbn, today));
        verify(loans, never()).save(any());
    }
    @Test void versionMismatchReturnsConflictWithoutSaving() {
        when(books.findByIsbnAndCatalogActiveTrue(isbn.value())).thenReturn(Optional.of(book));
        assertThrows(BookVersionConflictException.class,
                () -> service.updateBook(isbn, "Updated", 2020, 2, 9));
        verify(books, never()).saveAndFlush(any());
    }
    @Test void cannotReduceCopiesBelowActiveLoans() {
        when(books.findByIsbnAndCatalogActiveTrue(isbn.value())).thenReturn(Optional.of(book));
        when(loans.countByBook_IsbnAndReturnedOnIsNull(isbn.value())).thenReturn(2L);
        assertThrows(IllegalStateException.class,
                () -> service.updateBook(isbn, "Updated", 2020, 1, 0));
        verify(books, never()).saveAndFlush(any());
    }
    @Test void updatesBookWithCorrectVersion() {
        when(books.findByIsbnAndCatalogActiveTrue(isbn.value())).thenReturn(Optional.of(book));
        when(books.saveAndFlush(book)).thenReturn(book);
        Book updated = service.updateBook(isbn, "Updated", 2020, 3, 0);
        assertEquals("Updated", updated.getTitle());
        assertEquals(2020, updated.getYear());
        assertEquals(3, updated.getCopies());
        verify(books).saveAndFlush(book);
    }
    @Test void rejectInvalidDateRange() {
        assertThrows(IllegalArgumentException.class, () -> service.searchBooks(null, null, 2022, 2021, null,
                org.springframework.data.domain.PageRequest.of(0, 10)));
        assertThrows(IllegalArgumentException.class, () -> service.pageLoans(null, null, today, today.minusDays(1), today,
                org.springframework.data.domain.PageRequest.of(0, 10)));
    }

    @Test void addNewBookReusesExistingAuthor() {
        when(books.findLockedById(isbn.value())).thenReturn(Optional.empty());
        when(authors.findByName("Блох")).thenReturn(Optional.of(new Author("Блох")));
        when(books.save(any(Book.class))).thenAnswer(call -> call.getArgument(0));
        Book created = service.addBook(isbn, "Java", List.of("Блох"), 2019, 2);
        assertEquals("Java", created.getTitle());
        assertEquals(1, created.getAuthors().size());
        verify(authors, never()).save(any());
    }
    @Test void addingExistingBookIncreasesCopies() {
        when(books.findLockedById(isbn.value())).thenReturn(Optional.of(book));
        when(books.save(book)).thenReturn(book);
        service.addBook(isbn, "Java", List.of("Блох"), 2019, 3);
        assertEquals(4, book.getCopies());
        verify(books).save(book);
    }
    @Test void addBookCreatesNewAuthor() {
        when(books.findLockedById(isbn.value())).thenReturn(Optional.empty());
        when(authors.findByName("Новый Автор")).thenReturn(Optional.empty());
        when(authors.save(any(Author.class))).thenAnswer(call -> call.getArgument(0));
        when(books.save(any(Book.class))).thenAnswer(call -> call.getArgument(0));
        Book created = service.addBook(isbn, "Новая книга", List.of("Новый Автор"), 2020, 1);
        assertEquals("Новый Автор", created.getAuthors().getFirst().getName());
        verify(authors, times(1)).save(any(Author.class));
    }
    @Test void duplicateReaderIsRejected() {
        when(readers.existsById(student.getCardNumber())).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.registerReader(student));
        verify(readers, never()).save(any());
    }
    @Test void registersNewReader() {
        when(readers.existsById(student.getCardNumber())).thenReturn(false);
        when(readers.save(student)).thenReturn(student);
        assertSame(student, service.registerReader(student));
    }
    @Test void removingBookWithActiveLoansIsForbidden() {
        when(books.findLockedById(isbn.value())).thenReturn(Optional.of(book));
        when(loans.countByBook_IsbnAndReturnedOnIsNull(isbn.value())).thenReturn(1L);
        assertThrows(IllegalStateException.class, () -> service.removeBook(isbn));
        verify(books, never()).delete(any(Book.class));
    }
    @Test void deletingBookWithoutHistoryDeletesRecord() {
        when(books.findLockedById(isbn.value())).thenReturn(Optional.of(book));
        when(loans.countByBook_IsbnAndReturnedOnIsNull(isbn.value())).thenReturn(0L);
        when(loans.existsByBook_Isbn(isbn.value())).thenReturn(false);
        service.removeBook(isbn);
        verify(books).delete(book);
    }
    @Test void deletingBookWithHistoryArchivesIt() {
        when(books.findLockedById(isbn.value())).thenReturn(Optional.of(book));
        when(loans.countByBook_IsbnAndReturnedOnIsNull(isbn.value())).thenReturn(0L);
        when(loans.existsByBook_Isbn(isbn.value())).thenReturn(true);
        service.removeBook(isbn);
        assertFalse(book.isCatalogActive());
        verify(books, never()).delete(any(Book.class));
    }
    @Test void successfullyReturnsLoan() {
        Loan loan = new Loan(book, student, today.minusDays(1), today.plusDays(13));
        when(loans.findLockedById(3L)).thenReturn(Optional.of(loan));
        when(loans.save(loan)).thenReturn(loan);
        service.returnBook(3L, today);
        assertEquals(today, loan.getReturnedOn());
        verify(loans).save(loan);
    }
    @Test void missingLoanCannotBeReturned() {
        when(loans.findLockedById(3L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.returnBook(3L, today));
    }
    @Test void findAllBooksUsesRepository() {
        when(books.findAllByCatalogActiveTrue()).thenReturn(List.of(book));
        assertEquals(1, service.findAllBooks().size());
    }
    @Test void findBookRejectsMissingIsbn() {
        when(books.findByIsbnAndCatalogActiveTrue(isbn.value())).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.getBook(isbn));
    }

}
