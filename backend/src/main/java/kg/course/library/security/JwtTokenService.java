package kg.course.library.security;

import kg.course.library.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class JwtTokenService {
    private final JwtEncoder encoder;
    private final Clock clock;
    private final long ttlSeconds;
    public JwtTokenService(JwtEncoder encoder, Clock clock,
                           @Value("${security.jwt.ttl-seconds:900}") long ttlSeconds) {
        this.encoder = encoder;
        this.clock = clock;
        if (ttlSeconds < 1) throw new IllegalArgumentException("Время жизни JWT должно быть положительным");
        this.ttlSeconds = ttlSeconds;
    }
    public TokenResponse create(User user) {
        Instant now = clock.instant();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(ttlSeconds))
                .claim("roles", List.of(user.getRole().name()));
        if (user.getReader() != null) claims.claim("cardNumber", user.getReader().getCardNumber());
        JwsHeader header = JwsHeader.with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build();
        String jwt = encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
        return new TokenResponse(jwt, ttlSeconds);
    }
    public record TokenResponse(String accessToken, long expiresIn) {}
}
