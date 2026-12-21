
package kg.course.library.security;

import kg.course.library.entity.Role;
import kg.course.library.entity.User;
import kg.course.library.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class AdminInitializer {

    @Bean
    ApplicationRunner initializeAdmin(
            UserRepository users,
            PasswordEncoder encoder,
            TransactionTemplate tx,
            @Value("${security.admin.username:}") String username,
            @Value("${security.admin.password:}") String password) {

        return args -> {
            if (username == null || username.isBlank()
                    || password == null || password.isBlank()) {
                throw new IllegalStateException(
                        "Укажите ADMIN_USERNAME и ADMIN_PASSWORD");
            }

            if (password.length() < 8
                    || !password.matches("(?s)(?=.*\\p{L})(?=.*\\p{N}).*")) {
                throw new IllegalStateException(
                        "ADMIN_PASSWORD: минимум 8 символов, включая буквы и цифры");
            }

            tx.executeWithoutResult(status -> {
                String login = username.trim();

                User admin = users.findByUsername(login).orElse(null);

                if (admin == null) {
                    users.save(new User(
                            login,
                            encoder.encode(password),
                            Role.ADMIN,
                            null
                    ));
                } else {
                    if (admin.getRole() != Role.ADMIN) {
                        throw new IllegalStateException(
                                "Указанный пользователь не является ADMIN");
                    }

                    if (!encoder.matches(password, admin.getPasswordHash())) {
                        admin.changePasswordHash(encoder.encode(password));
                        users.save(admin);
                    }
                }
            });
        };
    }
}
