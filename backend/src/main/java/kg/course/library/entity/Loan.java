package kg.course.library.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_isbn", nullable = false)
    private Book book;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_number", nullable = false)
    private Reader reader;

    @Column(name = "issued_on", nullable = false)
    private LocalDate issuedOn;

    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    @Column(name = "returned_on")
    private LocalDate returnedOn;

    protected Loan() {
    }

    public Loan(Book book,
                Reader reader,
                LocalDate issuedOn,
                LocalDate dueOn) {

        if (book == null) {
            throw new IllegalArgumentException(
                    "Книга должна быть задана");
        }

        if (reader == null) {
            throw new IllegalArgumentException(
                    "Читатель должен быть задан");
        }

        if (issuedOn == null) {
            throw new IllegalArgumentException(
                    "Дата выдачи должна быть задана");
        }

        if (dueOn == null) {
            throw new IllegalArgumentException(
                    "Срок возврата должен быть задан");
        }

        if (dueOn.isBefore(issuedOn)) {
            throw new IllegalArgumentException(
                    "Срок возврата раньше даты выдачи");
        }

        this.book = book;
        this.reader = reader;
        this.issuedOn = issuedOn;
        this.dueOn = dueOn;
        this.returnedOn = null;
    }

    public Long getId() {
        return id;
    }

    public Book getBook() {
        return book;
    }

    public Reader getReader() {
        return reader;
    }

    public LocalDate getIssuedOn() {
        return issuedOn;
    }

    public LocalDate getDueOn() {
        return dueOn;
    }

    public LocalDate getReturnedOn() {
        return returnedOn;
    }

    public boolean isActive() {
        return returnedOn == null;
    }

    public boolean isOverdue(LocalDate today) {
        if (today == null) {
            throw new IllegalArgumentException(
                    "Дата должна быть задана");
        }

        return isActive() && today.isAfter(dueOn);
    }

    public void returned(LocalDate date) {

        if (date == null) {
            throw new IllegalArgumentException(
                    "Дата возврата должна быть задана");
        }

        if (!isActive()) {
            throw new IllegalStateException(
                    "Книга уже возвращена");
        }

        if (date.isBefore(issuedOn)) {
            throw new IllegalArgumentException(
                    "Дата возврата раньше даты выдачи");
        }

        this.returnedOn = date;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof Loan other)) {
            return false;
        }

        return getId() != null && getId().equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Loan.class.hashCode();
    }
}