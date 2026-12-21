package kg.course.library.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateBookRequest(
        @NotBlank String title,
        @Min(1450) int year,
        @Min(1) int copies,
        @NotNull @Min(0) Long version) {}
