package com.stapta.salesorder.repository;

import com.stapta.salesorder.entity.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findTop10ByNameContainingIgnoreCase(String name);
}
