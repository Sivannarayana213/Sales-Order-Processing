package com.stapta.salesorder.repository;

import com.stapta.salesorder.entity.StockMovement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByInventoryItemIdOrderByCreatedAtDesc(Long inventoryItemId);

    List<StockMovement> findByOrderId(Long orderId);
}