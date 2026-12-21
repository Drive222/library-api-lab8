package kg.course.library.web;

import kg.course.library.service.OverdueReportScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportFilesControllerTest {
    @TempDir Path tempDir;

    @Test void downloadUsesAttachmentHeaderAndRejectsTraversal() throws Exception {
        Path reports = Files.createDirectory(tempDir.resolve("reports"));
        Files.writeString(reports.resolve("overdue-2026-12-12.csv"), "header\n");
        OverdueReportScheduler scheduler = mock(OverdueReportScheduler.class);
        when(scheduler.dir()).thenReturn(reports);
        ReportFilesController controller = new ReportFilesController(scheduler);

        var response = controller.download("overdue-2026-12-12.csv");
        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getHeaders().getFirst("Content-Disposition").contains("attachment"));
        assertThrows(IllegalArgumentException.class, () -> controller.download("../application.properties"));
        assertThrows(IllegalArgumentException.class, () -> controller.download("..%2F..%2Fpom.xml"));
    }
}
