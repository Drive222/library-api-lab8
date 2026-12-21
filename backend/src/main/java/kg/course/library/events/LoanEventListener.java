package kg.course.library.events;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class LoanEventListener {
    private final SimpMessagingTemplate messaging;
    public LoanEventListener(SimpMessagingTemplate messaging) { this.messaging = messaging; }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onLoanChanged(LoanChangedEvent event) {
        messaging.convertAndSend("/topic/loans", event);
    }
}
