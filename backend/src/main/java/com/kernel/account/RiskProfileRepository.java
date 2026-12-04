package com.kernel.account;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RiskProfileRepository extends JpaRepository<RiskProfile, Long> {

    Optional<RiskProfile> findFirstByUserIdOrderByTakenAtDescIdDesc(Long userId);

    long countByUserId(Long userId);
}
