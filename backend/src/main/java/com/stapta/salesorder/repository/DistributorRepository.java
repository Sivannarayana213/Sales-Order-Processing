package com.stapta.salesorder.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stapta.salesorder.entity.Distributor;

public interface DistributorRepository extends JpaRepository<Distributor, Long> {
    Optional<Distributor> findByPhone(String phone);
}