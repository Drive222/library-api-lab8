package kg.course.library.web;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kg.course.library.service.LibraryService;
import kg.course.library.repository.LoanRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/me")
@Tag(name="Мой кабинет", description="Только собственные данные READER")
@SecurityRequirement(name="bearerAuth")
@Transactional(readOnly=true)
public class MeController {
    private final LibraryService library;
    private final LoanRepository loans;
    private final Clock clock;
    public MeController(LibraryService library, LoanRepository loans, Clock clock) {
        this.library=library; this.loans=loans; this.clock=clock;
    }
    private String cardNumber(JwtAuthenticationToken jwt) {
        String card = jwt.getToken().getClaimAsString("cardNumber");
        if (card == null || card.isBlank()) throw new AccessDeniedException("Недостаточно прав");
        return card;
    }
    @GetMapping
    public ReaderResponse me(JwtAuthenticationToken jwt) {
        return ReaderResponse.from(library.getReader(cardNumber(jwt)));
    }
    @GetMapping("/loans")
    public List<LoanResponse> loans(JwtAuthenticationToken jwt) {
        LocalDate today = LocalDate.now(clock);
        return loans.findByReader_CardNumberOrderByIssuedOnDesc(cardNumber(jwt)).stream()
                .map(loan -> LoanResponse.from(loan, today)).toList();
    }
}
