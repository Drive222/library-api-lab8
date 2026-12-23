package kg.course.library.repository;
import kg.course.library.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    @EntityGraph(attributePaths = {"reader"})
    Optional<User> findByUsername(String username);
    List<User> findAllByReader_CardNumber(String cardNumber);
    boolean existsByUsername(String username);
}
