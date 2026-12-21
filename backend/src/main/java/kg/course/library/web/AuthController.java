package kg.course.library.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kg.course.library.security.AuthService;
import kg.course.library.security.JwtTokenService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name="Авторизация", description="Регистрация, вход и роли")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/auth/register")
    @Operation(summary="Регистрация читателя")
    public ResponseEntity<Map<String,String>> register(@Valid @RequestBody RegisterRequest request) {
        String card = auth.registerReader(request.username(), request.password(), request.fullName(), request.category());
        return ResponseEntity.created(URI.create("/api/me"))
                .body(Map.of("username", request.username().trim(), "cardNumber", card, "role", "READER"));
    }
    @PostMapping("/auth/login")
    @Operation(summary="Вход (JWT на 15 минут)")
    public JwtTokenService.TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request.username(), request.password());
    }
    @PostMapping("/admin/librarians")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name="bearerAuth")
    @Operation(summary="Создание библиотекаря (только ADMIN)")
    public Map<String,String> createLibrarian(@Valid @RequestBody LibrarianRequest request) {
        auth.createLibrarian(request.username(), request.password());
        return Map.of("username", request.username().trim(), "role", "LIBRARIAN");
    }
}
