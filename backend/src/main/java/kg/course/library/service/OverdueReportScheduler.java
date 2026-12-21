package kg.course.library.service;
import kg.course.library.entity.Loan; import kg.course.library.repository.LoanRepository;
import org.springframework.beans.factory.annotation.Value; import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Component;
import java.nio.file.*; import java.time.*; import java.time.temporal.ChronoUnit; import java.io.*;
@Component
public class OverdueReportScheduler {
 private final LoanRepository loans; private final Path reportDir; private final Clock clock;
 public OverdueReportScheduler(LoanRepository loans,@Value("${app.storage.dir}") String dir,Clock clock)throws IOException{
  this.loans=loans; this.reportDir=Paths.get(dir).toAbsolutePath().normalize().resolve("reports").normalize(); Files.createDirectories(reportDir); this.clock=clock;
 }
 @Scheduled(cron="${app.reports.cron:0 0 8 * * *}")
 public void generate() { try { write(LocalDate.now(clock)); } catch(Exception e){ throw new RuntimeException("Не удалось создать отчет просроченных выдач",e); } }
 public Path write(LocalDate today)throws IOException {
  Path file=reportDir.resolve("overdue-"+today+".csv").normalize();
  try(BufferedWriter w=Files.newBufferedWriter(file)){
   w.write("cardNumber;fullName;title;dueOn;daysOverdue");w.newLine();
   for(Loan loan:loans.findByReturnedOnIsNullAndDueOnBeforeOrderByDueOnAsc(today)){
    w.write(loan.getReader().getCardNumber()+";"+loan.getReader().getFullName()+";"+loan.getBook().getTitle()+";"+loan.getDueOn()+";"+ChronoUnit.DAYS.between(loan.getDueOn(),today));w.newLine();
   }
  } return file;
 }
 public Path dir(){return reportDir;}
}
