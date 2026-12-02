package com.dionysos.inventory.repository;

import com.dionysos.inventory.model.Movement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovementRepository extends JpaRepository<Movement, Long> {

    List<Movement> findByProduct_SkuOrderByCreatedAtAscIdAsc(String sku);
}
