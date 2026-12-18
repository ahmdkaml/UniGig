package com.unigig.backend.repository;

import com.unigig.backend.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    Optional<Delivery> findFirstByGigIdOrderByIdDesc(Long gigId);
}
