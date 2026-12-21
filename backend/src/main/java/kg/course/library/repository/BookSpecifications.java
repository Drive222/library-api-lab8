package kg.course.library.repository;

import kg.course.library.entity.Book;
import kg.course.library.entity.Loan;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Subquery;

public final class BookSpecifications {
    private BookSpecifications() {}

    public static Specification<Book> active() {
        return (root, query, cb) -> cb.isTrue(root.get("catalogActive"));
    }

    public static Specification<Book> titleContains(String title) {
        if (title == null || title.isBlank()) return (root, query, cb) -> cb.conjunction();
        String pattern = "%" + title.trim().toLowerCase(java.util.Locale.ROOT) + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("title")), pattern);
    }

    public static Specification<Book> byAuthor(String author) {
        if (author == null || author.isBlank()) return (root, query, cb) -> cb.conjunction();
        String normalized = author.trim().toLowerCase(java.util.Locale.ROOT);
        return (root, query, cb) -> {
            // Книга останется в результатах один раз, даже если совпало несколько авторов.
            Subquery<Long> sub = query.subquery(Long.class);
            var match = sub.from(Book.class);
            var joinedAuthor = match.join("authors");
            sub.select(cb.literal(1L)).where(
                    cb.equal(match.get("isbn"), root.get("isbn")),
                    cb.equal(cb.lower(joinedAuthor.get("name")), normalized));
            return cb.exists(sub);
        };
    }

    public static Specification<Book> yearBetween(Integer from, Integer to) {
        return (root, query, cb) -> {
            var p = cb.conjunction();
            if (from != null) p = cb.and(p, cb.greaterThanOrEqualTo(root.get("year"), from));
            if (to != null) p = cb.and(p, cb.lessThanOrEqualTo(root.get("year"), to));
            return p;
        };
    }

    public static Specification<Book> available(Boolean available) {
        if (available == null) return (root, query, cb) -> cb.conjunction();
        return (root, query, cb) -> {
            Subquery<Long> activeCount = query.subquery(Long.class);
            var loan = activeCount.from(Loan.class);
            activeCount.select(cb.count(loan));
            activeCount.where(cb.equal(loan.get("book").get("isbn"), root.get("isbn")),
                              cb.isNull(loan.get("returnedOn")));
            var hasCopies = cb.gt(root.get("copies"), activeCount);
            return available ? hasCopies : cb.not(hasCopies);
        };
    }
}
