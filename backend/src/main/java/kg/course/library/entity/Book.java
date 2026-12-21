package kg.course.library.entity;

import jakarta.persistence.*;
import kg.course.library.domain.Isbn;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "books")
public class Book {

    @Id
    @Column(name = "isbn", length = 13)
    private String isbn;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false)
    private int year;

    @Column(nullable = false)
    private int copies;

    @Column(name = "catalog_active", nullable = false)
    private boolean catalogActive = true;

    @Version
    @Column(name = "version", nullable = false)
    private int version;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "book_authors",
            joinColumns = @JoinColumn(
                    name = "book_isbn"),
            inverseJoinColumns = @JoinColumn(
                    name = "author_id")
    )
    private List<Author> authors = new ArrayList<>();

    protected Book() {
    }

    public Book(Isbn isbn, String title,
                List<Author> authors, int year, int copies) {

        if (isbn == null) {
            throw new IllegalArgumentException(
                    "ISBN должен быть задан");
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Название не должно быть пустым");
        }

        if (authors == null || authors.isEmpty()
                || authors.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Список авторов не должен быть пустым");
        }

        int currentYear = LocalDate.now().getYear();

        if (year < 1450 || year > currentYear) {
            throw new IllegalArgumentException(
                    "Некорректный год издания: " + year);
        }

        if (copies < 1) {
            throw new IllegalArgumentException(
                    "Количество экземпляров должно быть не меньше 1");
        }

        this.isbn = isbn.value();
        this.title = title.trim();
        if (this.title.length() > 255) throw new IllegalArgumentException("Название длиннее 255 символов");
        this.authors = new ArrayList<>(authors);
        this.year = year;
        this.copies = copies;
    }

    public Isbn getIsbn() {
        return new Isbn(isbn);
    }

    public String getIsbnValue() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public int getYear() {
        return year;
    }

    public int getCopies() {
        return copies;
    }

    public long getVersion() {
        return version;
    }

    public void updateDetails(String newTitle, int newYear, int newCopies) {
        if (newTitle == null || newTitle.isBlank() || newTitle.trim().length() > 255) {
            throw new IllegalArgumentException("Название должно содержать от 1 до 255 символов");
        }
        if (newYear < 1450 || newYear > LocalDate.now().getYear()) {
            throw new IllegalArgumentException("Некорректный год издания: " + newYear);
        }
        if (newCopies < 1) {
            throw new IllegalArgumentException("Количество экземпляров должно быть >= 1");
        }
        title = newTitle.trim();
        year = newYear;
        copies = newCopies;
    }

    public List<Author> getAuthors() {
        return List.copyOf(authors);
    }

    public boolean isCatalogActive() {
        return catalogActive;
    }

    public void archiveFromCatalog() {
        this.catalogActive = false;
    }

    /** Повторное добавление ранее удалённой книги с тем же ISBN. */
    public void restoreToCatalog(Book replacement) {
        if (replacement == null || !getIsbn().equals(replacement.getIsbn())) {
            throw new IllegalArgumentException("ISBN новой книги должен совпадать");
        }
        this.title = replacement.title;
        this.year = replacement.year;
        this.copies = replacement.copies;
        this.authors.clear();
        this.authors.addAll(replacement.authors);
        this.catalogActive = true;
    }

    public void addCopies(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException(
                    "Количество должно быть больше нуля");
        }

        copies = Math.addExact(copies, count);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof Book other)) {
            return false;
        }

        return getIsbnValue() != null
                && getIsbnValue().equals(other.getIsbnValue());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getIsbnValue());
    }
}