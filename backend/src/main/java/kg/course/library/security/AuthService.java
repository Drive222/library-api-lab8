package kg.course.library.security;

import kg.course.library.domain.ReaderCategory;
import kg.course.library.entity.Reader;
import kg.course.library.entity.Role;
import kg.course.library.entity.User;
import kg.course.library.repository.ReaderRepository;
import kg.course.library.repository.UserRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final ReaderRepository readers;
    private final JdbcClient jdbc;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtTokenService tokens;
    public AuthService(UserRepository users, ReaderRepository readers, JdbcClient jdbc,
                       PasswordEncoder encoder, AuthenticationManager authManager, JwtTokenService tokens) {
        this.users=users; this.readers=readers; this.jdbc=jdbc; this.encoder=encoder;
        this.authManager=authManager; this.tokens=tokens;
    }
    @Transactional
    public String registerReader(String username, String password, String fullName, ReaderCategory category) {
        String name = username.trim();
        if (users.existsByUsername(name)) throw new IllegalStateException("Имя пользователя уже занято");
        Long next = jdbc.sql("SELECT nextval('reader_card_seq')").query(Long.class).single();
        String card = String.format(Locale.ROOT, "R-%05d", next);
        Reader reader = readers.save(new Reader(card, fullName, category));
        users.saveAndFlush(new User(name, encoder.encode(password), Role.READER, reader));
        return card;
    }
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void createLibrarian(String username, String password) {
        String name = username.trim();
        if (users.existsByUsername(name)) throw new IllegalStateException("Имя пользователя уже занято");
        users.saveAndFlush(new User(name, encoder.encode(password), Role.LIBRARIAN, null));
    }
    @Transactional(readOnly = true)
    public JwtTokenService.TokenResponse login(String username, String password) {
        try {
            authManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
        } catch (AuthenticationException ex) {
            throw new InvalidCredentialsException();
        }
        User user = users.findByUsername(username).orElseThrow(InvalidCredentialsException::new);
        if (!user.isEnabled()) throw new InvalidCredentialsException();
        return tokens.create(user);
    }
}
