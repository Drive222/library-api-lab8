package kg.course.library.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import kg.course.library.domain.Isbn;
import kg.course.library.entity.Loan;
import kg.course.library.service.LibraryService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/loans")
@Tag(name = "Выдачи", description = "Выдача и возврат книг")
@SecurityRequirement(name = "bearerAuth")
@Transactional(readOnly = true)
public class LoanController {
    private final LibraryService library;
    private final Clock clock;

    public LoanController(LibraryService library, Clock clock) {
        this.library = library;
        this.clock = clock;
    }

    @GetMapping
    @Operation(summary = "Выдачи по страницам; cardNumber, status, from, to")
    public PageResponse<LoanResponse> list(
            @RequestParam(required = false) String cardNumber,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Boolean overdue,
            @PageableDefault(size = 10, sort = "issuedOn", direction = Sort.Direction.DESC) Pageable pageable) {
        if (pageable.getPageNumber() < 0 || pageable.getPageSize() < 1 || pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("page должен быть >= 0, а size от 1 до 100");
        }
        LocalDate today = LocalDate.now(clock);
        // Старый параметр overdue поддерживаем для обратной совместимости с лабораторной №4.
        if (Boolean.TRUE.equals(overdue) && (status == null || status.isBlank())) status = "OVERDUE";
        return PageResponse.from(library.pageLoans(cardNumber, status, from, to, today, pageable),
                loan -> LoanResponse.from(loan, today));
    }

    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN') or @loanSecurity.isOwner(#id, authentication)")
    @GetMapping("/{id}")
    @Operation(summary = "Выдача по номеру")
    public LoanResponse get(@PathVariable long id) {
        return LoanResponse.from(library.getLoan(id), LocalDate.now(clock));
    }

    @Transactional
    @PostMapping
    @Operation(summary = "Выдать книгу читателю")
    public ResponseEntity<LoanResponse> issue(@Valid @RequestBody IssueRequest request) {
        LocalDate today = LocalDate.now(clock);
        Loan loan = library.issueBook(request.cardNumber(), new Isbn(request.isbn()), today);
        return ResponseEntity.created(URI.create("/api/loans/" + loan.getId()))
                .body(LoanResponse.from(loan, today));
    }

    @Transactional
    @PostMapping("/{id}/return")
    @Operation(summary = "Оформить возврат книги")
    public LoanResponse returnBook(@PathVariable long id) {
        LocalDate today = LocalDate.now(clock);
        return LoanResponse.from(library.returnBook(id, today), today);
    }

    @Transactional
    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Выдать несколько книг в одной транзакции")
    public List<LoanResponse> issueBatch(@Valid @RequestBody BatchIssueRequest request) {
        LocalDate today = LocalDate.now(clock);
        List<Isbn> isbns = request.isbns().stream().map(Isbn::new).toList();
        return library.issueBatch(request.cardNumber(), isbns, today).stream()
                .map(loan -> LoanResponse.from(loan, today)).toList();
    }
}
