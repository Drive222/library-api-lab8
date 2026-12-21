package kg.course.library.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import java.lang.reflect.Method;
import static org.junit.jupiter.api.Assertions.*;

class OpenLibraryRetryPredicateTest {
    @Test void retriesOnlyServerErrorsAndAccessTimeouts() throws Exception {
        OpenLibraryRetryPredicate predicate = new OpenLibraryRetryPredicate();
        Method method = OpenLibraryClient.class.getMethod("findByIsbnUncached", kg.course.library.domain.Isbn.class);
        assertTrue(predicate.shouldRetry(method, new ResourceAccessException("timeout")));
        assertTrue(predicate.shouldRetry(method, new RestClientResponseException("503", 503, "Service Unavailable", null, null, null)));
        assertFalse(predicate.shouldRetry(method, new RestClientResponseException("404", 404, "Not Found", null, null, null)));
        assertFalse(predicate.shouldRetry(method, new IllegalArgumentException("invalid ISBN")));
    }
}
