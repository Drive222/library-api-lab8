package kg.course.library.repository;

import kg.course.library.domain.BookStat;
import kg.course.library.domain.ReaderCategory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Repository
public class ReportRepository {
    private final JdbcClient jdbc;

    public ReportRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<BookStat> topBooks(int n) {
        if (n < 0) throw new IllegalArgumentException("n не может быть отрицательным: " + n);
        return jdbc.sql("""
                SELECT CASE WHEN b.catalog_active THEN b.title ELSE b.isbn END AS title,
                       COUNT(l.id) AS loans
                FROM books b JOIN loans l ON l.book_isbn = b.isbn
                GROUP BY b.isbn, b.title, b.catalog_active
                ORDER BY loans DESC, title ASC, b.isbn ASC
                LIMIT :n
                """).param("n", n).query(BookStat.class).list();
    }

    public record CategoryCount(String category, long loans) {}

    public Map<ReaderCategory, Long> loansByCategory() {
        List<CategoryCount> rows = jdbc.sql("""
                SELECT r.category AS category, COUNT(l.id) AS loans
                FROM loans l JOIN readers r ON r.card_number = l.card_number
                GROUP BY r.category
                """).query(CategoryCount.class).list();
        Map<ReaderCategory, Long> result = new EnumMap<>(ReaderCategory.class);
        rows.forEach(row -> result.put(ReaderCategory.valueOf(row.category()), row.loans()));
        return result;
    }

    public List<String> allAuthors() {
        return jdbc.sql("""
                SELECT DISTINCT a.name
                FROM authors a JOIN book_authors ba ON ba.author_id = a.id
                JOIN books b ON b.isbn = ba.book_isbn
                WHERE b.catalog_active = TRUE
                ORDER BY a.name ASC
                """).query(String.class).list();
    }

    // Задание 7: безопасный поиск. Значение не является частью SQL-кода.
    public record BookSearchRow(String isbn, String title, int year, int copies) {}

    public List<BookSearchRow> searchBooksByTitle(String title) {
        if (title == null) throw new IllegalArgumentException("Название должно быть задано");
        return jdbc.sql("""
                SELECT isbn, title, year, copies FROM books
                WHERE catalog_active = TRUE AND title = :title
                ORDER BY isbn
                """).param("title", title).query(BookSearchRow.class).list();
    }
}
