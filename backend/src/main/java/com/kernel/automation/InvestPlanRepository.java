package com.kernel.automation;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvestPlanRepository extends JpaRepository<InvestPlan, Long> {

    /** Plans of the given status whose next run is at or before {@code time}. */
    List<InvestPlan> findByStatusAndNextRunLessThanEqual(PlanStatus status, LocalDateTime time);

    List<InvestPlan> findByPortfolioId(Long portfolioId);

    /** One plan, locked until the transaction ends, so a cancel and a scheduled run cannot overwrite each other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from InvestPlan p where p.id = :id")
    Optional<InvestPlan> findByIdForUpdate(@Param("id") Long id);
}
