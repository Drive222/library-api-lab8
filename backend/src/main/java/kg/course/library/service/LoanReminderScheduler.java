package kg.course.library.service;

import kg.course.library.entity.Loan;
import kg.course.library.entity.Role;
import kg.course.library.entity.User;
import kg.course.library.repository.LoanRepository;
import kg.course.library.repository.UserRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Component
public class LoanReminderScheduler {
    private final LoanRepository loans;
    private final UserRepository users;
    private final SimpMessagingTemplate messaging;
    private final Clock clock;

    public LoanReminderScheduler(LoanRepository loans, UserRepository users,
                                 SimpMessagingTemplate messaging, Clock clock) {
        this.loans = loans;
        this.users = users;
        this.messaging = messaging;
        this.clock = clock;
    }

    @Scheduled(cron = "${app.notifications.cron:0 0 9 * * *}")
    public void sendDueSoonReminders() {
        LocalDate dueOn = LocalDate.now(clock).plusDays(2);
        for (Loan loan : loans.findByReturnedOnIsNullAndDueOn(dueOn)) {
            List<User> readerAccounts = users.findAllByReader_CardNumber(
                    loan.getReader().getCardNumber());
            LoanReminder reminder = new LoanReminder(
                    loan.getBook().getTitle(), loan.getBook().getIsbn().value(), dueOn,
                    "Срок возврата книги «" + loan.getBook().getTitle()
                            + "» наступает через два дня.");
            for (User user : readerAccounts) {
                if (user.getRole() == Role.READER) {
                    messaging.convertAndSendToUser(
                            user.getUsername(), "/queue/notifications", reminder);
                }
            }
        }
    }

    public record LoanReminder(String title, String isbn, LocalDate dueOn, String message) {}
}
