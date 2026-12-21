package kg.course.library.service;

import org.springframework.resilience.retry.MethodRetryPredicate;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import java.lang.reflect.Method;

/** Повторяет только временные ошибки: HTTP 5xx и ошибки доступа/тайм-аута. */
public class OpenLibraryRetryPredicate implements MethodRetryPredicate {
    @Override
    public boolean shouldRetry(Method method, Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof RestClientResponseException response) {
                return response.getStatusCode().is5xxServerError();
            }
            if (current instanceof ResourceAccessException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
