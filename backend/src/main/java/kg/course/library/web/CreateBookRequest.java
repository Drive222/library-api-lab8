package kg.course.library.web;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CreateBookRequest(
        @NotBlank(message = "не должно быть пустым") String isbn,
        @NotBlank(message = "не должно быть пустым") String title,
        @NotEmpty(message = "должен быть указан хотя бы один автор") List<@NotBlank(message = "имя автора не должно быть пустым") String> authors,
        @Min(value = 1450, message = "должно быть не меньше 1450") int year,
        @Min(value = 1, message = "должно быть не меньше 1") int copies) {
}