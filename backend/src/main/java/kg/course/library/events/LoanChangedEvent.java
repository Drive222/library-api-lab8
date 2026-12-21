package kg.course.library.events;
public record LoanChangedEvent(String action, Long loanId, String bookTitle, String cardNumber) {}
