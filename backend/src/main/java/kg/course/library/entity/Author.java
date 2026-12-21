package kg.course.library.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "authors")
public class Author {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String name;

    protected Author() {
    }

    public Author(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Имя автора не должно быть пустым");
        }

        this.name = name.trim();
        if (this.name.length() > 255) throw new IllegalArgumentException("Имя автора длиннее 255 символов");
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof Author other)) {
            return false;
        }

        return getId() != null && getId().equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Author.class.hashCode();
    }
}