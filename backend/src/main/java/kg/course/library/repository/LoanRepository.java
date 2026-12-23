package kg.course.library.repository;

import kg.course.library.entity.Loan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

import java.time.LocalDate;
import java.util.List;

public interface LoanRepository
        extends JpaRepository<Loan, Long>, JpaSpecificationExecutor<Loan> {

    @Override
    @EntityGraph(attributePaths = {"book", "reader"})
    List<Loan> findAll();

    @Override
    @EntityGraph(attributePaths = {"book", "reader"})
    Page<Loan> findAll(Specification<Loan> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"book", "reader"})
    List<Loan> findByReader_CardNumberAndReturnedOnIsNull(
            String cardNumber);

    long countByBook_IsbnAndReturnedOnIsNull(
            String isbn);

    @EntityGraph(attributePaths = {"book", "reader"})
    List<Loan>
    findByReturnedOnIsNullAndDueOnBeforeOrderByDueOnAsc(
            LocalDate date);

    @EntityGraph(attributePaths = {"book", "reader"})
    List<Loan> findByReturnedOnIsNullAndDueOn(LocalDate dueOn);

    @EntityGraph(attributePaths = {"book", "reader"})
    List<Loan> findByReader_CardNumberOrderByIssuedOnDesc(String cardNumber);

    boolean existsByBook_Isbn(String isbn);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Loan l where l.id = :id")
    Optional<Loan> findLockedById(@Param("id") long id);
}
