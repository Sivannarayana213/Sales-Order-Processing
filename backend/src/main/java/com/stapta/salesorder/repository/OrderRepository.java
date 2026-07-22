package com.stapta.salesorder.repository;

import com.stapta.salesorder.entity.Order;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findFirstByRawTextAndCreatedAtAfter(
            String rawText,
            OffsetDateTime since
    );
}