package com.example.portfolio.position;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TargetPositionRepository extends JpaRepository<TargetPosition, Long> {

    List<TargetPosition> findAllByOrderBySortOrderAscIdAsc();
}
