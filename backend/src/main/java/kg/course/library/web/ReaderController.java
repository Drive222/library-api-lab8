package kg.course.library.web;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kg.course.library.service.LibraryService;
import org.springframework.transaction.annotation.Transactional;
import kg.course.library.entity.Reader;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/readers")
@Tag(name = "Читатели", description = "Читатели и их выдачи")
@Transactional(readOnly = true)
public class ReaderController {

    private final LibraryService library;
    private final Clock clock;

    public ReaderController(LibraryService library, Clock clock) {
        this.library = library;
        this.clock = clock;
    }

    @GetMapping
    @Operation(summary = "Список читателей")
    public List<ReaderResponse> list() {
        return library.findAllReaders().stream().map(ReaderResponse::from).toList();
    }

    @GetMapping("/{cardNumber}")
    @Operation(summary = "Читатель по номеру билета")
    public ReaderResponse get(@PathVariable("cardNumber") String cardNumber) {
        return ReaderResponse.from(library.getReader(cardNumber));
    }

    @Transactional
    @PostMapping
    @Operation(summary = "Зарегистрировать читателя")
    public ResponseEntity<ReaderResponse> create(@Valid @RequestBody CreateReaderRequest request) {
        if (library.findReader(request.cardNumber()).isPresent()) {
            throw new IllegalStateException("Читатель с билетом " + request.cardNumber() + " уже зарегистрирован");
        }
        Reader reader = new Reader(request.cardNumber(), request.fullName(), request.category());
        reader = library.registerReader(reader);
        return ResponseEntity
                .created(URI.create("/api/readers/" + reader.getCardNumber()))
                .body(ReaderResponse.from(reader));
    }

    @GetMapping("/{cardNumber}/loans")
    @Operation(summary = "Активные выдачи читателя")
    public List<LoanResponse> activeLoans(@PathVariable("cardNumber") String cardNumber) {
        library.getReader(cardNumber);
        LocalDate today = LocalDate.now(clock);
        return library.activeLoans(cardNumber).stream()
                .map(loan -> LoanResponse.from(loan, today))
                .toList();
    }
}