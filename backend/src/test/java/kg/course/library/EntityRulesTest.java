package kg.course.library;

import kg.course.library.domain.*;

import kg.course.library.entity.Author;
import kg.course.library.entity.Book;
import kg.course.library.entity.Reader;
import kg.course.library.entity.Loan;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class EntityRulesTest {
    private final Isbn isbn = new Isbn("978-5-4461-0914-9");
    private Book book() { return new Book(isbn, "Книга", List.of(new Author("Автор")), 2019, 2); }
    private Reader reader() { return new Reader("R-00001", "Читатель", ReaderCategory.STUDENT); }

    @Test void validatesBookReaderAndAuthor() {
        assertThrows(IllegalArgumentException.class, () -> new Author(" "));
        assertThrows(IllegalArgumentException.class, () -> new Reader("R001", "Имя", ReaderCategory.GUEST));
        assertThrows(IllegalArgumentException.class, () -> new Book(isbn,"Книга",List.of(),2019,1));
        assertThrows(IllegalArgumentException.class, () -> new Book(isbn,"Книга",List.of(new Author("Автор")),1449,1));
        assertThrows(IllegalArgumentException.class, () -> new Book(isbn,"Книга",List.of(new Author("Автор")),2019,0));
        assertEquals("9785446109149", book().getIsbn().value());
        assertEquals(book(), book());
        assertEquals(reader(), reader());
    }

    @Test void loanLifecycle() {
        LocalDate day = LocalDate.of(2026, 3, 10);
        Loan loan = new Loan(book(), reader(), day, day.plusDays(14));
        assertTrue(loan.isActive());
        assertFalse(loan.isOverdue(day.plusDays(14)));
        assertTrue(loan.isOverdue(day.plusDays(15)));
        assertThrows(IllegalArgumentException.class, () -> loan.returned(day.minusDays(1)));
        loan.returned(day.plusDays(16));
        assertFalse(loan.isActive());
        assertFalse(loan.isOverdue(day.plusDays(20)));
        assertThrows(IllegalStateException.class, () -> loan.returned(day.plusDays(17)));
    }
}
