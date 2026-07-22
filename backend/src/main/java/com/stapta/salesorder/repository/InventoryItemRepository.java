package com.stapta.salesorder.repository;

import com.stapta.salesorder.entity.InventoryItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findBySkuId(String skuId);

    Optional<InventoryItem> findByProductNameIgnoreCase(String productName);

    List<InventoryItem> findByProductNameContainingIgnoreCase(String name);

    List<InventoryItem> findByActiveTrue();

    List<InventoryItem> findByCurrentStockLessThanEqualAndActiveTrue(Integer threshold);
}