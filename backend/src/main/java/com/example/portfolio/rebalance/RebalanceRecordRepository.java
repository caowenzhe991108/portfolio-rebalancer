package com.example.portfolio.rebalance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RebalanceRecordRepository extends JpaRepository<RebalanceRecord, Long> {

    List<RebalanceRecord> findTop50ByOrderByCreatedAtDescIdDesc();
}
