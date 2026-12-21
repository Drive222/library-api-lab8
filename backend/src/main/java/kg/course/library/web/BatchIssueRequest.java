package kg.course.library.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record BatchIssueRequest(
        @NotBlank(message = "Укажите номер читателя") String cardNumber,
        @NotEmpty(message = "Список книг не должен быть пустым")
        List<@NotBlank String> isbns) {
}
