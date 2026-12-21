package kg.course.library.web;
import jakarta.validation.constraints.NotEmpty; import jakarta.validation.constraints.Size;
import java.util.List;
public record BookDetailsBatchRequest(@NotEmpty @Size(max=20) List<String> isbns) {}
