package kg.course.library.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import java.io.IOException;

@Component
public class SecurityProblemHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {
    @Override public void commence(HttpServletRequest req, HttpServletResponse response,
                                   AuthenticationException ex) throws IOException {
        sendProblem(response, HttpStatus.UNAUTHORIZED, "Требуется действительный токен доступа");
    }
    @Override public void handle(HttpServletRequest req, HttpServletResponse response,
                                 AccessDeniedException ex) throws IOException {
        sendProblem(response, HttpStatus.FORBIDDEN, "Недостаточно прав для выполнения запроса");
    }
    private static void sendProblem(HttpServletResponse response, HttpStatus status, String detail) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        response.setStatus(problem.getStatus());
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/problem+json");
        // Стандартные поля RFC 9457; текст фиксированный и не содержит секретов.
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + status.getReasonPhrase()
                + "\",\"status\":" + problem.getStatus() + ",\"detail\":\"" + detail + "\"}");
    }
}
