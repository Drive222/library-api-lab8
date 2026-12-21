package kg.course.library.security;

import kg.course.library.repository.LoanRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component("loanSecurity")
public class LoanSecurity {
    private final LoanRepository loans;
    public LoanSecurity(LoanRepository loans) { this.loans = loans; }
    @Transactional(readOnly = true)
    public boolean isOwner(long id, Authentication auth) {
        if (!(auth instanceof JwtAuthenticationToken jwt)) return false;
        String cardNumber = jwt.getToken().getClaimAsString("cardNumber");
        if (cardNumber == null || cardNumber.isBlank()) return false;
        return loans.findById(id)
                .map(loan -> cardNumber.equals(loan.getReader().getCardNumber()))
                .orElse(false);
    }
}
