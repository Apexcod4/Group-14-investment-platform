package com.kernel.marketdata;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {

    @Query("select p.priceDate from PriceHistory p where p.assetId = :assetId")
    List<LocalDate> findDatesByAssetId(@Param("assetId") Long assetId);

    /** Newest first. Pass PageRequest.of(0, n) to get the latest n days. */
    List<PriceHistory> findByAssetIdOrderByPriceDateDesc(Long assetId, Pageable page);
}
