package kg.course.library.web;
import jakarta.validation.constraints.*;
public record LibrarianRequest(
        @NotBlank @Size(min=3, max=80) String username,
        @NotBlank @Size(min=8) @Pattern(regexp="(?s)^(?=.*\\p{L})(?=.*\\p{N}).{8,}$",
                 message="Пароль должен содержать буквы и цифры") String password) {}
