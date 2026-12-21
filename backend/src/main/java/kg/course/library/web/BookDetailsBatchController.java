package kg.course.library.web;

import kg.course.library.domain.Isbn;
import kg.course.library.service.OpenLibraryClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.*;
import java.util.concurrent.*;

@RestController
@RequestMapping("/api/books/details")
public class BookDetailsBatchController {
    private static final Logger log = LoggerFactory.getLogger(BookDetailsBatchController.class);
    private final OpenLibraryClient client;
    private final Executor executor;

    public BookDetailsBatchController(OpenLibraryClient client,
            @Qualifier("virtualThreadExecutor") Executor executor) {
        this.client = client;
        this.executor = executor;
    }

    @PostMapping("/batch")
    public List<BookDetailsBatchResult> batch(@Valid @RequestBody BookDetailsBatchRequest request) {
        long start = System.nanoTime();
        List<BookDetailsBatchResult> results = parallel(request.isbns(), false);
        log.info("Параллельная обработка {} ISBN выполнена за {} мс",
                request.isbns().size(), elapsedMs(start));
        return results;
    }

    /** Отдельный benchmark, чтобы последовательный замер не нарушал 5-секундный лимит batch API. */
    @PostMapping("/batch/benchmark")
    public BatchBenchmarkResult benchmark(@Valid @RequestBody BookDetailsBatchRequest request) {
        if (request.isbns().size() != 10) {
            throw new IllegalArgumentException("Для сравнения необходимо передать ровно 10 ISBN");
        }
        long sequentialStart = System.nanoTime();
        for (String raw : request.isbns()) {
            try {
                client.findByIsbnUncached(new Isbn(raw));
            } catch (Exception ex) {
                log.warn("Последовательный benchmark: ошибка ISBN {}: {}", raw, ex.getMessage());
            }
        }
        long sequentialMs = elapsedMs(sequentialStart);

        long parallelStart = System.nanoTime();
        List<BookDetailsBatchResult> parallelResults = parallel(request.isbns(), true);
        long parallelMs = elapsedMs(parallelStart);
        log.info("Сравнение 10 ISBN: последовательная обработка {} мс, параллельная {} мс",
                sequentialMs, parallelMs);
        return new BatchBenchmarkResult(sequentialMs, parallelMs, parallelResults);
    }

    private List<BookDetailsBatchResult> parallel(List<String> isbns, boolean uncached) {
        List<CompletableFuture<BookDetailsBatchResult>> futures = isbns.stream().map(raw ->
                CompletableFuture.supplyAsync(() -> getResult(raw, uncached), executor)
                        .orTimeout(5, TimeUnit.SECONDS)
                        .exceptionally(ex -> new BookDetailsBatchResult(raw, null,
                                "Тайм-аут или ошибка: " + message(ex))))
                .toList();
        return futures.stream().map(CompletableFuture::join).toList();
    }

    private BookDetailsBatchResult getResult(String raw, boolean uncached) {
        try {
            Isbn isbn = new Isbn(raw);
            var details = uncached ? client.findByIsbnUncached(isbn) : client.findByIsbn(isbn);
            return details.map(d -> new BookDetailsBatchResult(isbn.value(), d, null))
                    .orElseGet(() -> new BookDetailsBatchResult(isbn.value(), null,
                            "Внешний сервис не знает книгу (404)"));
        } catch (Exception ex) {
            return new BookDetailsBatchResult(raw, null, message(ex));
        }
    }

    private static String message(Throwable ex) {
        Throwable cause = ex instanceof CompletionException && ex.getCause() != null ? ex.getCause() : ex;
        return cause.getMessage() == null ? "Ошибка запроса" : cause.getMessage();
    }

    private static long elapsedMs(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }

    public record BatchBenchmarkResult(long sequentialMs, long parallelMs,
                                      List<BookDetailsBatchResult> parallelResults) {}
}
