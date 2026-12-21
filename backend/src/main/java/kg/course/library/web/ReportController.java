package kg.course.library.web;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kg.course.library.domain.BookStat;
import kg.course.library.repository.ReportRepository;
import kg.course.library.service.ViewCounter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/reports")
@Tag(name = "Отчёты", description = "Статистика библиотеки")
public class ReportController {

    private final ReportRepository reports;
    private final ViewCounter viewCounter;

    public ReportController(ReportRepository reports, ViewCounter viewCounter) {
        this.reports = reports;
        this.viewCounter = viewCounter;
    }

    @GetMapping("/views")
    @Operation(summary = "Количество просмотров книг")
    public Map<String, Long> views() { return viewCounter.snapshot(); }

    @GetMapping("/top")
    @Operation(summary = "n самых популярных книг (по умолчанию 5)")
    public List<BookStat> top(@RequestParam(name = "n", defaultValue = "5") int n) {
        if (n < 1) {
            throw new IllegalArgumentException("Параметр n должен быть не меньше 1: " + n);
        }
        return reports.topBooks(n);
    }

    @GetMapping("/by-category")
    @Operation(summary = "Количество выдач по категориям читателей")
    public Map<String, Long> byCategory() {
        Map<String, Long> result = new LinkedHashMap<>();
        reports.loansByCategory().forEach((category, count) -> result.put(category.name(), count));
        return result;
    }

    @GetMapping("/authors")
    @Operation(summary = "Все авторы в алфавитном порядке")
    public List<String> authors() {
        return List.copyOf(reports.allAuthors());
    }
}