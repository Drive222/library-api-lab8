package kg.course.library.repository;

import kg.course.library.entity.Loan;
import org.springframework.data.jpa.domain.Specification;
import java.time.LocalDate;

public final class LoanSpecifications {
    private LoanSpecifications() {}

    public static Specification<Loan> filter(String cardNumber, String status,
                                              LocalDate from, LocalDate to, LocalDate today) {
        return (root, query, cb) -> {
            var condition = cb.conjunction();
            if (cardNumber != null && !cardNumber.isBlank()) {
                condition = cb.and(condition,
                        cb.equal(root.get("reader").get("cardNumber"), cardNumber));
            }
            if (from != null) condition = cb.and(condition, cb.greaterThanOrEqualTo(root.get("issuedOn"), from));
            if (to != null) condition = cb.and(condition, cb.lessThanOrEqualTo(root.get("issuedOn"), to));
            if (status != null && !status.isBlank()) {
                switch (status.toUpperCase(java.util.Locale.ROOT)) {
                    case "ACTIVE" -> condition = cb.and(condition, cb.isNull(root.get("returnedOn")));
                    case "RETURNED" -> condition = cb.and(condition, cb.isNotNull(root.get("returnedOn")));
                    case "OVERDUE" -> condition = cb.and(condition, cb.isNull(root.get("returnedOn")),
                            cb.lessThan(root.get("dueOn"), today));
                    default -> throw new IllegalArgumentException("Статус должен быть ACTIVE, RETURNED или OVERDUE");
                }
            }
            return condition;
        };
    }
}
