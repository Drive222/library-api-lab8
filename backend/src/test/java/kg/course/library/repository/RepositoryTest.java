package kg.course.library.repository;

import jakarta.persistence.EntityManager;
import kg.course.library.entity.Book;
import kg.course.library.entity.Loan;
import kg.course.library.entity.Reader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.datasource.password=unused-in-testcontainers")
@Testcontainers(disabledWithoutDocker = true)
class RepositoryTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("library_test").withUsername("test").withPassword("test");

    @Autowired BookRepository books;
    @Autowired LoanRepository loans;
    @Autowired ReaderRepository readers;
    @Autowired AuthorRepository authors;
    @Autowired EntityManager entityManager;

    private static final PageRequest FIRST = PageRequest.of(0, 10, Sort.by("title"));

    @Test void flywayCreatesSchemaAndSeedData() {
        Number applied = (Number) entityManager.createNativeQuery(
                "SELECT count(*) FROM flyway_schema_history WHERE success = true").getSingleResult();
        assertEquals(5L, applied.longValue());
        assertEquals(4, books.count());
        assertEquals(3, readers.count());
    }
    @Test void derivedRepositoryMethodsWork() {
        assertEquals(2, books.findByTitleContainingIgnoreCaseAndCatalogActiveTrueOrderByTitleAsc("java").size());
        assertTrue(authors.findByName("Джошуа Блох").isPresent());
        assertEquals(0L, loans.countByBook_IsbnAndReturnedOnIsNull("9785446109149"));
        assertTrue(loans.findByReturnedOnIsNullAndDueOnBeforeOrderByDueOnAsc(LocalDate.now()).isEmpty());
    }
    @Test void specificationsIndividuallyAndTogether() {
        assertEquals(2, books.findAll(BookSpecifications.active().and(BookSpecifications.titleContains("java")), FIRST).getTotalElements());
        assertEquals(1, books.findAll(BookSpecifications.active().and(BookSpecifications.byAuthor("Джошуа Блох")), FIRST).getTotalElements());
        assertEquals(2, books.findAll(BookSpecifications.active().and(BookSpecifications.yearBetween(2019, 2019)), FIRST).getTotalElements());
        assertEquals(4, books.findAll(BookSpecifications.active().and(BookSpecifications.available(true)), FIRST).getTotalElements());
        assertEquals(1, books.findAll(BookSpecifications.active().and(BookSpecifications.titleContains("java"))
                .and(BookSpecifications.byAuthor("Джошуа Блох"))
                .and(BookSpecifications.yearBetween(2018, 2020))
                .and(BookSpecifications.available(true)), FIRST).getTotalElements());
    }
    @Test void loanSpecificationsRecognizeStatusesAndDates() {
        Book book = books.findById("9785446109149").orElseThrow();
        Reader reader = readers.findById("R-00001").orElseThrow();
        var date = LocalDate.of(2026, 3, 10);
        Loan loan = loans.saveAndFlush(new Loan(book, reader, date, date.plusDays(14)));
        assertEquals(1, loans.findAll(LoanSpecifications.filter("R-00001", "ACTIVE", date, date, date),
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, loans.findAll(LoanSpecifications.filter(null, "OVERDUE", null, null, date.plusDays(20)),
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(0, loans.findAll(LoanSpecifications.filter(null, "RETURNED", null, null, date),
                PageRequest.of(0, 10)).getTotalElements());
        loan.returned(date.plusDays(1));
        loans.saveAndFlush(loan);
        assertEquals(1, loans.findAll(LoanSpecifications.filter(null, "RETURNED", null, null, date),
                PageRequest.of(0, 10)).getTotalElements());
    }
    @Test void checkConstraintRejectsInvalidCopies() {
        assertThrows(RuntimeException.class, () -> {
            entityManager.createNativeQuery("INSERT INTO books(isbn,title,year,copies,version,catalog_active) " +
                    "VALUES ('9780000000000','Bad',2020,0,0,true)").executeUpdate();
            entityManager.flush();
        });
    }
    @Test void foreignKeyRejectsUnknownBook() {
        assertThrows(RuntimeException.class, () -> {
            entityManager.createNativeQuery("INSERT INTO book_authors(book_isbn,author_id) " +
                    "VALUES ('9780000000000', 1)").executeUpdate();
            entityManager.flush();
        });
    }
}
