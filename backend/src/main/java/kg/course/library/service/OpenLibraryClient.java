package kg.course.library.service;

import kg.course.library.domain.Isbn;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import java.net.URI;
import java.util.Optional;

@Component
public class OpenLibraryClient {
    private static final Logger log = LoggerFactory.getLogger(OpenLibraryClient.class);
    private final RestClient client;

    public OpenLibraryClient(RestClient openLibraryRestClient) { this.client = openLibraryRestClient; }

    @Retryable(predicate = OpenLibraryRetryPredicate.class, maxRetries = 2,
            delay = 250, multiplier = 2, maxDelay = 2000)
    @Cacheable(cacheNames = "openLibraryBooks", key = "#isbn.value()")
    public Optional<BookDetails> findByIsbn(Isbn isbn) {
        return fetch(isbn);
    }

    /** Метод без кэша нужен только для честного benchmark последовательного/параллельного вызова. */
    @Retryable(predicate = OpenLibraryRetryPredicate.class, maxRetries = 2,
            delay = 250, multiplier = 2, maxDelay = 2000)
    public Optional<BookDetails> findByIsbnUncached(Isbn isbn) {
        return fetch(isbn);
    }

    @Cacheable(cacheNames = "openLibraryCovers", key = "#isbn.value()")
    public Optional<byte[]> findCoverByIsbn(Isbn isbn) {
        return findByIsbn(isbn)
                .map(BookDetails::coverUrl)
                .filter(url -> url != null && !url.isBlank())
                .map(URI::create)
                .filter(uri -> "https".equalsIgnoreCase(uri.getScheme())
                        && "covers.openlibrary.org".equalsIgnoreCase(uri.getHost())
                        && uri.getPath() != null && uri.getPath().matches("/b/id/-?\\d+-L\\.jpg"))
                .map(uri -> client.get().uri(uri).retrieve().body(byte[].class));
    }

    private Optional<BookDetails> fetch(Isbn isbn) {
        log.info("Запрос Open Library для ISBN {}", isbn.value());
        try {
            OpenLibraryDto dto = client.get().uri("/isbn/{isbn}.json", isbn.value())
                    .retrieve().onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new RestClientResponseException("Open Library ответил " + res.getStatusCode(),
                                res.getStatusCode().value(), res.getStatusText(), res.getHeaders(), null, null);
                    }).body(OpenLibraryDto.class);
            if (dto == null) return Optional.empty();
            String publisher = dto.publishers == null || dto.publishers.isEmpty() ? null : dto.publishers.get(0);
            String cover = dto.covers == null || dto.covers.isEmpty() ? null
                    : "https://covers.openlibrary.org/b/id/" + dto.covers.get(0) + "-L.jpg";
            return Optional.of(new BookDetails(publisher, dto.number_of_pages, dto.publish_date, cover));
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) return Optional.empty();
            throw ex;
        }
    }

    static class OpenLibraryDto {
        public java.util.List<String> publishers;
        public Integer number_of_pages;
        public String publish_date;
        public java.util.List<Long> covers;
    }
}
