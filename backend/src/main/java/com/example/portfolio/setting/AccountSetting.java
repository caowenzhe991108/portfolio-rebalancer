package com.example.portfolio.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 全局设置：单行表（id 固定为 1）。
 * monthlyTradeTotal / reminderThreshold 都不随月份自动清零，由用户手动维护。
 */
@Entity
@Table(name = "account_setting")
public class AccountSetting {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id;

    @Column(name = "monthly_trade_total", nullable = false, precision = 18, scale = 2)
    private BigDecimal monthlyTradeTotal;

    @Column(name = "reminder_threshold", nullable = false, precision = 18, scale = 2)
    private BigDecimal reminderThreshold;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public AccountSetting() {
    }

    public AccountSetting(Long id, BigDecimal monthlyTradeTotal, BigDecimal reminderThreshold) {
        this.id = id;
        this.monthlyTradeTotal = monthlyTradeTotal;
        this.reminderThreshold = reminderThreshold;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
