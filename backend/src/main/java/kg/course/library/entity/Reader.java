package kg.course.library.entity;

import jakarta.persistence.*;
import kg.course.library.domain.ReaderCategory;

import java.util.Objects;

@Entity
@Table(name = "readers")
public class Reader {

    @Id
    @Column(name = "card_number", length = 50)
    private String cardNumber;

    @Column(name = "full_name",
            nullable = false, length = 255)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReaderCategory category;

    protected Reader() {
    }

    public Reader(String cardNumber,
                  String fullName,
                  ReaderCategory category) {

        if (cardNumber == null
                || !cardNumber.matches("R-[0-9]{5}")) {

            throw new IllegalArgumentException(
                    "Номер билета должен иметь формат R-00000");
        }

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException(
                    "ФИО не должно быть пустым");
        }

        if (category == null) {
            throw new IllegalArgumentException(
                    "Категория читателя должна быть задана");
        }

        this.cardNumber = cardNumber;
        this.fullName = fullName.trim();
        if (this.fullName.length() > 255) throw new IllegalArgumentException("ФИО длиннее 255 символов");
        this.category = category;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public String getFullName() {
        return fullName;
    }

    public ReaderCategory getCategory() {
        return category;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof Reader other)) {
            return false;
        }

        return getCardNumber() != null
                && getCardNumber().equals(other.getCardNumber());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getCardNumber());
    }
}