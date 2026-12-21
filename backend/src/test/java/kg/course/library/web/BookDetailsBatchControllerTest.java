package kg.course.library.web;

import kg.course.library.domain.Isbn;
import kg.course.library.service.BookDetails;
import kg.course.library.service.OpenLibraryClient;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookDetailsBatchControllerTest {
    @Test void oneInvalidOrFailedIsbnDoesNotStopOtherResults() {
        OpenLibraryClient client = mock(OpenLibraryClient.class);
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            when(client.findByIsbn(new Isbn("9785446109149")))
                    .thenReturn(Optional.of(new BookDetails("Publisher", 200, "2020", null)));
            when(client.findByIsbn(new Isbn("9785170906302"))).thenReturn(Optional.empty());
            BookDetailsBatchController controller = new BookDetailsBatchController(client, executor);
            var results = controller.batch(new BookDetailsBatchRequest(
                    List.of("9785446109149", "9785170906302", "bad-isbn")));
            assertEquals(3, results.size());
            assertNotNull(results.get(0).details());
            assertNotNull(results.get(1).error());
            assertNotNull(results.get(2).error());
        } finally {
            executor.close();
        }
    }
}
