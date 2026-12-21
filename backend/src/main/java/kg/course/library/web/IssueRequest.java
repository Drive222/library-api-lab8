package kg.course.library.web;
import jakarta.validation.constraints.NotBlank;

public record IssueRequest(
        @NotBlank(message = "не должно быть пустым") String cardNumber,
        @NotBlank(message = "не должно быть пустым") String isbn) {
}