
package com.stapta.salesorder.repository;

import com.stapta.salesorder.entity.StockAlert;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockAlertRepository extends JpaRepository<StockAlert, Long> {

    List<StockAlert> findByStatusOrderByCreatedAtDesc(String status);

    Optional<StockAlert> findByInventoryItemIdAndStatus(
            Long inventoryItemId, String status);
}