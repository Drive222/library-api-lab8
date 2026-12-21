package kg.course.library.repository;

import kg.course.library.entity.Reader;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface ReaderRepository
        extends JpaRepository<Reader, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Reader e where e.cardNumber = :id")
    Optional<Reader> findLockedById(@Param("id") String id);
}
