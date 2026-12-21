package kg.course.library.domain;

import java.time.LocalDate;

public enum ReaderCategory {

    STUDENT(14, 3),
    TEACHER(30, 10),
    GUEST(7, 1);

    private final int loanDays;
    private final int maxItems;

    ReaderCategory(int loanDays, int maxItems) {
        this.loanDays = loanDays;
        this.maxItems = maxItems;
    }

    public int getLoanDays() {
        return loanDays;
    }

    public int getMaxItems() {
        return maxItems;
    }

    /** Лимит книг на руках для категории. */
    public int maxBooks() {
        return maxItems;
    }

    /** Дата возврата: дата выдачи плюс срок выдачи категории. */
    public LocalDate dueDate(LocalDate issuedOn) {
        if (issuedOn == null) {
            throw new IllegalArgumentException("Дата выдачи не должна быть null");
        }
        return issuedOn.plusDays(loanDays);
    }
}