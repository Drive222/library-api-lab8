package kg.course.library.entity;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 80)
    private String username;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_number")
    private Reader reader;
    @Column(nullable = false)
    private boolean enabled = true;

    protected User() {}
    public User(String username, String passwordHash, Role role, Reader reader) {
        if (username == null || username.isBlank() || username.length() > 80 ||
                passwordHash == null || passwordHash.isBlank() || role == null) {
            throw new IllegalArgumentException("Неправильные данные пользователя");
        }
        if ((role == Role.READER) != (reader != null)) {
            throw new IllegalArgumentException("Только READER должен иметь читательский билет");
        }
        this.username = username.trim();
        this.passwordHash = passwordHash;
        this.role = role;
        this.reader = reader;
    }
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public Reader getReader() { return reader; }
    public boolean isEnabled() { return enabled; }

    public void changePasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Пароль не может быть пустым");
        }
        this.passwordHash = passwordHash;
    }

    @Override public boolean equals(Object o) {
        return this == o || o instanceof User other && id != null && Objects.equals(id, other.id);
    }
    @Override public int hashCode() { return User.class.hashCode(); }
}
