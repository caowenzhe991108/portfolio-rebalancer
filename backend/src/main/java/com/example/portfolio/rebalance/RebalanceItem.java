package com.example.portfolio.rebalance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * 再平衡明细：保存「调前市值 / 调前仓位 / 调仓金额」等计算快照。
 */
@Entity
@Table(name = "rebalance_item")
public class RebalanceItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "record_id", nullable = false)
    private RebalanceRecord record;

    @Column(name = "stock_code", nullable = false, length = 20)
    private String stockCode;

    @Column(name = "target_weight", nullable = false, precision = 7, scale = 2)
    private BigDecimal targetWeight;

    @Column(name = "before_market_value", nullable = false, precision = 18, scale = 2)
    private BigDecimal beforeMarketValue;

    @Column(name = "before_weight", nullable = false, precision = 7, scale = 4)
    private BigDecimal beforeWeight;

    @Column(name = "target_market_value", nullable = false, precision = 18, scale = 2)
    private BigDecimal targetMarketValue;

    @Column(name = "adjust_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal adjustAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private TradeAction action;

    @Column(length = 500)
    private String note;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public RebalanceItem() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public RebalanceRecord getRecord() {
        return record;
    }

    public void setRecord(RebalanceRecord record) {
        this.record = record;
    }

    public String getStockCode() {
        return stockCode;
    }

    public void setStockCode(String stockCode) {
        this.stockCode = stockCode;
    }

    public BigDecimal getTargetWeight() {
        return targetWeight;
    }

    public void setTargetWeight(BigDecimal targetWeight) {
        this.targetWeight = targetWeight;
    }

    public BigDecimal getBeforeMarketValue() {
        return beforeMarketValue;
    }

    public void setBeforeMarketValue(BigDecimal beforeMarketValue) {
        this.beforeMarketValue = beforeMarketValue;
    }

    public BigDecimal getBeforeWeight() {
        return beforeWeight;
    }

    public void setBeforeWeight(BigDecimal beforeWeight) {
        this.beforeWeight = beforeWeight;
    }

    public BigDecimal getTargetMarketValue() {
        return targetMarketValue;
    }

    public void setTargetMarketValue(BigDecimal targetMarketValue) {
        this.targetMarketValue = targetMarketValue;
    }

    public BigDecimal getAdjustAmount() {
        return adjustAmount;
    }

    public void setAdjustAmount(BigDecimal adjustAmount) {
        this.adjustAmount = adjustAmount;
    }

    public TradeAction getAction() {
        return action;
    }

    public void setAction(TradeAction action) {
        this.action = action;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
