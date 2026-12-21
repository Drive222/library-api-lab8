package kg.course.library.repository;

import kg.course.library.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

import java.util.List;

public interface BookRepository
        extends JpaRepository<Book, String>, JpaSpecificationExecutor<Book> {

    List<Book> findByTitleContainingIgnoreCaseAndCatalogActiveTrueOrderByTitleAsc(
            String title);
    Optional<Book> findByIsbnAndCatalogActiveTrue(String isbn);

    List<Book> findAllByCatalogActiveTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Book e where e.isbn = :id")
    Optional<Book> findLockedById(@Param("id") String id);
}
