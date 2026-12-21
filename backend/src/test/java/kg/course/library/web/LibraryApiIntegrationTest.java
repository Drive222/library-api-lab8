package kg.course.library.web;

import jakarta.persistence.EntityManagerFactory;
import kg.course.library.repository.ReportRepository;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Интеграционные тесты запускаются только по явному указанию пароля тестовой БД.
@EnabledIfEnvironmentVariable(named = "DB_TEST_PASSWORD", matches = ".+")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/library_test",
        "spring.datasource.username=postgres",
        "spring.datasource.password=${DB_TEST_PASSWORD}",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
@AutoConfigureMockMvc
@Import(TestClockConfig.class)
@Sql(scripts = {"/test-reset.sql", "/db/migration/V2__seed.sql"})
class LibraryApiIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired JdbcClient jdbc;
    @Autowired ReportRepository reports;
    @Autowired EntityManagerFactory emf;

    private static final String BOOK_JSON = """
            {"isbn":"9780000000002","title":"Тестовая книга",
             "authors":["Джошуа Блох"],"year":2019,"copies":2}
            """;

    private long countLoans() {
        return jdbc.sql("SELECT count(*) FROM loans").query(Long.class).single();
    }

    private void issue(String reader, String isbn) throws Exception {
        mockMvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardNumber\":\"" + reader + "\",\"isbn\":\"" + isbn + "\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void seededBooksAndReadersAreAvailable() throws Exception {
        mockMvc.perform(get("/api/books")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(4));
        mockMvc.perform(get("/api/books").param("q", "java")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));
        mockMvc.perform(get("/api/readers")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void createBookAndReuseExistingAuthor() throws Exception {
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(BOOK_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/books/9780000000002"))
                .andExpect(jsonPath("$.totalCopies").value(2))
                .andExpect(jsonPath("$.availableCopies").value(2));
        assertEquals(5L, jdbc.sql("SELECT count(*) FROM authors").query(Long.class).single());
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(BOOK_JSON))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/books/9780000000002")).andExpect(status().isNoContent());
    }

    @Test
    void invalidAndUnknownBooks() throws Exception {
        mockMvc.perform(get("/api/books/9780000000002"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BOOK_JSON.replace("Тестовая книга", "")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[?(@.field == 'title')]").exists());
    }

    @Test
    void issueReturnAndConflict() throws Exception {
        issue("R-00001", "9785446109149");
        long id = jdbc.sql("SELECT id FROM loans").query(Long.class).single();
        mockMvc.perform(get("/api/loans/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.issuedOn").value("2026-03-10"))
                .andExpect(jsonPath("$.dueOn").value("2026-03-24"));
        mockMvc.perform(get("/api/books/9785446109149"))
                .andExpect(jsonPath("$.availableCopies").value(1));
        mockMvc.perform(delete("/api/books/9785446109149")).andExpect(status().isConflict());
        mockMvc.perform(post("/api/loans/" + id + "/return")).andExpect(status().isOk())
                .andExpect(jsonPath("$.returnedOn").value("2026-03-10"));
        mockMvc.perform(post("/api/loans/" + id + "/return")).andExpect(status().isConflict());
        mockMvc.perform(get("/api/books/9785446109149"))
                .andExpect(jsonPath("$.availableCopies").value(2));
        mockMvc.perform(delete("/api/books/9785446109149")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/books/9785446109149")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/loans/" + id)).andExpect(status().isOk());
        mockMvc.perform(get("/api/reports/top")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("9785446109149"));
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BOOK_JSON.replace("9780000000002", "9785446109149")))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/books/9785446109149")).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Тестовая книга"));
        assertEquals(1L, countLoans());
    }

    @Test
    void batchRollsBackWhenSecondBookMissing() throws Exception {
        long before = countLoans();
        mockMvc.perform(post("/api/loans/batch").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cardNumber":"R-00002","isbns":["9785170906302","9789999999999"]}
                                """))
                .andExpect(status().isNotFound());
        assertEquals(before, countLoans());
        mockMvc.perform(get("/api/books/9785170906302"))
                .andExpect(jsonPath("$.availableCopies").value(1));
    }

    @Test
    void batchRollsBackOnLimitAndSuccessCommits() throws Exception {
        mockMvc.perform(post("/api/loans/batch").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cardNumber":"R-00003","isbns":["9785170906302","9785446109149"]}
                                """))
                .andExpect(status().isConflict());
        assertEquals(0L, countLoans());
        mockMvc.perform(post("/api/loans/batch").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cardNumber":"R-00002","isbns":["9785170906302","9785446109149"]}
                                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.length()").value(2));
        assertEquals(2L, countLoans());
    }

    @Test
    void jdbcReportsAndSingleQueryForLoans() throws Exception {
        issue("R-00001", "9785446109149");
        issue("R-00002", "9785170906302");
        issue("R-00002", "9785446109149");
        mockMvc.perform(get("/api/reports/top").param("n", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].loans").value(2));
        mockMvc.perform(get("/api/reports/by-category"))
                .andExpect(jsonPath("$.STUDENT").value(1)).andExpect(jsonPath("$.TEACHER").value(2));
        mockMvc.perform(get("/api/reports/authors"))
                .andExpect(jsonPath("$.length()").value(5));
        var stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        mockMvc.perform(get("/api/loans")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3));
        assertTrue(stats.getPrepareStatementCount() <= 2, "Пагинация допускает SELECT + COUNT; N+1 быть не должно");
    }

    @Test
    void injectionDemonstrationOnlyInTestDatabase() {
        String tautology = "' OR '1'='1";
        String union = "' UNION SELECT card_number, full_name, 0, 0 FROM readers --";
        // Намеренно небезопасный запрос существует только в тесте учебной БД.
        var all = jdbc.sql("SELECT isbn, title, year, copies FROM books WHERE title = '" + tautology + "'")
                .query(ReportRepository.BookSearchRow.class).list();
        assertEquals(4, all.size());
        var readers = jdbc.sql("SELECT isbn, title, year, copies FROM books WHERE title = '" + union + "'")
                .query(ReportRepository.BookSearchRow.class).list();
        assertEquals(3, readers.size());
        assertTrue(reports.searchBooksByTitle(tautology).isEmpty());
        assertTrue(reports.searchBooksByTitle(union).isEmpty());
        assertEquals(1, reports.searchBooksByTitle("Война и мир").size());
    }
}
