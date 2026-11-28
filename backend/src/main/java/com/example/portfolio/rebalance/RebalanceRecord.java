package com.example.portfolio.rebalance;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 一次再平衡计算的汇总记录。
 */
@Entity
@Table(name = "rebalance_record")
public class RebalanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "total_market_value", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalMarketValue;

    @Column(name = "total_buy_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalBuyAmount;

    @Column(name = "total_sell_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalSellAmount;

    @Column(name = "monthly_trade_total", nullable = false, precision = 18, scale = 2)
    private BigDecimal monthlyTradeTotal;

    @Column(name = "reminder_threshold", nullable = false, precision = 18, scale = 2)
    private BigDecimal reminderThreshold;

    @Column(nullable = false)
    private boolean confirmed;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "record", cascade = CascadeType.ALL, orphanRemoval = true, fetch = jakarta.persistence.FetchType.EAGER)
    @OrderBy("sortOrder ASC, id ASC")
    private List<RebalanceItem> items = new ArrayList<>();

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public void addItem(RebalanceItem item) {
        item.setRecord(this);
        this.items.add(item);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getTotalMarketValue() {
        return totalMarketValue;
    }

    public void setTotalMarketValue(BigDecimal totalMarketValue) {
        this.totalMarketValue = totalMarketValue;
    }

    public BigDecimal getTotalBuyAmount() {
        return totalBuyAmount;
    }

    public void setTotalBuyAmount(BigDecimal totalBuyAmount) {
        this.totalBuyAmount = totalBuyAmount;
    }

    public BigDecimal getTotalSellAmount() {
        return totalSellAmount;
    }

    public void setTotalSellAmount(BigDecimal totalSellAmount) {
        this.totalSellAmount = totalSellAmount;
    }

    public BigDecimal getMonthlyTradeTotal() {
        return monthlyTradeTotal;
    }

    public void setMonthlyTradeTotal(BigDecimal monthlyTradeTotal) {
        this.monthlyTradeTotal = monthlyTradeTotal;
    }

    public BigDecimal getReminderThreshold() {
        return reminderThreshold;
    }

    public void setReminderThreshold(BigDecimal reminderThreshold) {
        this.reminderThreshold = reminderThreshold;
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public void setConfirmed(boolean confirmed) {
        this.confirmed = confirmed;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<RebalanceItem> getItems() {
        return items;
    }

    public void setItems(List<RebalanceItem> items) {
        this.items = items;
    }
}
