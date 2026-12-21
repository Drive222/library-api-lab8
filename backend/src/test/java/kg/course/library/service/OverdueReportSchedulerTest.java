package kg.course.library.service;

import kg.course.library.repository.LoanRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OverdueReportSchedulerTest {
    @TempDir Path tempDir;

    @Test void writesDailyReportInReportsFolderWithExpectedCsvHeader() throws Exception {
        LoanRepository loans = mock(LoanRepository.class);
        when(loans.findByReturnedOnIsNullAndDueOnBeforeOrderByDueOnAsc(any())).thenReturn(java.util.List.of());
        Clock clock = Clock.fixed(Instant.parse("2026-12-12T08:00:00Z"), ZoneOffset.UTC);
        OverdueReportScheduler scheduler = new OverdueReportScheduler(loans, tempDir.toString(), clock);
        Path file = scheduler.write(LocalDate.of(2026, 12, 12));
        assertEquals(tempDir.resolve("reports/overdue-2026-12-12.csv").toAbsolutePath().normalize(), file);
        assertEquals("cardNumber;fullName;title;dueOn;daysOverdue", Files.readAllLines(file).getFirst());
    }
}
