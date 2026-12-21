package kg.course.library.web;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import kg.course.library.domain.ReaderCategory;

public record CreateReaderRequest(
        @NotBlank(message = "не должно быть пустым")
        @Pattern(regexp = "R-\\d{5}", message = "должен иметь формат R-00000") String cardNumber,
        @NotBlank(message = "не должно быть пустым") String fullName,
        @NotNull(message = "должна быть задана") ReaderCategory category) {
}